import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;

public final class RankingLoginUiCheck {
 static int checks;static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static void shot(PhoneCanvas c)throws Exception{int w=320*c.s,h=(c.wideLayout==null?240:180)*c.s;var im=javax.microedition.lcdui.Image.createImage(w,h);c.paint(im.getGraphics());int[] pixels=new int[w*h];im.getRGB(pixels,0,w,0,0,w,h);var png=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_RGB);png.setRGB(0,0,w,h,pixels,0,w);javax.imageio.ImageIO.write(png,"png",Path.of("D:/gunny/output/ranking-login/ranking-"+w+"x"+h+".png").toFile());}
 static DataInputStream invalid(int sex,int suit)throws Exception{var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeShort(1);out.writeInt(1);out.writeInt(0);out.writeUTF("Bad portrait");out.writeByte(0);out.writeInt(0);out.writeInt(0);out.writeShort(1);out.writeByte(sex);out.writeByte(suit);out.writeBoolean(false);out.writeByte(3);for(int i=0;i<6;i++)out.writeByte(0);return new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int profile=Integer.parseInt(args[0]),scale=profile==1?1:2,testSex=profile==2?0:1,testSuit=profile==3?14:15;
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,(profile==3?180:240)*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,(profile==3?180:240)*scale));common.initMIDlet(true);Thread.sleep(200);
  var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(100);var n=c.net;n.stop();n.alive=false;n.worker=Thread.currentThread();n.endpoint="socket://127.0.0.1:"+args[1];n.email="rank-"+testSex+"-"+testSuit+"@test.local";n.password="test-password-123";c.presentation.boot=2;c.presentation.music=false;c.tutorialDone=true;c.quests.guide.close();c.popup.dismiss();c.entry.offline=false;
  n.probeHealth(3000);var login=n.postOnce("login");n.token=login.readUTF();n.readProfile(login);n.logged=true;c.openLobby();String token=n.token;
  ok(c.gender==testSex&&c.skin==testSuit&&c.coins==12345,"TCP login reads a player wearing an extended shared suit");
  var packet=n.postOnce("ranking");n.readRanking(packet);ok(packet.available()==0&&c.ranking.count==32,"Actual TCP ranking fully consumes every old/new male/female portrait");
  int extended=0;for(int i=0;i<c.ranking.count;i++)if(c.ranking.skin[i]>=10){extended++;ok(c.ranking.head(i)!=null,"Extended costume portrait renders from source assets");}ok(extended==12,"All six shared costumes work for both sexes");
  c.ranking.opened=true;c.ranking.selected=12;shot(c);ok(n.logged&&token.equals(n.token)&&c.mode==0,"Ranking does not disconnect or reset logged-in player");
  for(int[] bad:new int[][]{{0,16},{1,255},{2,0}}){c.ranking.opened=true;n.readRanking(invalid(bad[0],bad[1]));ok(n.logged&&token.equals(n.token)&&c.skin==testSuit&&c.coins==12345&&!c.ranking.opened&&c.ranking.count==0,"Bad optional ranking data preserves authenticated player and wallet");c.popup.dismiss();}
  c.ranking.opened=true;n.readRanking(new DataInputStream(new ByteArrayInputStream(new byte[]{0,1})));ok(n.logged&&!c.ranking.opened,"Truncated optional ranking response is contained");c.popup.dismiss();
  n.readRanking(n.postOnce("ranking"));ok(c.ranking.count==32&&n.logged,"Same TCP session can load ranking again after malformed optional data");
  var original=new ByteArrayOutputStream();var old=new DataOutputStream(original);old.writeShort(1);old.writeInt(99);old.writeInt(0);old.writeUTF("Legacy");old.writeByte(0);old.writeInt(0);old.writeInt(0);n.readRanking(new DataInputStream(new ByteArrayInputStream(original.toByteArray())));ok(c.ranking.count==1&&n.logged,"Legacy ranking without portraits stays compatible");
  n.readProfile(n.postOnce("profile"));ok(n.logged&&n.token.equals(token)&&c.skin==testSuit&&c.coins==12345,"Authenticated profile command still succeeds after ranking recovery");
  n.tcp.close();n.logged=false;n.worker=null;c.stop();System.out.println("PASS RankingLoginUiCheck profile="+profile+": "+checks+" checks");System.exit(0);
 }
}
