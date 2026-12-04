import java.io.*;

/** Small map-local floor table. Checked against live terrain before each spawn. */
final class MapSpawns {
 static int[] read(InputStream stream)throws IOException {
  if(stream==null)throw new IOException("Missing map spawn table");
  DataInputStream in=new DataInputStream(stream);
  try {
   if(in.readInt()!=0x47535031)throw new IOException("Invalid map spawn table");
   int count=in.readUnsignedShort();if(count<1||count>512)throw new IOException("Invalid spawn count");
   int[] points=new int[count];
   for(int i=0;i<count;i++){
    int p=in.readInt(),x=p&1023,y=(p>>10)&511;
    if(x<12||x>=Battle.W-12||y<40||y>=Battle.H-12||(p>>>20)!=0)throw new IOException("Invalid spawn floor");
    points[i]=p;
   }
   return points;
  }finally{in.close();}
 }
 static boolean safe(Battle.Ground g,int x,int y){
  if(x<12||x>=Battle.W-12||y<40||y>=Battle.H-12)return false;
  if(!g.solid(x-2,y)&&!g.solid(x+2,y))return false;
  if(!g.solid(x-2,y+1)&&!g.solid(x+2,y+1))return false;
  for(int yy=y-38;yy<y-5;yy++)for(int xx=x-14;xx<=x+14;xx++)if(g.solid(xx,yy))return false;
  for(int yy=Math.max(0,y-46);yy<y-38;yy++)for(int xx=x-8;xx<=x+8;xx++)if(g.solid(xx,yy))return false;
  for(int yy=y-5;yy<y;yy++)for(int xx=x-2;xx<=x+2;xx++)if(g.solid(xx,yy))return false;
  boolean left=false,right=false;
  for(int yy=y-4;yy<=y+4;yy++){left|=g.solid(x-4,yy);right|=g.solid(x+4,yy);}
  return left&&right;
 }
 static boolean apart(Battle b,int actor,int x,int y){
  for(int i=0;i<b.unitCount;i++)if(i!=actor&&(b.spawnPlaced&(1<<i))!=0&&b.units[i].hp>0
    &&Math.abs(b.units[i].x-x)<32&&Math.abs(b.units[i].y-y)<42)return false;
  return true;
 }
 static boolean plan(int[] points,boolean[] valid,int[] order,int[] kinds,int[] plan,int depth,boolean sides,int[] budget){
  if(depth==plan.length)return true;
  int half=(plan.length+1)/2,actor=depth<half?depth*2:(depth-half)*2+1;
  for(int pass=0;pass<2;pass++)for(int i=0;i<points.length;i++){
   if(--budget[0]<0)return false;
   int index=(order[depth]+i)%points.length,p=points[index],x=p&1023,y=(p>>10)&511;
   if(!valid[index]||sides&&(x<Battle.W/2?0:1)!=actor%2||((p>>19)&1)!=(kinds[depth]^pass))continue;
   boolean apart=true;
   for(int k=0;k<depth;k++){int previous=k<half?k*2:(k-half)*2+1;if(Math.abs((plan[previous]&1023)-x)<32&&Math.abs(((plan[previous]>>10)&511)-y)<42){apart=false;break;}}
   if(!apart)continue;
   plan[actor]=p;if(plan(points,valid,order,kinds,plan,depth+1,sides,budget))return true;
  }
  return false;
 }
 static int[] prepare(Battle b,int[] points,int count){
  if(count<2||count>6)return null;
  boolean[] valid=new boolean[points.length];
  for(int i=0;i<points.length;i++)valid[i]=safe(b.ground,points[i]&1023,(points[i]>>10)&511);
  int[] order=new int[count],kinds=new int[count],result=new int[count];
  for(int i=0;i<count;i++){order[i]=b.rand(points.length);kinds[i]=b.rand(3)==0?1:0;}
  // Plan the whole party so an early random choice cannot strand the last
  // player on narrow banks such as Maya. Work is bounded and only at loading.
  if(plan(points,valid,order,kinds,result,0,true,new int[]{50000})
    ||plan(points,valid,order,kinds,result,0,false,new int[]{50000}))return result;
  return null;
 }
 static int choose(Battle b,int actor,int side,int count){
  int[] points=b.ground instanceof Battle.SpawnGround?((Battle.SpawnGround)b.ground).spawnPoints():null;
  if(points!=null){
   if(b.spawnPlaced==0)b.spawnPlan=prepare(b,points,count);
   if(b.spawnPlan!=null&&side<b.spawnPlan.length){
    int p=b.spawnPlan[side],x=p&1023,y=(p>>10)&511;
    if(apart(b,actor,x,y)&&safe(b.ground,x,y)){b.spawnFloor=y;return x;}
   }
   int first=b.rand(points.length),interior=b.rand(3)==0?1:0;
   // Prefer the team's half and the random cavity/outside category. Relax only
   // the category, then side, if geometry has no suitable point there.
   for(int pass=0;pass<3;pass++)for(int i=0;i<points.length;i++){
    int p=points[(first+i)%points.length],x=p&1023,y=(p>>10)&511;
    if(pass<2&&((x<Battle.W/2?0:1)!=side%2))continue;
    if(pass==0&&((p>>19)&1)!=interior)continue;
    if(apart(b,actor,x,y)&&safe(b.ground,x,y)){b.spawnFloor=y;return x;}
   }
  }
  // Ground implementations without baked tables (training/test floors), or a
  // table invalidated by craters. Scan complete floors, never just a head pixel.
  int start=16+b.rand(Battle.W/2-32);
  for(int pass=0;pass<2;pass++)for(int i=0;i<Battle.W-32;i++){
   int x=16+(start-16+i)%(Battle.W-32);if(pass==0&&(x<Battle.W/2?0:1)!=side%2)continue;
   for(int y=40;y<Battle.H-12;y++)if((b.ground.solid(x-2,y)||b.ground.solid(x+2,y))
    &&apart(b,actor,x,y)&&safe(b.ground,x,y)){b.spawnFloor=y;return x;}
  }
  // No surviving floor: leave the actor above the map for ordinary fall/death
  // handling rather than placing a visible body inside solid terrain.
  b.spawnFloor=-1;return side%2==0?45:Battle.W-45;
 }
}
