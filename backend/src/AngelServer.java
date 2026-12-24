import java.io.*;
final class AngelServer {
 static void write(DataOutputStream out,CloudStore.Profile p)throws IOException{for(int n:p.angelCounts)out.writeInt(n);out.writeInt(p.shoppingMoney);}
 static void handle(GunnyServer server,GunnyServer.Session s,String op,DataInputStream in,DataOutputStream out)throws Exception{
  if(op.equals("angelbuy")){if(s.room!=0)throw new IllegalArgumentException("Mua Thiên sứ ở sảnh trước khi vào phòng.");int i=in.readUnsignedByte(),quantity=in.readUnsignedShort();String key=in.readUTF();if(!AngelRules.buyable(i))throw new IllegalArgumentException("Khiên Aegis chỉ nhận từ Túi quà phó bản.");s.profile=server.store.angels(s.id,"buy",i,quantity,key);}else s.profile=server.store.profile(s.id);
  write(out,s.profile);
 }
 static void bind(Battle.Unit u,CloudStore.Profile p){for(int i=0;i<AngelRules.COUNT;i++)u.angelCounts[i]=p.angelCounts[i];}
 static void attach(final GunnyServer server,final GunnyServer.Room room){room.battle.angelSpending=(actor,id)->{
  var owner=room.avatars[actor].owner;if(owner==null)return true;
  try{int[] counts=server.store.angelDebit(owner.id,AngelRules.index(id),room.match+":"+actor+":"+id+":"+room.battle.units[actor].itemUsed);System.arraycopy(counts,0,owner.profile.angelCounts,0,AngelRules.COUNT);for(int i=0;i<room.count;i++)if(i!=actor&&room.avatars[i]!=null&&room.avatars[i].owner==owner)bind(room.battle.units[i],owner.profile);return true;}
  catch(Exception failure){throw new IllegalArgumentException("Chưa xác nhận được Thiên sứ trong túi. Hãy thử lại.");}
 };}
 static void use(GunnyServer server,GunnyServer.Room room,GunnyServer.Session s,int slot){room.battle.item(slot);}
}
