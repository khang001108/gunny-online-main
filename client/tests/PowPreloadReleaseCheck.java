import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import javax.microedition.lcdui.Image;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Run against shipped JAR classes, with only this test on the test classpath. */
public final class PowPreloadReleaseCheck {
 static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
 static int[] pixels(Image im){int[] p=new int[im.getWidth()*im.getHeight()];im.getRGB(p,0,im.getWidth(),0,0,im.getWidth(),im.getHeight());return p;}
 static void dialogue()throws Exception{
  int group=-1,count=0;int[] rows=new int[42];boolean[] seen=new boolean[42];
  Pattern source=Pattern.compile("CONTEXT\\[(\\d+)\\]"),line=Pattern.compile("^\\d+\\.\\s+(.+)$");
  for(String text:Files.readAllLines(Path.of("docs/cau-thoai.txt"))){
   Matcher m=source.matcher(text);
   if(m.find()){group=Integer.parseInt(m.group(1));seen[group]=true;continue;}
   if(text.startsWith("["))group=-1;
   m=line.matcher(text);if(group>=0&&m.matches()){
    check(BotDialogue.CONTEXT[group][rows[group]++].equals(m.group(1)),"Shipped bot dialogue must match TXT");count++;
   }
  }
  check(count==165,"All 165 bot lines are present");
  for(int i=0;i<42;i++)check(seen[i]&&rows[i]==BotDialogue.CONTEXT[i].length,"All 42 groups are present");
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});System.setProperty("java.awt.headless","true");
  check(PhoneCanvas.class.getProtectionDomain().getCodeSource().getLocation().getPath().endsWith(".jar"),"Test must execute shipped JAR classes");
  int width=Integer.parseInt(args[0]),height=Integer.parseInt(args[1]);
  var h=new Headless();var f=Headless.class.getDeclaredField("emulator");f.setAccessible(true);var common=(Common)f.get(h);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var d=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();d.setDisplayRectangle(new Rectangle(0,0,width,height));d.setDisplayPaintable(new Rectangle(0,0,width,height));common.initMIDlet(true);Thread.sleep(200);
  var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;c.net.stop();Thread.sleep(100);
  synchronized(c){
   c.popup.dismiss();c.presentation.boot=2;c.presentation.music=false;c.presentation.effects=true;c.tutorialDone=true;
   c.entry.offline=true;c.hasProfile=true;c.net.startupTried=true;c.quests.guide.close();c.quests.opened=false;
   c.training=true;c.owned=(1<<20)-1;c.wornMask=3;c.equipped=19;c.beginMatch(0);c.prepareBattleAssets();c.mode=1;c.game.active=0;
   var cached=c.powPortraits.images[0];check(cached!=null,"Portrait is prepared before battle input");
   check(Arrays.equals(pixels(cached),pixels(c.createPowPortrait(0))),"Preload preserves original RGBA pixels");
   int loads=c.powPortraits.loads;c.startPowCutin();check(c.powCutin==cached,"First POW reuses Loading portrait");c.startPowCutin();
   check(c.powPortraits.loads==loads,"Repeated POW does not reload portrait assets");
   c.gender=1-c.gender;var changed=c.powPortraits.get(0);check(changed!=cached,"Appearance changes invalidate cache");
   check(Arrays.equals(pixels(changed),pixels(c.createPowPortrait(0))),"Changed appearance retains original pixels");
   c.net.inBattle=true;c.net.sex[0]=0;c.net.skin[0]=0;c.net.wornMasks[0]=3;
   check(Arrays.equals(pixels(c.powPortraits.get(0)),pixels(c.createPowPortrait(0))),"Online portrait uses authoritative appearance");c.net.inBattle=false;
   c.releaseBattleArt();for(Image image:c.powPortraits.images)check(image==null,"Leaving battle releases cached portraits");c.mode=0;
   dialogue();
  }
  System.out.println("PASS shipped JAR "+width+"x"+height+": preloaded POW, exact pixels, appearance refresh, cache release, 165 dialogue lines");System.exit(0);
 }
}
