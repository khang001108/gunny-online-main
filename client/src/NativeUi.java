import javax.microedition.lcdui.Image;
/** Native artwork, shared bounds and text alignment for ordinary menu buttons. */
final class NativeUi {
    void releaseArt(){source=null;for(int i=0;i<checks.length;i++)checks[i]=null;for(int i=0;i<buttons.length;i++)buttons[i]=null;}

 final Image[] checks=new Image[6];int checkScale;
 final PhoneCanvas c;Image source;final Image[] buttons=new Image[8];final int[] widths=new int[8],heights=new int[8];int next;
 NativeUi(PhoneCanvas canvas){c=canvas;}
 static Image fit(Image image,int w,int h,int edge){int sw=image.getWidth(),sh=image.getHeight(),b=Math.min(edge,Math.min(Math.min(sw,sh),Math.min(w,h))/2-1);int[] src=new int[sw*sh],dst=new int[w*h];image.getRGB(src,0,sw,0,0,sw,sh);for(int y=0;y<h;y++){int sy=y<b?y:y>=h-b?sh-h+y:b+(y-b)*(sh-2*b)/(h-2*b);for(int x=0;x<w;x++){int sx=x<b?x:x>=w-b?sw-w+x:b+(x-b)*(sw-2*b)/(w-2*b);dst[y*w+x]=src[sy*sw+sx];}}return Image.createRGBImage(dst,w,h,true);}
 static Image circle(Image source,int side){
  Image image=source.getWidth()==side&&source.getHeight()==side?source:fit(source,side,side,0);
  int[] pixels=new int[side*side];image.getRGB(pixels,0,side,0,0,side,side);
  int outer=side*side,inner=Math.max(0,(side-2)*(side-2));
  for(int y=0;y<side;y++)for(int x=0;x<side;x++){
   int dx=x*2+1-side,dy=y*2+1-side,d=dx*dx+dy*dy,at=y*side+x;
   if(d>=outer)pixels[at]=0;
   else if(d>inner)pixels[at]=(pixels[at]&0xffffff)|(((pixels[at]>>>24)*(outer-d)/(outer-inner))<<24);
  }
  return Image.createRGBImage(pixels,side,side,true);
 }
 /** Preserve the original button shape, highlights and alpha. Warm any
  * coloured pixels so a blue/green/red seed skin cannot produce a blue button. */
 static Image goldButton(Image art,int w,int h,int edge){
  Image im=fit(art,w,h,edge);int[] pixels=new int[w*h];im.getRGB(pixels,0,w,0,0,w,h);
  for(int i=0;i<pixels.length;i++)pixels[i]=goldPixel(pixels[i]);
  return Image.createRGBImage(pixels,w,h,true);
 }
 static int goldPixel(int p){
  int a=p>>>24,r=(p>>>16)&255,g=(p>>>8)&255,b=p&255;
  if(a==0)return p;
  int hi=Math.max(r,Math.max(g,b)),lo=Math.min(r,Math.min(g,b)),chroma=hi-lo;
  if(chroma<12||r>=g&&g>=b&&g-b>=chroma/3&&r-g<=chroma*2/3)return p;
  // Keep brightness and saturation, replace hue with gold (~45 degrees).
  return (a<<24)|(hi<<16)|((lo+chroma*3/4)<<8)|lo;
 }
 /** Resize the existing gold popup while preserving its wooden header and edges. */
 static Image popupFrame(Image image,int w,int h,int scale){
  int sw=image.getWidth(),sh=image.getHeight(),dw=w*scale,dh=h*scale,edge=6*scale,header=25*scale;
  int[] src=new int[sw*sh],dst=new int[dw*dh];image.getRGB(src,0,sw,0,0,sw,sh);
  for(int y=0;y<dh;y++){int sy=y<header?y:y>=dh-edge?sh-dh+y:header+(y-header)*(sh-header-edge)/(dh-header-edge);for(int x=0;x<dw;x++){int sx=x<edge?x:x>=dw-edge?sw-dw+x:edge+(x-edge)*(sw-2*edge)/(dw-2*edge);dst[y*dw+x]=src[sy*sw+sx];}}
  return Image.createRGBImage(dst,dw,dh,true);
 }
 /** Settings art is the single checkbox source. Compact rows retain their original footprint. */
 void checkbox(boolean on,int x,int y,int size){
  if(checkScale!=c.s){for(int i=0;i<checks.length;i++)checks[i]=null;checkScale=c.s;}
  int slot=(size==10?2:size==12?4:0)+(on?1:0);
  if(checks[slot]==null){
   int base=on?1:0;
   if(checks[base]==null)checks[base]=c.combatRoomArt(on?"settingspc-check-on":"settingspc-check-off");
   Image im=checks[base];if(im==null)return;
   if(slot!=base){int w=(size+(on?Math.max(1,size*3/14):0))*c.s;checks[slot]=fit(im,w,w,0);}
  }
  c.img(checks[slot],x-(on?1:0),y-(on?(size>=14?2:1):0));
 }
 Image button(int w,int h){if(source==null)source=c.combatRoomArt("ui752-button");for(int i=0;i<buttons.length;i++)if(buttons[i]!=null&&widths[i]==w&&heights[i]==h)return buttons[i];int id=next++%buttons.length;widths[id]=w;heights[id]=h;return buttons[id]=fit(source,w*c.s,h*c.s,5*c.s);}
 void button(String label,int x,int y,int w,int h,boolean selected){c.img(button(w,h),x,y);c.pcCenter(c.pcShort(label,w-6),x+w/2,y+(h-10)/2);if(selected)c.drawSelectionGlowPhase(x,y,w,h,0);}
}
