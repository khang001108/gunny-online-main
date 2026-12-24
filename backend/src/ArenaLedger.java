import java.util.*;
/** In-memory implementation of the same atomic arena contract as Supabase. */
final class ArenaLedger {
 static final class Entry{int points,used,day=-1;int[] kit={0,1,2};}
 static final class Match{String user,target,key,id;boolean complete;}
 final Map<String,Entry> entries=new HashMap<>();final Map<String,Match> requests=new HashMap<>(),matches=new HashMap<>();
 Entry entry(String id,long now){Entry e=entries.computeIfAbsent(id,k->new Entry());int day=(int)((now+25200000L)/86400000L);if(e.day!=day){e.day=day;e.used=0;}return e;}
 synchronized Map<String,Object> call(CloudStore store,String user,String op,Map<String,Object> data)throws Exception{return call(store,user,op,data,System.currentTimeMillis());}
 synchronized Map<String,Object> call(CloudStore store,String user,String op,Map<String,Object> data,long now)throws Exception{
  Entry own=entry(user,now);String target=Json.str(data,"target"),key=Json.str(data,"key"),id=Json.str(data,"match");
  if(data.containsKey("kit"))own.kit=ArenaServer.kit(data.get("kit"));if(op.equals("loadout")||op.equals("getkit"))return Map.of("kit",own.kit.clone());
  if(op.equals("challenge")){
   if(user.equals(target)||key.isEmpty()||key.length()>110)throw new IllegalArgumentException("Đối thủ/yêu cầu không hợp lệ.");store.profile(target);
   Match prior=requests.get(user+":"+key);if(prior!=null){if(!prior.target.equals(target)||prior.complete)throw new IllegalArgumentException("Lượt khiêu chiến đã hoàn tất hoặc đã đổi đối thủ.");return Map.of("match",prior.id,"remaining",5-own.used,"points",own.points);}
   if(own.used>=5)throw new IllegalArgumentException("Hôm nay đã dùng đủ 5 lượt khiêu chiến.");
   Match m=new Match();m.user=user;m.target=target;m.key=key;m.id=id;matches.put(id,m);requests.put(user+":"+key,m);own.used++;return Map.of("match",id,"remaining",5-own.used,"points",own.points);
  }
  if(op.equals("finish")){
   Match m=matches.get(id);if(m==null||!m.user.equals(user))throw new IllegalArgumentException("Trận Lôi đài không hợp lệ.");if(!m.complete){boolean win=Boolean.TRUE.equals(data.get("win"));own.points=Math.max(0,Math.min(1000000,own.points+(win?20:-10)));Entry other=entry(m.target,now);other.points=Math.max(0,Math.min(1000000,other.points+(win?-10:20)));m.complete=true;}return Map.of("points",own.points,"remaining",5-own.used);
  }
  if(!op.equals("board"))throw new IllegalArgumentException("Arena operation");
  List<CloudStore.Profile> people=new ArrayList<>(store.rankingProfiles());people.removeIf(p->p.testCheats);people.sort(Comparator.comparingInt((CloudStore.Profile p)->-entry(p.id,now).points).thenComparing(p->p.id));
  Map<String,Object> top=people.isEmpty()?Map.of("id",user,"points",own.points):Map.of("id",people.get(0).id,"points",entry(people.get(0).id,now).points);
  int rank=1;for(CloudStore.Profile p:people)if(entry(p.id,now).points>own.points)rank++;
  people.removeIf(p->p.id.equals(user));people.sort(Comparator.comparingInt((CloudStore.Profile p)->Math.abs(entry(p.id,now).points-own.points)).thenComparing(p->p.id));int pages=Math.max(1,(people.size()+3)/4),page=Math.floorMod(Json.num(data,"page",0),pages);List<Map<String,Object>> cards=new ArrayList<>();for(int i=page*4;i<Math.min(people.size(),page*4+4);i++){CloudStore.Profile p=people.get(i);cards.add(Map.of("id",p.id,"points",entry(p.id,now).points));}
  return Map.of("points",own.points,"remaining",5-own.used,"rank",rank,"pages",pages,"page",page,"top",top,"cards",cards);
 }
}
