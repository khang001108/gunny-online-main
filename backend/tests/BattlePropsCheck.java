import java.io.*;

/** Runs unchanged on server classes and the shipped CLDC client classes. */
public final class BattlePropsCheck {
 static int checks;
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static class Flat implements Battle.Ground{int holes,lastRadius;public boolean solid(int x,int y){return y>=280;}public int surface(int x,int from){return 280;}public void crater(int x,int y,int r){holes++;lastRadius=r;}}
 static Battle fresh(int id){Battle b=new Battle(new Flat());b.start(true);b.units[0].kit[0]=id;b.units[0].kit[1]=b.units[0].kit[2]=Battle.EMPTY_ITEM;for(int i=0;i<2;i++){Battle.Unit u=b.units[i];u.maxHp=u.hp=5000;u.maxEnergy=u.energy=600;for(int k=0;k<AngelRules.COUNT;k++)u.angelCounts[k]=3;u.statsEnabled=true;u.defense=u.luck=u.attackBonus=0;}b.units[0].x=100;b.units[1].x=400;b.wind=17;return b;}
 public static void main(String[] args)throws Exception{
  ok(Battle.EMPTY_ITEM==6,"persisted empty slot keeps ID 6");
  for(int a=0;a<18;a++)for(int b=0;b<18;b++)for(int c=0;c<18;c++){
   boolean valid=a<16&&b<16&&c<16&&(a==6||a!=b&&a!=c)&&(b==6||b!=c);
   ok(Battle.validKit(a,b,c)==valid,"kit validity and duplicate rejection");
  }
  for(int n=0;n<BattleProps.availableCount();n++){int id=BattleProps.availableId(n);ok(BattleProps.valid(id)&&id!=6&&BattleProps.availableIndex(id)==n,"all visible items, no empty slot in list");}
  for(int id=7;id<=14;id++){
   Battle b=fresh(id);Battle.Unit u=b.units[0];if(id==10)u.hp=1000;
   u.energy=Battle.ITEM_COST[id]-1;int hp=u.hp;ok(!b.item(0)&&u.itemUsed==0&&u.hp==hp,"unaffordable item cannot mutate state");
   u.energy=600;ok(b.item(0)&&u.energy==600-Battle.ITEM_COST[id]&&u.itemUsed==1,"use and cost "+id);
   int remaining=u.energy;ok(!b.item(0)&&u.energy==remaining,"one use per match "+id);
   b.start(true);ok(u.itemUsed==0&&u.armorBuff==0&&u.attackBuff==0&&!b.piercingShot&&!b.nuclearShot,"match resets every new buff");
  }
  Battle b=fresh(8);int strength=Math.abs(b.wind);ok(b.item(0)&&b.wind==-17&&Math.abs(b.wind)==strength&&b.lastWind==17,"reverse wind preserves strength");b=fresh(8);b.wind=0;ok(!b.item(0)&&b.units[0].energy==600,"calm wind does not consume item");
  b=fresh(13);b.units[0].kit[1]=11;ok(b.item(0)&&b.units[0].armorBuff==1000&&!b.item(1)&&(b.units[0].itemUsed&2)==0,"shield blocks angel in same turn");b=fresh(11);b.units[0].kit[1]=13;ok(b.item(0)&&!b.item(1)&&(b.units[0].itemUsed&2)==0,"angel blocks shield in same turn");
  for(int angel=10;angel<=12;angel++){
   for(int prop=0;prop<=5;prop++){
    b=fresh(angel);b.units[0].hp=1000;b.units[0].rage=100;
    ok(b.prop(prop),"base buff succeeds before angel "+prop);int energy=b.units[0].energy,hp=b.units[0].hp;
    ok(BattleProps.blocked(b,0,angel)==BattleProps.ANGEL_ONLY&&!b.item(0)&&b.units[0].energy==energy&&b.units[0].hp==hp&&b.units[0].itemUsed==0,"base buff blocks angel without costs "+angel+"/"+prop);
    b.beginTurn(1);b.beginTurn(0);ok(BattleProps.blocked(b,0,angel)==null&&b.item(0),"next own turn clears conflict "+angel+"/"+prop);
    b=fresh(angel);b.units[0].hp=1000;b.units[0].rage=100;ok(b.item(0),"angel succeeds first");energy=b.units[0].energy;
    ok(!b.prop(prop)&&b.units[0].energy==energy,"angel blocks base buff in reverse order");
   }
   for(int other=0;other<14;other++)if(BattleProps.valid(other)&&other!=angel){
    b=fresh(angel);b.units[0].hp=1000;b.units[0].kit[1]=other;
    ok(b.item(1),"other item succeeds "+other);int energy=b.units[0].energy;
    ok(!b.item(0)&&b.units[0].energy==energy&&(b.units[0].itemUsed&1)==0,"other item blocks angel");
    b=fresh(angel);b.units[0].hp=1000;b.units[0].kit[1]=other;ok(b.item(0),"angel succeeds before item");energy=b.units[0].energy;
    ok(!b.item(1)&&b.units[0].energy==energy&&(b.units[0].itemUsed&2)==0,"angel blocks other items and angels");
   }
   b=fresh(angel);b.units[0].hp=1000;ok(!b.prop(5)&&b.item(0),"failed buff does not lock angel");
  }
  b=fresh(7);b.units[1].defense=900;int blocked=CombatBalance.damage(b,0,1,500,0,0,0,1);ok(b.item(0)&&b.make(45,60).pierce,"piercing follows projectile");ok(CombatBalance.damage(b,0,1,500,0,0,0,1,true)>blocked,"piercing bypasses real armor");b.beginTurn(1);ok(!b.piercingShot&&!b.make(45,60).pierce,"piercing expires");
  b=fresh(9);b.units[0].rage=100;ok(b.item(0)&&!b.prop(5)&&b.units[0].rage==100,"nuclear excludes POW without taking rage");Battle.Ball ball=b.make(45,60);ok(ball.nuclear&&ball.radius==60,"nuclear has independent art flag and wide radius");ball.x=b.units[1].x*256;ball.y=Battle.targetY(b.units[1])*256;b.impact(ball);ok(b.blasts[0].nuclear&&((Flat)b.ground).holes==1&&((Flat)b.ground).lastRadius==54,"nuclear explodes and digs");
  b=fresh(9);b.units[0].rage=100;ok(b.prop(5)&&!b.item(0)&&b.units[0].itemUsed==0,"POW excludes nuclear in reverse order");
  for(int id:new int[]{7,9,12}){b=fresh(id);b.units[0].kit[1]=1;b.freezeShot=true;ok(!b.item(0),"offensive items cannot replace frozen shot");b=fresh(id);b.fly=true;ok(!b.item(0),"offensive items cannot replace flight");}
  b=fresh(7);b.units[0].kit[1]=9;ok(b.item(0)&&!b.item(1),"pierce blocks nuclear in the same turn");b.nuclearShot=true;b.ballCount=1;b.balls[0]=b.make(45,60);b.blastCount=1;b.blasts[0]=new Battle.Blast();b.blasts[0].nuclear=true;b.units[1].armorBuff=1000;b.units[1].armorItem=11;
  var bytes=new ByteArrayOutputStream();BattleProps.write(new DataOutputStream(bytes),b);Battle restored=fresh(0);restored.ballCount=1;restored.balls[0]=new Battle.Ball();restored.blastCount=1;restored.blasts[0]=new Battle.Blast();var in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));BattleProps.read(in,restored);
  ok(in.available()==0&&restored.nuclearShot&&restored.piercingShot&&restored.balls[0].nuclear&&restored.balls[0].pierce&&restored.blasts[0].nuclear&&restored.units[1].armorBuff==1000,"wire round trip preserves statuses and effect types");
  byte[] truncated=bytes.toByteArray();boolean rejected=false;try{BattleProps.read(new DataInputStream(new ByteArrayInputStream(truncated,0,truncated.length-1)),restored);}catch(IOException expected){rejected=true;}ok(rejected,"truncated trailer rejected");
  ok(GameRelease.EPOCH==81&&!GameRelease.accepts(0x474e5980),"old client cannot silently predict new throw physics");
  for(int i=0;i<BotRoster.COUNT;i++){int[] kit={BotRoster.item(i,0),BotRoster.item(i,1),BotRoster.item(i,2)};ok(Battle.validKit(kit),"every bot retains a valid distinct kit");}
  System.out.println("PASS BattlePropsCheck: "+checks+" checks");
 }
}
