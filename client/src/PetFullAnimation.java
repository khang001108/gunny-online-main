import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.Sprite;
/** One visible source movie. Atlas pages stay bounded and are released on selection changes. */
final class PetFullAnimation {
 private final Image[] pages=new Image[24];private final int[] pageId=new int[24];
 private Image[][] warm;private Image[] packedWarm;private int movie=-1,density;
 void clear(){movie=-1;warm=null;packedWarm=null;for(int i=0;i<pages.length;i++){pages[i]=null;pageId[i]=-1;}}
 void select(PhoneCanvas c,int value){if(movie!=value||density!=c.s){clear();movie=value;density=c.s;}}
 Image page(PhoneCanvas c,int value,int action,int index){
  select(c,value);if(action<0||action>=pages.length)return null;
  if(PetPackedData.available(value)){
   if(packedWarm!=null&&index<packedWarm.length&&packedWarm[index]!=null)return packedWarm[index];
   if(pageId[action]!=index){pages[action]=null;pageId[action]=index;String n=""+(movie+1);while(n.length()<3)n="0"+n;pages[action]=c.combatRoomArt("petpacked-pet"+n+"-"+index);}
   return pages[action];
  }
  if(warm!=null&&action<warm.length&&warm[action]!=null&&index<warm[action].length&&warm[action][index]!=null)return warm[action][index];
  if(pageId[action]!=index){pages[action]=null;pageId[action]=index;String n=""+(movie+1);while(n.length()<3)n="0"+n;pages[action]=c.combatRoomArt("petfull-pet"+n+"-"+action+"-"+index);}
  return pages[action];
 }
 void prepare(PhoneCanvas c,int value){page(c,value,0,0);}
 int preload(PhoneCanvas c,int value,int budget){return preload(c,value,budget,7);}
 int preload(PhoneCanvas c,int value,int budget,int mask){
  if(PetPackedData.available(value))return preloadPacked(c,value,budget,mask);
  select(c,value);int bytes=256*256*c.s*c.s*4,used=0;Image[][] loaded=new Image[PetFullMovieData.DURATION[value].length][];
  try{for(int a=0;a<loaded.length;a++){if((mask&(1<<a))==0)continue;int count=0;int[][] frames=PetFullMovieData.frames(value,a);for(int f=0;f<frames.length;f++)count=Math.max(count,frames[f][0]+1);
   if((long)count*bytes>budget-used)continue;loaded[a]=new Image[count];for(int p=0;p<count;p++){loaded[a][p]=page(c,value,a,p);if(loaded[a][p]==null){loaded[a]=null;break;}}if(loaded[a]!=null)used+=count*bytes;
  }}catch(OutOfMemoryError low){}
  warm=loaded;return used;
 }
 int preloadPacked(PhoneCanvas c,int value,int budget,int mask){
  select(c,value);int max=-1,bytes=256*256*c.s*c.s*4,used=0;
  for(int a=0;a<PetFullMovieData.DURATION[value].length;a++)if((mask&(1<<a))!=0){int[][] frames=PetFullMovieData.frames(value,a);for(int f=0;f<frames.length;f++)max=Math.max(max,frames[f][0]);}
  Image[] loaded=new Image[max+1];
  // Reserve the opening page of each required action first. Then prioritise
  // attack pages so a long idle loop cannot consume the entire warm-up budget.
  try{for(int pass=0;pass<2;pass++)for(int order=0;order<PetFullMovieData.DURATION[value].length;order++){
   int a=order==0?2:order==1?0:order==2?1:order;if((mask&(1<<a))==0)continue;
   int[][] frames=PetFullMovieData.frames(value,a);int count=pass==0?Math.min(1,frames.length):frames.length;
   for(int f=0;f<count;f++){int id=frames[f][0];if(loaded[id]!=null||used+bytes>budget)continue;loaded[id]=page(c,value,a,id);if(loaded[id]!=null)used+=bytes;}
  }}catch(OutOfMemoryError low){}
  packedWarm=loaded;return used;
 }
 boolean draw(PhoneCanvas c,int value,int action,long age,boolean loop,int x,int y,boolean mirror){
  if(value<0||value>=65||action<0||action>=PetFullMovieData.DURATION[value].length)return false;
  int duration=PetFullMovieData.DURATION[value][action];if(!loop&&age>=duration)return false;if(age<0)age=0;if(loop)age%=duration;
  int[][] frames=PetFullMovieData.frames(value,action);int f=Math.min(frames.length-1,(int)(age*frames.length/duration));int[] r=frames[f];
  Image im=page(c,value,action,r[0]);if(im==null)return false;int s=c.s,dx=mirror?-r[5]-r[3]:r[5];
  c.g.drawRegion(im,r[1]*s,r[2]*s,r[3]*s,r[4]*s,mirror?Sprite.TRANS_MIRROR:Sprite.TRANS_NONE,c.ox+(x+dx)*s,c.oy+(y+r[6])*s,Graphics.TOP|Graphics.LEFT);return true;
 }
}
