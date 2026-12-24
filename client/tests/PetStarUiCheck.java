import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Real MIDlet, original skins, RMS and pointer/keyboard tests; no fake UI classes. */
public final class PetStarUiCheck {
 static int checks;static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 static void capture(PhoneCanvas c,String name)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/pet-review/"+name+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();
  c.tutorialDone=true;c.quests.guide.tour.skipOnExit();c.quests.guide.close();c.inventory.save();c.openBag();c.bag.openPet();PetScreen ui=c.bag.pet;ui.local.fragments[0]=10;ui.local.transact(c,"adopt",0,0,1);ui.local.transact(c,"toggle",0,0,1);ui.data=ui.local;ui.choice=0;ui.shop=false;ui.goodsChoice=PetItems.DEW;ui.local.stars[0]=3;ui.local.items[PetItems.DEW]=2000;ui.local.save();
  ui.act(2);ok(c.popup.opened&&c.popup.action==QuestInventory.QUANTITY,"dew opens quantity instead of consuming one silently");c.quests.gifts.quantityPicker.value=1000;c.quests.gifts.quantityPicker.confirm();ok(ui.local.starExp[0]==10000&&ui.local.items[PetItems.DEW]==1000&&ui.local.stars[0]==3,"1000 dew adds 10000 points with exact consumption");ok(ui.starDescription().contains("10000/20000"),"tooltip reports actual saved progress");
  ui.act(2);c.quests.gifts.quantityPicker.value=1000;c.quests.gifts.quantityPicker.confirm();ok(ui.local.stars[0]==4&&ui.local.starExp[0]==0&&ui.local.items[PetItems.DEW]==0,"2000 total dew reaches four stars");ui.act(2);ok(!c.typing.active(),"existing four-star recipe cannot consume more dew");
  c.game.units[0].experience=c.experience;int full=ui.local.stat(0,1);ui.local.hunger[0]=7999;ok(ui.local.stat(0,1)==full*80/100,"below eighty percent reduces innate pet stats");ui.local.hunger[0]=4999;PetCombat.bind(c.game,0,ui.local);ok(c.game.units[0].pet==null,"below fifty percent cannot join battle");ui.local.hunger[0]=5000;PetCombat.bind(c.game,0,ui.local);ok(c.game.units[0].pet!=null,"fifty percent can join battle");
  c.stop();System.out.println("PASS PetStarUiCheck: "+checks+" checks");System.exit(0);
 }
}
