import java.io.*;
import java.nio.file.*;
import java.util.Random;
import javax.imageio.ImageIO;

final class BattleVector {
 static class Flat implements Battle.Ground {
  public boolean solid(int x,int y){return y>=210;}
  public int surface(int x,int from){return 210;}
  public void crater(int x,int y,int r){}
 }
 static void state(DataOutputStream out,Battle.Ball p,int rows)throws Exception {
  out.writeInt(p.x);out.writeInt(p.y);out.writeInt(p.vx);out.writeInt(p.vy);out.writeInt(p.age);
  int frame=Battle.projectileAtlasFrame(p,rows);
  if(!Battle.directionalProjectile(p.weapon,p.powered)) frame=(frame&~15)+WeaponDirection.clockwise(frame&15);
  out.writeInt(frame);
 }
 static class WeaponDirection {static int clockwise(int frame){return (16-(frame&15))&15;}}
 public static void main(String[] args)throws Exception {
  DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(args[0])));
  out.writeInt(0x4e425431);
  for(int n:Battle.SIN)out.writeInt(n);for(int n:Battle.PC_SPEED)out.writeInt(n);
  Random random=new Random(81);out.writeInt(1900);
  for(int w=0;w<20;w++)if(w!=6)for(int sample=0;sample<100;sample++) {
   Battle b=new Battle(new Flat());Battle.Unit u=b.units[0];
   u.weapon=w;u.x=30+random.nextInt(540);u.y=40+random.nextInt(270);u.face=random.nextBoolean()?1:-1;
   u.slope=random.nextInt(51)-25;
   int angle=random.nextInt(181)-30,power=sample,mode=sample%4,ray=(sample%3-1)*2,rows=1+sample%4;
   b.wind=random.nextInt(61)-30;b.pow=random.nextBoolean();b.fly=mode==1;u.flightAim=b.fly;
   b.freezeShot=mode==2;b.angelShot=mode==3?10:0;u.angelHolding=b.angelShot;
   for(int n:new int[]{w,b.wind,u.x,u.y,u.face,u.slope,angle,power,mode,ray,b.pow?1:0,rows})out.writeInt(n);
   Battle.Ball p=b.make(angle,power,ray);out.writeInt(p.radius);out.writeInt(Math.max(1,p.radius*9/10));out.writeInt(161);state(out,p,rows);
   for(int step=0;step<160;step++){b.advanceBallistic(p);state(out,p,rows);}
  }
  out.writeInt(1000);Battle rng=new Battle(new Flat());rng.seed=0x87654321;
  for(int i=0;i<1000;i++){int n=i%71+1;out.writeInt(n);out.writeInt(rng.rand(n));}
  out.writeInt(3);
  for(int map:new int[]{0,1,40}) {
   NativeGroundOracle g=new NativeGroundOracle();g.map=map;
   g.onlineGround=Files.readAllBytes(Path.of(args[1],"collision"+map+".dat"));
   g.hardTerrain=Files.readAllBytes(Path.of(args[1],"hard"+map+".dat"));
   g.pixels=ImageIO.read(Path.of(args[2],"land"+map+".png").toFile()).getRGB(0,0,1200,660,null,0,1200);
   out.writeInt(map);out.write(g.onlineGround);out.write(g.hardTerrain);
   for(int p:g.pixels)out.writeInt(p);
   out.writeInt(8);
   for(int i=0;i<8;i++){int x=i==0?-2:i==7?598:40+i*70,y=g.surface(Math.max(3,Math.min(596,x)),0)+2,r=i%3==0?60:15;
    out.writeInt(x);out.writeInt(y);out.writeInt(r);g.crater(x,y,r);}
   out.write(g.onlineGround);for(int p:g.pixels)out.writeInt(p);
   for(int x=-3;x<=603;x+=3)for(int y:new int[]{-4,0,55,200,329,340}){out.writeInt(g.solid(x,y)?1:0);out.writeInt(g.surface(x,y));}
  }
  out.close();System.out.println("Java reference: 1900 launches / 305900 states, RNG and 3 original terrain masks/images");
 }
}
