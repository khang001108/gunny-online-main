import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;

/** Memoize exact software-rotated poses, cropping transparent margins with original anchors. */
final class E6SlopeCache {
 static final int BUDGET=PakProfile.SLOPE_BUDGET,SLOTS=PakProfile.SLOPE_SLOTS;
 static boolean enabled=true;static int bytes,hits,builds;private static long age;
 private static final Image[] art=new Image[SLOTS];private static final int[] actor=new int[SLOTS],keys=new int[SLOTS],left=new int[SLOTS],top=new int[SLOTS],cost=new int[SLOTS];private static final long[] ages=new long[SLOTS];
 private static int[] work;
 static synchronized void clear(){for(int i=0;i<SLOTS;i++){art[i]=null;cost[i]=0;ages[i]=0;}bytes=0;work=null;}
 static synchronized boolean draw(PhoneCanvas c,int unit,int key,int x,int y){if(!enabled)return false;for(int i=0;i<SLOTS;i++)if(art[i]!=null&&actor[i]==unit&&keys[i]==key){hits++;ages[i]=++age;paint(c,i,x,y);return true;}return false;}
 private static void paint(PhoneCanvas c,int i,int x,int y){c.g.drawImage(art[i],c.ox+(x-44)*c.s+left[i],c.oy+(y-60)*c.s+top[i],Graphics.TOP|Graphics.LEFT);}
 static synchronized boolean capture(PhoneCanvas c,int unit,int key,int[] rgba,int side,int x,int y){
  if(!enabled)return false;int minX=side,minY=side,maxX=-1,maxY=-1;
  for(int py=0,p=0;py<side;py++)for(int px=0;px<side;px++,p++)if((rgba[p]>>>24)!=0){if(px<minX)minX=px;if(py<minY)minY=py;if(px>maxX)maxX=px;if(py>maxY)maxY=py;}
  if(maxX<0){minX=minY=maxX=maxY=0;}int w=maxX-minX+1,h=maxY-minY+1,n=w*h,needed=n*4+128;if(needed>BUDGET/2)return false;
  Image image;try{if(work==null||work.length<n)work=new int[n];for(int row=0;row<h;row++)System.arraycopy(rgba,(minY+row)*side+minX,work,row*w,w);image=Image.createRGBImage(work,w,h,true);}catch(OutOfMemoryError low){clear();return false;}
  while(bytes+needed>BUDGET)drop(oldest());int slot=-1;for(int i=0;i<SLOTS;i++)if(art[i]==null){slot=i;break;}if(slot<0){slot=oldest();drop(slot);}art[slot]=image;actor[slot]=unit;keys[slot]=key;left[slot]=minX;top[slot]=minY;cost[slot]=needed;bytes+=needed;ages[slot]=++age;builds++;paint(c,slot,x,y);return true;
 }
 private static int oldest(){int n=-1;for(int i=0;i<SLOTS;i++)if(art[i]!=null&&(n<0||ages[i]<ages[n]))n=i;return n;}
 private static void drop(int i){bytes-=cost[i];cost[i]=0;art[i]=null;ages[i]=0;}
}
