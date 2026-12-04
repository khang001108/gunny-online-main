import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Same test runs against backend rules and the preverified CLDC rules. */
public final class MapSpawnsCheck {
 static int checks;
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static final class Ground implements Battle.SpawnGround {
  byte[] mask;int[] points;
  Ground(int map)throws Exception{
   mask=Files.readAllBytes(Path.of("backend/assets/collision"+map+".dat"));
   points=MapSpawns.read(Files.newInputStream(Path.of("backend/assets/spawn"+map+".dat")));
  }
  public int[] spawnPoints(){return points;}
  public boolean solid(int x,int y){return x>=0&&x<600&&y>=0&&y<330&&(mask[(y*600+x)>>3]&(1<<((y*600+x)&7)))!=0;}
  public int surface(int x,int from){for(int y=Math.max(0,from);y<330;y++)if(solid(x-2,y)||solid(x+2,y))return y;return 360;}
  public void crater(int x,int y,int r){for(int yy=Math.max(0,y-r);yy<Math.min(330,y+r+1);yy++)for(int xx=Math.max(0,x-r);xx<Math.min(600,x+r+1);xx++)if((xx-x)*(xx-x)+(yy-y)*(yy-y)<=r*r)mask[(yy*600+xx)>>3]&=~(1<<((yy*600+xx)&7));}
 }
 static void validate(Battle b,Ground g,int map,int seed,int players){
  for(int i=0;i<players;i++){
   Battle.Unit u=b.units[i];String label=" map="+map+" seed="+seed+" players="+players+" actor="+i+" xy="+u.x+","+u.y;
   ok(MapSpawns.safe(g,u.x,u.y),"Full body and head clear, boots supported"+label);
   ok(MapSpawns.apart(b,i,u.x,u.y),"Actors separated"+label);
  }
 }
 public static void main(String[] args)throws Exception{
  int cavity40=0,outside40=0;Set<Integer> positions40=new HashSet<>();
  for(int map=0;map<45;map++){
   Ground g=new Ground(map);
   for(int scale=1;scale<=2;scale++)ok(Arrays.equals(Files.readAllBytes(Path.of("backend/assets/spawn"+map+".dat")),Files.readAllBytes(Path.of("client/assets"+scale+"/spawn"+map+".dat"))),"Same floors on server and both handsets");
   for(int p:g.points){int x=p&1023,y=(p>>10)&511;ok(MapSpawns.safe(g,x,y),"Every baked floor is safe");ok(g.solid(x-2,y+1)||g.solid(x+2,y+1),"Floor remains supported in the next physics tick");}
   for(int players:new int[]{2,4,6})for(int seed=0;seed<128;seed++){
    Battle b=new Battle(g);b.seed=seed;b.start(false);if(players==4)b.configureTeam(1);if(players==6)b.configureOnlineTeam();
    validate(b,g,map,seed,players);
    if(map==40){for(int i=0;i<players;i++){Battle.Unit u=b.units[i];positions40.add(u.x|(u.y<<10));if(g.surface(u.x,0)<u.y)cavity40++;else outside40++;}}
    b.resetSpawns();for(int i=0;i<players;i++)b.spawn(i,i^1,players);validate(b,g,map,seed,players);
   }
  }
  ok(cavity40>100&&outside40>100&&positions40.size()>50,"Construction randomly uses both inside and outside pipe floors");
  Ground g=new Ground(40);Battle b=new Battle(g);b.start(false);g.crater(b.units[0].x,b.units[0].y,28);b.spawn(0,0,2);ok(MapSpawns.safe(g,b.units[0].x,b.units[0].y),"Respawn avoids destroyed cached floor");
  System.out.println("PASS MapSpawnsCheck: "+checks+" checks; construction inside="+cavity40+", outside="+outside40+", distinct="+positions40.size());
 }
}
