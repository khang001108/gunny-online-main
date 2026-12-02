import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Exercises the shipped MIDP resources, POW metadata gating and cached drawing. */
public class UiWeaponNativeArtCheck {
    static int checks;
    static void ck(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
    static int hash(javax.microedition.lcdui.Image im){int w=im.getWidth(),h=im.getHeight();int[] p=new int[w*h];im.getRGB(p,0,w,0,0,w,h);return Arrays.hashCode(p);}
    static javax.microedition.lcdui.Image blank(PhoneCanvas c){var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=im.getGraphics();c.g.setColor(0x182636);c.g.fillRect(0,0,im.getWidth(),im.getHeight());return im;}
    static void save(javax.microedition.lcdui.Image im,Path path)throws Exception{int w=im.getWidth(),h=im.getHeight();int[] p=new int[w*h];im.getRGB(p,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,p,0,w);javax.imageio.ImageIO.write(png,"png",path.toFile());}
    public static void main(String[] args)throws Exception{
        Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});
        int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
        var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
        common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
        var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
        common.initMIDlet(true);Thread.sleep(300);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
        c.presentation.music=false;c.presentation.boot=2;c.net.alive=false;c.net.startupTried=true;c.ox=c.oy=c.cameraX=c.cameraY=0;
        c.net.logged=c.net.inBattle=c.net.busy=false;c.net.pending=c.net.operation="";c.hasProfile=true;c.entry.offline=true;c.quests.guide.close();c.openLobby();c.popup.opened=false;
        java.awt.EventQueue.invokeAndWait(()->{});
        Path output=Path.of("client/build/weapon-native-review/e"+(scale==1?"72":"6"));Files.createDirectories(output);
        var im=blank(c);
        for(int w:WeaponCatalog.ACTIVE){
            c.combatWeapons.release();c.combatWeapons.prepare(1<<w);var p=c.combatWeapons.weapons[w];
            for(int section=0;section<8;section++)for(int f=0;f<p.frames[section].length;f++){
                int n=(p.frames[section][f]&65535)*6;int x=p.regions[n],y=p.regions[n+1],ww=p.regions[n+2],h=p.regions[n+3];
                ck(x>=0&&y>=0&&(x+ww)*scale<=p.atlas.getWidth()&&(y+h)*scale<=p.atlas.getHeight(),"Every native region within atlas");
                c.combatWeapons.draw(w,(section&1)!=0,section&~1,f,150,100,0);
                c.combatWeapons.draw(w,(section&1)!=0,section&~1,f,150,100,2);
            }
            ck(p.frames[4].length==(StudioWeaponPose.gun(w)?100:w==8?128:4),"Original calibrated pose count retained");
        }
        c.combatWeapons.release();c.combatWeapons.prepare(1<<19);var p=c.combatWeapons.weapons[19];var launch=c.combatWeapons.minotaureLaunch;
        ck(p.frames[1].length==48,"Three BPOW frames retain all 16 directions");ck(p.frames[7].length==25,"Original impact lifetime retained");ck(launch.frames[0].length==12,"Full launch slash cycle loaded");
        c.game.start(true);c.game.units[0].weapon=19;c.game.units[0].attackTicks=8;
        var b=new Battle.Ball();b.owner=0;b.weapon=19;b.powered=true;b.vx=900;b.vy=-100;c.game.balls[0]=b;c.game.ballCount=1;c.game.blastCount=0;
        var hashes=new HashSet<Integer>();
        for(int age=0;age<6;age+=2){im=blank(c);b.age=age;ck(c.combatWeapons.projectile(b,160,90),"BPOW draws");hashes.add(hash(im));}
        ck(hashes.size()==3,"Nested child advances instead of frozen first frame");
        hashes.clear();int loads=c.combatWeapons.loads;
        for(int actor=0;actor<2;actor++)for(int face:new int[]{-1,1})for(int ticks=8;ticks>0;ticks--){
            var u=c.game.units[actor];u.weapon=19;u.face=face;u.attackTicks=ticks;b.owner=actor;
            im=blank(c);int empty=hash(im);ck(c.combatWeapons.launch(actor,100,130),"Local/remote/bot POW launch in both directions");ck((hash(im)!=empty)==(ticks>1),"Launch preserves visible poses and native empty tail");hashes.add(hash(im));
        }
        ck(hashes.size()>8,"Slash changes through attack animation");
        b.owner=0;c.game.units[0].attackTicks=8;
        b.powered=false;ck(!c.combatWeapons.launch(0,100,130),"Normal shot has no POW slash");
        b.powered=true;b.freeze=true;ck(!c.combatWeapons.launch(0,100,130),"Ice shot has no POW slash");b.freeze=false;b.fly=true;ck(!c.combatWeapons.launch(0,100,130),"Flying shot has no POW slash");b.fly=false;
        c.game.ballCount=0;var hit=new Battle.Blast();hit.owner=0;hit.weapon=19;hit.powered=true;hit.time=8;c.game.blasts[0]=hit;c.game.blastCount=1;
        ck(c.combatWeapons.launch(0,100,130),"Close impact retains launch visual");c.game.units[0].attackTicks=0;ck(!c.combatWeapons.launch(0,100,130),"Finished attack has no lingering slash");
        ck(c.combatWeapons.loads==loads&&c.combatWeapons.minotaureLaunch==launch,"No decoding while drawing");
        im=blank(c);c.pcText("Minotaure BPOW",15,10);c.game.units[0].attackTicks=5;c.game.units[0].face=1;c.combatWeapons.draw(19,true,4,0,55,100,0);c.combatWeapons.launch(0,100,100);b.age=2;c.combatWeapons.projectile(b,180,100);c.combatWeapons.impact(hit,260,100);save(im,output.resolve("minotaure-bpow.png"));
        c.combatWeapons.release();ck(c.combatWeapons.minotaureLaunch==null,"Launch atlas released with battle resources");
        c.gender=0;c.customLook=true;c.wornMask=17;c.playerName="Kenji";c.equipped=0;for(int i=0;i<5;i++)c.look[i]=0;c.loadLook();
        c.game.start(true);c.game.charging=true;c.game.pow=false;c.game.active=0;c.game.ballCount=c.game.blastCount=0;
        c.combatWeapons.prepare(1<<9);var active=c.game.units[0];active.weapon=9;active.x=160;active.y=120;active.face=1;active.angle=45;active.slope=active.attackTicks=0;
        c.studioArm.release();im=blank(c);c.drawUnit(0);int firstFrame=hash(im);im=blank(c);c.drawUnit(0);ck(hash(im)==firstFrame,"First arm overlay matches cached draw without opaque border");
        im=blank(c);int[] selected={2,9,10,11,13,17,19};
        for(int i=0;i<selected.length;i++){
            int w=selected[i];c.combatWeapons.prepare(1<<w);var u=c.game.units[0];u.weapon=w;u.x=38+i%4*80;u.y=85+i/4*95;u.face=1;u.angle=45;u.slope=0;u.attackTicks=0;
            c.drawUnit(0);c.pcText("ID "+w,u.x-15,u.y+22);
        }
        save(im,output.resolve("native-held-in-game.png"));c.net.stop();c.stop();
        System.out.println("PASS UiWeaponNativeArtCheck scale="+scale+": "+checks+" checks");System.exit(0);
    }
}
