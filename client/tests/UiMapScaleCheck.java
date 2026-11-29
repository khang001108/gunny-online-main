import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** All twelve maps are physically 125% larger; sprites/HUD retain native sizes. */
public final class UiMapScaleCheck {
    static int checks;
    static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    static int collision(PhoneCanvas c){int hash=1;for(int y=0;y<Battle.H;y++)for(int x=0;x<Battle.W;x++)hash=hash*31+(c.solid(x,y)?1:0);return hash;}
    static void png(javax.microedition.lcdui.Image image,Path target)throws Exception {
        int w=image.getWidth(),h=image.getHeight();int[] pixels=new int[w*h];image.getRGB(pixels,0,w,0,0,w,h);
        var out=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);out.setRGB(0,0,w,h,pixels,0,w);
        Files.createDirectories(target.getParent());javax.imageio.ImageIO.write(out,"png",target.toFile());
    }
    static void tiles(PhoneCanvas c){
        int tw=60*c.s,ah=Battle.H*c.s;
        for(int tile=0;tile<c.tiles.length;tile++){
            var image=c.tiles[tile];ok(image.getWidth()==tw&&image.getHeight()==ah,"Native geometry is 600x330 with no extra skirt");
            int[] actual=new int[tw*ah];image.getRGB(actual,0,tw,0,0,tw,ah);
            for(int y=0;y<c.terrainHeight;y++)for(int x=0;x<tw;x++){
                int source=c.pixels[y*c.terrainWidth+tile*tw+x],drawn=actual[y*tw+x];
                if((source>>>24)!=(drawn>>>24)||((source>>>24)>0&&(source&0xffffff)!=(drawn&0xffffff)))throw new AssertionError("Changed original map "+c.map+" at "+x+","+y);
            }
            ok(true,"Scaled asset pixels are drawn exactly");
        }
        ok(c.pixels.length==600*330*c.s*c.s,"Map expands in both dimensions rather than extending its base");
        ok(!c.solid(Battle.W,100)&&!c.solid(100,Battle.H),"Collision respects new map bounds");
    }
    public static void main(String[] args)throws Exception {
        Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
        var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
        common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
        var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
        common.initMIDlet(true);Thread.sleep(250);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
        c.popup.opened=false;c.presentation.boot=2;c.presentation.music=false;c.presentation.effects=true;c.tutorialDone=true;c.openLobby();c.owned=1023;c.wornMask=3;c.equipped=0;c.training=false;
        Path output=Path.of("client/build/map-scale-review");
        long paints=0;
        var originalHero=c.hero[0];
        for(int map=0;map<12;map++){
            c.beginMatch(map);c.prepareBattleAssets();c.mode=1;c.toastTicks=0;c.cameraX=80;c.cameraY=40;c.game.pendingNext=true;
            ok(c.hero[0]==originalHero,"Character images are not rescaled or replaced");
            int physical=collision(c),pixels=Arrays.hashCode(c.pixels),seed=c.game.seed;
            tiles(c);var cached=c.tiles.clone();
            for(int y:new int[]{0,40,Battle.H-240}){
                c.cameraY=y;var frame=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);long start=System.nanoTime();c.paint(frame.getGraphics());paints+=System.nanoTime()-start;
                ok(collision(c)==physical&&Arrays.hashCode(c.pixels)==pixels&&c.game.seed==seed,"Drawing at camera "+y+" preserves collision, pixels and RNG");
                if(y==40){
                    png(frame,output.resolve("map-"+map+"-"+(320*scale)+".png"));
                }
            }
            c.cameraY=Battle.H-240;c.freeCamera=false;c.cameraOnPlayer=true;
            for(int step=0;step<50;step++)c.followCamera();
            var follow=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);c.paint(follow.getGraphics());
            png(follow,output.resolve("follow-map-"+map+"-"+(320*scale)+".png"));
            for(int i=0;i<c.tiles.length;i++)ok(c.tiles[i]==cached[i],"Paint reuses terrain images");
            c.crater(300,329,16);int afterCrater=collision(c),afterPixels=Arrays.hashCode(c.pixels);c.rebuildTiles();tiles(c);
            ok(collision(c)==afterCrater&&Arrays.hashCode(c.pixels)==afterPixels,"Dirty tile rebuild leaves crater geometry unchanged");
            c.resetOnlineTerrain();c.rebuildTiles();ok(Arrays.hashCode(c.pixels)==pixels,"Reconnect restores original map pixels");tiles(c);
        }
        c.releaseBattleArt();ok(c.pixels==null&&c.scratch==null,"Leaving releases scaled map buffers");
        for(var image:c.tiles)ok(image==null,"Leaving releases enlarged terrain images");
        c.net.stop();c.stop();System.out.println("PASS UiMapScaleCheck: "+checks+" checks for 12 maps at "+(320*scale)+"x"+(240*scale)+", first-paint avg_us="+paints/36000);System.exit(0);
    }
}
