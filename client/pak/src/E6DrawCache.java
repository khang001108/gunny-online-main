import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;

/** Immutable region cache; identical source pixels, transforms, alpha, anchors and animation. */
final class E6DrawCache {
 static final int BUDGET=PakProfile.FRAME_BUDGET,SLOTS=PakProfile.FRAME_SLOTS,MAX_FRAME=PakProfile.FRAME_MAX;
 private static final Image[] sources=new Image[SLOTS],frames=new Image[SLOTS];
 private static final int[] xs=new int[SLOTS],ys=new int[SLOTS],ws=new int[SLOTS],hs=new int[SLOTS],transforms=new int[SLOTS],costs=new int[SLOTS];
 private static final long[] ages=new long[SLOTS];private static long age;
 static int bytes,hits,misses,crops;
 static boolean enabled=true; // Tests compare cached and direct rendering on the same live scene.
 static synchronized void clear(){for(int i=0;i<SLOTS;i++){sources[i]=frames[i]=null;costs[i]=0;ages[i]=0;}bytes=0;}
 static synchronized void region(Graphics g,Image source,int x,int y,int w,int h,int transform,int dx,int dy){
  long cost=(long)w*h*4+128;if(!enabled||source.isMutable()||cost>MAX_FRAME||w<1||h<1){g.drawRegion(source,x,y,w,h,transform,dx,dy,Graphics.TOP|Graphics.LEFT);return;}
  int dw=(transform&4)!=0?h:w,dh=(transform&4)!=0?w:h;
  if(dx+dw<=g.getClipX()||dy+dh<=g.getClipY()||dx>=g.getClipX()+g.getClipWidth()||dy>=g.getClipY()+g.getClipHeight())return;
  if(transform==0&&x==0&&y==0&&w==source.getWidth()&&h==source.getHeight()){g.drawImage(source,dx,dy,Graphics.TOP|Graphics.LEFT);return;}
  int hash=System.identityHashCode(source)*31+x*17+y*47+w*67+h*97+transform;hash^=hash>>>16;int base=(hash&(SLOTS/4-1))*4;
  for(int i=base;i<base+4;i++)if(sources[i]==source&&xs[i]==x&&ys[i]==y&&ws[i]==w&&hs[i]==h&&transforms[i]==transform){hits++;ages[i]=++age;g.drawImage(frames[i],dx,dy,Graphics.TOP|Graphics.LEFT);return;}
  misses++;Image frame;try{frame=Image.createImage(source,x,y,w,h,transform);}catch(OutOfMemoryError low){clear();g.drawRegion(source,x,y,w,h,transform,dx,dy,Graphics.TOP|Graphics.LEFT);return;}
  crops++;while(bytes+cost>BUDGET)drop(oldest());int slot=-1;for(int i=base;i<base+4;i++)if(frames[i]==null){slot=i;break;}if(slot<0){slot=base;for(int i=base+1;i<base+4;i++)if(ages[i]<ages[slot])slot=i;drop(slot);}
  sources[slot]=source;frames[slot]=frame;xs[slot]=x;ys[slot]=y;ws[slot]=w;hs[slot]=h;transforms[slot]=transform;costs[slot]=(int)cost;ages[slot]=++age;bytes+=(int)cost;g.drawImage(frame,dx,dy,Graphics.TOP|Graphics.LEFT);
 }
 private static int oldest(){int n=-1;for(int i=0;i<SLOTS;i++)if(frames[i]!=null&&(n<0||ages[i]<ages[n]))n=i;return n;}
 private static void drop(int i){bytes-=costs[i];costs[i]=0;sources[i]=frames[i]=null;ages[i]=0;}
}
