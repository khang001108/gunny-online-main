import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/** Exact item bases, bag totals, battle totals and real server snapshot fixtures. */
public final class EquipmentStatsCheck {
 static int checks;
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static int base(int sex,int kind,int item,int stat){return stat==0?ItemRules.attack(sex,kind,item):stat==1?ItemRules.defense(sex,kind,item):ItemRules.luck(sex,kind,item);}
 static void totals(int sex,int mask,int weapon,int skin,int[] look,int rank){
  int[] ranks=new int[ForgeRules.SLOTS];Arrays.fill(ranks,rank);
  int[] bonus=ForgeRules.equipped(ranks,sex,mask,weapon,skin,look);
  int[] gear=ForgeRules.gear(mask,weapon,bonus,sex,look[0],look[1],look[4]);
  Battle.Unit u=new Battle.Unit();u.weapon=weapon;u.experience=Progression.experienceForLevel(40);u.wingHp=123;
  ForgeRules.apply(u,bonus,ranks);ItemRules.apply(u,mask);
  for(int stat=0;stat<3;stat++){
   int expected=0;
   for(int kind=0;kind<8;kind++)if((mask&(1<<kind))!=0){int item=kind==0?weapon:kind==1?skin:look[kind-2];expected+=BalanceSettings.equipmentStat(sex,kind,item,ForgeRules.rank(ranks,sex,kind,item),stat,BalanceSettings.values);}
   ok(gear[stat]==expected,"bag equals sum of equipped item tooltips");
   int actual=stat==0?Battle.baseDamage(weapon)+u.attackBonus:stat==1?u.defense:u.luck;
   ok(actual==expected+Progression.growth(u.experience,stat),"battle equals bag plus level growth");
  }
  ok(u.maxHp==Progression.baseHp(u.experience)+gear[1]+123,"defense affects HP once");
  ok(u.maxEnergy==240+u.luck,"luck affects stamina");
  int before=u.attackBonus;ItemRules.weapon(u,(weapon+1)%WeaponCatalog.COUNT);ItemRules.weapon(u,weapon);ok(before==u.attackBonus,"weapon switching does not duplicate suit or face stats");
 }
 public static void main(String[] args)throws Exception{
  for(int sex=0;sex<2;sex++){
   int count=GarmentCatalog.count(sex,7);
   for(int face=0;face<count;face++)for(int stat=0;stat<3;stat++)ok(base(sex,7,face,stat)==(face==0?0:5),"only real face decorations give five");
   for(int skin=0;skin<MaleSuitCatalog.COUNT;skin++){
    int expected=skin==0?5:skin<10?12:10;
    for(int stat=0;stat<3;stat++)ok(base(sex,1,skin,stat)==expected,"free/350/300 suit tiers");
    for(int weapon=0;weapon<WeaponCatalog.COUNT;weapon++)for(int rank:new int[]{0,15})totals(sex,3,weapon,skin,new int[6],rank);
   }
   for(int face=1;face<count;face++)for(int weapon:new int[]{0,8,19})for(int rank:new int[]{0,15})totals(sex,253,weapon,0,new int[]{10,10,10,10,10,face},rank);
   Battle.Unit reused=new Battle.Unit();int[] ranks=new int[ForgeRules.SLOTS];
   ForgeRules.apply(reused,ForgeRules.equipped(ranks,sex,3,0,1,new int[6]));ItemRules.apply(reused,3);int suitDefense=reused.defense;
   ForgeRules.apply(reused,ForgeRules.equipped(ranks,sex,1,0,0,new int[6]));ItemRules.apply(reused,1);ok(suitDefense-reused.defense==12&&reused.suitBase==-1,"removing suit clears exact base");
  }
  Path output=Path.of("D:/gunny/output/equipment-stats");Files.createDirectories(output);
  var store=new CloudStore.Memory();var host=Expansion780Check.session(store,"Equipment stats",40);host.equipment=host.actors=host.expansion=host.async=true;
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();
   for(int sex=0;sex<2;sex++)for(int variant=0;variant<4;variant++){
    var p=host.profile;p.gender=sex;p.skin=variant==0?0:variant==1?1:10;p.equipped=2;p.owned|=1<<2;p.custom=variant==3;p.wornMask=p.custom?253:3;p.look=new int[]{10,10,10,10,10,14};p.equippedWing=2;Arrays.fill(p.forgeLevels,5);
    var room=server.new Room(host,0,1,-1);for(int i=1;i<4;i++)room.selectedBots[i]=14+i;room.start();
    var u=room.battle.units[0];int[] b=Expansion780.bonuses(p);int[] g=ForgeRules.gear(p.wornMask,p.equipped,b,p.gender,p.look[0],p.look[1],p.look[4]);ok(u.defense==Progression.growth(u.experience,1)+g[1],"room initializes real player equipment");
    try(var out=new DataOutputStream(Files.newOutputStream(output.resolve("snapshot-"+sex+"-"+variant+".bin")))){
     out.writeInt(room.count);
     for(int i=0;i<room.count;i++){
      var a=room.avatars[i];var actor=room.battle.units[i];out.writeInt(a.sex);out.writeInt(a.skin);out.writeInt(a.wornMask);for(int k=0;k<6;k++)out.writeInt(a.look[k]);
      out.writeInt(actor.attackBonus);out.writeInt(actor.defense);out.writeInt(actor.luck);out.writeInt(actor.maxHp);out.writeInt(actor.maxEnergy);out.writeInt(actor.wingHp);
     }
     var viewer=new GunnyServer.Session();viewer.async=viewer.actors=viewer.expansion=viewer.equipment=true;server.snapshot(out,room,0,viewer);
    }
   }
  }
  ok(!ForgeRules.allowed(1)&&!ForgeRules.allowed(7),"existing forge permissions retained");
  System.out.println("PASS EquipmentStatsCheck: "+checks+" checks");
 }
}
