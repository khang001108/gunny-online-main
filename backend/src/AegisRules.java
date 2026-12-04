/** Dungeon-gift-only shield. Charges count incoming projectiles, never player turns. */
final class AegisRules {
 static final int ID=15,STOCK=8,REWARD=19,CHANCE=20,MIN=5,MAX=10;
 // Native 64px sprite is placed on the incoming side only.
 static final int CENTER_Y=19,SHIELD_OFFSET=24,SHIELD_HALF=32,BLAST_GAP=4;
 // Save direction independently of actor facing. Splash damage arrives from
 // the actual blast side; near-direct hits use horizontal flight direction.
 static boolean incomingLeft(Battle.Ball b,Battle.Unit u,int impactX){
  int dx=impactX-u.x;
  if(dx < -12 || dx > 12)return dx<0;
  if(b.vx!=0)return b.vx>0;
  return dx!=0?dx<0:u.face<0;
 }
 static boolean block(Battle.Unit u,Battle.Ball b,int impactX){
  if(!block(u))return false;
  u.aegisLeft=incomingLeft(b,u,impactX);
  return true;
 }
 // Move only the visual blast center beyond the sprite's outer edge.
 // Original collision, terrain and damage still use the unchanged x/y.
 static boolean outsideBlast(Battle.Blast fx,Battle.Ball b,Battle.Unit u){
  int edge=SHIELD_OFFSET+SHIELD_HALF+BLAST_GAP;
  fx.x=u.aegisLeft?Math.min(fx.x,u.x-edge):Math.max(fx.x,u.x+edge);
  return true;
 }
 // Intercept the actual projectile before its sprite enters the shield.
 // The invisible collision envelope includes clearance for the projectile art.
 static final int INTERCEPT_RADIUS=64;
 static int intercept(Battle g,Battle.Ball b,int oldX,int oldY){
  if(b.fly||b.angel>0||(!b.freeze&&b.damage<=0))return -1;
  int sx=oldX>>4,sy=oldY>>4,dx=(b.x>>4)-sx,dy=(b.y>>4)-sy;
  long length=(long)dx*dx+(long)dy*dy;
  if(length==0)return -1;
  int best=-1,bestT=1025,r=INTERCEPT_RADIUS*16;
  long radius2=(long)r*r;
  for(int i=0;i<g.unitCount;i++){
   Battle.Unit u=g.units[i];
   if(u.hp<=0||u.aegisHits<=0||i==b.owner&&b.age<=24
      ||b.freeze&&g.ally(b.owner,i)||b.sulanVictim>=0&&b.sulanVictim!=i
      ||TribalRules.active(g)&&g.units[b.owner].npc>0&&g.units[b.owner].team==u.team)continue;
   int rx=sx-u.x*16,ry=sy-(u.y-CENTER_Y)*16;
   // No interception for a projectile leaving an already occupied shield.
   long dot=(long)rx*dx+(long)ry*dy,start=(long)rx*rx+(long)ry*ry;
   if(dot>=0)continue;
   int hi=(int)Math.min(1024L,(-dot*1024)/length);
   if(distance2(rx,ry,dx,dy,hi)>radius2)continue;
   int lo=0;
   if(start<=radius2)hi=0;
   else while(hi-lo>1){int mid=(lo+hi)/2;if(distance2(rx,ry,dx,dy,mid)<=radius2)hi=mid;else lo=mid;}
   if(hi<bestT){best=i;bestT=hi;}
  }
  if(best<0)return -1;
  Battle.Unit u=g.units[best];
  int cx=u.x*256,cy=(u.y-CENTER_Y)*256;
  // Keep the center at or outside the collision edge, even at point-blank range.
  int x=oldX+(int)(((long)b.x-oldX)*bestT/1024),y=oldY+(int)(((long)b.y-oldY)*bestT/1024);
  int rx=x-cx,ry=y-cy;
  int dist=(int)Math.sqrt((double)rx*rx+(double)ry*ry),edge=INTERCEPT_RADIUS*256;
  if(dist==0){rx=-b.vx;ry=-b.vy;dist=(int)Math.sqrt((double)rx*rx+(double)ry*ry);}
  if(dist>0&&dist<edge){x=cx+(int)((long)rx*edge/dist);y=cy+(int)((long)ry*edge/dist);}
  if(!block(u,b,x/256))return -1;
  b.x=x;b.y=y;
  return best;
 }
 private static long distance2(int rx,int ry,int dx,int dy,int t){
  int x=rx+dx*t/1024,y=ry+dy*t/1024;
  return (long)x*x+(long)y*y;
 }
 static int drop(int roll,int amountRoll){return roll<CHANCE?MIN+amountRoll%(MAX-MIN+1):0;}
 static boolean block(Battle.Unit u){if(u.aegisHits<=0)return false;u.aegisHits--;u.aegisTicks=12;u.aegisGuard=true;u.guardTicks=30;return true;}
}
