/** PC-inspired fixed-point calibration, run identically against server/client Battle. */
public final class BallisticsHF48Check {
 static int checks; static void ok(boolean b,String s){if(!b)throw new AssertionError(s);checks++;}
 static class Flat implements Battle.Ground {public boolean solid(int x,int y){return y>=210;}public int surface(int x,int from){return 210;}public void crater(int x,int y,int r){}}
 static Battle setup(int weapon,int wind,int face){Battle b=new Battle(new Flat());b.start(true);b.active=0;b.wind=wind;b.units[0].x=face>0?50:550;b.units[0].y=210;b.units[0].slope=0;b.units[0].weapon=weapon;b.units[0].face=face;b.units[1].x=face>0?220:380;b.units[1].y=210;return b;}
 static int range(Battle b,int angle,int power){Battle.Ball p=b.make(angle,power);int x=p.x,y=p.y;for(int i=0;i<1600;i++){b.advanceBallistic(p);if(p.vy>0&&p.y>=y)return (p.x-x)*b.units[0].face/256;}throw new AssertionError("No landing");}
 public static void main(String[] args){
  int[] power={14,20,25,29,32,36,39,42,45,48,50,53,55,58,60,63,66,68,70,72};
  int maxErr=0, highErr=0,windErr=0,aimHits=0,aimTotal=0;
  for(int w=0;w<10;w++){Battle b=setup(w,0,1);for(int i=0;i<power.length;i++){int d=range(b,30,power[i]),e=Math.abs(d-32*(i+1));maxErr=Math.max(maxErr,e);ok(e<=15,"30-degree error "+w+"/"+(i+1)+": "+d);}
   ok(range(b,20,54)>270,"low angle reaches near screen");ok(range(b,20,100)>600,"low angle max exceeds map width");
   for(int p=1;p<100;p++)ok(Battle.pcSpeed(p,11)<=Battle.pcSpeed(p+1,11),"power monotonic");
   for(int a=Battle.minLocalAngle(b.units[0]);a<=Battle.maxLocalAngle(b.units[0]);a+=5){for(int p=10;p<=100;p+=10){b.wind=0;int zero=range(b,a,p);b.wind=30;int tail=range(b,a,p);b.wind=-30;int head=range(b,a,p);ok(tail>=zero&&head<=zero,"wind sign");b.wind=0;}}
  }
  for(int w:new int[]{3,5,8,9})for(int d=5;d<=20;d++){Battle b=setup(w,0,1);int range=range(b,90-d,95);highErr=Math.max(highErr,Math.abs(range-d*32));ok(Math.abs(range-d*32)<=50,"high-angle error "+w+"/"+d+" "+range);}
  for(int w:new int[]{3,5,8,9})for(int wind=-30;wind<=30;wind+=5){Battle b=setup(w,wind,1);int d=range(b,80+wind/5,95);windErr=Math.max(windErr,Math.abs(d-320));ok(Math.abs(d-320)<=50,"wind compensation "+w+"/"+wind+" "+d);Battle left=setup(w,-wind,-1);ok(Math.abs(d-range(left,80+wind/5,95))<=1,"mirrored wind");}
  for(int w=0;w<10;w++)for(int wind=-30;wind<=30;wind+=15)for(int distance=70;distance<=490;distance+=70){Battle b=setup(w,wind,1);b.units[1].x=b.units[0].x+distance;b.aim();Battle.Unit u=b.units[0];Battle.Ball p=b.make(u.angle,u.power);int error=999999;for(int t=0;t<1600;t++){b.advanceBallistic(p);int x=p.x/256,y=p.y/256,dx=x-b.units[1].x,dy=y-Battle.targetY(b.units[1]);error=Math.min(error,dx*dx+dy*dy);if(b.ground.solid(x,y)||Battle.hitsUnit(b.units[1],x,y)||x< -25||x>Battle.W+25||y>Battle.H+35)break;}aimTotal++;if(error<(p.radius+23)*(p.radius+23))aimHits++;}
  ok(aimHits>=aimTotal*90/100,"AI accuracy "+aimHits+"/"+aimTotal);
  Battle b=setup(3,0,1);b.units[0].angle=65;b.units[0].power=50;b.triple=true;b.emit();ok(b.ballCount==3,"three projectiles");ok(b.balls[0].vx>b.balls[1].vx&&b.balls[1].vx>b.balls[2].vx,"distinct triple rays");
  b=setup(0,0,1);b.units[0].angle=65;b.units[0].power=50;b.triple=true;b.emit();ok(b.balls[0].vx>b.balls[1].vx&&b.balls[1].vx>b.balls[2].vx,"distinct rays at weapon angle cap");
  for(int w=0;w<10;w++){b=setup(w,28,1);b.fly=true;Battle.Ball f=b.make(45,50);int old=(25+50*2)*256/24;ok(f.vx==Battle.cos(45)*old/1024&&b.windDelta(f,0,1)==Battle.windStep(28,f),"flight preserved");b.fly=false;b.freezeShot=true;f=b.make(45,50);ok(f.vx==Battle.cos(45)*old/1024&&b.windDelta(f,0,1)==Battle.windStep(28,f),"ice preserved");}
  for(int wind=-30;wind<=30;wind+=5){b=setup(3,wind,1);b.units[0].angle=80;b.units[0].power=95;Battle.Ball expected=b.make(80,95);b.emit();for(int j=0;j<8;j++){for(int k=0;k<b.flightSubsteps();k++)b.advanceBallistic(expected);b.tick();ok(b.ballCount==1&&b.balls[0].x==expected.x&&b.balls[0].y==expected.y&&b.balls[0].vx==expected.vx&&b.balls[0].vy==expected.vy,"live tick equals reference");}}
  ok(GameRelease.EPOCH==48&&!GameRelease.accepts(GameRelease.HF47_MAGIC)&&GameRelease.accepts(GameRelease.WIRE_MAGIC),"epoch gate");
  System.out.println("30 degree max error: "+maxErr+" px; high angle max error: "+highErr+" px; wind correction max error: "+windErr+" px; AI splash aim: "+aimHits+"/"+aimTotal+"; checks: "+checks);
  b=setup(3,0,1);for(int a:new int[]{20,30,45,65,80}){System.out.print(a+":");for(int p:new int[]{20,30,40,48,54,60,72,95,100})System.out.print(" "+range(b,a,p));System.out.println();}
 }
}
