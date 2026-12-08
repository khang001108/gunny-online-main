import java.util.*;import javax.microedition.lcdui.Image;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;

/** Run the real startup and resume path under a bounded JVM heap, without PNG screenshots. */
public final class ColdStartMemoryCheck {
 static int checks;
 static void ok(boolean b,String message){if(!b)throw new AssertionError(message);checks++;}
 static long used(){System.gc();return Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory();}
 static void frame(PhoneCanvas c,Image screen){c.paint(screen.getGraphics());}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));long before=used();
  common.initMIDlet(true);Thread.sleep(120);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();ok(app.game!=null,"MIDlet must construct its actual canvas instead of showing startup OOM alert");var c=app.game;c.running=false;Thread.sleep(80);long cold=used();
  ok(c.s==scale,"Canonical installer matches handset viewport scale");ok(c.presentation.boot==0,"Real first screen is sound choice");ok(c.hudHealthFrame==null&&c.flightProjectile==null&&c.background==null,"Battle HUD and map are not decoded before first screen");for(int i=0;i<c.bullets.length;i++)ok(c.bullets[i]==null&&c.trailArt[i]==null,"Unrelated weapon fallback images remain unloaded");ok(c.creation==null,"Character artwork waits until after intro");
  var screen=Image.createImage(320*scale,240*scale);frame(c,screen);c.presentation.music=false;c.presentation.key(10,0,true);c.presentation.intro=System.currentTimeMillis()-100;frame(c,screen);ok(c.presentation.logo!=null,"Original intro logo renders under bounded heap");c.presentation.intro=System.currentTimeMillis()-2200;frame(c,screen);ok(c.presentation.boot==2&&c.presentation.logo==null,"Finished intro releases logo before next screen");c.presentation.tick();frame(c,screen);ok(c.mode==7&&c.creation!=null,"New player can reach real character screen");
  c.playerName="Heap Test";c.tutorialDone=true;c.quests.local.book.storySeen=Long.MAX_VALUE;c.quests.guide.close();c.enterCharacter();frame(c,screen);ok(c.hasProfile&&c.mode==0&&c.home.background!=null,"Character creation reaches rendered home");ok(c.quests.frame==null,"Home does not preload whole NPC/mission UI");int coins=c.coins,owned=c.owned,exp=c.experience;String name=c.playerName;long home=used();
  for(int i=0;i<20;i++){app.pauseApp();app.startApp();c.running=false;Thread.sleep(10);frame(c,screen);ok(app.game==c&&c.presentation.boot==2,"Resume reuses canvas and does not reload startup");}
  c.loadProfile();c.loadSettings();c.loadExperience();ok(c.playerName.equals(name)&&c.coins==coins&&c.owned==owned&&c.experience==exp,"Profile and wallets remain unchanged through resume");long after=used();ok(after-home<512*1024,"Repeated resumes do not retain another set of startup images");
  c.entry.connect();frame(c,screen);ok(c.mode==16&&c.net.form!=null,"Rendered network login is reachable with same heap");ok(!c.net.logged&&c.net.pending.length()==0,"Opening login does not submit credentials");
  String message=GunnyMIDlet.startupMessage(new OutOfMemoryError());ok(message.indexOf("RAM")>=0&&message.indexOf("màn hình")<0,"Low-memory error no longer blames screen profile");
  c.stop();System.out.println("PASS ColdStartMemoryCheck scale="+scale+": "+checks+" checks; JVM heap max="+Runtime.getRuntime().maxMemory()+" before="+before+" cold="+cold+" home="+home+" after-resume="+after);System.exit(0);
 }
}
