import javax.microedition.lcdui.Image;

/** Display-only alpha-preserving black avatars, prepared while loading. */
final class PlayerHitPresentation {
 final PhoneCanvas c;final int[] hp=new int[6];final long[] until=new long[6];
 final Image[] black=new Image[6];Image eyes;boolean ready;int serial;
 PlayerHitPresentation(PhoneCanvas canvas){c=canvas;}
 void release(){ready=false;eyes=null;for(int i=0;i<6;i++){black[i]=null;until[i]=0;hp[i]=-1;}serial=0;}
 void prepare(){
  release();eyes=c.combatRoomArt("player-hit-burn-eyes");
  boolean workspace=c.slopePixels!=null&&c.slopeRotated!=null&&c.slopeLayer!=null;
  try{
   c.ensureSlopeWorkspace();int side=88*c.s,size=48*c.s;int[] pixels=new int[size*size];
   for(int actor=0;actor<c.game.unitCount&&actor<6;actor++){
    Battle.Unit u=c.game.units[actor];hp[actor]=u.hp;if(u.npc!=0)continue;
    for(int i=0;i<c.slopePixels.length;i++)c.slopePixels[i]=0;
    c.stampAimActor(actor,1,false);
    for(int y=0;y<size;y++)for(int x=0;x<size;x++)pixels[y*size+x]=c.slopePixels[(y+18*c.s)*side+x+20*c.s];
    for(int i=0;i<pixels.length;i++)pixels[i]&=0xff000000;
    black[actor]=Image.createRGBImage(pixels,size,size,true);
   }
  }catch(OutOfMemoryError low){for(int i=0;i<6;i++)black[i]=null;}
  finally{if(!workspace)c.slopePixels=c.slopeRotated=c.slopeLayer=null;}
  ready=true;
 }
 void observe(long now){
  if(!ready)return;
  for(int i=0;i<c.game.unitCount&&i<6;i++){
   Battle.Unit u=c.game.units[i];
   if(u.npc==0&&u.hp>0&&hp[i]>u.hp){if((++serial+i)%3==2)until[i]=now+2000;}
   hp[i]=u.hp;if(u.hp<=0||u.dead)until[i]=0;
  }
 }
 boolean active(int actor){return ready&&actor>=0&&actor<6&&System.currentTimeMillis()<until[actor];}
 boolean burning(int actor){return active(actor)&&black[actor]!=null;}
 void burn(int actor,int x,int y){c.part(black[actor],0,0,48,48,x-24,y-42,c.game.units[actor].face<0);}
 void face(int actor,int x,int y){
  if(!burning(actor)||eyes==null)return;
  int frame=(int)((2000-Math.max(0,until[actor]-System.currentTimeMillis()))/100)%10;
  c.part(eyes,frame*32,0,32,29,x-16,y-30,c.game.units[actor].face<0);
 }
}
