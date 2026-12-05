import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public final class ForgeWorkshopUiCheck {
 static int checks;static void ok(boolean v,String why){if(!v)throw new AssertionError(why);checks++;}
 static void shot(PhoneCanvas c,String name)throws Exception{
  int w=320*c.s,h=(c.wideLayout==null?240:180)*c.s;var im=javax.microedition.lcdui.Image.createImage(w,h);c.paint(im.getGraphics());int[] rgb=new int[w*h];im.getRGB(rgb,0,w,0,0,w,h);
  var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,rgb,0,w);Path p=Path.of("D:/gunny/output/forge-workshop",name+"-"+w+"x"+h+".png");Files.createDirectories(p.getParent());javax.imageio.ImageIO.write(png,"png",p.toFile());
 }
 static void yes(PhoneCanvas c){ok(c.popup.opened&&c.popup.action==ForgeWorkshop.CONFIRM,"Confirmation shown");c.popup.selected=1;c.popup.choose();}
 static DataInputStream packet(PhoneCanvas c,String op)throws Exception{var in=new DataInputStream(new ByteArrayInputStream(c.net.body(op)));in.readInt();ok(in.readUTF().equals(op),"Wire operation");return in;}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});System.setProperty("java.awt.headless","true");int profile=Integer.parseInt(args[0]),scale=profile==1?1:2,height=profile==3?360:240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));common.initMIDlet(true);Thread.sleep(250);
  var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(150);c.net.stop();c.net.logged=false;c.net.busy=false;c.net.operation=c.net.pending="";
  c.entry.offline=true;c.presentation.boot=2;c.presentation.music=false;c.presentation.showFps=false;c.tutorialDone=true;c.quests.guide.close();c.popup.dismiss();c.openLobby();c.gender=0;c.owned=3;c.economy.offlineStones=100;c.shoppingMoney=5000;c.coins=100000;c.economy.supplies.local[0]=10;
  ok(c.s==scale&&(c.wideLayout!=null)==(profile==3),"Correct native profile");
  c.forge.open();
  ok(c.forge.compact()==(profile==3),"Native layout selection");
  c.keyPressed('0');c.keyReleased('0');ok(c.forge.tabsFocused,"Canvas routes zero key to sidebar");c.forge.key(0,8,false);c.forge.key(10,0,true);ok(c.forge.tab==1&&!c.forge.tabsFocused,"Keyboard sidebar selects fusion");
  c.forge.pointer(18,c.forge.workshop.tabY(2)+18);ok(c.forge.tab==2,"Visible sidebar touch opens transfer");c.forge.pointer(18,c.forge.workshop.tabY(0)+18);ok(c.forge.tab==0,"Visible sidebar touch opens strengthening");
  c.economy.offlineMaterials[4]=2;c.economy.offlineMaterials[5]=2;c.forge.refresh();c.forge.key(10,0,true);c.forge.key(10,0,true);ok(c.forge.step==2,"Existing equipment/stone workflow");
  c.forge.pointer(45,c.forge.workY(157)+5);ok(c.forge.lucky,"Shifted luck control hitbox");c.forge.pointer(45,c.forge.workY(173)+5);ok(c.forge.protect,"Shifted protection control hitbox");c.forge.lucky=c.forge.protect=false;c.forge.step=0;c.forge.focus=0;
  int[] emptyCell=null;Set<Integer> workThemes=new HashSet<>(),bagThemes=new HashSet<>();for(int tab=0;tab<3;tab++){
   c.forge.changeTab(tab);int w=320*c.s,h=(profile==3?180:240)*c.s;var render=javax.microedition.lcdui.Image.createImage(w,h);c.paint(render.getGraphics());
   int[] patch=new int[15*c.s*15*c.s];render.getRGB(patch,0,15*c.s,159*c.s,(c.forge.gridY()+109)*c.s,15*c.s,15*c.s);if(emptyCell==null)emptyCell=patch;else ok(Arrays.equals(emptyCell,patch),"Slot artwork stays identical across themed pages");
   int[] pixel=new int[1];render.getRGB(pixel,0,1,40*c.s,(c.forge.compact()?35:65)*c.s,1,1);workThemes.add(pixel[0]);render.getRGB(pixel,0,1,285*c.s,(c.forge.compact()?42:80)*c.s,1,1);bagThemes.add(pixel[0]);
  }
  ok(workThemes.size()==3&&bagThemes.size()==3,"All three functions have their own backgrounds in both work and inventory panels");
  c.forge.changeTab(0);shot(c,"strengthen");c.forge.key('*',0,false);ok(c.forge.tab==1,"Star opens fusion");shot(c,"fusion");var f=c.forge.workshop;
  f.quantity=3;f.confirm();shot(c,"fusion-confirm");yes(c);ok(c.economy.offlineStones==88&&c.economy.material(1)==3,"Offline 4-to-1 consumes and grants");c.popup.dismiss();
  var saved=new EconomyInventory(c);saved.load();ok(saved.offlineStones==88&&saved.offlineMaterials[0]==3&&saved.supplies.local[0]==7,"Fusion survives RMS reload");
  f.grade=4;f.confirm();ok(c.popup.opened&&c.popup.action!=ForgeWorkshop.CONFIRM,"Insufficient stone popup");c.popup.dismiss();f.grade=1;
  c.forge.key('*',0,false);ok(c.forge.tab==2,"Next forge page");c.economy.offlineRanks[0]=12;c.economy.offlineProgress[0]=25;c.economy.offlineRanks[1]=2;c.economy.offlineProgress[1]=10;
  f.refresh();int sourceIndex=-1;for(int i=0;i<f.count;i++)if(f.kinds[i]==0&&f.items[i]==0)sourceIndex=i;ok(sourceIndex>=0,"Source list contains owned forged weapon");f.selection=sourceIndex;f.pick();f.refresh();
  int targetIndex=-1;for(int i=0;i<f.count;i++)if(f.items[i]==1&&f.kinds[i]==0)targetIndex=i;ok(targetIndex>=0,"Destination contains lower-ranked same kind");f.selection=targetIndex;f.pick();shot(c,"transfer");f.confirm();shot(c,"transfer-confirm");yes(c);
  ok(c.economy.offlineRanks[0]==1&&c.economy.offlineRanks[1]==12&&c.economy.offlineProgress[1]==0&&c.coins==57000,"Offline transfer exact state");c.popup.dismiss();saved=new EconomyInventory(c);saved.load();ok(saved.offlineRanks[0]==1&&saved.offlineRanks[1]==12&&saved.offlineProgress[1]==0,"Transferred state persists");ok(c.shoppingMoney==5000&&c.owned==3,"Ownership and wallet stay intact");
  c.forge.changeTab(1);shot(c,"fusion-touch");
  int y=c.forge.gridY()+12;int px=218*c.s,py=y*c.s;
  if(c.wideLayout!=null){ok(c.wideLayout.pointerX(px,py)==px&&c.wideLayout.pointerY(px,py)==py,"Native wide touch coordinates");}
  c.forge.pointer(218,y);ok(f.grade==3,"Touch chooses third stone grade");
  c.net.exchangeGrade=4;c.net.exchangeQuantity=1000;c.net.exchangeCharm=2;c.net.forgeQuote=c.economy.supplies.quote();c.net.forgeExchangeKey="fusion-wire";var in=packet(c,"fusepc");ok(in.readUnsignedByte()==4&&in.readUnsignedShort()==1000&&in.readUnsignedByte()==2&&in.readUTF().equals(c.net.forgeQuote)&&in.readUTF().equals("fusion-wire")&&in.available()==0,"Fusion wire payload");
  c.net.exchangeKind=6;c.net.exchangeSource=29;c.net.exchangeTarget=0;c.net.exchangeRank=15;c.net.exchangeProgress=0;c.net.exchangeTargetRank=2;c.net.exchangeTargetProgress=31;c.net.forgeExchangeKey="transfer-wire";in=packet(c,"transferpc");ok(in.readUnsignedByte()==0&&in.readUnsignedByte()==6&&in.readUnsignedByte()==29&&in.readUnsignedByte()==0&&in.readUnsignedByte()==15&&in.readUnsignedShort()==0&&in.readUnsignedByte()==2&&in.readUnsignedShort()==31&&in.readUTF().equals("transfer-wire")&&in.available()==0,"Transfer wire payload and no trailing bytes");
  f.grade=3;f.charm=0;f.quantity=1;c.economy.offlineMaterials[1]=8;c.economy.offlineMaterials[2]=0;c.economy.supplies.settings[2]=0;int coins=c.coins,ngung=c.economy.supplies.local[0];c.economy.fuseStones(3,1,0);ok(c.economy.offlineMaterials[1]==6&&c.economy.offlineMaterials[2]==0&&c.coins==coins-1000&&c.economy.supplies.local[0]==ngung-1,"Failed offline fusion consumes exactly two stones and all mandatory costs");c.economy.supplies.settings[2]=7500;c.economy.supplies.save();
  byte[] pending=ForgeLocal.state(c);int committedCoins=c.coins,committedStones=c.economy.offlineStones;QuestLocalPayout.write(ForgeLocal.JOURNAL,pending);byte[] broken=QuestLocalPayout.read("gunny-v2");QuestLocalPayout.put(broken,4,0);QuestLocalPayout.write("gunny-v2",broken);ForgeLocal.recover();c.loadSettings();c.economy.load();c.economy.supplies.load();ok(c.coins==committedCoins&&c.economy.offlineStones==committedStones&&!OfflineReset.exists(ForgeLocal.JOURNAL),"Interrupted offline transaction replays complete state exactly once");
  c.forge.changeTab(0);ok(c.forge.tab==0,"Existing strengthen page remains accessible");c.forge.step=0;c.forge.focus=0;c.forge.info=true;shot(c,"strengthen-info");if(profile==3)ok(c.tooltip.lastBox[1]+c.tooltip.lastBox[3]<=180,"Forge tooltip fits native 640x360 height");c.forge.info=false;c.stop();System.out.println("PASS ForgeWorkshopUiCheck profile="+profile+": "+checks+" checks");System.exit(0);
 }
}
