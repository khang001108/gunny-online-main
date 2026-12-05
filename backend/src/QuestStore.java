import java.util.*;
/** CAS ledger and reward transaction; the production path is service-role-only SQL. */
final class QuestStore {
 final CloudStore store;static final Map<CloudStore,Mem> MEM=Collections.synchronizedMap(new WeakHashMap<>());
 static final class Mem {final Map<String,Map<String,Object>> books=new HashMap<>();final Set<String> receipts=new HashSet<>();Map<String,Object> config;int configRevision;}
 QuestStore(CloudStore s){store=s;}
 static List<?> counts(Object value){if(!(value instanceof List)||((List<?>)value).size()!=6)throw new IllegalArgumentException("Sai thành tích");for(Object n:(List<?>)value)if(!(n instanceof Number)||((Number)n).doubleValue()!=((Number)n).longValue())throw new IllegalArgumentException("Sai thành tích");return (List<?>)value;}
 Map<String,Object> call(String id,String op,Map<String,Object> data)throws Exception{
  if(!(store instanceof CloudStore.Memory))return Json.obj(store.request("/rest/v1/rpc/gunny_quests","POST",Json.write(Map.of("p_user",id==null?"00000000-0000-0000-0000-000000000000":id,"p_op",op,"p_data",data)),true));
  Mem m; synchronized(MEM){m=MEM.computeIfAbsent(store,k->new Mem());}synchronized(m){
   if(op.equals("config-get"))return Map.of("revision",m.configRevision,"config",m.config==null?Map.of():m.config);
   if(op.equals("config-save")){if(Json.num(data,"revision",-1)!=m.configRevision)return Map.of("conflict",true);m.config=Json.obj(Json.parse(Json.write(data.get("config"))));return Map.of("revision",++m.configRevision,"config",m.config);}
   store.profile(id);Map<String,Object> book=m.books.computeIfAbsent(id,k->new HashMap<>(Map.of("revision",0,"state","")));String key=Json.str(data,"key"),receipt=id+":"+key;
   if(op.equals("load")){var loaded=new HashMap<>(book);loaded.put("duplicate",!key.isEmpty()&&m.receipts.contains(receipt));return loaded;}
   if(!op.equals("commit")||key.isEmpty()||key.length()>180)throw new IllegalArgumentException("Sai giao dịch nhiệm vụ");
   if(m.receipts.contains(receipt))return Map.of("duplicate",true,"revision",book.get("revision"),"state",book.get("state"));
   if(Json.num(data,"revision",-1)!=Json.num(book,"revision",0))return Map.of("conflict",true);
   if(data.containsKey("combat_titles")){List<?> titles=counts(data.get("combat_titles"));if(titles.size()!=6)throw new IllegalArgumentException("Sai thành tích");List<?> old=book.containsKey("combat_titles")?counts(book.get("combat_titles")):Arrays.asList(0,0,0,0,0,0);for(int i=0;i<6;i++){long n=((Number)titles.get(i)).longValue();if(n<((Number)old.get(i)).longValue()||n>1000000000)throw new IllegalArgumentException("Sai thành tích");}}
   int box=Json.num(data,"box",-1);if(data.containsKey("box")&&(box<0||box>3||(!key.startsWith("claim:")&&!key.startsWith("match:")&&!key.startsWith("attendance:"))))throw new IllegalArgumentException("Sai hộp thưởng");if(box>=0&&store.profile(id).specialGifts[box]>=999999&&!key.startsWith("match:"))throw new IllegalArgumentException("Hộp thưởng đầy");
   if(data.containsKey("reward")){List<?> r=(List<?>)data.get("reward");if(r.size()!=11&&r.size()!=12)throw new IllegalArgumentException("Sai thưởng");int[] reward=new int[12];for(int i=0;i<r.size();i++){reward[i]=((Number)r.get(i)).intValue();if(reward[i]<0||reward[i]>(i==1?Integer.MAX_VALUE:999999))throw new IllegalArgumentException("Sai thưởng");}CloudStore.Profile p=store.profile(id);int[] old={p.coins,p.experience,p.stones,p.craftStones[0],p.craftStones[1],p.craftStones[2],p.craftStones[3],p.luckyCharms,p.protectionCharms,p.vipCards[0],p.giftBags,p.shoppingMoney};if(data.containsKey("parcel_stock")&&!Arrays.stream(old).boxed().toList().equals(data.get("parcel_stock")))throw new IllegalArgumentException("Kho đã thay đổi. Hãy mở lại quà.");for(int i=0;i<12;i++)if((long)old[i]+reward[i]>(i==1?Integer.MAX_VALUE:999999))throw new IllegalArgumentException("Túi đồ hoặc ví đã đầy. Dùng bớt trước khi nhận thưởng.");p.coins+=reward[0];p.experience+=reward[1];p.stones+=reward[2];for(int i=0;i<4;i++)p.craftStones[i]+=reward[i+3];p.luckyCharms+=reward[7];p.protectionCharms+=reward[8];p.vipCards[0]+=reward[9];p.giftBags+=reward[10];p.shoppingMoney+=reward[11];}
   if(Boolean.TRUE.equals(data.get("spear"))){if(!key.startsWith("claim:96:"))throw new IllegalArgumentException("Sai phiếu VIP Thương Cổ");var p=store.profile(id);p.owned|=256;p.vipSpears=Math.max(1,p.vipSpears);}
   int unlocks=Json.num(data,"unlocks",0);if(unlocks!=0){int allowed=0;for(int slot=99;slot<=103;slot++)if(key.startsWith("claim:"+slot+":"))allowed=1<<(slot-99+15);if((unlocks&~allowed)!=0)throw new IllegalArgumentException("Sai phiếu vũ khí thành tựu");store.profile(id).owned|=unlocks;}

   if(box>=0){CloudStore.Profile profile=store.profile(id);profile.specialGifts[box]=Math.min(999999,profile.specialGifts[box]+1);}
   if(data.containsKey("combat_titles"))book.put("combat_titles",new ArrayList<>(counts(data.get("combat_titles"))));
   book.put("state",Json.str(data,"state"));book.put("revision",Json.num(book,"revision",0)+1);if(!key.startsWith("view:"))m.receipts.add(receipt);return new HashMap<>(book);
  }
 }
}
