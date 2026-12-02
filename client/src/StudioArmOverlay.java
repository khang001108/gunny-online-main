import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
/** HF79: bounded per-actor cache, same RGB/mask math and drawRGB as HF78. */
final class StudioArmOverlay {
    final PhoneCanvas c; final Image[] masks=new Image[2];
    Image body; int[] pix,mask; boolean lowMemory;
    static final int SLOTS=4;
    final Entry[][] cache=new Entry[6][SLOTS];
    final int[] next=new int[6];
    final Image[] sources=new Image[6];
    static final class Entry {
        final Image[] art=new Image[6];
        int sex,anim,cell,face,scale,left,top,w,h;
        int[] pixels;
    }
    StudioArmOverlay(PhoneCanvas c){this.c=c;}
    void release(){
        for(int i=0;i<cache.length;i++){for(int j=0;j<SLOTS;j++)cache[i][j]=null;next[i]=0;}
        for(int i=0;i<sources.length;i++)sources[i]=null;
        body=null;pix=mask=null;masks[0]=masks[1]=null;lowMemory=false;
    }
    // Match actorAppearance exactly, including online custom layers and local full suits.
    void collect(int index){
        for(int j=0;j<6;j++)sources[j]=null;
        if(c.onlineBattle()){
            if(c.net.custom[index]){for(int j=0;j<6;j++)sources[j]=c.net.layers[index][j];}
            else sources[0]=c.actors[index];
        }else if(index>0&&c.actors[index]!=null)sources[0]=c.actors[index];
        else if(index==0&&c.customLook){for(int j=0;j<6;j++)sources[j]=c.lookLayers[j];}
        else sources[0]=c.hero[index==0?c.gender:1-c.gender];
    }
    boolean sameArt(Entry e){for(int j=0;j<6;j++)if(e.art[j]!=sources[j])return false;return true;}
    void paint(Entry e,int x,int y){if(e.w>0&&e.h>0)c.g.drawRGB(e.pixels,0,e.w,c.ox+(x-16)*c.s+e.left,c.oy+(y-38)*c.s+e.top,e.w,e.h,true);}
    void draw(int index,int anim,int x,int y,boolean thrown){
        if(lowMemory||index<0||index>=cache.length)return;
        Battle.Unit u=c.game.units[index];
        int sex=c.onlineBattle()?c.net.sex[index]:index==0?c.gender:c.actors[index]!=null?c.actorSex[index]:1-c.gender;
        sex=sex==1?1:0;
        int s=c.s,w=32*s,h=40*s,n=w*h,phase=StudioWeaponPose.phase(anim,thrown),cell=phase+(thrown?4:0);
        collect(index);
        for(int j=0;j<SLOTS;j++){
            Entry e=cache[index][j];if(e==null)continue;
            if(!sameArt(e)){cache[index][j]=null;continue;}
            if(e.sex==sex&&e.anim==anim&&e.cell==cell&&e.face==u.face&&e.scale==s){paint(e,x,y);return;}
        }
        try{
            if(masks[sex]==null)masks[sex]=c.load("studio-arm-"+sex);
            if(body==null){body=Image.createImage(w,h);pix=new int[n];mask=new int[n];}
            masks[sex].getRGB(mask,0,w,cell*w,0,w,h);
            Graphics old=c.g;int ox=c.ox,oy=c.oy;
            try{c.g=body.getGraphics();c.ox=c.oy=0;c.g.setColor(0xff00ff);c.g.fillRect(0,0,w,h);c.actorAppearance(index,anim,0,0,u.face<0);}
            finally{c.g=old;c.ox=ox;c.oy=oy;}
            body.getRGB(pix,0,w,0,0,w,h);
            int left=w,top=h,right=0,bottom=0;
            for(int row=0;row<h;row++)for(int col=0;col<w;col++){
                int at=row*w+col,m=mask[row*w+(u.face<0?w-1-col:col)]>>>24,rgb=pix[at]&0xffffff;
                pix[at]=rgb==0xff00ff||m==0?0:(m<<24)|rgb;
                if(pix[at]!=0){if(col<left)left=col;if(row<top)top=row;if(col+1>right)right=col+1;if(row+1>bottom)bottom=row+1;}
            }
            // Match the cached draw on the first frame too. Transparent full-body
            // borders must not cover the actor/weapon on limited MIDP renderers.
            if(right>left&&bottom>top)c.g.drawRGB(pix,top*w+left,w,
                c.ox+(x-16)*s+left,c.oy+(y-38)*s+top,right-left,bottom-top,true);
            try{
                Entry e=new Entry();e.sex=sex;e.anim=anim;e.cell=cell;e.face=u.face;e.scale=s;
                for(int j=0;j<6;j++)e.art[j]=sources[j];
                if(right>left&&bottom>top){e.left=left;e.top=top;e.w=right-left;e.h=bottom-top;e.pixels=new int[e.w*e.h];for(int row=0;row<e.h;row++)System.arraycopy(pix,(top+row)*w+left,e.pixels,row*e.w,e.w);}
                int slot=next[index];cache[index][slot]=e;next[index]=(slot+1)%SLOTS;
            }catch(OutOfMemoryError ex){for(int i=0;i<cache.length;i++)for(int j=0;j<SLOTS;j++)cache[i][j]=null;}
        }catch(java.io.IOException ex){lowMemory=true;}catch(OutOfMemoryError ex){release();lowMemory=true;}
    }
}
