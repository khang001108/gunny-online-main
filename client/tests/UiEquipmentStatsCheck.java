import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
/** Validate shipped client calculations and real server snapshot decoding at both handset scales. */
public final class UiEquipmentStatsCheck {
 static int checks;static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static void picture(PhoneCanvas c,int kind,int item,String name)throws Exception{
  var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=im.getGraphics();c.ox=c.oy=0;c.bag.draw();c.tooltip.draw(kind,item,new int[]{153,84,24,24});
  int w=im.getWidth(),h=im.getHeight();int[] rgb=new int[w*h];im.getRGB(rgb,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,rgb,0,w);javax.imageio.ImageIO.write(png,"png",Path.of("D:/gunny/output/equipment-stats",name+"-"+c.s+".png").toFile());
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));common.initMIDlet(true);Thread.sleep(200);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  c.net.alive=false;c.net.startupTried=true;c.net.logged=c.net.inBattle=false;c.net.pending=c.net.operation="";c.presentation.boot=2;c.presentation.music=c.presentation.effects=false;c.entry.offline=true;c.offlineTest=true;c.tutorialDone=true;c.popup.opened=false;c.quests.guide.close();c.quests.local.book.storySeen=Long.MAX_VALUE;c.economy.load();c.inventory.load();c.bag.load();
  for(int sex=0;sex<2;sex++){
   c.gender=sex;c.customLook=true;c.wornMask=129;c.equipped=0;c.look[5]=14;c.mode=8;c.bag.open();c.bag.tab=1;c.bag.list();
   int[] g=ForgeRules.gear(c.wornMask,c.equipped,c.economy.bonuses(),sex,c.look[0],c.look[1],c.look[4]);ok(g[0]==ItemRules.attack(0,0)+5&&g[1]==ItemRules.DEFENSE[0]+5&&g[2]==ItemRules.LUCK[0]+5,"face grants 5/5/5 even with weapon zero");
   picture(c,7,14,"face-"+sex);
   for(int skin:new int[]{1,10}){c.skin=skin;c.wornMask=3;c.customLook=false;g=ForgeRules.gear(3,0,c.economy.bonuses(),sex,c.look[0],c.look[1],c.look[4]);int expected=skin==1?12:10;ok(g[0]==ItemRules.attack(0,0)+expected&&g[1]==ItemRules.DEFENSE[0]+expected&&g[2]==ItemRules.LUCK[0]+expected,"bag uses exact costume price tier");picture(c,1,skin,"suit-"+sex+"-"+skin);}
  }
  c.net.inBattle=true;c.net.roomKind=0;c.net.phase=1;c.net.asyncTurns=c.net.actorsCap=c.net.expansionCap=c.net.equipmentCap=true;c.net.itemsCap=false;c.mode=14;
  for(int sex=0;sex<2;sex++)for(int variant=0;variant<4;variant++){
   try(var in=new DataInputStream(Files.newInputStream(Path.of("D:/gunny/output/equipment-stats/snapshot-"+sex+"-"+variant+".bin")))){
    c.net.count=c.game.unitCount=in.readInt();int[][] expected=new int[c.net.count][6];
    for(int i=0;i<c.net.count;i++){c.net.sex[i]=in.readInt();c.net.skin[i]=in.readInt();c.net.wornMasks[i]=in.readInt();for(int k=0;k<6;k++)c.net.look[i][k]=in.readInt();for(int k=0;k<6;k++)expected[i][k]=in.readInt();}
    c.net.readSnapshot(in);ok(in.available()==0,"actual server packet fully consumed");
    for(int i=0;i<c.net.count;i++){var u=c.game.units[i];int[] actual={u.attackBonus,u.defense,u.luck,u.maxHp,u.maxEnergy,u.wingHp};ok(Arrays.equals(actual,expected[i]),"client battle matches authoritative server including wings");ItemRules.stats(u,c.net.wornMasks[i]);actual=new int[]{u.attackBonus,u.defense,u.luck,u.maxHp,u.maxEnergy,u.wingHp};ok(Arrays.equals(actual,expected[i]),"prediction recomputes the same stats after snapshot");}
   }
  }
  ok(GameRelease.EPOCH==79,"shipped new release");c.stop();System.out.println("PASS UiEquipmentStatsCheck: "+checks+" checks at scale "+scale);System.exit(0);
 }
}
