import javax.microedition.lcdui.Image;
import nativegunny.Host;

/** Native-only preparation. No animation frames or gameplay values are changed. */
final class NativeBattleAssets {
    static void release(){Host.command(38,0,0,0,0,0,0,0,0,null);}
    static void begin(){
        Host.command(36,0,0,0,0,0,0,0,0,null);
    }
    static void grid(Image image,int width,int height,int scale){
        if(image==null)return;
        width*=scale;height*=scale;
        int cols=image.getWidth()/width,rows=image.getHeight()/height;
        if(cols*rows==0||cols*rows>512)return;
        int[] rects=new int[cols*rows*4];int at=0;
        for(int y=0;y<rows;y++)for(int x=0;x<cols;x++){
            rects[at++]=x*width;rects[at++]=y*height;rects[at++]=width;rects[at++]=height;
        }
        Host.call(35,new int[]{image.handle},null,rects,null);
    }
    static void page(Image image){if(image!=null)Host.command(39,image.handle,0,0,0,0,0,0,0,null);}
    static void petPage(Image image,int[][] frames,int page,int scale){
        if(image==null)return;int count=0;
        for(int i=0;i<frames.length;i++)if(frames[i][0]==page)count++;
        if(count==0||count>512)return;
        int[] rects=new int[count*4];int at=0;
        for(int i=0;i<frames.length;i++)if(frames[i][0]==page)
            for(int k=1;k<=4;k++)rects[at++]=frames[i][k]*scale;
        Host.call(35,new int[]{image.handle},null,rects,null);
    }
    static void prepareArms(PhoneCanvas c){
        javax.microedition.lcdui.Graphics old=c.g;int ox=c.ox,oy=c.oy;
        Image target=Image.createImage(64*c.s,80*c.s);
        try{c.g=target.getGraphics();c.ox=c.oy=0;
            for(int i=0;i<c.game.unitCount&&i<6;i++)if(c.game.units[i].npc==0){
                int face=c.game.units[i].face;boolean thrown=PhoneCanvas.throwingWeapon(c.game.units[i].weapon);
                try{for(int dir=-1;dir<=1;dir+=2){c.game.units[i].face=dir;
                    for(int a=1;a<=(thrown?9:15);a++)c.studioArm.draw(i,a,24,45,thrown);
                    for(int a=18;a<=21;a++)c.studioArm.draw(i,a,24,45,true);
                }}finally{c.game.units[i].face=face;}
            }
        }finally{c.g=old;c.ox=ox;c.oy=oy;}
    }
    static void finish(PhoneCanvas c){
        page(c.background);for(int i=0;i<c.tiles.length;i++)page(c.tiles[i]);
        grid(c.fxRadial,320,190,c.s);
        PropCombatArt p=c.propEffects;
        grid(p.angelBullet,32,32,c.s);grid(p.angelImpact,64,64,c.s);
        grid(p.nuclearBullet,32,32,c.s);grid(p.nuclear,96,96,c.s);
        grid(p.aegis,64,64,c.s);grid(p.upArmor,64,64,c.s);grid(p.upPower,64,64,c.s);
        grid(p.heal,56,64,c.s);grid(c.fxBuff,56,67,c.s);
        for(int i=0;i<c.hero.length;i++)page(c.hero[i]);
        for(int i=0;i<c.lookLayers.length;i++)page(c.lookLayers[i]);
        for(int i=0;i<c.game.unitCount&&i<6;i++){
            page(c.actors[i]);
            if(c.onlineBattle())for(int k=0;k<c.net.layers[i].length;k++)page(c.net.layers[i][k]);
        }
        for(int sex=0;sex<2;sex++){
            try{if(c.studioArm.masks[sex]==null)c.studioArm.masks[sex]=c.load("studio-arm-"+sex);page(c.studioArm.masks[sex]);}
            catch(java.io.IOException missing){}
        }
        for(int i=0;i<c.game.unitCount&&i<6;i++)if(c.game.units[i].npc==0)c.vip.preparePowBack(i);
        // Arm poses are populated on demand rather than rendering every pose at loading.
        Host.command(64,0,0,0,0,0,0,0,0,null);
        c.nativePowFast=Host.command(89,320*c.s,c.viewHeight()*c.s,0,0,0,0,0,0,null)>0;
        if(Host.command(37,0,0,0,0,0,0,0,0,null)<0)
            throw new IllegalStateException("Native battle preparation must finish on the render thread");
    }
}
