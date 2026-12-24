import java.io.*;
import java.util.*;
public final class PetSystemCheck {
 static int checks;static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 interface Action{void run()throws Exception;}
 static void bad(Action a)throws Exception{try{a.run();}catch(IllegalArgumentException expected){checks++;return;}throw new AssertionError("Rejected mutation expected");}
 static final class Flat implements Battle.Ground{public boolean solid(int x,int y){return y>=280;}public int surface(int x,int y){return 280;}public void crater(int x,int y,int r){}}
 static Battle battle(){Battle b=new Battle(new Flat());b.start(true);b.active=0;b.countdown=9999;for(int i=0;i<2;i++){b.units[i].hp=b.units[i].maxHp=10000;b.units[i].maxEnergy=b.units[i].energy=999;b.units[i].statsEnabled=true;b.units[i].defense=b.units[i].luck=0;}return b;}
 static PetState pet(int species,int level,int...skills){PetState p=new PetState();p.change("adopt",species,0,1,70,10000);p.active=species;p.gp[species]=PetPcCatalog.XP[level-1];Arrays.fill(p.equipped[species],0);for(int i=0;i<skills.length;i++)p.equipped[species][i]=skills[i];return p;}
 public static void main(String[] args)throws Exception{
  final PetState p=new PetState();bad(()->p.change("adopt",0,0,1,24,10000));ok(p.empty(),"level gate cannot mutate bag");int money=p.change("adopt",0,0,1,25,10000);ok(money==10000&&p.active==0&&p.stars[0]==1,"first PC pet is free and summoned");money=p.change("adopt",1,0,1,25,money);ok(money==9500&&p.active==0,"further adoption tariff and one active pet");
  final int balance=money;bad(()->p.change("buy",0,0,1000,25,1));ok(p.items[0]==0,"failed purchase grants nothing");money=p.change("buy",0,0,10,25,money);ok(money==balance-PetItems.PRICE[0]*10&&p.items[0]==10,"counted food purchase");p.change("feed",0,0,1,25,money);ok(p.gp[0]==5000&&p.items[0]==9,"original food GP, exact debit");ok(p.equipped[0][0]==2,"equipped passive upgrades with level");
  p.gp[0]=PetPcCatalog.XP[24];p.upgradeSkills(0,5);p.hunger[0]=9500;p.change("feed",0,0,9,25,money);ok(p.items[0]==8&&p.hunger[0]==10000,"full EXP only consumes needed hunger food");bad(()->p.change("feed",0,0,1,25,10000));
  int low=-1,high=-1;for(int i=4;i<PetItems.COUNT;i++){if(PetItems.SLOT[i]==0&&PetItems.LEVEL[i]==15)low=i;if(PetItems.SLOT[i]==0&&PetItems.LEVEL[i]==35)high=i;}
  final int hi=high; p.items[hi]=1;bad(()->p.change("gear",0,hi,1,25,10000));ok(p.items[hi]==1&&p.gear[0]==-1,"pet gear level is authoritative");p.items[low]=1;int naked=p.stat(0,1);p.change("gear",0,low,1,25,10000);ok(p.items[low]==0&&p.gear[0]==low&&p.stat(0,1)==naked+PetItems.STATS[low][0],"equipment affects the displayed and battle stats");p.change("gear",0,low,1,25,10000);ok(p.items[low]==1&&p.gear[0]==-1,"unequip returns the same item");
  p.stars[0]=3;p.items[3]=1000;p.change("star",0,3,1000,25,10000);ok(p.starExp[0]==10000&&p.items[3]==0,"Linh Lo Don gives original 10 star EXP");p.items[3]=1000;p.change("star",0,3,1000,25,10000);ok(p.stars[0]==4&&p.starExp[0]==0,"confirmed source 3 to 4 star recipe");bad(()->p.change("star",0,3,1,25,10000));
  p.validate();byte[] blob=p.encode();ok(blob.length==1248,"SQL state envelope length");PetState restored=new PetState();restored.decode(blob);ok(Arrays.equals(blob,restored.encode()),"complete state round trip");
  byte[] corrupt=Arrays.copyOf(blob,blob.length+1);try{restored.decode(corrupt);throw new AssertionError("Trailing bytes");}catch(IOException expected){ok(Arrays.equals(blob,restored.encode()),"failed decode cannot partially replace saved state");}
  ByteArrayOutputStream legacy=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(legacy);out.writeInt(1);out.writeInt(0);for(int i=0;i<4;i++){out.writeInt(i==0?0:-1);out.writeInt(i==0?8000:0);for(int j=0;j<4;j++)out.writeInt(i==0&&j==0?1:0);}restored.decode(legacy.toByteArray());ok(restored.owns(0)&&restored.equipped[0][0]==1&&restored.items[0]==0,"v1 prototype migrates without deleting ownership or skills");
  for(int kind=0;kind<4;kind++)for(int lv=1;lv<=50;lv++){int[] learned=PetPcCatalog.learned(kind,lv);Set<Integer> seen=new HashSet<>();for(int id:learned)ok(seen.add(id)&&PetPcCatalog.index(id)>=0,"source skill progression");}
  Battle b=battle();PetCombat.bind(b,0,pet(0,1,1));int hp=b.units[1].hp;PetCombat.fired(b);PetCombat.end(b);
  int owner=b.active,turn=b.turn;ok(b.units[1].hp==hp&&PetCombat.waiting(b)&&!b.input(),"pet waits for its animation and blocks input");
  int ticks=PetCombat.attackTicks(0);for(int i=1;i<ticks;i++){b.tick();ok(b.active==owner&&b.turn==turn&&b.units[1].hp==hp,"no turn or damage before final animation frame");}
  b.tick();ok(b.units[1].hp<hp&&b.damage[0]>0,"passive pet damages enemy at animation completion");
  ok(b.turn!=turn,"turn advances after pet animation");int dealt=b.damage[0];for(int i=0;i<10;i++)b.tick();ok(b.damage[0]==dealt,"passive attack cannot repeat");
  b=battle();PetCombat.bind(b,0,pet(2,35,60));b.units[0].hp=1000;b.units[0].pet.mp=100;ok(PetCombat.use(b,0)&&b.units[0].hp==4000,"Rain heals original 3000 HP");int mp=b.units[0].pet.mp;ok(!PetCombat.use(b,0)&&b.units[0].pet.mp==mp,"duplicate skill use cannot debit MP twice");b.beginTurn(1);b.beginTurn(0);ok(!PetCombat.use(b,0),"cooldown counts owner turns");
  b=battle();PetCombat.bind(b,0,pet(1,50,94));b.units[0].hp=5000;b.units[0].pet.mp=100;ok(PetCombat.use(b,0)&&PetCombat.incoming(b,1,0,500)==0&&b.units[0].hp>5000,"ant invulnerability and healing");b.beginTurn(1);ok(PetCombat.incoming(b,1,0,500)==0,"buff survives enemy turn");b.beginTurn(0);ok(PetCombat.incoming(b,1,0,500)==500,"one-turn immunity expires on owner's next turn");
  for(int species=0;species<4;species++){
   Battle phaseBattle=battle();PetCombat.bind(phaseBattle,0,pet(species,1,new int[]{1,19,7,13}[species]));
   PetCombat.fired(phaseBattle);int originalTurn=phaseBattle.turn;phaseBattle.next();
   int total=PetCombat.attackTicks(species);int originalHp=phaseBattle.units[1].hp;
   for(int t=1;t<total;t++){phaseBattle.next();phaseBattle.tick();ok(phaseBattle.turn==originalTurn&&phaseBattle.units[1].hp==originalHp,"all pet timelines hold the owner turn");}
   phaseBattle.tick();ok(phaseBattle.turn!=originalTurn&&phaseBattle.units[1].hp<originalHp,"all pet timelines finish before next turn");
  }
  b=battle();PetCombat.bind(b,0,pet(0,25,27));b.units[0].pet.mp=100;ok(PetCombat.use(b,0)&&!b.prop(0),"pet projectile cannot combine with triple and damage buffs");Battle.Ball ball=b.make(45,60);ok(ball.petSkill==27&&ball.guided&&!ball.nuclear,"pet projectile has authoritative skill intent");
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(bytes),b);Battle mirror=battle();PetWire.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),mirror);ByteArrayOutputStream again=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(again),mirror);ok(Arrays.equals(bytes.toByteArray(),again.toByteArray()),"exact state, MP, cooldown and buff snapshot round trip");
  b.start(true);ok(b.units[0].pet==null,"new battle cannot retain prior pet buffs");
  for(int[] rule:PetPcCatalog.RULES){int idx=PetPcCatalog.index(rule[2]);if(rule[2]>=100||PetPcCatalog.MP[idx]==0)continue;Battle skillBattle=battle();PetCombat.bind(skillBattle,0,pet(rule[0],rule[1],rule[2]));skillBattle.units[0].pet.mp=100;skillBattle.units[0].hp=1000;ok(PetCombat.use(skillBattle,0),"every classic active skill has a working command: "+rule[2]);}
  java.nio.file.Files.write(java.nio.file.Path.of("backend/build/pet-state.bin"),restored.encode());
  CloudStore.Memory store=new CloudStore.Memory(true);store.register("pet@local.test","password1","Pet tester");String id=store.login("pet@local.test","password1").userId;CloudStore.Profile account=store.profile(id);account.experience=Progression.experienceForLevel(25);account.shoppingMoney=10000;
  store.petChange(id,"adopt",0,0,1,"one");store.petChange(id,"buy",0,0,1,"buy");store.petChange(id,"feed",0,0,1,"feed");byte[] committed=PetServer.state(account).encode();store.petChange(id,"feed",0,0,1,"feed");ok(Arrays.equals(committed,PetServer.state(account).encode()),"replayed online feeding succeeds after last food was spent");bad(()->store.petChange(id,"buy",0,1,1,"feed"));
  store.petChange(id,"battle",0,0,1,"match:1");int hunger=PetServer.state(account).hunger[0];store.petChange(id,"battle",0,0,1,"match:1");ok(PetServer.state(account).hunger[0]==hunger,"match settlement hunger debit is idempotent");
  Battle castBattle=battle();PetCombat.bind(castBattle,0,pet(0,50,86));castBattle.units[0].pet.mp=100;
  ok(PetCombat.use(castBattle,0),"source fortress skill starts");int castTurn=castBattle.turn;castBattle.pass();
  ok(castBattle.units[0].pet.castWait&&!castBattle.input(),"passing during active skill waits for animation");
  int castTicks=castBattle.units[0].pet.fxTicks;
  for(int t=1;t<castTicks;t++){castBattle.tick();ok(castBattle.turn==castTurn,"active skill timeline holds turn");}
  castBattle.tick();ok(castBattle.turn!=castTurn,"turn changes after active skill completes");
  Battle impactBattle=battle();impactBattle.blastCount=1;impactBattle.blasts[0]=new Battle.Blast();impactBattle.blasts[0].petSkill=34;impactBattle.blasts[0].time=25;
  impactBattle.tickVisuals();ok(impactBattle.blastCount==1,"Pet impact survives its complete source timeline");
  impactBattle.blasts[0].time=PetProjectileData.lifetime(34);impactBattle.tickVisuals();ok(impactBattle.blastCount==0,"Pet impact releases after final source frame");
  impactBattle.blastCount=1;impactBattle.blasts[0]=new Battle.Blast();impactBattle.blasts[0].petSkill=28;PetCombat.bind(impactBattle,0,pet(0,43,86));impactBattle.units[0].pet.castWait=true;
  ByteArrayOutputStream extended=new ByteArrayOutputStream();PetWire.write(new DataOutputStream(extended),impactBattle,true);
  Battle receiver=battle();receiver.blastCount=1;receiver.blasts[0]=new Battle.Blast();
  DataInputStream extendedIn=new DataInputStream(new ByteArrayInputStream(extended.toByteArray()));PetWire.read(extendedIn,receiver,true);
  ok(receiver.units[0].pet.castWait&&receiver.blasts[0].petSkill==28&&extendedIn.available()==0,"original impact skill crosses extended snapshots");
  System.out.println("PASS PetSystemCheck: "+checks+" assertions");
 }
}

