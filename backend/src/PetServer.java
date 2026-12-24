import java.io.*;
import java.util.HexFormat;
/** Authenticated pet bag. Inventory, prices, levels and skill ownership are server-authoritative. */
final class PetServer {
 static final class Rejected extends IllegalArgumentException{Rejected(String message){super("PET_REJECT:"+message);}}
 static PetState state(CloudStore.Profile p)throws IOException{
  PetState s=new PetState();if(!p.petState.isEmpty())s.decode(HexFormat.of().parseHex(p.petState));return s;
 }
 static void handle(GunnyServer server,GunnyServer.Session session,String action,DataInputStream in,DataOutputStream out)throws Exception{
  boolean exchange=false;
  if(session.room!=0)throw new IllegalArgumentException("Chăm sóc Pet ở đại sảnh trước khi vào phòng.");
  if(action.equals("petdo")){
   String op=in.readUTF();exchange=op.equals("fragmentexchange");int pet=in.readUnsignedByte(),item=in.readUnsignedByte(),count=in.readUnsignedShort();String key=in.readUTF();
   if(!java.util.Set.of("adopt","toggle","feed","gear","skill","star","buy","fragmentbuy","fragmentexchange","fragmentgrant","aux").contains(op)||key.startsWith("match:")||key.length()<1||key.length()>110)throw new IllegalArgumentException("Lệnh Pet không hợp lệ.");
   if(!session.fullPets&&(pet>=4&&!op.equals("buy")||item>=22&&!op.equals("skill")))throw new Rejected("Cập nhật game để dùng đủ 27 Pet.");
   if(op.equals("fragmentgrant")&&!server.store.profile(session.id).testCheats)throw new Rejected("Admin chưa bật cheat cho tài khoản này.");
   session.profile=server.store.petChange(session.id,op,pet,item,count,key);
  }else session.profile=server.store.profile(session.id);
  if(!session.profile.petSupported)throw new Rejected("Máy chủ cần cập nhật dữ liệu Pet.");
  PetState state=state(session.profile);if(session.fullPets)state.write(out,session.petInventory);else state.writeLegacy(out);out.writeInt(session.profile.shoppingMoney);if(exchange)out.writeInt(session.profile.coins);
 }
 static void hints(DataOutputStream out,GunnyServer.Room room,boolean full)throws IOException{
  for(int a=0;a<room.count;a++){GunnyServer.Avatar avatar=room.avatars[a];PetState p=avatar==null||avatar.owner==null?null:state(avatar.owner.profile);if(a==1&&room.arenaGhost!=null)p=state(room.arenaGhost);int species=room.arenaKey==null&&p!=null&&p.owns(p.active)&&p.hunger[p.active]>=5000?p.active:-1;out.writeByte(full||species<4?species:-1);}
 }
 static java.util.Map<String,Integer> capture(GunnyServer.Room room){
  java.util.Map<String,Integer> result=new java.util.HashMap<>();if(room.battle==null)return result;
  for(int i=0;i<room.count;i++){GunnyServer.Avatar a=room.avatars[i];PetCombat.Data p=room.battle.units[i].pet;if(a!=null&&a.owner!=null&&a.owner.pets&&p!=null&&p.species>=0)result.put(a.owner.id,p.species);}return result;
 }
 static void settle(GunnyServer server,java.util.Map<String,Integer> pets,String match)throws Exception{
  for(java.util.Map.Entry<String,Integer> p:pets.entrySet())server.store.petChange(p.getKey(),"battle",p.getValue(),0,1,"match:"+match);
 }

}
