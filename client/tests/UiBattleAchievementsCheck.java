import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Actual A/touch modal routing, independent scope counts and post-upgrade RMS. */
public final class UiBattleAchievementsCheck {
 static int checks;
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static void screenshot(PhoneCanvas c,String name)throws Exception{
  var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.paint(im.getGraphics());int w=im.getWidth(),h=im.getHeight();int[] data=new int[w*h];im.getRGB(data,0,w,0,0,w,h);
  var image=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);image.setRGB(0,0,w,h,data,0,w);
  Path path=Path.of("D:/gunny/output/battle-achievements",name+"-"+c.s+".png");Files.createDirectories(path.getParent());javax.imageio.ImageIO.write(image,"png",path.toFile());
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
  var h=new Headless();var f=Headless.class.getDeclaredField("emulator");f.setAccessible(true);var common=(Common)f.get(h);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));common.initMIDlet(true);Thread.sleep(250);
  var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  c.net.alive=false;c.net.startupTried=true;c.net.logged=false;c.net.inBattle=false;c.net.pending=c.net.operation="";c.presentation.boot=2;c.presentation.music=false;c.entry.offline=true;c.popup.opened=false;c.tutorialDone=true;c.quests.guide.close();c.quests.local.book.storySeen=Long.MAX_VALUE;c.openLobby();
  int[] offline={12,23,34,45,56,67},online={101,202,303,404,505,606};System.arraycopy(offline,0,c.quests.local.book.combatTitles,0,6);ok(c.quests.local.save(),"RMS saves six offline counters");var restored=new OfflineQuests();ok(Arrays.equals(restored.book.combatTitles,offline),"Offline counters survive reopening storage");
  c.keyPressed('a');ok(c.battleAchievements.opened&&!c.quests.opened,"A opens combat achievements, not the quest list");ok(!c.battleAchievements.known&&c.net.pending.isEmpty(),"Offline view never sends network progress");screenshot(c,"offline");for(var icon:c.battleAchievements.icons)ok(icon.getWidth()==176*scale,"Title art uses full native width");ok(BattleAchievements.page(0)==0&&BattleAchievements.PAGE_COUNT==3,"Two titles per page, three pages");c.keyPressed(56);ok(c.battleAchievements.scroll>0,"Down scrolls the list");for(int i=0;i<6;i++)c.keyPressed(56);ok(c.battleAchievements.scroll==BattleAchievements.MAX_SCROLL,"Last title is reachable");
  c.keyPressed('c');ok(c.battleAchievements.opened&&!c.quests.opened,"Modal blocks quest shortcuts underneath");c.keyPressed('a');ok(!c.battleAchievements.opened,"A closes the popup");
  screenshot(c,"lobby");c.pointerPressed(100*scale,22*scale);ok(c.battleAchievements.opened,"Full renamed menu label is clickable");c.battleAchievements.close();
  c.net.logged=true;c.entry.offline=false;c.net.homeAfterLogin=c.net.choosingCharacter=false;c.battleAchievements.open();ok(c.net.pending.equals("battleachievements"),"Online view requests authoritative counts");
  var request=new DataInputStream(new ByteArrayInputStream(c.net.body("battleachievements")));ok(request.readInt()==OnlineClient.MAGIC&&request.readUTF().equals("battleachievements")&&request.available()==0,"Read request cannot submit title totals");
  var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeByte(1);for(int n:online)out.writeInt(n);c.battleAchievements.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));c.net.pending=c.net.operation="";
  ok(c.battleAchievements.known&&Arrays.equals(c.battleAchievements.online,online)&&Arrays.equals(c.quests.local.book.combatTitles,offline),"Online and offline counters remain independent");screenshot(c,"online");
  c.battleAchievements.close();c.net.logged=false;c.entry.offline=true;c.quests.local.playerLevel=70;c.quests.local.refresh();c.quests.openBoard();c.quests.category=0;c.quests.page=0;c.quests.load();ok(c.quests.total>80,"Level 70 exposes the expanded quest catalog");c.quests.page=(c.quests.total-1)/8;c.quests.load();ok(c.quests.count>0,"The final quest page remains reachable");screenshot(c,"level-quests");
  c.net.stop();c.stop();System.out.println("PASS UiBattleAchievementsCheck: "+checks+" checks at scale "+scale);System.exit(0);
 }
}
