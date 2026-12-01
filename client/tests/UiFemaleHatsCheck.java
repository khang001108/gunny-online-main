import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public class UiFemaleHatsCheck {
 static int checks;static Path output;
 static void ck(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static javax.microedition.lcdui.Image canvas(PhoneCanvas c){c.ox=c.oy=0;var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=im.getGraphics();return im;}
 static void save(PhoneCanvas c,javax.microedition.lcdui.Image im,String name)throws Exception{int w=im.getWidth(),h=im.getHeight();int[] pixels=new int[w*h];im.getRGB(pixels,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,pixels,0,w);javax.imageio.ImageIO.write(png,"png",output.resolve(name+"-"+c.s+".png").toFile());}
 static void legacy(PhoneCanvas c)throws Exception{
  var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);for(int i=0;i<12;i++)out.writeShort(1);out.writeInt(5000);out.writeByte(125);out.writeInt(ShopInventory.CLOTH_MARK);out.writeInt(0);out.writeInt(1<<18);QuestLocalPayout.write("gunny-wardrobe",bytes.toByteArray());c.inventory.load();ck(GarmentCatalog.owns(c.inventory.offlineFemale,50)&&!HatCatalog.owns(c.inventory.offlineHats,36),"Old HF54 wardrobe preserves high cloth bits, new hats empty");
  bytes.reset();out=new DataOutputStream(bytes);out.writeInt(784);out.writeInt(1234);out.writeBoolean(true);for(int i=0;i<130;i++)out.writeByte(i==7?4:0);for(int i=0;i<130;i++)out.writeShort(i==7?123:0);for(int i=0;i<6;i++)out.writeInt(20+i);out.writeInt(EconomyInventory.LEGACY_FORGE_MARK);for(int i=130;i<181;i++)out.writeByte(i==180?9:0);for(int i=130;i<181;i++)out.writeShort(i==180?35:0);QuestLocalPayout.write("gunny-economy780",bytes.toByteArray());c.economy.load();ck(c.economy.offlineRanks[7]==4&&c.economy.offlineRanks[180]==9&&c.economy.offlineProgress[180]==35&&c.economy.offlineRanks[207]==0,"Old HF54 forge slots and material offsets preserved");ck(c.economy.offlineMaterials[5]==25,"Materials preserved");
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  boolean asha=args.length>1&&args[1].contains("asha");if(asha){var jad=Common.class.getDeclaredField("jad");jad.setAccessible(true);((org.microemu.util.JadProperties)jad.get(common)).getMainAttributes().putValue("Gunny-Device-Profile","asha302");}
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
  common.initMIDlet(true);Thread.sleep(300);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  output=Path.of("client/build/female-hats-review",args.length>1?args[1]:"after");Files.createDirectories(output);
  c.presentation.music=c.presentation.effects=false;c.presentation.boot=2;c.popup.opened=false;c.net.startupTried=true;c.net.logged=c.net.inBattle=c.net.busy=false;c.net.pending=c.net.operation="";c.hasProfile=true;c.entry.offline=true;c.quests.guide.close();c.openLobby();c.toastTicks=0;c.net.alive=false;c.playerName="Mia";c.gender=1;c.customLook=true;c.wornMask=125;c.equipped=0;for(int i=0;i<5;i++)c.look[i]=0;c.mode=0;c.loadLook();
  ck(c.lite==asha,"Correct device profile");legacy(c);c.shoppingMoney=99999;
  for(int id=10;id<HatCatalog.COUNT;id++){
   ck(!c.inventory.owns(3,id),"New hat starts unowned");int before=c.shoppingMoney;
   ck(c.inventory.buy(new int[7],-1,id)&&c.inventory.owns(3,id)&&c.shoppingMoney==before-HatCatalog.PRICES[id],"Price/high ownership/purchase");c.inventory.buy(new int[7],-1,id);ck(c.shoppingMoney==before-HatCatalog.PRICES[id],"Retry no double charge");
   ck(c.load("look1_2_"+id).getWidth()/scale==(scale==1?19:27)*32,"Complete head pose strip");ck(c.load("stand1_2_"+id)!=null&&c.load("cutin1_2_"+id)!=null&&c.bag.itemIcon(3,id)!=null,"Stand/POW/icon packaged");ck(c.bag.itemName(3,id).equals(HatCatalog.NAMES[id]),"Native requested name");
  }
  c.look[0]=50;c.look[1]=36;c.loadLook();c.economy.offlineRanks[207]=12;c.economy.save();c.saveSettings();int[] owned=c.inventory.offlineHats.clone();Arrays.fill(c.inventory.offlineHats,0);c.inventory.load();Arrays.fill(c.economy.offlineRanks,0);c.economy.load();ck(Arrays.equals(owned,c.inventory.offlineHats)&&c.economy.offlineRanks[207]==12&&c.economy.offlineRanks[180]==9,"Head/cloth ranks and ownership survive reload");
  int[] reward=new int[12];reward[2]=1;reward[11]=1;c.quests.gifts.payout.prepare(reward);c.quests.local.legacyGift(reward);ck(c.quests.gifts.payout.recover(),"Quest reward recovery");ck(c.economy.offlineRanks[207]==12&&c.economy.offlineRanks[180]==9&&Arrays.equals(owned,c.inventory.offlineHats)&&GarmentCatalog.owns(c.inventory.offlineFemale,50),"Quest reward preserves expanded wardrobe and forge");
  c.shop.open();c.shop.kind=3;ck(c.shop.count()==37,"Shop female head count");c.shop.page=2;c.shop.selected=12;c.shop.trial(12);var im=canvas(c);c.shop.draw();save(c,im,"female-hats-shop");
  c.shop.kind=2;c.shop.trial(12);c.shop.kind=3;c.shop.trial(12);c.shop.rebuildCart();ck(c.shop.extraCloth==12&&c.shop.extraHat<0&&c.shop.cart[3]==0,"Mixed trial cart handles owned hat and new cloth independently");
  c.bag.open();c.bag.tab=1;c.bag.list();int found=0;for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==3&&c.bag.items[i]>=10)found++;ck(found==26,"Every owned hat visible except worn head");c.bag.page=2;im=canvas(c);c.bag.draw();save(c,im,"female-hats-bag");c.tooltip.draw(3,12,new int[]{153,84,24,24});save(c,im,"female-hats-stats");
  c.mode=0;c.training=true;c.equipped=0;c.wornMask=125;c.customLook=true;c.look[0]=50;c.look[1]=36;c.loadLook();c.beginMatch(0);c.prepareBattleAssets();ck(c.game.units[0].hatDefense==HatCatalog.DEFENSE[36]&&c.game.units[0].clothBase==GarmentCatalog.BASE[50],"Actual battle receives both hat and cloth bases");im=canvas(c);c.mode=1;c.drawBattle();save(c,im,"female-hats-battle");
  c.net.logged=true;c.net.shopCap=c.net.equipmentCap=c.net.bagCap=c.net.expansionCap=true;
  try(var in=new DataInputStream(Files.newInputStream(Path.of("client/build/female-hats-review/equipment.bin")))){c.inventory.read(in);ck(in.available()==0,"Actual server wire consumed exactly");}ck(HatCatalog.owns(c.inventory.onlineHats,36)&&GarmentCatalog.owns(c.inventory.onlineFemale,50)&&c.economy.onlineRanks[207]==12&&c.economy.onlineRanks[180]==9,"Server head/cloth ownership and forge synchronized");
  c.net.logged=false;c.mode=0;c.net.stop();c.stop();System.out.println("PASS UiFemaleHatsCheck scale="+scale+": "+checks+" checks");System.exit(0);
 }
}
