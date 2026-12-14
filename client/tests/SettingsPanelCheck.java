import java.nio.file.*;import java.util.*;import javax.microedition.lcdui.Image;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public final class SettingsPanelCheck {
 static void ok(boolean v,String text){if(!v)throw new AssertionError(text);}
 static void picture(PhoneCanvas c,String name,int width,int height)throws Exception{
  Image im=Image.createImage(width,height);c.paint(im.getGraphics());int[] rgb=new int[width*height];im.getRGB(rgb,0,width,0,0,width,height);
  var png=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);png.setRGB(0,0,width,height,rgb,0,width);
  var p=Path.of("client/build/settings-review",width+"x"+height+"-"+name+".png");Files.createDirectories(p.getParent());javax.imageio.ImageIO.write(png,"png",p.toFile());
 }
 public static void main(String[] a)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});System.setProperty("java.awt.headless","true");int w=Integer.parseInt(a[0]),h=Integer.parseInt(a[1]);
  var head=new Headless();var f=Headless.class.getDeclaredField("emulator");f.setAccessible(true);var common=(Common)f.get(head);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,w,h));display.setDisplayPaintable(new Rectangle(0,0,w,h));common.initMIDlet(true);Thread.sleep(200);
  var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;c.net.stop();Thread.sleep(80);
  synchronized(c){c.presentation.boot=2;c.hasProfile=true;c.entry.offline=true;c.mode=0;c.tutorialDone=true;c.quests.guide.close();c.popup.dismiss();
   var p=c.presentation;int original=p.masterVolume;int oldMusic=p.musicVolume,oldSfx=p.sfxVolume;boolean oldMaster=p.masterAudio,oldSfxEnabled=p.sfx;p.settings=true;picture(c,"features",w,h);
   var ui=p.controls;ui.key('2',0,false);picture(c,"audio",w,h);ok(ui.tab==1,"Two source-style tabs");
   ui.focus=1;ui.key(0,1,false);ok(p.masterVolume==original-5,"Keyboard changes volume");
   ui.point(ui.x()+32+62,ui.body()+37);ok(p.masterVolume==50,"Pointer places volume thumb");ui.move(ui.x()+200);ok(p.masterVolume==100,"Drag clamps to max");ui.release();
   ui.point(ui.x()+32+62,ui.body()+106);ok(p.sfxVolume==50,"Sound effect slider is active");ui.release();ui.focus=4;ui.activate();ok(p.sfx!=oldSfxEnabled,"Sound effect toggle");ui.focus=1;ui.change(50);ok(p.effectiveSfx()==(p.masterAudio&&p.sfx?25:0),"Master scales SFX");
   boolean oldVibration=p.vibration,oldExplosion=p.explosionEffects;int oldIntensity=p.vibrationLevel;
   ui.focus=3;ui.key(0,8,false);ok(ui.focus==4,"Navigate to sound effects");
   ui.focus=6;ui.activate();ok(p.vibration!=oldVibration,"Vibration checkbox");ui.focus=7;ui.change(45);ok(p.vibrationLevel==45,"Vibration intensity");
   ui.key('1',0,false);ui.focus=1;ui.activate();ok(p.explosionEffects!=oldExplosion,"Explosion checkbox");
   ui.finish(false);ok(p.masterVolume==original&&p.masterAudio==oldMaster&&p.musicVolume==oldMusic&&p.sfxVolume==oldSfx&&p.sfx==oldSfxEnabled&&!p.settings&&p.vibration==oldVibration&&p.explosionEffects==oldExplosion&&p.vibrationLevel==oldIntensity,"Cancel restores settings");
   p.settings=true;ui.begin();ui.focus=3;ui.change(25);ok(p.effects&&p.effectsLevel==25&&!p.trailVisible(1)&&p.trailVisible(0),"Effects slider controls cosmetic density only");ui.focus=1;ui.activate();ui.key('2',0,false);ui.focus=1;ui.change(55);ui.focus=5;ui.change(40);ui.focus=7;ui.change(35);ui.finish(true);
   var loaded=new GamePresentation(c);ok(loaded.effectsLevel==25&&loaded.effects&&loaded.explosionEffects!=oldExplosion&&loaded.vibrationLevel==35&&loaded.masterVolume==55&&loaded.sfxVolume==40,"New settings persist");p.setEffectsLevel(100);for(int i=0;i<10;i++)ok(p.trailVisible(i),"Default keeps every original trail");
  }
  System.out.println("PASS SettingsPanelCheck "+w+"x"+h+": source UI, two tabs, keyboard/drag sliders, Cancel and persistence");System.exit(0);
 }
}
