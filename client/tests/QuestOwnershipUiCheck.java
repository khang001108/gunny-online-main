import java.io.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;

/** Reproduces a fresh server-owned mask of zero, followed by real purchases. */
public final class QuestOwnershipUiCheck {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 static byte[] reply(int owned)throws Exception{
  var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
  out.writeByte(3);out.writeByte(0);out.writeByte(0);out.writeInt(0);out.writeInt(0);out.writeByte(12);out.writeByte(0);
  out.writeLong(0);out.writeLong(0);for(int i=0;i<5;i++)out.writeByte(0);
  for(int i=0;i<12;i++)out.writeInt(0); // wallets, material stock, gifts, shopping money
  out.writeByte(0);out.writeByte(0); // no quest rows in this minimal valid page
  out.writeByte(0);for(int i=0;i<12;i++)out.writeInt(0); // parcels + latest grant
  out.writeByte(0x51);out.writeByte(0);out.writeShort(owned);out.writeShort(owned>>>16);
  return bytes.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});System.setProperty("java.awt.headless","true");int scale=Integer.parseInt(args[0]);
  var h=new Headless();var f=Headless.class.getDeclaredField("emulator");f.setAccessible(true);var common=(Common)f.get(h);
  common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));common.initMIDlet(true);Thread.sleep(200);
  var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;c.net.stop();Thread.sleep(100);c.net.logged=true;c.entry.offline=false;c.inventory.onlineLoaded=true;
  for(int mask:new int[]{0,1,1<<19,(1<<19)|1,0}){
   var in=new DataInputStream(new ByteArrayInputStream(reply(mask)));c.quests.read("quests3",in);
   check(in.available()==0,"Complete ownership reply consumed");check(c.owned==mask,"Server mask must remain exact: expected "+mask+", got "+c.owned);
   check(c.inventory.owns(0,0)==((mask&1)!=0),"Bag/shop must not invent the free grenade");
  }
  System.out.println("PASS QuestOwnershipUiCheck: fresh zero ownership, real grenade, high weapon bits and refresh agree with server; scale="+scale);System.exit(0);
 }
}
