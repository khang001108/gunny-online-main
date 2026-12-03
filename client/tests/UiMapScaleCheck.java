import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Every playable map shares the 600x330 world; sprites/HUD retain native sizes. */
public final class UiMapScaleCheck {
    static int checks;
    static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    static int collision(PhoneCanvas c){int hash=1;for(int y=0;y<Battle.H;y++)for(int x=0;x<Battle.W;x++)hash=hash*31+(c.solid(x,y)?1:0);return hash;}
    static void botLayers(PhoneCanvas c,javax.microedition.lcdui.Image art,int id)throws Exception{
        var previous=c.g;int ox=c.ox,oy=c.oy,side=64*c.s;var layers=new javax.microedition.lcdui.Image[6];int[] parts=BotRoster.look(id);
        for(int k=0;k<6;k++){String name=c.layerName(BotRoster.SEX[id],k,parts[k],BotRoster.mask(id),"look",parts[1]);if(name!=null)layers[k]=c.load(name);}
        try{
            c.ox=c.oy=0;
            for(int anim=0;anim<27;anim++)for(boolean flip:new boolean[]{false,true}){
                var modular=javax.microedition.lcdui.Image.createImage(side,side);c.g=modular.getGraphics();c.g.setColor(0x203040);c.g.fillRect(0,0,side,side);c.drawLookLayers(layers,anim,16,12,flip);
                var baked=javax.microedition.lcdui.Image.createImage(side,side);c.g=baked.getGraphics();c.g.setColor(0x203040);c.g.fillRect(0,0,side,side);c.part(art,anim*32,0,32,40,16,12,flip);
                int[] a=new int[side*side],b=new int[side*side];modular.getRGB(a,0,side,0,0,side,side);baked.getRGB(b,0,side,0,0,side,side);
                for(int i=0;i<a.length;i++)for(int shift:new int[]{0,8,16})if(Math.abs((a[i]>>shift&255)-(b[i]>>shift&255))>3)throw new AssertionError("Bot outfit differs between layered online and baked offline render: bot="+id+", pose="+anim+", flip="+flip+", pixel="+i);
                ok(true,"Modular and baked bot poses match without clipping");
            }
        }finally{c.g=previous;c.ox=ox;c.oy=oy;}
    }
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
        for(int map=0;map<MapCatalog.COUNT;map++){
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
        c.maps.open(false);
        for(int i=0;i<=MapCatalog.PVP_COUNT;i++){
            c.maps.stage=0;c.maps.choice=c.maps.focus=i;c.maps.showPage(i/MapPicker.PAGE_SIZE);
            var frame=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);c.paint(frame.getGraphics());
            ok(c.maps.banner(i)!=null,"All picker thumbnails load");
            c.maps.activate();c.maps.activate();c.maps.activate();
            ok(i==0?c.randomMap:!c.randomMap&&c.pvpMap()==MapCatalog.fromChoice(i),"Offline confirmation maps to stable PvP ID");
            c.maps.open(false);ok(c.maps.choice==i,"Reopening picker restores selected map and page");
        }
        c.maps.stage=0;c.maps.choice=c.maps.focus=6;c.maps.key(0,8,false);
        ok(c.maps.focus==8&&c.maps.page==1,"Keyboard moves to the next page");
        c.maps.pointer(175,215);ok(c.maps.page==2&&c.maps.choice==16,"Touch next page works");
        c.maps.pointer(32,215);ok(c.maps.page==1&&c.maps.choice==8,"Touch previous page works");
        c.mode=17;var picker=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);c.paint(picker.getGraphics());png(picker,output.resolve("picker-new-"+scale+".png"));
        c.net.alive=false;c.net.logged=false;c.entry.offline=true;c.offlineLobby.tab=0;
        java.util.Set<Integer> hosts=new java.util.HashSet<>();int previous=-1;
        for(int visit=0;visit<100;visit++){
            c.offlineLobby.join(1,false);int host=c.offlineLobby.host;
            ok(host!=previous,"Re-entering rooms randomizes bot identity");previous=host;hosts.add(host);
            ok(MapCatalog.pvp(c.selectedMap),"Local room lists cannot select dungeon IDs");
        }
        ok(hosts.size()>=15,"All difficulty ranges can enter random rooms");
        for(int round=0;round<30;round++){
            c.offlineLobby.kind=1;for(int i=0;i<6;i++)c.offlineLobby.bots[i]=-1;
            c.offlineLobby.ensureRoster();c.offlineLobby.prepareOpponents();
            java.util.Set<Integer> ids=new java.util.HashSet<>();
            for(int i=1;i<6;i++)ok(c.offlineLobby.bots[i]>=0&&ids.add(c.offlineLobby.bots[i]),"Random party bots are unique");
        }
        c.offlineLobby.close();
        var roster=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);c.g=roster.getGraphics();c.all();c.rect(0,0,320,240,0x182338);
        var maleRoster=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);c.g=maleRoster.getGraphics();c.all();c.rect(0,0,320,240,0x182338);
        for(int id=0;id<BotRoster.COUNT;id++){
            var art=id==21?c.baldBotArt(id,false):c.load("bot-look-"+id);var stand=id==21?c.baldBotArt(id,true):c.load("bot-stand-"+id);
            ok(art.getWidth()==(id>=14?1296:864)*scale&&art.getHeight()==(id>=14?48:40)*scale,"Complete native battle atlas for bot "+id);
            ok(stand.getWidth()==40*scale&&stand.getHeight()==50*scale,"Native standing art for bot "+id);
            if(id>=14){int x=id<20?(id-14)%3*106:(id-20)%2*160,y=id<20?(id-14)/3*116:(id-20)/2*116;
                botLayers(c,art,id);
                c.g=(id<20?roster:maleRoster).getGraphics();int center=id<20?53:80;
                c.pcCenter(BotRoster.NAMES[id],x+center,y+3);c.pcCenter("Lv"+BotRoster.LEVEL[id],x+center,y+16);
                c.img(c.equipmentPreview(BotRoster.SEX[id],BotRoster.SKIN[id],BotRoster.custom(id),BotRoster.look(id),BotRoster.mask(id),48,60),x+center-24,y+28);
                c.pcCenter(c.pcShort(WeaponCatalog.NAMES[BotRoster.WEAPON[id]],id<20?102:150),x+center,y+93);
            }
        }
        png(roster,output.resolve("six-new-bots-"+scale+".png"));
        png(maleRoster,output.resolve("four-male-bots-"+scale+".png"));
        c.net.stop();c.stop();System.out.println("PASS UiMapScaleCheck: "+checks+" checks for "+MapCatalog.COUNT+" maps at "+(320*scale)+"x"+(240*scale));System.exit(0);
    }
}
