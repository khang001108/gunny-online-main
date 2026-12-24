import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Real MIDlet, original skins, RMS and pointer/keyboard tests; no fake UI classes. */
public final class PetInventoryUiCheck {
 static int checks;static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 static void capture(PhoneCanvas c,String name)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/pet-review/"+name+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();
  c.tutorialDone=true;c.quests.guide.tour.skipOnExit();c.quests.guide.close();c.inventory.save();c.openBag();c.bag.openPet();PetScreen ui=c.bag.pet;ui.local.fragments[0]=4;ui.local.transact(c,"adopt",0,0,1);ui.local.transact(c,"toggle",0,0,1);ui.data=ui.local;ui.choice=0;ui.shop=false;ui.goodsChoice=PetItems.DEW;ui.local.items[PetItems.DEW]=2000;ui.local.save();
  for(int i=0;i<PetItems.COUNT;i++)ui.local.items[i]=0;ui.local.items[2]=5;ui.local.items[4]=1;ui.local.gear[0]=-1;ui.local.gp[0]=PetPcCatalog.XP[14];ui.local.upgradeSkills(0,1);ui.local.save();ui.open();ui.data=ui.local;
  ok(ui.focus==0,"opens on pet selection");ui.key(0,0,true);ok(ui.focus==5,"OK enters lower inventory pane without adopting/toggling pet");
  ok(ui.goodsCount()==2&&ui.goodsId(0)==2&&ui.goodsId(1)==4&&ui.goodsId(2)==-1,"only owned items populate inventory");ui.shop=true;ok(ui.goodsCount()==PetItems.COUNT,"shop still lists all goods");ui.shop=false;
  ui.goodsChoice=4;ui.focus=5;ui.clearTip();ui.key(0,0,true);ok(ui.tipKind==1&&ui.local.gear[0]==-1,"first equipment click only opens tooltip");ui.key(0,0,true);ok(ui.local.gear[0]==4&&ui.local.items[4]==0&&ui.movingGoods!=null,"second click equips directly and starts icon movement");ok(ui.goodsCount()==1&&ui.goodsId(0)==2,"equipped last copy removed from stock grid");
  ui.cancelMove();ui.focus=6;ui.clearTip();ui.key(0,0,true);ok(ui.tipKind==2&&ui.local.gear[0]==4,"first equipped click opens tooltip");ui.key(0,0,true);ok(ui.local.gear[0]==-1&&ui.local.items[4]==1&&ui.movingGoods!=null&&ui.moveRemove,"second equipped click removes with reverse animation");ui.cancelMove();
  PcPetLayout layout=new PcPetLayout(c.bag.wideBag());for(int i=0;i<5;i++){int[] ring=layout.wheel(i);ok(ring[2]==ring[3],"all five skill wheel frames are square before uniform source rendering");}for(int i=0;i<3;i++){int[] box=ui.gearBox(layout,i);ok(box[2]==box[3],"gear slots preserve icon aspect ratio");}int[] cell=ui.itemBox(4);ui.clearTip();ui.focus=0;ui.pointer(cell[0]+2,cell[1]+2);ok(ui.tipKind==1&&ui.local.gear[0]==-1,"pointer first item click tooltip");ui.pointer(cell[0]+2,cell[1]+2);ok(ui.local.gear[0]==4&&ui.movingGoods!=null,"pointer second item click equips");ui.cancelMove();
  ui.focus=5;ui.goodsChoice=2;ui.key(0,1,false);ok(ui.focus==6,"left from first inventory column enters pet gear");ui.key(0,8,false);ui.key(0,8,false);ui.key(0,8,false);ok(ui.focus==1,"down through gear reaches adopt/recall button");ui.key(0,8,false);ok(ui.focus==9,"down reaches learned skills in same screen");
  int[] learned=ui.learned();int id=learned[0];for(int i=0;i<4;i++)ui.local.equipped[0][i]=0;ui.local.save();ui.skill=0;ui.clearTip();ui.key(0,0,true);ok(ui.tipKind==3&&ui.local.equipped[0][0]==0,"first learned skill click opens tooltip");ui.key(0,0,true);ok(ui.local.equipped[0][0]==id&&!ui.skills,"second learned click equips inline without old skills screen");ui.skill=Math.min(3,ui.learned().length-1);ui.key(0,2,false);ok(ui.focus==10,"right reaches equipped skill wheel");ui.slot=0;ui.key(-6,0,false);ok(ui.tipKind==3&&ui.tipIndex==id,"left softkey shows equipped skill tooltip");ui.key(0,0,true);ok(ui.local.equipped[0][0]==0,"OK removes equipped skill");
  ui.local.items[2]=0;ui.local.items[4]=0;ui.local.save();ui.focus=5;ui.goodsChoice=4;ui.draw();ui.key(0,0,true);ok(ui.goodsCount()==0&&ui.goodsChoice==-1,"empty inventory safely renders and ignores OK");
  for(int species=14;species<=15;species++)for(int level:new int[]{1,40,50}){int movie=PetFullTimings.MOVIES[species][PetPcCatalog.form(level)];int action=PetFullTimings.attackAction(movie);ok(action!=2&&PetFullTimings.ACTIONS[movie][action].equals("beatA"),"both hounds use genuine source attack, not stand fallback");ok(PetCombat.attackDuration(species,level)==PetFullTimings.DURATION[movie][action],"authority waits actual hound attack duration");ok(PetFullCombat.animationAction(species,level,0)==action,"fallback skill attack agrees with basic attack");}
  ui.choice=0;ui.focus=0;int[] arrow=layout.petArrow(false);ui.pointer(arrow[0]+2,arrow[1]+2);ok(ui.choice==24&&ui.focus==0,"left touch arrow wraps to final group of pets");arrow=layout.petArrow(true);ui.pointer(arrow[0]+2,arrow[1]+2);ok(ui.choice==0,"right touch arrow wraps last partial group back to first group");ui.key(0,1,false);ok(ui.choice==26,"keyboard left selects previous individual pet");ui.key(0,2,false);ok(ui.choice==0,"keyboard right selects next individual pet");for(int i=0;i<4;i++){int[] b=layout.cell(i);ok(b[0]>=layout.petArrow(false)[0]+20&&b[0]+b[2]<=layout.petArrow(true)[0],"four pet cells stay between both navigation arrows");}ok(ui.goodsBox(4)[0]+ui.goodsBox(4)[2]==307&&ui.goodsLeft()==layout.x+layout.w+1,"right grid stays at fixed right edge and joins left pane");
  ui.local.items[2]=5;ui.local.items[3]=1;ui.local.items[4]=1;ui.local.hunger[0]=10000;ui.local.save();ui.clearTip();ui.focus=0;ui.goodsChoice=2;capture(c,"pet-inventory-inline");
  c.stop();System.out.println("PASS PetInventoryUiCheck: "+checks+" checks");System.exit(0);
 }
}
