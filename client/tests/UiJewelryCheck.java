import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;
public final class UiJewelryCheck {
 static int checks;static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 static void capture(PhoneCanvas c,String name)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/jewelry-review/"+name+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;if(c==null)throw new IllegalStateException(((javax.microedition.lcdui.Alert)javax.microedition.lcdui.Display.getDisplay(MIDletBridge.getCurrentMIDlet()).getCurrent()).getString());c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();

  c.shoppingMoney=999999;c.inventory.save();c.economy.load();
  int ring=-1,wrist=-1,neck=-1;for(int i=0;i<JewelryCatalog.COUNT;i++){int cat=JewelryCatalog.CAT[i];if(cat==9&&ring<0)ring=i;if(cat==8&&wrist<0)wrist=i;if(cat==14&&neck<0)neck=i;ok(c.jewels.icon(i,0)!=null,"source base icon "+i);}
  c.mode=6;c.shop.tab=0;c.shop.kind=9;c.jewels.buy(ring);ok(c.popup.opened&&c.popup.action==QuestInventory.QUANTITY,"jewelry quantity slider");
  c.quests.gifts.quantityPicker.value=3;c.quests.gifts.quantityPicker.confirm();ok(!c.shop.cartOpen&&c.shop.pickedJewels[ring]==3,"quantity stages jewelry");c.shop.checkout();ok(c.shop.cartOpen,"purchase confirmation");c.shop.confirmCart();
  c.openBag();c.bag.list();int bought=0,first=-1;for(int n=0;n<c.bag.count;n++)if(c.bag.kinds[n]==9){bought++;if(first<0)first=n;}
  ok(bought==3,"three purchased copies visible in main equipment bag");c.bag.page=first/25;c.bag.focus=first%25;c.bag.showInfo();ok(c.bag.info&&c.bag.infoKind==9,"bag jewelry tooltip");capture(c,"purchased-tooltip");
  int instance=c.bag.items[first];int[] source=c.bag.box(first%25);c.bag.activate();ok(!c.popup.opened&&c.jewels.state().gear[0]==instance,"second press equips jewelry without menu");ok(c.bag.moving!=null&&c.bag.pendingKind==9&&!c.bag.pendingRemove&&c.bag.sx==source[0]+1&&c.bag.tx==c.bag.box(31)[0]+1,"jewelry flies from bag to equipped slot after confirmation");c.bag.list();int remaining=0;for(int n=0;n<c.bag.count;n++)if(c.bag.kinds[n]==9)remaining++;ok(remaining==2,"equipped copy removed from loose inventory");
  int[] worn=c.bag.box(31);c.bag.touchPress(worn[0]+3,worn[1]+3);c.bag.touchRelease(worn[0]+3,worn[1]+3);ok(c.bag.info&&c.bag.infoKind==9&&c.bag.infoItem==instance,"first worn-slot press shows source tooltip");c.bag.touchPress(worn[0]+3,worn[1]+3);c.bag.touchRelease(worn[0]+3,worn[1]+3);ok(!c.popup.opened&&c.jewels.state().gear[0]<0&&c.bag.moving!=null&&c.bag.pendingRemove,"second worn-slot press removes with reverse animation");
  int restored=-1;for(int n=0;n<c.bag.count;n++)if(c.bag.kinds[n]==9&&c.bag.items[n]==instance){restored=n;break;}ok(restored>=0,"removed jewelry returns to main bag");c.bag.page=restored/25;int[] cell=c.bag.box(restored%25);c.bag.pointer(cell[0]+3,cell[1]+3);ok(c.bag.info,"direct pointer first press is tooltip");c.bag.pointer(cell[0]+3,cell[1]+3);ok(!c.popup.opened&&c.jewels.state().gear[0]==instance,"direct pointer second press equips");
  JewelryLocal j=c.jewels.local;
  j.transact(c,"buy",wrist,2,-1,0,1,1,0,false);j.transact(c,"buy",neck,1,-1,0,1,1,0,false);
  int[] instances={0,1,3,4,5};for(int i=0;i<5;i++){j.transact(c,"equip",instances[i],1,i,0,1,1,0,false);ok(c.jewels.equippedIcon(i)!=null,"five equipped source icons "+i);}
  c.openBag();capture(c,"equipped");c.jewels.openSlot(-1);ok(c.jewels.view.count==6,"separate copy inventory");capture(c,"inventory");c.jewels.view.close();
  c.economy.offlineMaterials[3]=3;c.economy.offlineMaterials[4]=1;c.economy.offlineMaterials[5]=1;c.economy.supplies.local[5]=1;
  c.forge.open();int n=-1;for(int i=0;i<c.forge.count;i++)if(c.forge.kinds[i]==9&&c.forge.items[i]==0)n=i;ok(n>=0,"jewelry in main enhancement list");
  c.forge.selection=n;c.forge.refresh();c.forge.grade=5;c.forge.quantity=3;c.forge.lucky15=c.forge.lucky25=c.forge.protect=true;c.forge.step=2;
  capture(c,"forge");c.forge.upgrade();ok(j.state.rank[0]==1&&j.state.rank[1]==0,"main forge enhances exactly one copy");ok(c.economy.material(4)==0,"stone consumed");
  JewelryLocal reload=new JewelryLocal();ok(reload.load()&&reload.state.rank[0]==1&&reload.state.gear[4]==5,"durable jewelry RMS");
  c.stop();System.out.println("PASS Jewelry actual MIDlet UI/RMS "+checks);System.exit(0);
 }
}
