import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Layout and durable shard-use regression checks on real handset viewports. */
public final class PetFragmentLayoutCheck {
 static int checks;static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 static void capture(PhoneCanvas c,String tag)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/pet-review/fragments-"+tag+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();

  c.tutorialDone=true;c.quests.guide.tour.skipOnExit();c.quests.guide.close();c.inventory.save();c.openBag();
  PetLocal pets=c.bag.pet.local;ok(pets.load(),"Pet store loaded");pets.fragments[1]=5;ok(pets.save(),"Shard inventory saved");c.bag.tab=2;c.bag.list();int index=-1;for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==BagScreen.PET_FRAGMENT_KIND&&c.bag.items[i]==1)index=i;ok(index>=0,"Owned pet fragments appear in main props bag");
  c.bag.page=index/25;c.bag.focus=index%25;c.bag.info=false;c.bag.activate();ok(c.bag.info&&c.bag.infoKind==BagScreen.PET_FRAGMENT_KIND&&!pets.owns(1),"First press only shows shard tooltip");capture(c,"tooltip");c.bag.activate();ok(pets.owns(1)&&pets.fragments[1]==1&&pets.stars[1]==1&&pets.active==-1,"Second press combines four fragments into one base pet without auto-equipping");
  c.bag.list();index=-1;for(int i=0;i<c.bag.count;i++)if(c.bag.kinds[i]==BagScreen.PET_FRAGMENT_KIND&&c.bag.items[i]==1)index=i;c.bag.page=index/25;c.bag.focus=index%25;c.bag.info=false;int coins=c.coins,shopping=c.shoppingMoney;c.bag.activate();c.bag.activate();ok(pets.fragments[1]==0&&c.coins==coins+800&&c.shoppingMoney==shopping,"One surplus fragment exchanges for exactly 800 regular coins");
  PetLocal reload=new PetLocal();ok(reload.load()&&reload.owns(1)&&reload.fragments[1]==0,"Fragment consumption and pet ownership survive RMS reload");byte[] record=QuestLocalPayout.read("gunny-v2");ok(QuestLocalPayout.get(record,4)==c.coins,"Regular coins durably committed with shard debit");
  c.fragmentCheats.selected=2;c.fragmentCheats.grant();ok(pets.fragments[2]==4&&!pets.owns(2),"Cheat picker grants only four chosen fragments");
  int[] close=c.bag.box(38),prev=c.bag.box(27),next=c.bag.box(28);ok(close[2]==16&&close[3]==16&&close[0]+close[2]<312,"Close fits within brown header");ok(prev[1]>=c.bag.box(24)[1]+c.bag.box(24)[3]&&next[1]==prev[1],"Both bag page arrows sit beside bottom page counter");
  c.bag.info=false;capture(c,"bag");
  c.bag.openPet();c.bag.pet.choice=2;c.bag.pet.draw();PcPetLayout l=new PcPetLayout(c.bag.wideBag());int[] button=l.button(1);ok(button[1]+button[3]<=l.y(327),"Receive button stays above skill heading");ok(c.bag.pet.goodsCount()==0,"Fragments are excluded from pet food/gear inventory");capture(c,"receive");
  c.bag.pet.release();c.mode=0;c.arena.open();if(c.wideLayout!=null){int[] slot=c.arena.slot(0);ok(slot[2]==slot[3],"N8 arena opponent cards remain square");}capture(c,"arena");c.arena.opened=false;
  ok(StudioLobbyConfig.ACTION[5]==HomeScreen.ACHIEVEMENT&&StudioLobbyConfig.ACTION[7]==HomeScreen.ARENA,"Arena and achievements swap roles without moving houses");c.home.studioArt.ready();capture(c,"lobby");int normalHeight=c.home.petIcon(0,false).getHeight(),selectedHeight=c.home.petIcon(1,false).getHeight();ok(selectedHeight>=normalHeight&&selectedHeight*100<=normalHeight*116,"Pet toolbar hover grows by at most 16 percent");c.lobbySelection=HomeScreen.PET;capture(c,"lobby-selected");c.mode=9;c.returnMode=0;c.fragmentCheats.opened=true;capture(c,"cheat");c.fragmentCheats.opened=false;
  System.out.println("PASS PetFragmentLayoutCheck: "+checks+" checks");c.stop();System.exit(0);
 }
}
