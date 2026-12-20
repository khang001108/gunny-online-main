import java.nio.file.*;import java.util.*;import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;
public final class FullPetUiCheck {
 static int checks;static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{
 Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;if(c==null)throw new IllegalStateException(((javax.microedition.lcdui.Alert)javax.microedition.lcdui.Display.getDisplay(MIDletBridge.getCurrentMIDlet()).getCurrent()).getString());c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.tutorialDone=true;c.quests.local.book.storySeen=Long.MAX_VALUE;c.quests.guide.tour.skipOnExit();c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();

 int[] solid=new int[26*26];java.util.Arrays.fill(solid,0xffe02010);javax.microedition.lcdui.Image circle=NativeUi.circle(javax.microedition.lcdui.Image.createRGBImage(solid,26,26,true),26);int[] pixels=new int[26*26];circle.getRGB(pixels,0,26,0,0,26,26);ok((pixels[0]>>>24)==0&&(pixels[25]>>>24)==0&&(pixels[25*26]>>>24)==0,"equipped skill corners transparent");ok(pixels[13*26+13]==0xffe02010,"equipped skill centre preserved");
 c.shoppingMoney=999999;c.inventory.save();c.openBag();c.bag.openPet();var ui=c.bag.pet;
 for(int i=0;i<27;i++)ui.local.transact(c,"adopt",i,0,1);
 for(int i=0;i<27;i++){
  ui.choice=i;ui.focus=0;
  ViewportCapture.capture(c,320*scale,height,Path.of("client/build/pet27-review/pet-"+i+"-"+scale+(args.length>1?"-"+height:"")+".png"));
  ok(ui.icons[i]!=null,"original icon "+i);int[] learned=PetPcCatalog.learned(i,50);ok(learned.length>0,"complete tree "+i);
  for(int id:learned)ok(PetUiSkillIcons.index(id)>=0,"source skill icon "+id);
 }
 for(int movie=0;movie<65;movie++)for(int action=0;action<3;action++){
  int[][] frames=PetFullMovieData.frames(movie,action);ok(frames.length>0&&PetFullMovieData.DURATION[movie][action]>0,"source movie action");
  for(int[] f:frames)ok(f[1]>=0&&f[2]>=0&&f[3]>0&&f[4]>0&&f[1]+f[3]<=256&&f[2]+f[4]<=256,"bounded atlas frame");
 }
 for(int item=0;item<PetItems.COUNT;item++){ui.goodsChoice=item;ui.focus=5;ui.shop=true;if(item%25==0)ViewportCapture.capture(c,320*scale,height,Path.of("client/build/pet27-review/gear-page-"+(item/25)+"-"+scale+"-"+height+".png"));ok(ui.goods[item]!=null,"source equipment/food icon "+item);int[] box=ui.goodsBox(item);ok(box[1]<height/scale,"paged equipment remains inside panel");}
 ui.goodsChoice=0;ui.changeGoodsPage(-1);ok(ui.goodsChoice==75,"equipment pager wraps to last page");ui.changeGoodsPage(1);ok(ui.goodsChoice==0,"equipment pager wraps to first page");
 ok(PetScreen.hungerPercent(30).equals("0.3")&&PetScreen.hungerPercent(500).equals("5"),"small food happiness is not rounded to zero");
 c.game.unitCount=2;for(int actor=0;actor<2;actor++){c.game.units[actor].pet=new PetCombat.Data();c.game.units[actor].pet.species=4;c.game.units[actor].pet.level=actor==0?40:50;}
 c.petBattle.prepare();int firstKey=PetBattleArt.cacheKey(4,40),secondKey=PetBattleArt.cacheKey(4,50);ok(firstKey!=secondKey,"different evolution movies have distinct cache keys");ok(c.petBattle.art[firstKey]!=null&&c.petBattle.art[secondKey]!=null&&c.petBattle.art[firstKey]!=c.petBattle.art[secondKey],"mixed-level players cannot evict each other's pet movie");c.petBattle.release();
System.out.println("PASS FullPetUiCheck: "+checks+" checks");System.exit(0);
 }
}
