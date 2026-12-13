import java.util.*;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

public final class BattlePauseKeyCheck {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});
  System.setProperty("java.awt.headless","true");int scale=Integer.parseInt(args[0]);int height=args.length>1?Integer.parseInt(args[1]):240*scale;
  var h=new Headless();var f=Headless.class.getDeclaredField("emulator");f.setAccessible(true);var common=(Common)f.get(h);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();
  display.setDisplayRectangle(new Rectangle(0,0,320*scale,height));display.setDisplayPaintable(new Rectangle(0,0,320*scale,height));common.initMIDlet(true);Thread.sleep(200);
  var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;c.net.stop();Thread.sleep(100);
  c.presentation.boot=2;c.presentation.music=false;c.entry.offline=true;c.hasProfile=true;c.tutorialDone=true;
  c.quests.guide.close();c.quests.opened=false;c.popup.dismiss();c.net.inBattle=false;c.loadBattleBase();c.mode=1;
  c.game.charging=true;c.fireKey=32;c.held=15;c.cameraHeld=3;c.pressTouch=1;c.powShotPending=true;
  int balls=c.game.ballCount;c.keyPressed('p');
  check(c.popup.opened&&c.popup.pausedOffline,"P pauses even during POW cut-in");
  check(!c.game.charging&&c.fireKey==0&&c.held==0&&c.cameraHeld==0&&c.pressTouch==-1,"Pause clears pending held input");
  c.keyReleased(32);check(c.game.ballCount==balls,"Releasing fire while paused must not fire");
  c.keyPressed('P');check(!c.popup.opened&&!c.popup.pausedOffline,"P resumes offline");c.powShotPending=false;
  c.mode=3;c.keyPressed('p');check(c.popup.pausedOffline,"P pauses item selection");c.keyPressed('p');
  c.mode=1;c.quests.practice.active=true;c.keyPressed('p');check(c.popup.action==70&&c.popup.pausedOffline,"P pauses free practice");c.keyPressed('p');c.quests.practice.active=false;
  final String[] input={null};c.typing.open("Test","",20,false,false,value->input[0]=value);c.keyPressed('p');
  check(!c.popup.opened&&c.typing.active(),"P remains text in an editor");c.typing.cancel();
  c.net.logged=true;c.net.inBattle=true;c.entry.offline=false;c.game.charging=true;c.fireKey=32;c.keyPressed('p');
  check(c.popup.opened&&!c.popup.pausedOffline,"Online P opens menu without pausing server battle");
  check(c.fireKey==32&&c.game.charging,"Online menu preserves server charging and the eventual key release");c.keyPressed('p');
  check(!c.popup.opened&&!c.popup.pausedOffline,"Online P closes pause menu");
  System.out.println("PASS BattlePauseKeyCheck: offline, POW, practice, held fire, editor and online; scale="+scale);System.exit(0);
 }
}
