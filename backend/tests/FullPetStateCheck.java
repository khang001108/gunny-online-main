import java.io.*;
import java.util.*;
public final class FullPetStateCheck {
 static int checks;static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static final class Flat implements Battle.Ground {public boolean solid(int x,int y){return y>=280;}public int surface(int x,int y){return 280;}public void crater(int x,int y,int r){}}
 public static void main(String[] args)throws Exception{
  PetState p=new PetState();int money=999999;
  ok(PetPcCatalog.COUNT==27&&PetPcCatalog.SKILL_ID.length==380,"complete source catalog");
  for(int i=0;i<27;i++){
   money=p.change("adopt",i,0,1,70,money);p.gp[i]=PetPcCatalog.XP[49];p.upgradeSkills(i,1);
   ok(p.owns(i)&&p.stars[i]==PetFullCatalog.STAR[i],"source species and rarity "+i);
   int[] learned=PetPcCatalog.learned(i,50);ok(learned.length>0,"source skill tree "+i);
   Set<Integer> seen=new HashSet<>();for(int skill:learned)ok(seen.add(skill)&&PetPcCatalog.index(skill)>=0,"valid distinct learned skill");
   for(int j=0;j<Math.min(4,learned.length);j++)p.equipped[i][j]=learned[j];
   for(int j=0;j<5;j++)ok(p.stat(i,j)>0,"five source growth attributes");
  }
  p.active=26;p.validate();byte[] encoded=p.encode();ok(encoded.length==1248,"V3 SQL envelope");
  PetState copy=new PetState();copy.decode(encoded);ok(Arrays.equals(encoded,copy.encode()),"all ownership and skills survive reload");
  ByteArrayOutputStream legacy=new ByteArrayOutputStream();p.writeLegacy(new DataOutputStream(legacy));ok(legacy.size()==240,"old protocol remains exactly 240 bytes");
  copy.decode(legacy.toByteArray());ok(copy.active==-1&&copy.owns(0)&&copy.owns(3)&&!copy.owns(4),"old projection hides unsupported species");
  for(int i=0;i<27;i++)for(int lv=1;lv<=50;lv++)for(int skill:PetPcCatalog.learned(i,lv))ok(PetPcCatalog.knows(i,lv,skill),"level skill ownership");
  int species=-1;for(int[] rule:PetPcCatalog.RULES)if(rule[2]==1303)species=rule[0];ok(species>=0,"source has IDs above 255");
  Battle battle=new Battle(new Flat());battle.start(true);p.active=species;Arrays.fill(p.equipped[species],0);p.equipped[species][0]=1303;PetCombat.bind(battle,0,p);battle.units[0].pet.fx=1303;battle.units[0].pet.projectile=1303;
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(bytes),battle,true,true);
  Battle decoded=new Battle(new Flat());decoded.start(true);DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));PetWire.read(in,decoded,true,true);
  ok(in.available()==0&&decoded.units[0].pet.skills[0]==1303&&decoded.units[0].pet.fx==1303&&decoded.units[0].pet.projectile==1303,"full wire never truncates skill IDs");
  for(int speciesIndex=0;speciesIndex<27;speciesIndex++){PetState leveled=new PetState();leveled.change("adopt",speciesIndex,0,1,70,999999);leveled.gp[speciesIndex]=PetPcCatalog.XP[59];leveled.upgradeSkills(speciesIndex,1);ok(leveled.equipped[speciesIndex][0]!=0&&PetPcCatalog.knows(speciesIndex,60,leveled.equipped[speciesIndex][0]),"bulk level-up follows every skill replacement instead of dropping basic attack");leveled.validate();}
  ok(PetItems.COUNT==89&&PetItems.FOOD==7,"all 81 source equipment and seven foods");
  PetState gear=new PetState();money=gear.change("adopt",26,0,1,70,999999);gear.gp[26]=PetPcCatalog.XP[59];gear.upgradeSkills(26,1);
  for(int item=4;item<85;item++){money=gear.change("buy",26,item,1,70,money);money=gear.change("gear",26,item,1,70,money);ok(gear.gear[PetItems.SLOT[item]]==item&&gear.items[item]==0,"every source gear can equip at its required level");gear.validate();}
  PetState reload=new PetState();reload.decode(gear.encode());ok(Arrays.equals(reload.encode(),gear.encode()),"modern source gear persists");
  ByteArrayOutputStream oldItems=new ByteArrayOutputStream();DataOutputStream oldOut=new DataOutputStream(oldItems);byte[] full=p.encode();oldOut.write(full,0,876);oldOut.writeInt(22);for(int i=0;i<22;i++)oldOut.writeInt(i);for(int i=0;i<3;i++)oldOut.writeInt(-1);ok(oldItems.size()==980,"original 27-pet V3 fixture");reload.decode(oldItems.toByteArray());ok(reload.owns(26)&&reload.items[21]==21&&reload.items[88]==0,"old V3 catalog expands without shifting inventory");
  for(int item=85;item<89;item++){PetState food=new PetState();money=food.change("adopt",0,0,1,70,10000);food.hunger[0]=5000;money=food.change("buy",0,item,2,70,money);food.change("feed",0,item,1,70,money);ok(food.gp[0]==PetItems.EXP[item]&&food.hunger[0]==5000+PetItems.HUNGER[item]&&food.items[item]==1,"additional original food is usable");}
  battle.units[0].pet.castWait=true;battle.units[0].pet.fxTicks=500;battle.ballCount=1;battle.balls[0]=new Battle.Ball();battle.balls[0].petSkill=1303;
  ByteArrayOutputStream oldWire=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(oldWire),battle,true,false);Battle oldBattle=new Battle(new Flat());oldBattle.start(true);oldBattle.ballCount=1;oldBattle.balls[0]=new Battle.Ball();DataInputStream oldInput=new DataInputStream(new ByteArrayInputStream(oldWire.toByteArray()));PetWire.read(oldInput,oldBattle,true,false);
  ok(oldInput.available()==0&&oldBattle.units[0].pet.species==-1&&!oldBattle.units[0].pet.castWait&&oldBattle.balls[0].petSkill==0,"old viewer can receive new pet cast without truncated IDs or missing actor exception");ok(oldBattle.units[0].attackBonus==battle.units[0].attackBonus&&oldBattle.units[0].maxHp==battle.units[0].maxHp,"old viewer keeps authoritative stats even when new pet art is hidden");
  battle.units[1].npc=1;battle.units[1].maxHp=battle.units[1].hp=400000;PetCombat.data(battle.units[1]);PetCombat.Buff bossBuff=PetCombat.buff(battle.units[1],9999,3);bossBuff.hp=-200000;bossBuff.attack=40000;ByteArrayOutputStream bossWire=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(bossWire),battle,true,true);Battle bossCopy=new Battle(new Flat());bossCopy.start(true);bossCopy.units[1].npc=1;bossCopy.ballCount=1;bossCopy.balls[0]=new Battle.Ball();DataInputStream bossIn=new DataInputStream(new ByteArrayInputStream(bossWire.toByteArray()));PetWire.read(bossIn,bossCopy,true,true);ok(bossIn.available()==0&&bossCopy.units[1].maxHp==400000,"boss pet status retains 32-bit HP");ok(bossCopy.units[1].pet.buffs[0].hp==-200000&&bossCopy.units[1].pet.buffs[0].attack==40000,"boss buff properties also retain their full range");
  ByteArrayOutputStream legacyBossWire=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(legacyBossWire),battle,true,false);bossCopy.units[1].maxHp=400000;DataInputStream legacyBossIn=new DataInputStream(new ByteArrayInputStream(legacyBossWire.toByteArray()));PetWire.read(legacyBossIn,bossCopy,true,false);ok(legacyBossIn.available()==0&&bossCopy.units[1].pet==null&&bossCopy.units[1].maxHp==400000,"old codec keeps base boss HP without adding unsupported pet extension");
  System.out.println("PASS FullPetStateCheck: "+checks+" checks");
 }
}
