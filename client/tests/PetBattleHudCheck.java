import java.nio.file.*;
import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Real MIDlet, original skins, RMS and pointer/keyboard tests; no fake UI classes. */
public final class PetBattleHudCheck {
 static int checks;static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 static void capture(PhoneCanvas c,String name)throws Exception{ViewportCapture.capture(c,320*c.s,(c.wideLayout==null?240:180)*c.s,Path.of("client/build/pet-review/"+name+"-"+(c.wideLayout==null?c.s:3)+".png"));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{error.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]),height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));
  common.initMIDlet(true);Thread.sleep(180);var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(80);c.net.alive=false;c.presentation.silence();c.presentation.boot=2;c.quests.guide.close();c.hasProfile=true;c.entry.offline=true;c.mode=7;c.experience=Progression.experienceForLevel(50);c.shoppingMoney=100000;c.inventory.load();
  c.tutorialDone=true;c.quests.guide.tour.skipOnExit();c.quests.guide.close();c.mode=1;c.game.unitCount=2;c.game.active=0;c.game.turn=1;c.game.over=false;c.game.countdown=9999;
  for(int a=0;a<2;a++){c.game.units[a].hp=c.game.units[a].maxHp=1000;c.game.units[a].dead=false;c.game.units[a].x=120+a*180;c.game.units[a].y=160;c.game.units[a].face=a==0?1:-1;}
  PetCombat.Data p=PetCombat.data(c.game.units[0]);p.species=0;p.level=1;p.mp=100;p.skills[0]=1;p.skills[1]=37;p.skills[2]=2;p.skills[3]=50;
  ok(c.pets.activeSlot(p,0)==1&&c.pets.activeSlot(p,1)==3&&c.pets.activeSlot(p,2)==-1,"HUD only exposes equipped active skills");
  var image=javax.microedition.lcdui.Image.createImage(320*scale,height);c.g=image.getGraphics();c.ox=c.oy=0;c.hudPropSlot=c.combatRoomArt("hud-prop-slot");
  c.pets.drawHud();int[] b=c.pets.skillBox(0);ok(c.pets.skillIcon(37,false)!=null&&c.pets.skillIcon(37,false).getWidth()==20*scale,"source square skill icon fits item slot");
  var gray=c.pets.skillIcon(37,true);int[] pixels=new int[20*scale*20*scale];gray.getRGB(pixels,0,20*scale,0,0,20*scale,20*scale);for(int pixel:pixels)ok(((pixel>>16)&255)==((pixel>>8)&255)&&((pixel>>8)&255)==(pixel&255),"disabled skill is grayscale");
  int old=p.mp;ok(c.pets.battlePointer(b[0]+5,b[1]+5),"tap skill item consumed");ok(p.usedTurn==c.game.turn&&p.mp<old,"tap activates equipped skill through battle authority");
  p.usedTurn=-1;p.mp=100;p.cooldown[1]=0;p.fxTicks=0;c.pets.keyboardSkills();ok(c.pets.battleKey('2')&&p.cooldown[3]>0,"K then number maps to active skill, not passive slot");
  p.fxTicks=0;p.fx=0;c.cameraX=c.cameraY=0;c.petBattle.prepare();ok(c.petBattle.placed[0]&&c.petBattle.px[0]==92&&c.petBattle.py[0]==160,"pet starts alongside its owner before first tick");
  c.g.setColor(0);c.g.fillRect(0,0,320*scale,height);c.petBattle.draw();int[] petPixels=new int[70*scale*70*scale];image.getRGB(petPixels,0,70*scale,55*scale,100*scale,70*scale,70*scale);boolean seen=false;for(int pixel:petPixels)if((pixel&0xffffff)!=0){seen=true;break;}ok(seen,"source pet animation visible next to owner");
  if(PetPackedData.available(0)){PetFullAnimation packed=new PetFullAnimation();int budget=1600000*scale*scale;ok(packed.preload(c,0,budget)<=budget,"packed preload respects pixel budget");ok(packed.draw(c,0,0,0,true,92,160,false),"packed source atlas renders through battle player");packed.clear();}
  p.skills[0]=3;p.skills[1]=p.skills[2]=p.skills[3]=0;p.fxTicks=0;p.fx=0;p.endTurn=-1;p.full.castSkill=0;p.usedTurn=-1;c.game.units[1].x=230;c.game.units[1].y=160;
  PetCombat.fired(c.game);Battle.Ball endpoint=new Battle.Ball();endpoint.owner=0;endpoint.radius=28;PetCombat.impactPoint(c.game,endpoint,230,160);PetCombat.end(c.game);p.fxTicks=PetCombat.attackTicks(0,1)-15;
  c.g.setColor(0);c.g.fillRect(0,0,320*scale,height);c.petBattle.draw();int[] hitPixels=new int[100*scale*180*scale];image.getRGB(hitPixels,0,100*scale,180*scale,0,100*scale,180*scale);boolean atTarget=false;for(int pixel:hitPixels)if((pixel&0xffffff)!=0){atTarget=true;break;}ok(atTarget,"pet beat animation renders at projectile endpoint");
  image.getRGB(petPixels,0,70*scale,55*scale,100*scale,70*scale,70*scale);boolean atOwner=false;for(int pixel:petPixels)if((pixel&0xffffff)!=0){atOwner=true;break;}ok(!atOwner,"pet beat is not duplicated beside the owner");
  OnlineVisuals clocks=new OnlineVisuals();clocks.age(c.game,1000);clocks.age(c.game,6000);boolean keptAnchor=false;for(int i=0;i<c.game.blastCount;i++)if(PetCombat.beatMarker(c.game.blasts[i])&&c.game.blasts[i].x==230)keptAnchor=true;ok(keptAnchor&&PetCombat.beatCoordinate(c.game,0,true)==230,"online presentation clock cannot expire an active pet beat anchor");
  c.followCamera();ok(c.cameraX>0,"camera follows pet endpoint instead of returning to shooter");c.cameraX=c.cameraY=0;
  while(p.fxTicks>0)PetCombat.tick(c.game);PetCombat.advance(c.game);c.g.setColor(0);c.g.fillRect(0,0,320*scale,height);c.petBattle.draw();image.getRGB(petPixels,0,70*scale,55*scale,100*scale,70*scale,70*scale);boolean returned=false;for(int pixel:petPixels)if((pixel&0xffffff)!=0){returned=true;break;}ok(returned,"pet returns to idle beside owner after beat phase");
  c.petBattle.release();c.pets.releaseHud();c.stop();System.out.println("PASS PetBattleHudCheck: "+checks+" checks at scale "+scale);System.exit(0);
 }
}
