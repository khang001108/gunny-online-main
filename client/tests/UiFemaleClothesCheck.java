import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public class UiFemaleClothesCheck {
 static int checks;static Path output;
 static void ck(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static javax.microedition.lcdui.Image canvas(PhoneCanvas c){c.ox=c.oy=0;var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=im.getGraphics();return im;}
 static void save(PhoneCanvas c,javax.microedition.lcdui.Image im,String name)throws Exception{int w=im.getWidth(),h=im.getHeight();int[] pixels=new int[w*h];im.getRGB(pixels,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,pixels,0,w);javax.imageio.ImageIO.write(png,"png",output.resolve(name+"-"+c.s+".png").toFile());}
 static void legacy(PhoneCanvas c)throws Exception{var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeInt(784);out.writeInt(1234);out.writeBoolean(true);for(int i=0;i<130;i++)out.writeByte(i==7?4:0);for(int i=0;i<130;i++)out.writeShort(i==7?123:0);for(int i=0;i<6;i++)out.writeInt(20+i);QuestLocalPayout.write("gunny-economy780",bytes.toByteArray());c.economy.load();ck(c.economy.offlineRanks[7]==4&&c.economy.offlineProgress[7]==123,"Old 130 forge slots preserved");ck(c.economy.offlineRanks[180]==0&&c.economy.offlineMaterials[5]==25,"New forge slots initialized without shifting materials");}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  boolean asha=args.length>1&&args[1].contains("asha");if(asha){var jad=Common.class.getDeclaredField("jad");jad.setAccessible(true);((org.microemu.util.JadProperties)jad.get(common)).getMainAttributes().putValue("Gunny-Device-Profile","asha302");}
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
  common.initMIDlet(true);Thread.sleep(300);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  output=Path.of("client/build/female-clothes-review",args.length>1?args[1]:"after");Files.createDirectories(output);
  c.presentation.music=c.presentation.effects=false;c.presentation.boot=2;c.popup.opened=false;c.net.startupTried=true;c.net.logged=c.net.inBattle=c.net.busy=false;c.net.pending=c.net.operation="";c.hasProfile=true;c.entry.offline=true;c.quests.guide.close();c.openLobby();c.toastTicks=0;c.net.alive=false;c.playerName="Mia";c.gender=1;c.customLook=true;c.wornMask=125;c.equipped=0;for(int i=0;i<5;i++)c.look[i]=0;c.mode=0;c.loadLook();
  ck(c.lite==asha,"Correct device profile");legacy(c);c.shoppingMoney=99999;
  for(int id=10;id<GarmentCatalog.COUNT;id++){
   ck(!c.inventory.owns(2,id),"New garment starts unowned");int before=c.shoppingMoney;
   ck(c.inventory.buy(new int[7],id)&&c.inventory.owns(2,id)&&c.shoppingMoney==before-GarmentCatalog.PRICES[id],"Price, high ownership and purchase");
   c.inventory.buy(new int[7],id);ck(c.shoppingMoney==before-GarmentCatalog.PRICES[id],"Already owned garment is not charged twice");
   ck(c.load("look1_1_"+id).getWidth()/scale==(scale==1?19:27)*32,"Every new outfit has the full supported pose strip");
   ck(c.load("stand1_1_"+id)!=null&&c.load("cutin1_1_"+id)!=null&&c.bag.itemIcon(2,id)!=null,"Standing, POW and icon art packaged");
   ck(c.bag.itemName(2,id).equals(GarmentCatalog.NAMES[id]),"Shop and bag use requested native name");
  }
  c.look[0]=GarmentCatalog.COUNT-1;c.loadLook();c.economy.offlineRanks[ForgeRules.index(1,2,c.look[0])]=9;c.economy.save();c.saveSettings();
  int[] owned=c.inventory.offlineFemale.clone();Arrays.fill(c.inventory.offlineFemale,0);c.inventory.load();ck(Arrays.equals(owned,c.inventory.offlineFemale),"High female ownership bits survive reload");
  Arrays.fill(c.economy.offlineRanks,0);c.economy.load();ck(c.economy.offlineRanks[7]==4&&c.economy.offlineRanks[180]==9,"Old and extended forge slots survive reload");
  int[] reward=new int[12];reward[2]=1;reward[11]=1;c.quests.gifts.payout.prepare(reward);c.quests.local.legacyGift(reward);ck(c.quests.gifts.payout.recover(),"Quest reward recovers through old wallet offsets");
  ck(c.economy.offlineRanks[180]==9&&Arrays.equals(owned,c.inventory.offlineFemale),"Quest payout preserves extended wardrobe and forge records");
  c.shop.open();c.shop.kind=2;ck(c.shop.count()==GarmentCatalog.COUNT,"Female shop lists complete catalog");
  c.shop.page=2;c.shop.selected=12;c.shop.trial(12);var im=canvas(c);c.shop.draw();save(c,im,"female-shop");
  c.bag.open();c.bag.tab=1;c.bag.list();int found=0;for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==2&&c.bag.items[i]>=10)found++;ck(found==GarmentCatalog.COUNT-11,"All owned extended garments visible except worn item");
  c.bag.page=3;im=canvas(c);c.bag.draw();save(c,im,"female-bag");
  c.tooltip.draw(2,12,new int[]{153,84,24,24});save(c,im,"female-stats");
  c.mode=0;c.returnMode=0;c.cheatSelection=6;int progress=c.quests.local.book.unlockedWeapons();c.cheat();
  for(int w=0;w<WeaponCatalog.COUNT;w++)ck(!WeaponCatalog.valid(w)||c.inventory.owns(0,w),"Weapon unlock cheat includes every supported ID");ck(c.quests.local.book.unlockedWeapons()==progress,"Cheat never marks achievements earned");
  c.cheatSelection=1;c.cheat();for(int id=10;id<GarmentCatalog.COUNT;id++)ck(c.economy.offlineRanks[ForgeRules.index(1,2,id)]==15,"Full enhancement cheat includes new clothes");
  ck(c.economy.offlineRanks[139]==15,"Full enhancement supports new weapons too");c.mode=9;c.cheatSelection=6;im=canvas(c);c.drawCheats();save(c,im,"cheat-unlock");
  c.mode=0;c.training=true;c.equipped=12;c.wornMask=125;c.customLook=true;c.look[0]=12;c.loadLook();c.beginMatch(0);c.prepareBattleAssets();
  ck(c.game.units[0].clothBase==GarmentCatalog.BASE[12]&&c.game.units[0].forgeDefense>0,"Actual battle receives clothing base and enhanced stats");
  im=canvas(c);c.mode=1;c.drawBattle();save(c,im,"female-battle");
  c.net.logged=true;c.net.shopCap=c.net.equipmentCap=c.net.bagCap=c.net.expansionCap=true;
  try(var in=new DataInputStream(Files.newInputStream(Path.of("client/build/female-clothes-review/equipment.bin")))){c.inventory.read(in);ck(in.available()==0,"Actual server equipment packet consumed exactly");}
  ck(GarmentCatalog.owns(c.inventory.onlineFemale,50)&&c.economy.onlineRanks[180]==9,"Server sends high clothing ownership and exact forge slot");
  try(var in=new DataInputStream(Files.newInputStream(Path.of("client/build/female-clothes-review/cheat-online.bin")))){c.net.readProfile(in);c.shoppingMoney=in.readInt();c.experience=in.readInt();c.economy.read(in);ck(in.available()==0,"Actual online cheat response consumed exactly");}
  ck(c.economy.testCheats&&(c.owned&1048511)==1048511,"Online cheat returns persistent ownership and server permission");
  c.net.logged=false;c.mode=0;c.net.stop();c.stop();System.out.println("PASS UiFemaleClothesCheck scale="+scale+": "+checks+" checks");System.exit(0);
 }
}

