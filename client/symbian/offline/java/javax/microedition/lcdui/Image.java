package javax.microedition.lcdui;
import java.io.*;
import nativegunny.Host;

/** Image handles are native resources. Pixel layout and MIDP transforms stay exact. */
public final class Image {
    public final int handle;
    private final int width,height; private final boolean mutable;
    private Image(int h,boolean m){if(h<0)throw new IllegalArgumentException("Invalid image");handle=h;mutable=m;
        width=Host.command(12,h,0,0,0,0,0,0,0,null);height=Host.command(13,h,0,0,0,0,0,0,0,null);
        nativegunny.NativeMemory.check();}
    // Named PAK images are immutable. Retain recently used handles so an
    // animation switching back to an atlas page can reuse its native pixels.
    private static final int RESOURCE_SLOTS=nativegunny.Platform.SCALE==1?96:160;
    private static final String[] resourceNames=new String[RESOURCE_SLOTS];
    private static final Image[] resourceImages=new Image[RESOURCE_SLOTS];
    private static final long[] resourceUsed=new long[RESOURCE_SLOTS];
    private static long resourceSerial;
    public static synchronized Image createImage(String name)throws IOException{
        int slot=0;
        for(int i=0;i<RESOURCE_SLOTS;i++){
            if(name.equals(resourceNames[i])){
                resourceUsed[i]=++resourceSerial;return resourceImages[i];
            }
            if(resourceUsed[i]<resourceUsed[slot])slot=i;
        }
        int h=Host.command(10,0,0,0,0,0,0,0,0,name);
        if(h<0)throw new IOException("Missing image: "+name);
        Image image=new Image(h,false);
        resourceNames[slot]=name;resourceImages[slot]=image;resourceUsed[slot]=++resourceSerial;
        return image;
    }
    public static Image createImage(int w,int h){if(w<1||h<1)throw new IllegalArgumentException();return new Image(Host.command(11,w,h,0,0,0,0,0,0,null),true);}
    public static Image createImage(byte[] b,int off,int len){
        if(b==null)throw new NullPointerException();if(off<0||len<0||off>b.length-len)throw new ArrayIndexOutOfBoundsException();
        return new Image(Host.call(14,new int[]{off,len},b,null,null),false);}
    public static Image createImage(InputStream in)throws IOException{
        InputStream raw=in instanceof Host.Data?((Host.Data)in).source:in;
        if(raw instanceof Host.Resource){Host.Resource r=(Host.Resource)raw;
            int h=Host.command(15,r.handle,r.position,0,0,0,0,0,0,null);
            if(h<0)throw new IOException("Invalid packed image");return new Image(h,false);}
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;
        while((n=in.read(buffer))>=0)out.write(buffer,0,n);
        byte[] bytes=out.toByteArray();return createImage(bytes,0,bytes.length);
    }
    public static Image createImage(Image src){return createImage(src,0,0,src.width,src.height,0);}
    public static Image createImage(Image src,int x,int y,int w,int h,int transform){
        if(x<0||y<0||w<1||h<1||x>src.width-w||y>src.height-h||transform<0||transform>7)throw new IllegalArgumentException();
        return new Image(Host.command(16,src.handle,x,y,w,h,transform,0,0,null),false);}
    public static Image createRGBImage(int[] pixels,int w,int h,boolean alpha){
        if(w<1||h<1||w>pixels.length/h)throw new IllegalArgumentException();
        return new Image(Host.call(17,new int[]{w,h,alpha?1:0},null,pixels,null),false);}
    public int getWidth(){return width;}public int getHeight(){return height;}
    public boolean isMutable(){return mutable;}
    public Graphics getGraphics(){if(!mutable)throw new IllegalStateException();return new Graphics(this);}
    public void getRGB(int[] pixels,int offset,int scan,int x,int y,int w,int h){
        if(x<0||y<0||w<0||h<0||x>width-w||y>height-h)throw new IllegalArgumentException();
        Host.call(18,new int[]{handle,offset,scan,x,y,w,h},null,pixels,null);}
    protected void finalize(){Host.command(19,handle,0,0,0,0,0,0,0,null);}
}
