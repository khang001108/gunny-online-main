import java.util.*;
public class BalanceV2Check {
 static int checks;static void ok(boolean x,String s){if(!x)throw new AssertionError(s);checks++;}
 static Battle.Unit gear(int lv,int w,int rank,int wing){Battle.Unit u=new Battle.Unit();u.weapon=w;u.experience=Progression.experienceForLevel(lv);u.wingHp=wing;int[] ranks=new int[ForgeRules.SLOTS];Arrays.fill(ranks,rank);int mask=125;int[] look={0,0,0,0,0};ForgeRules.apply(u,ForgeRules.equipped(ranks,0,mask,w,0,look),ranks);ItemRules.apply(u,mask);return u;}
 static int raw(Battle.Unit u){return Battle.baseDamage(u.weapon)+u.attackBonus;}
 public static void main(String[] args){
  int[] cfg=BalanceSettings.DEFAULT.clone();ok(Arrays.equals(cfg,BalanceSettings.decode(BalanceSettings.encode(cfg))),"cfg roundtrip");
  ok(Progression.baseHp(0)==1000,"PC level 1 HP");ok(Progression.baseHp(Progression.experienceForLevel(70))==14250,"PC level 70 HP");
  for(int w:WeaponCatalog.ACTIVE){int prev=0;for(int r=0;r<=15;r++){int v=BalanceSettings.weaponAttack(w,r,cfg);ok(v>=prev,"weapon growth");prev=v;}ok(prev<5*BalanceSettings.weaponAttack(w,0,cfg),"no 16x damage");}
  for(int lv=1;lv<=70;lv++){for(int w:WeaponCatalog.ACTIVE){int r=(lv-1)*15/69;Battle.Unit u=gear(lv,w,r,0);ok(u.maxEnergy==240,"MP fixed");ok(u.maxHp==Progression.maxHp(u.experience,u.defense,0),"HP consistency");int dmg=CombatBalance.mitigate(raw(u),u.defense,u.luck);ok(dmg>0&&dmg<=raw(u)&&dmg*100>=raw(u)*55-100,"damage bounds");ok(CombatBalance.critChance(u.luck)<=2500,"crit cap");}}
  System.out.println("LV rank HP raw normal shots (same weapon, full gear, no wing/crit/props)");for(int lv:new int[]{1,10,15,20,30,40,50,60,70}){int r=(lv-1)*15/69;Battle.Unit u=gear(lv,0,r,0);int hit=CombatBalance.mitigate(raw(u),u.defense,u.luck);System.out.printf("%d %d %d %d %d %d%n",lv,r,u.maxHp,raw(u),hit,(u.maxHp+hit-1)/hit);}
  System.out.println("PvE sample: stage npc level rank NPC_HP player_hit shots player_HP NPC_hit");for(int[] pair:new int[][]{{1,1,15},{2,2,15},{2,3,15},{3,4,30},{3,6,30},{4,8,30},{6,14,30},{6,15,30}}){int stage=pair[0],id=pair[1],lv=pair[2],r=(lv-1)*15/69;Battle.Unit u=gear(lv,0,r,0);int hp=DungeonBalance.hp(stage,id,0,1),hit=CombatBalance.mitigate(raw(u),DungeonBalance.defense(stage,id,0),u.luck),nHit=CombatBalance.mitigate(DungeonBalance.attack(stage,id,0),u.defense,DungeonBalance.luck(stage,id,0));System.out.printf("%d %d %d %d %d %d %d %d %d%n",stage,id,lv,r,hp,hit,(hp+hit-1)/hit,u.maxHp,nHit);}
  for(int stage=1;stage<=6;stage++)for(int id=1;id<=15;id++)for(int d=0;d<=3;d++)for(int p=1;p<=3;p++){ok(DungeonBalance.hp(stage,id,d,p)>0&&DungeonBalance.hp(stage,id,d,p)<=65000,"wire hp");ok(DungeonBalance.attack(stage,id,d)>=0,"npc attack");}
  ok(CombatBalance.projectileDamage(1000,0,true,0,false,true)==500,"PC 3-ray -50%");
  ok(CombatBalance.projectileDamage(1000,0,false,2,false,true)==600,"PC +2 -40%");
  ok(CombatBalance.projectileDamage(1000,0,false,4,false,true)==360,"two +2 compound");
  for(int lv:new int[]{1,10,30,50,70})for(int w:WeaponCatalog.ACTIVE){int r=(lv-1)*15/69;Battle.Unit u=gear(lv,w,r,0);Map<String,Object> a=Map.of("level",lv,"weapon",w,"weaponRank",r,"armorRank",r,"hatRank",r,"glassesRank",r,"wingHp",0);Map<String,Integer> preview=BalanceAdmin.actor(a,cfg);ok(preview.get("hp")==u.maxHp&&preview.get("attack")==raw(u)&&preview.get("defense")==u.defense&&preview.get("luck")==u.luck,"admin parity");}
  System.out.println("PASS "+checks+" checks");
 }
}
