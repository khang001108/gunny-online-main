import javax.microedition.lcdui.Image;
/** Native N8 sprites, resized only on cache miss. Coordinates are 320x180. */
final class WideModalArt {
 final PhoneCanvas c; final Image[] sources=new Image[48], images=new Image[48]; final int[] widths=new int[48], heights=new int[48]; int next;
 final String[] names=new String[12];final Image[] named=new Image[12];int nameCount;
 WideModalArt(PhoneCanvas c){this.c=c;}
 Image fit(Image src,int w,int h){if(src==null)return null;for(int i=0;i<images.length;i++)if(sources[i]==src&&widths[i]==w&&heights[i]==h)return images[i];int i=next++%images.length;sources[i]=src;widths[i]=w;heights[i]=h;return images[i]=NativeUi.fit(src,w*c.s,h*c.s,0);}
 Image source(String name){for(int i=0;i<nameCount;i++)if(names[i].equals(name))return named[i];Image im=c.combatRoomArt(name);if(nameCount<names.length){names[nameCount]=name;named[nameCount++]=im;}return im;}
 void img(String name,int x,int y,int w,int h){img(source(name),x,y,w,h);}
 void img(Image src,int x,int y,int w,int h){c.img(fit(src,w,h),x,y);}
 void map(int x,int y,int w,int h,int ox,int oy,int ow,int oh){c.wideLayout.control(ox,oy,ow,oh,x,y,w,h);}
 void blank(){map(0,0,320,180,0,239,1,1);}
}
