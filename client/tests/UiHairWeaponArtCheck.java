import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public class UiHairWeaponArtCheck {
 static int checks;static Path output;
 static void ck(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static javax.microedition.lcdui.Image canvas(PhoneCanvas c){c.ox=c.oy=0;var im=javax.microedition.lcdui.Image.createImage(320*c.s,240*c.s);c.g=im.getGraphics();return im;}
 static void save(PhoneCanvas c,javax.microedition.lcdui.Image im,String name)throws Exception{int w=im.getWidth(),h=im.getHeight();int[] pixels=new int[w*h];im.getRGB(pixels,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,pixels,0,w);javax.imageio.ImageIO.write(png,"png",output.resolve(name+"-"+c.s+".png").toFile());}
 static void legacy(PhoneCanvas c)throws Exception{
  var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);for(int i=0;i<12;i++)out.writeShort(i==1?129:i==4?7:i==5?193:1);out.writeInt(5000);out.writeByte(125);out.writeInt(ShopInventory.CLOTH_MARK);out.writeInt(0);out.writeInt(1<<18);out.writeInt(ShopInventory.HAT_MARK);out.writeInt(0);out.writeInt(1<<4);out.writeInt(ShopInventory.GLASS_MARK);out.writeInt(1<<31);out.writeInt(ShopInventory.MALE_MARK);out.writeInt(0);out.writeInt(1<<19);out.writeInt(ShopInventory.MALE_HAT_MARK);out.writeInt(0);out.writeInt(1<<4);out.writeInt(ShopInventory.MALE_GLASS_MARK);out.writeInt(1<<29);out.writeInt(ShopInventory.HAIR_MARK);out.writeInt(1<<31);QuestLocalPayout.write("gunny-wardrobe",bytes.toByteArray());c.inventory.load();ck(c.inventory.owns(5,1)&&c.inventory.owns(5,2)&&c.inventory.owns(4,31)&&c.inventory.owns(6,29)&&!MaleEyesCatalog.owns(c.inventory.offlineEyes,30),"HF60 keeps legacy expressions and all other categories");
  bytes.reset();out=new DataOutputStream(bytes);out.writeInt(784);out.writeInt(1234);out.writeBoolean(true);for(int i=0;i<130;i++)out.writeByte(i==67?6:0);for(int i=0;i<130;i++)out.writeShort(0);for(int i=0;i<6;i++)out.writeInt(20+i);out.writeInt(EconomyInventory.MALE_HAIR_FORGE_MARK);out.writeShort(211);for(int i=130;i<341;i++)out.writeByte(i==271?9:i==298?12:i==318?11:0);for(int i=130;i<341;i++)out.writeShort(i==318?35:0);QuestLocalPayout.write("gunny-economy780",bytes.toByteArray());c.economy.load();ck(c.economy.offlineRanks[67]==6&&c.economy.offlineRanks[271]==9&&c.economy.offlineRanks[298]==12&&c.economy.offlineRanks[318]==11&&c.economy.offlineRanks[361]==0,"HF60 ranks preserved, new expression indices unenhanced");ck(c.economy.offlineMaterials[5]==25,"Original material offsets stable");
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  boolean asha=args.length>1&&args[1].contains("asha");if(asha){var jad=Common.class.getDeclaredField("jad");jad.setAccessible(true);((org.microemu.util.JadProperties)jad.get(common)).getMainAttributes().putValue("Gunny-Device-Profile","asha302");}
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));
  common.initMIDlet(true);Thread.sleep(300);var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  output=Path.of("client/build/art-fix-review",args.length>1?args[1]:"after");Files.createDirectories(output);
  c.presentation.music=c.presentation.effects=false;c.presentation.boot=2;c.popup.opened=false;c.net.startupTried=true;c.net.logged=c.net.inBattle=c.net.busy=false;c.net.pending=c.net.operation="";c.hasProfile=true;c.entry.offline=true;c.quests.guide.close();c.openLobby();c.toastTicks=0;c.net.alive=false;c.playerName="Kenji";c.gender=0;c.customLook=true;c.wornMask=125;c.equipped=0;for(int i=0;i<5;i++)c.look[i]=0;c.mode=0;c.loadLook();
  ck(c.lite==asha,"Correct handset profile");int poses=asha?9:scale==1?19:27;
  for(int sex=0;sex<2;sex++){
   c.gender=sex;c.wornMask=17;c.customLook=true;c.skin=0;
   for(int item=0;item<GarmentCatalog.count(sex,4);item++){
    if(item<10)c.inventory.offline[sex*6+3]|=1<<item;else FemaleHairCatalog.grantHair(sex,c.inventory.offlineHair,c.inventory.offlineFemaleHair,item);
    c.look[2]=item;c.loadLook();var hair=c.lookLayers[2];ck(hair!=null&&hair.getWidth()==48*scale*poses&&hair.getHeight()==48*scale,"Every full hair has complete padded pose strip");ck(c.load("look"+sex+"_3_"+item+"-hat").getWidth()==hair.getWidth(),"Hat variant includes same full pose range");ck(c.load("stand"+sex+"_3_"+item)!=null&&c.load("cutin"+sex+"_3_"+item)!=null,"Standing and POW full hair present");
    int[] actual=new int[48*48*scale*scale],expected=new int[actual.length];
    var a=canvas(c);var b=javax.microedition.lcdui.Image.createImage(320*scale,240*scale);
    for(int pose=0;pose<poses;pose++)for(boolean flip:new boolean[]{false,true}){
     c.g=a.getGraphics();c.g.setColor(0);c.g.fillRect(0,0,a.getWidth(),a.getHeight());c.part(hair,pose*32,0,32,40,100,90,flip);var g=b.getGraphics();g.setColor(0);g.fillRect(0,0,b.getWidth(),b.getHeight());g.drawRegion(hair,pose*48*scale,0,48*scale,48*scale,flip?2:0,92*scale,86*scale,0);a.getRGB(actual,0,48*scale,92*scale,86*scale,48*scale,48*scale);b.getRGB(expected,0,48*scale,92*scale,86*scale,48*scale,48*scale);ck(Arrays.equals(actual,expected),"Full edges drawn with original body pivot, both directions");
    }
    c.slopeLayer=new int[48*48*scale*scale];c.slopePixels=new int[88*88*scale*scale];c.stampSlopeLayer(hair,0,false);hair.getRGB(expected,0,48*scale,0,0,48*scale,48*scale);boolean same=true;for(int y=0;y<48*scale;y++)for(int x=0;x<48*scale;x++){int at=expected[y*48*scale+x];if(at>>>24!=0&&c.slopePixels[(18*scale+y)*88*scale+20*scale+x]!=at)same=false;}ck(same,"Slope composition preserves full hair edges");
   }
   for(int hat=0;hat<37;hat++){String name=c.layerName(sex,2,0,25,"cutin",hat);ck(name.endsWith("-hat")==HairArt.trimmed(sex,25,hat),"Native hat Property1 controls A/B hair");ck(c.load(name)!=null,"Every native hat choice loads");}
  }
  c.gender=0;c.look[2]=27;c.wornMask=17;c.customLook=true;c.loadLook();c.shop.open();c.shop.tab=1;c.shop.chooseCategory(4);c.shop.page=4;c.shop.selected=27;c.shop.trial(27);var im=canvas(c);c.shop.draw();save(c,im,"hiep-si-tre-full-bun");c.gender=1;c.look[2]=26;c.wornMask=17;c.loadLook();c.shop.open();c.shop.tab=1;c.shop.chooseCategory(4);c.shop.page=4;c.shop.selected=26;c.shop.trial(26);im=canvas(c);c.shop.draw();save(c,im,"female-full-hair");
  c.combatWeapons.release();for(int w=10;w<20;w++){
   c.combatWeapons.prepare(1<<w);var p=c.combatWeapons.weapons[w];ck(p!=null,"Every new weapon native pack loads");int loads=c.combatWeapons.loads;
   im=canvas(c);for(boolean powered:new boolean[]{false,true}){for(int section=0;section<8;section+=2)for(int frame=0;frame<p.frames[section+(powered?1:0)].length;frame++)ck(c.combatWeapons.draw(w,powered,section,frame,160,120,0)||section==4,"Every normal/POW projectile, held, trail and explosion frame draws");var ball=new Battle.Ball();ball.weapon=w;ball.powered=powered;ball.vx=500;ball.vy=-100;for(int age=0;age<60;age++){ball.age=age;ck(c.combatWeapons.projectile(ball,160,120),"Native complete projectile animation");}var hit=new Battle.Blast();hit.weapon=w;hit.powered=powered;for(int t=0;t<25;t++){hit.time=t;ck(c.combatWeapons.impact(hit,160,120),"Native normal/POW impact plays completely");}}
   ck(c.combatWeapons.loads==loads,"No resource decoding during drawing");c.combatWeapons.release();
  }
  c.net.logged=false;c.net.stop();c.stop();System.out.println("PASS UiHairWeaponArtCheck scale="+scale+": "+checks+" checks");System.exit(0);
 }
}
