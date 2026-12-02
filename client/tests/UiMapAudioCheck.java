import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.microemu.app.*;
import org.microemu.app.util.DeviceEntry;
import org.microemu.device.*;
import org.microemu.device.impl.*;
import org.microemu.device.j2se.*;
import org.microemu.MIDletBridge;

/** Actual client wire readiness and scene routing with a deliberately slow device player. */
public final class UiMapAudioCheck {
 static int checks;
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static DataInputStream body(OnlineClient n,String op)throws Exception{
  var in=new DataInputStream(new ByteArrayInputStream(n.body(op)));ok(in.readInt()==OnlineClient.MAGIC&&in.readUTF().equals(op),"wire header unchanged");return in;
 }
 static boolean ready(OnlineClient n)throws Exception{var in=body(n,"sync");in.readInt();in.readByte();return in.readBoolean();}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int scale=Integer.parseInt(args[0]);System.setProperty("java.awt.headless","true");
  var h=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(h);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));common.initMIDlet(true);Thread.sleep(200);
  var app=(GunnyMIDlet)MIDletBridge.getCurrentMIDlet();if(app.game==null)app.game=new PhoneCanvas(app);var c=app.game;c.running=false;Thread.sleep(100);
  c.net.alive=false;c.net.startupTried=true;c.net.logged=true;c.net.inBattle=true;c.net.phase=3;c.net.controls[0]=true;c.net.myActor=0;
  c.presentation.shutdown();var fake=new MapSoundCheck.Fake();fake.block=true;field=GamePresentation.class.getDeclaredField("sound");field.setAccessible(true);field.set(c.presentation,fake);
  c.presentation.boot=2;c.presentation.music=true;c.mode=14;c.map=12;c.loadTicks=60;c.vip.battleReady=true;
  c.presentation.tick();ok(fake.prefetched.await(2,TimeUnit.SECONDS),"audio prefetch runs during loading");
  ok(!c.localLoadingReady()&&!c.canFinishLoading()&&!c.loadingReady(0),"graphics alone cannot finish local loading");
  ok(body(c.net,"loadpct").readUnsignedByte()==99&&!ready(c.net),"online reports 99 percent and not ready while audio loads");
  c.tickLoading();ok(c.mode==14,"waiting audio stays in loading");
  fake.block=false;fake.resume.countDown();MapSoundCheck.waitFor(()->fake.ready(MapAudio.map(12)));
  ok(c.localLoadingReady()&&ready(c.net)&&body(c.net,"loadpct").readUnsignedByte()==100,"completed prefetch unlocks online readiness");
  ok(!c.canFinishLoading(),"audio readiness does not bypass other players");
  c.net.phase=1;c.tickLoading();ok(c.mode==1,"server release and local preparation enter combat");
  int reads=fake.reads;for(int i=0;i<10000;i++)c.presentation.tick();ok(fake.reads==reads,"combat ticks never reload the music");
  for(int mode:new int[]{1,2,3,14}){c.mode=mode;for(int map=0;map<MapCatalog.COUNT;map++){c.map=map;ok(c.presentation.musicTrack().equals(MapAudio.map(map)),"map music survives battle overlays");}}
  c.mode=5;c.game.winner=0;ok(c.presentation.musicTrack().equals(MapAudio.WIN),"win fanfare");c.game.winner=1;ok(c.presentation.musicTrack().equals(MapAudio.LOSE),"lose fanfare");
  c.mode=10;ok(c.presentation.musicTrack().equals(MapAudio.HALL065),"room keeps original 065");c.mode=6;c.shopReturnMode=10;ok(c.presentation.musicTrack().equals(MapAudio.HALL065),"room shop keeps lobby song");
  c.net.logged=c.net.inBattle=false;c.offlineLobby.opened=false;c.mode=0;ok(c.presentation.musicTrack().equals(MapAudio.MENU),"main menu keeps original 062");
  c.mode=14;c.map=44;c.loadTicks=60;c.vip.battleReady=false;c.presentation.music=false;ok(!c.localLoadingReady(),"muting cannot bypass graphics loading");c.vip.battleReady=true;ok(c.localLoadingReady()&&c.canFinishLoading(),"muted offline loading does not wait for audio");
  c.presentation.music=true;c.suspend();MapSoundCheck.waitFor(()->fake.live==0);ok(c.presentation.playing.isEmpty(),"suspend cancels and releases music");
  c.presentation.tick();MapSoundCheck.waitFor(()->fake.ready(MapAudio.map(44)));ok(fake.live==1,"resume can prepare the current song again");
  c.stop();MapSoundCheck.waitFor(()->fake.live==0);ok(fake.players==fake.closedPlayers,"exit releases every player");
  System.out.println("PASS UiMapAudioCheck: "+checks+" checks at scale "+scale);System.exit(0);
 }
}
