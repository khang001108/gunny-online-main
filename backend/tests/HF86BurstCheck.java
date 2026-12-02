/** Same test runs on the authoritative backend and the offline client rules. */
public final class HF86BurstCheck {
 static int checks;
 static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static class Flat implements Battle.Ground {
  public boolean solid(int x,int y){return y>=300;}
  public int surface(int x,int from){return 300;}
  public void crater(int x,int y,int r){}
 }
 static Battle fresh(int weapon){Battle b=new Battle(new Flat());b.start(true);b.units[0].weapon=weapon;b.units[0].x=100;b.units[1].x=500;b.units[0].angle=65;b.units[0].power=75;b.wind=0;b.units[0].hp=b.units[1].hp=b.units[0].maxHp=b.units[1].maxHp=30000;return b;}
 static void sequence(int weapon,boolean triple,int extra){
  Battle b=fresh(weapon);b.extra=extra;b.triple=triple;b.combatObserver=new CombatTracker(b);b.fire();int t=0,last=-1,serial=0,peak=0,turn=b.turn;
  for(;t<900&&b.turn==turn&&!b.over;t++){
   b.tick();peak=Math.max(peak,b.ballCount);
   if(b.shotSerial!=serial){
    ok(b.shotSerial==serial+1,"one scheduled volley");
    if(last>=0)ok(t-last==Battle.BURST_INTERVAL_TICKS,"fixed gap "+(t-last));
    last=t;serial=b.shotSerial;
    if(serial==2)ok(b.ballCount>0,"second volley emitted regardless of prior impact");
    ok(b.ballCount<=b.balls.length,"bounded projectile list");
   }
   if(b.bursts>0||b.ballCount>0)ok(b.turn==turn&&!b.input(),"no turn advance while firing");
  }
  ok(serial==extra+1,"all rounds emitted");ok(b.bursts==0&&b.ballCount==0,"all resolved");ok(b.turn!=turn||b.over,"turn terminates");
  System.out.println("weapon "+weapon+" triple="+triple+" rounds="+serial+" peak="+peak+" gap="+Battle.BURST_INTERVAL_TICKS);
 }
 static void grouped(){Battle b=fresh(0);CombatTracker tr=new CombatTracker(b);b.combatObserver=tr;b.triple=true;tr.fire();b.emit();b.emit();
  // Interleave the two groups: neither has all three rays hit.
  for(int i:new int[]{0,4,2})tr.hit(b.balls[i],1,10,false,30000);
  for(int i:new int[]{0,4,2,1,3,5})tr.resolved(b.balls[i]);
  ok(tr.tripleHits[0]==0,"no mixed-volley precision");
  b=fresh(0);tr=new CombatTracker(b);b.combatObserver=tr;b.triple=true;tr.fire();b.emit();b.emit();
  for(int i:new int[]{3,0,4,1,5,2}){tr.hit(b.balls[i],1,10,false,30000);tr.resolved(b.balls[i]);}
  ok(tr.tripleHits[0]==2,"each triple counted once");ok(tr.titleCounts[0][CombatTracker.PRECISION-1]==1,"title deduplicated per turn");
 }
 public static void main(String[] args){for(int w:new int[]{0,3,9,11,12,17,19}){sequence(w,false,2);sequence(w,true,4);}grouped();ok(Battle.BURST_INTERVAL_TICKS==45,"1.485 second server cadence");System.out.println("PASS "+checks+" HF86 checks");}
}
