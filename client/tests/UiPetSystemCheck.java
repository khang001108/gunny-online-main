import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Real MIDlet, original skins, RMS and pointer/keyboard tests; no fake UI classes. */
public final class UiPetSystemCheck {
 static int checks;static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 static void capture(PhoneCanvas c,String name)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/pet-review/"+name+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();
  var fx=new PetSkillFx();fx.clear();
  var original=c.g;
  var surface=javax.microedition.lcdui.Image.createImage(128*scale,128*scale);
  c.g=surface.getGraphics();
  int budget=fx.warm(c,null,1600000*scale*scale);
  ok(budget==scale*scale*(1600000-4*(18*48*42+54*48*36+18*72*60)),"all three FX atlases preloaded");
  var caster=new PetCombat.Data();caster.fxTicks=42;
  int[] rgb=new int[128*128*scale*scale];
  for(int id:new int[]{65,86,25}){
   caster.fx=id;caster.usedTurn=id;fx.observe(0,caster,100);
   boolean seen=false;
   for(int ms=0;ms<=2200;ms+=20){
    c.g.setColor(0);c.g.fillRect(0,0,128*scale,128*scale);
    fx.draw(c,0,64,80,100+ms);
    surface.getRGB(rgb,0,128*scale,0,0,128*scale,128*scale);
    boolean lit=false;for(int color:rgb)if((color&0xffffff)!=0){lit=true;break;}
    seen|=lit;if(ms==2200)ok(!lit,"effect ends "+id);
   }
   ok(seen,"visible skill effect "+id);
  }
  fx.clear();c.g=original;
  c.openBag();c.bag.openPet();var ui=c.bag.pet;c.shoppingMoney=100000;c.inventory.save();ok(ui.allowed(),"real Offline bag opens");ui.local.transact(c,"adopt",0,0,1);ok(ui.local.active==0,"real RMS adoption and summon");ui.local.transact(c,"buy",0,0,10);ok(ui.local.items[0]==10,"real wallet and item journal commit");ui.local.transact(c,"feed",0,0,1);ok(ui.local.items[0]==9&&ui.local.level(0)>1,"food really consumed and XP saved");
  for(int kind=1;kind<4;kind++)ui.local.transact(c,"adopt",kind,0,1);
  capture(c,"pet-bag");ui.act(4);ok(ui.shop,"shop toggle");capture(c,"pet-shop");ui.act(4);
  int[] box=c.bag.box(2);ui.pointer(box[0]+4,box[1]+4);ok(ui.goodsChoice==2&&ui.focus==5,"pointer selects correct source item");ui.key('0',0,false);ok(ui.quantity==10,"keyboard quantity");ui.focus=0;ui.key(0,2,false);ok(ui.choice==1,"keyboard species selection");
  for(int kind=0;kind<4;kind++){ui.choice=kind;capture(c,"pet-kind"+kind);}ui.choice=0;ui.act(3);ok(ui.skills,"skills page");capture(c,"pet-skills");ui.back();
  int oldMoney=c.shoppingMoney;byte[] before=ui.local.encode();ui.local.transact(c,"toggle",1,0,1);PetLocal loaded=new PetLocal();ok(loaded.load()&&loaded.active==1,"reopen loads same active pet");ok(c.shoppingMoney==oldMoney,"summon has no currency cost");
  c.net.logged=true;c.net.token="test-account";c.pets.resetAccount();c.pets.loaded=true;ui.open();ok(!ui.data.owns(0)&&ui.local.owns(0),"new Online account cannot import Offline pets");c.net.logged=false;ui.open();ok(ui.data==ui.local&&ui.data.owns(0),"Offline pets retained across account switch");
  c.bag.leave();c.openLobby();c.lobbySelection=HomeScreen.PET;capture(c,"pet-toolbar");
  if(Files.isRegularFile(Path.of("backend/build/pet-snapshot.bin"))){
   c.net.inBattle=true;c.net.petsCap=c.net.asyncTurns=c.net.actorsCap=c.net.itemsCap=true;c.net.expansionCap=c.net.campaignCap=c.net.tribalCap=c.net.sulan7912Cap=false;c.net.count=c.game.unitCount=2;c.net.roomKind=0;c.net.myActor=0;c.net.controls[0]=true;
   var packet=new java.io.DataInputStream(new java.io.ByteArrayInputStream(Files.readAllBytes(Path.of("backend/build/pet-snapshot.bin"))));c.net.readSnapshot(packet);ok(packet.available()==0&&c.game.units[0].pet!=null&&c.game.units[0].pet.mp==80&&c.game.units[0].pet.projectile==25,"real server pet snapshot fully decodes in shipped client");
   ok(c.game.ballCount==1&&c.game.balls[0].petSkill==25,"pet projectile intent survives real server frame reuse");
   c.net.petsCap=false;packet=new java.io.DataInputStream(new java.io.ByteArrayInputStream(Files.readAllBytes(Path.of("backend/build/pet-legacy-snapshot.bin"))));c.net.readSnapshot(packet);ok(packet.available()==0&&c.game.units[0].pet==null&&c.game.balls[0].petSkill==0,"legacy frame clears reused pet actor and projectile state");
   c.net.inBattle=false;
  }
  c.stop();System.out.println("PASS UiPetSystemCheck scale="+scale+" height="+height+": "+checks+" checks");System.exit(0);
 }
}
