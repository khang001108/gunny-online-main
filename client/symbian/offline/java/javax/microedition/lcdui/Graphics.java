package javax.microedition.lcdui;
import nativegunny.Host;

public final class Graphics {
    public static final int HCENTER=1,VCENTER=2,LEFT=4,RIGHT=8,TOP=16,BOTTOM=32,BASELINE=64,SOLID=0,DOTTED=1;
    private final Image target;private final int id;private int tx,ty,color,stroke,cx,cy,cw,ch;
    private Font font=Font.getDefaultFont();
    private final int[] stateArgs=new int[8],drawArgs=new int[9];
    public Graphics(Image image){target=image;id=image==null?0:image.handle;reset();}
    public void reset(){tx=ty=color=stroke=cx=cy=0;cw=target==null?nativegunny.Platform.WIDTH:target.getWidth();ch=target==null?nativegunny.Platform.HEIGHT:target.getHeight();}
    private int send(int op,int a,int b,int c,int d,int e,int f,int g,String text){
        state();
        int result=Host.command(op,id,a,b,c,d,e,f,g,text);Host.keep(target);return result;
    }
    private void state(){stateArgs[0]=id;stateArgs[1]=color;stateArgs[2]=cx;stateArgs[3]=cy;stateArgs[4]=cw;stateArgs[5]=ch;stateArgs[6]=stroke;stateArgs[7]=font.getHeight();Host.call(20,stateArgs,null,null,null);}
    public void setColor(int rgb){color=rgb&0xffffff;}public void setColor(int r,int g,int b){setColor((r<<16)|(g<<8)|b);}
    public int getColor(){return color;}public int getRedComponent(){return color>>16;}public int getGreenComponent(){return color>>8&255;}public int getBlueComponent(){return color&255;}
    public void setGrayScale(int v){setColor(v,v,v);}public int getGrayScale(){return (getRedComponent()*76+getGreenComponent()*150+getBlueComponent()*29)>>8;}
    public void setStrokeStyle(int value){stroke=value;}public int getStrokeStyle(){return stroke;}
    public void setFont(Font f){font=f==null?Font.getDefaultFont():f;}public Font getFont(){return font;}
    public void translate(int x,int y){tx+=x;ty+=y;}public int getTranslateX(){return tx;}public int getTranslateY(){return ty;}
    public void setClip(int x,int y,int w,int h){int maxw=target==null?nativegunny.Platform.WIDTH:target.getWidth(),maxh=target==null?nativegunny.Platform.HEIGHT:target.getHeight();cx=Math.max(0,x+tx);cy=Math.max(0,y+ty);cw=Math.max(0,Math.min(maxw,x+tx+w)-cx);ch=Math.max(0,Math.min(maxh,y+ty+h)-cy);}
    public void clipRect(int x,int y,int w,int h){int right=Math.min(cx+cw,x+tx+w),bottom=Math.min(cy+ch,y+ty+h);cx=Math.max(cx,x+tx);cy=Math.max(cy,y+ty);cw=Math.max(0,right-cx);ch=Math.max(0,bottom-cy);}
    public int getClipX(){return cx-tx;}public int getClipY(){return cy-ty;}public int getClipWidth(){return cw;}public int getClipHeight(){return ch;}
    public void fillRect(int x,int y,int w,int h){send(21,x+tx,y+ty,w,h,0,0,0,null);}
    public void drawRect(int x,int y,int w,int h){send(22,x+tx,y+ty,w,h,0,0,0,null);}
    public void drawLine(int x,int y,int x2,int y2){send(23,x+tx,y+ty,x2+tx,y2+ty,0,0,0,null);}
    public void fillRoundRect(int x,int y,int w,int h,int aw,int ah){send(24,x+tx,y+ty,w,h,aw,ah,0,null);}
    public void drawRoundRect(int x,int y,int w,int h,int aw,int ah){send(25,x+tx,y+ty,w,h,aw,ah,0,null);}
    public void fillArc(int x,int y,int w,int h,int start,int arc){send(26,x+tx,y+ty,w,h,start,arc,0,null);}
    public void drawArc(int x,int y,int w,int h,int start,int arc){send(27,x+tx,y+ty,w,h,start,arc,0,null);}
    public void fillTriangle(int x,int y,int x2,int y2,int x3,int y3){send(28,x+tx,y+ty,x2+tx,y2+ty,x3+tx,y3+ty,0,null);}
    private int ax(int x,int w,int anchor){return x+tx-((anchor&RIGHT)!=0?w:(anchor&HCENTER)!=0?w/2:0);}
    private int ay(int y,int h,int anchor){return y+ty-((anchor&BOTTOM)!=0?h:(anchor&VCENTER)!=0?h/2:0);}
    public void drawImage(Image image,int x,int y,int anchor){drawRegion(image,0,0,image.getWidth(),image.getHeight(),0,x,y,anchor);}
    public void drawRegion(Image image,int sx,int sy,int w,int h,int tr,int x,int y,int anchor){
        if(image==null)throw new NullPointerException();if(sx<0||sy<0||w<0||h<0||sx>image.getWidth()-w||sy>image.getHeight()-h)throw new IllegalArgumentException();
        int dw=tr>=4?h:w,dh=tr>=4?w:h;
        int dx=ax(x,dw,anchor),dy=ay(y,dh,anchor);
        if(dw==0||dh==0||cw==0||ch==0||dx>=cx+cw||dy>=cy+ch||dx+dw<=cx||dy+dh<=cy)return;
        state();drawArgs[0]=id;drawArgs[1]=image.handle;drawArgs[2]=sx;drawArgs[3]=sy;drawArgs[4]=w;drawArgs[5]=h;drawArgs[6]=tr;drawArgs[7]=dx;drawArgs[8]=dy;
        Host.call(29,drawArgs,null,null,null);
        Host.keep(image);Host.keep(target);
    }
    public void drawRGB(int[] rgb,int off,int scan,int x,int y,int w,int h,boolean alpha){
        state();drawArgs[0]=id;drawArgs[1]=off;drawArgs[2]=scan;drawArgs[3]=x+tx;drawArgs[4]=y+ty;drawArgs[5]=w;drawArgs[6]=h;drawArgs[7]=alpha?1:0;
        Host.call(30,drawArgs,null,rgb,null);}
    public void drawString(String s,int x,int y,int anchor){send(31,ax(x,font.stringWidth(s),anchor),ay(y,font.getHeight(),anchor)-((anchor&BASELINE)!=0?font.getBaselinePosition():0),0,0,0,0,0,s);}
    public void drawSubstring(String s,int off,int len,int x,int y,int anchor){drawString(s.substring(off,off+len),x,y,anchor);}
    public void drawChar(char c,int x,int y,int anchor){drawString(String.valueOf(c),x,y,anchor);}
    public void drawChars(char[] c,int off,int len,int x,int y,int anchor){drawString(new String(c,off,len),x,y,anchor);}
    public void copyArea(int x,int y,int w,int h,int dx,int dy,int anchor){send(32,x+tx,y+ty,w,h,ax(dx,w,anchor),ay(dy,h,anchor),0,null);}
}
