import java.io.*;import java.util.*;
/** Asynchronous PvP: the defender is a frozen profile controlled by server AI. */
final class ArenaServer {
 static final int PROFILE_DETAILS=0xA4;
 static void board(GunnyServer server,GunnyServer.Session s,DataInputStream in,DataOutputStream out)throws Exception{
  int page=in.readUnsignedByte();
  Map<String,Object> data=server.store.arena(s.id,"board",Map.of("page",page,"kit",s.kit));
  out.writeInt(Json.num(data,"points",0));out.writeByte(Json.num(data,"remaining",5));out.writeInt(Json.num(data,"rank",1));
  out.writeByte(Json.num(data,"page",0));out.writeByte(Math.min(255,Json.num(data,"pages",1)));
  Map<String,Object> top=Json.obj(data.get("top"));if(top==null)top=Map.of("id",s.id,"points",0);
  List<CloudStore.Profile> profiles=new ArrayList<>();profiles.add(card(server,top,out));
  List<?> cards=(List<?>)data.get("cards");out.writeByte(cards.size());
  for(Object item:cards)profiles.add(card(server,Json.obj(item),out));
  // Keep the original card packet intact. Older clients ignore this optional trailer.
  out.writeByte(PROFILE_DETAILS);out.writeByte(profiles.size());
  for(CloudStore.Profile p:profiles)writeProfileDetails(p,out);
 }
 static CloudStore.Profile card(GunnyServer server,Map<String,Object> row,DataOutputStream out)throws Exception{
  CloudStore.Profile p=server.store.profile(Json.str(row,"id"));
  out.writeUTF(p.id);out.writeUTF(p.name);out.writeInt(Json.num(row,"points",0));out.writeInt(p.experience);
  out.writeByte(p.gender);out.writeByte(p.skin);out.writeBoolean(p.custom);out.writeByte(p.wornMask);out.writeByte(p.equipped);
  for(int v:p.look)out.writeByte(v);out.writeInt(p.vipExp);out.writeByte(p.equippedWing);
  PetState pet=PetServer.state(p);out.writeByte(pet.owns(pet.active)?pet.active:-1);return p;
 }
 static void writeProfileDetails(CloudStore.Profile p,DataOutputStream out)throws IOException{
  out.writeByte(p.hiddenAccessories&3);out.writeInt(p.wins);
  for(int rank:p.forgeLevels)out.writeByte(rank);
  for(int slot=0;slot<5;slot++){
   int instance=p.jewelry.gear[slot],item=p.jewelry.catalog(instance);
   out.writeShort(item);out.writeByte(item>=0?p.jewelry.rank[instance]:0);
  }
  out.writeByte(PetServer.state(p).auxiliary);
 }
 static CloudStore.Profile freeze(CloudStore.Profile p){CloudStore.Profile q=new CloudStore.Profile(p.id,p.name);q.experience=p.experience;q.gender=p.gender;q.skin=p.skin;q.equipped=p.equipped;q.custom=p.custom;q.wornMask=p.wornMask;q.hiddenAccessories=p.hiddenAccessories;q.look=p.look.clone();q.equippedWing=p.equippedWing;q.vipExp=p.vipExp;q.petState=p.petState;q.jewelry=p.jewelry.copy();System.arraycopy(p.forgeLevels,0,q.forgeLevels,0,q.forgeLevels.length);System.arraycopy(p.angelCounts,0,q.angelCounts,0,q.angelCounts.length);return q;}
 static int[] kit(Object raw){if(raw instanceof int[])return ((int[])raw).clone();List<?> list=(List<?>)raw;int[] result={0,1,2};if(list!=null&&list.size()==3)for(int i=0;i<3;i++)result[i]=((Number)list.get(i)).intValue();if(!Battle.validKit(result))throw new IllegalArgumentException("Bộ đạo cụ đối thủ không hợp lệ.");return result;}
 static void challenge(GunnyServer server,GunnyServer.Session s,DataInputStream in,DataOutputStream out)throws Exception{
  String target=in.readUTF(),key=in.readUTF();if(s.profile.testCheats||s.profile.testGod)throw new IllegalArgumentException("Tắt chế độ cheat trước khi khiêu chiến Lôi đài.");
  for(GunnyServer.Room old:server.rooms.values())if(old.host==s&&key.equals(old.arenaKey)){server.lobby(out,old,s);return;}
  if(s.room!=0||target.equals(s.id)||key.length()<1||key.length()>110)throw new IllegalArgumentException("Rời phòng trước khi khiêu chiến.");CloudStore.Profile other=freeze(server.store.profile(target));if(!GunnyServer.hasWeapon(other))throw new IllegalArgumentException("Đối thủ chưa trang bị vũ khí.");
  int[] loadout=kit(server.store.arena(target,"getkit",Map.of()).get("kit"));for(GunnyServer.Session online:server.sessions.values())if(online.id.equals(target)){loadout=online.kit.clone();break;}
  GunnyServer.Room room=server.new Room(s,MapCatalog.pvpId(server.random.nextInt(3)),0,-1,false);room.selectedBots[1]=0;room.botMatch=true;room.title="Lôi đài";room.arenaKey=key;room.arenaTarget=target;room.arenaGhost=other;room.start();
  GunnyServer.Avatar ghost=new GunnyServer.Avatar();ghost.name=other.name;ghost.experience=other.experience;ghost.sex=other.gender;ghost.skin=other.skin;ghost.weapon=other.equipped;ghost.custom=other.custom;ghost.hiddenAccessories=other.hiddenAccessories;ghost.wornMask=other.wornMask;ghost.look=other.look.clone();ghost.bot=true;room.avatars[1]=ghost;
  Battle.Unit u=room.battle.units[1];u.weapon=other.equipped;u.experience=other.experience;u.wingHp=VipRules.hp(other.equippedWing);u.pet=null;ForgeRules.apply(u,Expansion780.bonuses(other),other.forgeLevels);JewelryRules.bind(u,other.jewelry);ItemRules.apply(u,other.wornMask);PetCombat.bind(room.battle,1,PetServer.state(other));System.arraycopy(loadout,0,u.kit,0,3);System.arraycopy(other.angelCounts,0,u.angelCounts,0,u.angelCounts.length);u.human=false;u.botStyle=4;room.battle.refreshAim(u);room.questEligible=room.achievementEligible=false;
  Map<String,Object> reserved=server.store.arena(s.id,"challenge",Map.of("target",target,"match",room.match,"key",key));room.match=Json.str(reserved,"match");s.room=room.id;server.rooms.put(room.id,room);server.lobby(out,room,s);
 }
 static void settle(GunnyServer server,GunnyServer.Room room){if(room.settlementQueued)return;room.settlementQueued=true;server.saves.submit(()->{for(int retry=0;retry<10;retry++)try{server.store.arena(room.host.id,"finish",Map.of("match",room.match,"win",room.battle.winner==0,"draw",room.battle.winner==2));room.rewardsAt=System.currentTimeMillis();room.settled=true;return;}catch(Exception failure){try{Thread.sleep(Math.min(30000,1000L<<retry));}catch(InterruptedException stop){Thread.currentThread().interrupt();return;}}System.err.println("Arena settlement pending: "+room.match);});}
}
