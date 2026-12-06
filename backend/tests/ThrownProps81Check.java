/** Same deterministic test runs against server Battle and packaged MIDP Battle. */
public final class ThrownProps81Check {
 static int checks;
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static class Flat implements Battle.Ground {public boolean solid(int x,int y){return y>=260;}public int surface(int x,int from){return 260;}public void crater(int x,int y,int r){}}
 static Battle fresh(int weapon){Battle b=new Battle(new Flat());b.start(true);b.active=0;b.wind=15;Battle.Unit u=b.units[0];u.x=50;u.y=260;u.slope=0;u.face=1;u.weapon=weapon;u.hp=u.maxHp/2;u.energy=1000;u.rage=50;u.kit[0]=u.kit[1]=u.kit[2]=Battle.EMPTY_ITEM;for(int i=0;i<u.angelCounts.length;i++)u.angelCounts[i]=99;return b;}
 static boolean use(Battle b,int id){if(id==-2)return b.prop(4);b.units[0].kit[0]=id;return b.item(0);}
 static int range(Battle b,int power){Battle.Ball p=b.make(45,power);int x=p.x,y=p.y;for(int step=0;step<2000;step++){b.advanceBallistic(p);if(p.vy>0&&p.y>=y)return (p.x-x)/256;}throw new AssertionError("No equal-height return");}
 public static void main(String[] args){
  int[] throwsOnly={-2,1,9,10,11,12,14};
  for(int w:WeaponCatalog.ACTIVE)for(int id:throwsOnly)for(int wind:new int[]{-30,0,30})for(int power:new int[]{1,30,50,70,100}){
   Battle normal=fresh(w),special=fresh(w);ok(use(special,id),"Select throw "+id);normal.wind=special.wind=wind;
   Battle.Ball a=normal.make(45,power),z=special.make(45,power);ok(a.vx==z.vx&&a.vy==z.vy&&Battle.gravity(a)==Battle.gravity(z),"Same weapon/power has same launch and gravity: "+w+"/"+id);
   int ax=a.x,ay=a.y,zx=z.x,zy=z.y;for(int step=0;step<240;step++){normal.advanceBallistic(a);special.advanceBallistic(z);ok(a.vx==z.vx&&a.vy==z.vy&&a.x-ax==z.x-zx&&a.y-ay==z.y-zy,"Whole trajectory and wind match");}
  }
  for(int thrown:throwsOnly){
   for(int buff=0;buff<6;buff++){
    Battle b=fresh(0);ok(use(b,thrown),"Arm exclusive throw");int energy=b.units[0].energy,rage=b.units[0].rage;ok(!b.prop(buff),"Throw blocks normal buff "+buff);ok(b.units[0].energy==energy&&b.units[0].rage==rage,"Rejected buff consumes nothing");
    b=fresh(0);b.units[0].rage=100;ok(b.prop(buff),"Normal buff can activate first");ok(!use(b,thrown),"Buff blocks throw in reverse order");
   }
   for(int item=0;item<Battle.ITEM_COST.length;item++)if(BattleProps.valid(item)){
    Battle b=fresh(0);ok(use(b,thrown),"Arm throw before item");b.units[0].kit[1]=item;ok(!b.item(1),"Throw blocks every other item "+item);
    b=fresh(0);ok(use(b,item),"Other item can activate alone");ok(!use(b,thrown),"Every prior item blocks exclusive throw");
   }
   Battle b=fresh(0);ok(use(b,thrown),"Arm before weapon switch");ok(!b.changeWeapon(4)&&b.units[0].weapon==0,"Cannot switch to ordinary weapon shot");
   b.units[0].power=30;b.fire();for(int n=0;n<12&&b.ballCount==0;n++)b.tick();ok(b.ballCount==1&&b.bursts==0&&!b.triple&&!b.pow,"Exactly one projectile, no ordinary volley or POW");Battle.Ball ball=b.balls[0];ok(thrown==-2?ball.fly:thrown==1?ball.freeze:thrown==9?ball.nuclear:ball.angel==thrown,"Firing button emits selected throw");
   b.ballCount=b.bursts=b.settle=0;b.balls[0]=null;b.beginTurn(0);ok(!BattleProps.exclusiveUsed(b)&&b.changeWeapon(4),"Next turn restores ordinary weapon use");
  }
  Battle b=fresh(0);b.wind=0;System.out.print("45deg power50 wind0: weapon="+range(b,50));for(int id:throwsOnly){b=fresh(0);use(b,id);b.wind=0;System.out.print(" throw"+id+"="+range(b,50));}System.out.println();
  ok(GameRelease.EPOCH==81&&!GameRelease.accepts(0x474e5980),"Changed physics rejects old prediction epoch");
  System.out.println("PASS ThrownProps81Check: "+checks+" checks");
 }
}
