import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Real MIDlet, original skins, RMS and pointer/keyboard tests; no fake UI classes. */
public final class UiPetFollowCheck {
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
  fx.clear();caster.usedTurn=-1;caster.fx=40;caster.fxTicks=42;
  var started=PetSkillFx.class.getDeclaredField("start");started.setAccessible(true);
  fx.observe(0,caster,100);ok(((long[])started.get(fx))[0]==100,"gift target gets FX before taking any turn");
  fx.observe(0,caster,150);ok(((long[])started.get(fx))[0]==100,"duplicate snapshot does not restart gift FX");
  caster.fxTicks=41;fx.observe(0,caster,180);caster.fxTicks=42;fx.observe(0,caster,200);
  ok(((long[])started.get(fx))[0]==200,"new application refreshes target FX");
  var follower=c.petBattle;
  c.game.unitCount=2;c.game.active=0;c.game.turn=10;
  c.game.units[0].x=100;c.game.units[0].y=80;c.game.units[0].hp=100;c.game.units[0].dead=false;c.game.units[0].invisible=0;
  c.game.units[0].pet=new PetCombat.Data();c.game.units[0].pet.species=0;
  follower.release();follower.tick();int beforeX=follower.px[0];
  c.game.units[0].x+=40;follower.tick();
  ok(Math.abs(follower.px[0]-beforeX)<=3&&follower.px[0]!=c.game.units[0].x-28,"pet follows at its own speed");
  c.game.units[0].pet.endTurn=9;c.game.units[0].pet.fxTicks=24;follower.tick();
  ok(follower.attackAt[0]>0,"completed player turn triggers pet animation");
  long once=follower.attackAt[0];follower.tick();ok(once==follower.attackAt[0],"pet animation does not restart every tick");
  c.game.units[1].pet=new PetCombat.Data();c.game.units[1].pet.fx=40;c.game.units[1].pet.fxTicks=42;c.game.units[1].hp=100;c.game.units[1].dead=false;c.game.units[1].invisible=0;
  follower.tick();ok(((long[])started.get(follower.effects))[1]>0,"Pet buff FX reaches an ally without a Pet");
  c.game.units[1].pet=null;
  follower.release();c.game.units[0].pet=null;

  for(int id:PetPcCatalog.SKILL_ID){
   int icon=PetUiSkillIcons.index(id);ok(icon>=0,"original icon mapping for skill "+id);
   ok(c.combatRoomArt("petui-skill-"+PetUiSkillIcons.PIC[icon])!=null,"packaged original icon "+id);
  }
  int[] activeSkills={25,34,28,31,91};
  c.game.unitCount=2;for(int actor=0;actor<2;actor++){c.game.units[actor].pet=new PetCombat.Data();c.game.units[actor].pet.species=actor;}
  for(int k=0;k<4;k++)c.game.units[0].pet.skills[k]=activeSkills[k];c.game.units[1].pet.skills[0]=91;
  var bullets=new PetProjectileArt();bullets.prepare(c);
  c.g=surface.getGraphics();
  for(int id:activeSkills){
   var ball=new Battle.Ball();ball.petSkill=id;
   ok(bullets.projectile(c,ball,64,64),"original Pet bullet "+id);
   var blast=new Battle.Blast();blast.petSkill=id;
   ok(bullets.impact(c,blast,64,64),"original Pet impact "+id);
   blast.time=PetProjectileData.lifetime(id)-1;ok(bullets.impact(c,blast,64,64),"last original impact frame "+id);
  }
  c.g=original;bullets.clear();
  for(int actor=0;actor<2;actor++)c.game.units[actor].pet=null;
  for(int species=0;species<4;species++)ok(PetCombat.attackTicks(species)*1000/30>=PetAnimationData.DURATION[species][2],"owner turn covers full source attack timeline");
  c.openBag();c.bag.openPet();var ui=c.bag.pet;c.shoppingMoney=100000;c.inventory.save();
  ui.local.transact(c,"adopt",0,0,1);ui.local.transact(c,"buy",0,0,1000);ui.local.transact(c,"feed",0,0,1000);
  capture(c,"pet-icons-complete");
  if(Files.isRegularFile(Path.of("backend/build/pet-fx-snapshot.bin"))){
   c.net.inBattle=true;c.net.petsCap=c.net.petFxCap=c.net.asyncTurns=c.net.actorsCap=c.net.itemsCap=true;c.net.expansionCap=c.net.campaignCap=c.net.tribalCap=c.net.sulan7912Cap=false;c.net.count=c.game.unitCount=2;c.net.roomKind=0;c.net.myActor=0;c.net.controls[0]=true;
   var packet=new java.io.DataInputStream(new java.io.ByteArrayInputStream(Files.readAllBytes(Path.of("backend/build/pet-fx-snapshot.bin"))));c.net.readSnapshot(packet);
   ok(packet.available()==0&&c.game.blastCount==1&&c.game.blasts[0].petSkill==25,"real server extended impact frame decodes completely");
   c.net.inBattle=false;c.net.petFxCap=false;
  }
  c.stop();System.out.println("PASS Pet follow, final-turn animation and source FX checks "+checks);System.exit(0);
 }
}
