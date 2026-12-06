import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;

/** Verify the real MIDlet startup, original logo/fade and delayed Offline entry. */
public final class UiStartupIntroCheck {
 static int checks;
 static void ok(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;}
 static int pixels(PhoneCanvas c,String name)throws Exception{
  var image=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.paint(image.getGraphics());
  int[] rgb=new int[image.getWidth()*image.getHeight()];image.getRGB(rgb,0,image.getWidth(),0,0,image.getWidth(),image.getHeight());
  var png=new java.awt.image.BufferedImage(image.getWidth(),image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,image.getWidth(),image.getHeight(),rgb,0,image.getWidth());
  Path path=Path.of("client/build/intro-review",name+"-"+c.s+".png");Files.createDirectories(path.getParent());javax.imageio.ImageIO.write(png,"png",path.toFile());
  int visible=0;for(int color:rgb)if((color&0xffffff)!=0)visible++;return visible;
 }
 static void sequence(PhoneCanvas c,boolean music,boolean pointer)throws Exception{
  var p=c.presentation;c.net.startupTried=false;c.net.pending=c.net.operation="";c.entry.offline=false;c.hasProfile=false;c.popup.opened=false;
  p.askSound(false);ok(p.boot==0,"Fresh launch presents sound choice");p.music=music;
  if(pointer){c.popup.layout(GamePresentation.SOUND_TITLE,GamePresentation.SOUND_MESSAGE,GamePresentation.SOUND_CHOICES);int index=music?0:1,w=c.popup.buttonWidth(GamePresentation.SOUND_CHOICES[index]);p.pointer(c.popup.choiceX(2,index,w)+2,c.popup.choiceY(2,index)+2);}else p.key(10,0,true);
  ok(p.boot==1&&p.intro>0,"Confirming sound starts original intro");ok(p.music==music,"Intro preserves chosen audio state");
  c.net.startupLogin();ok(!c.net.startupTried,"Entry waits until intro completes");
  p.key('o',0,false);p.pointer(160,120);ok(p.boot==1&&!c.net.startupTried,"Intro input cannot enter login or skip reveal");
  p.intro=System.currentTimeMillis()-100;int visible=pixels(c,"logo-"+(music?"sound":"silent"));
  ok(p.logo!=null&&visible>1000,"Original packaged logo actually renders");ok(p.boot==1,"Logo stays visible before fade");
  p.intro=System.currentTimeMillis()-1600;int fading=pixels(c,"fade-"+(music?"sound":"silent"));ok(fading<visible,"Original fade progressively covers logo");
  p.intro=System.currentTimeMillis()-2200;pixels(c,"end");ok(p.boot==2,"Reveal completes after original duration");
  p.tick();ok(c.net.startupTried&&c.entry.offline&&c.mode==7,"Intro hands control to current Offline character entry");
  ok(!c.net.logged&&c.net.pending.length()==0&&c.net.operation.length()==0,"Startup never submits network login");
  int finished=p.boot;c.app.pauseApp();c.app.startApp();c.running=false;Thread.sleep(80);ok(p.boot==finished,"MIDlet resume does not replay startup intro");
  p.silence();
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);
  ok(c.presentation.boot==0,"Actual MIDlet launch starts with sound choice");c.net.alive=false;c.quests.guide.close();
  sequence(c,false,false);sequence(c,true,true);
  c.stop();System.out.println("PASS UiStartupIntroCheck scale="+scale+": "+checks+" checks");System.exit(0);
 }
}
