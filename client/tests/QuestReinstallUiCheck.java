import java.io.*;import java.nio.file.*;import java.util.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.*;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;import org.microemu.MIDletBridge;

public final class QuestReinstallUiCheck {
 static int checks;static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static void query(PhoneCanvas c,String op)throws Exception{var in=c.net.postOnce(op);c.quests.read(op,in);ok(in.available()==0,"Full quest reply consumed");}
 static String stock(PhoneCanvas c)throws Exception{var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeInt(c.coins);out.writeInt(c.experience);out.writeInt(c.shoppingMoney);out.writeInt(c.economy.onlineStones);for(int n:c.economy.onlineMaterials)out.writeInt(n);for(int n:c.vip.cards)out.writeInt(n);for(var p:c.quests.gifts.online)if(p!=null)p.write(out);return Base64.getEncoder().encodeToString(bytes.toByteArray());}
 public static void main(String[] args)throws Exception{
  Thread.setDefaultUncaughtExceptionHandler((t,e)->{e.printStackTrace();System.exit(1);});int profile=Integer.parseInt(args[0]),scale=profile==1?1:2;boolean first=args[2].equals("claim");
  var h=new Headless();var f=Headless.class.getDeclaredField("emulator");f.setAccessible(true);var common=(Common)f.get(h);common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  var display=(J2SEDeviceDisplay)DeviceFactory.getDevice().getDeviceDisplay();display.setDisplayRectangle(new Rectangle(0,0,320*scale,240*scale));display.setDisplayPaintable(new Rectangle(0,0,320*scale,240*scale));common.initMIDlet(true);Thread.sleep(200);
  var c=((GunnyMIDlet)MIDletBridge.getCurrentMIDlet()).game;c.running=false;Thread.sleep(100);var n=c.net;n.stop();n.alive=false;n.worker=Thread.currentThread();n.endpoint="socket://127.0.0.1:"+args[1];n.email="reinstall@test.local";n.password="test-password-123";c.presentation.boot=2;c.presentation.music=false;c.tutorialDone=true;c.popup.dismiss();c.quests.guide.close();n.probeHealth(3000);var login=n.postOnce("login");n.token=login.readUTF();n.readProfile(login);n.logged=true;c.openLobby();var q=c.quests;q.scope=1;q.category=q.page=0;q.opened=true;q.view=1;
  query(c,"quests3");var props=new Properties();Path record=Path.of("D:/gunny/output/quest-reinstall/claimed.properties");
  if(first){int claims=0;while(q.count>0&&q.rows[0].ready()){
    var row=q.rows[0];if(row.id!=15&&!props.containsKey("ticket")){props.setProperty("ticket",row.ticket);props.setProperty("slot",""+row.slot);}
    q.claimSlot=row.slot;q.claimTicket=row.ticket;query(c,"questclaim3");ok(c.toast.startsWith("Đã nhận"),"Fresh receipt announces its real award");ok(++claims<100,"Claims bounded by the available account missions");
   }
   ok(claims>=5&&props.containsKey("ticket"),"First E6 install claims several completed online missions");props.setProperty("stock",stock(c));props.setProperty("claims",""+claims);try(var out=Files.newOutputStream(record)){props.store(out,"Server-backed quest regression");}System.out.println("First install claimed "+claims+" missions");
  }else{
   try(var in=Files.newInputStream(record)){props.load(in);}ok(q.onlineReady[0]==0,"Fresh E72 install sees the same missions already claimed");ok(stock(c).equals(props.getProperty("stock")),"Wallet and unopened gifts carry over from the same Online account");
   q.claimSlot=Integer.parseInt(props.getProperty("slot"));q.claimTicket=props.getProperty("ticket");query(c,"questclaim3");ok(stock(c).equals(props.getProperty("stock")),"Replaying an old ticket after reinstall adds no reward");System.out.println("Duplicate response message: "+c.toast);ok(c.toast.equals("Phần thưởng này đã được nhận trước đó."),"Duplicate receipt must not announce a new award");
   byte[] reply=n.postOnce("questclaim3").readAllBytes();q.read("questclaim3",new DataInputStream(new ByteArrayInputStream(Arrays.copyOf(reply,reply.length-2))));ok(c.toast.equals("Đã cập nhật nhiệm vụ. Kiểm tra túi quà."),"Older server reply without receipt status gives a neutral confirmation");ok(stock(c).equals(props.getProperty("stock")),"Legacy reply handling never adds reward locally");
  }
  n.tcp.close();n.logged=false;n.worker=null;c.stop();System.out.println("PASS QuestReinstallUiCheck profile="+profile+" phase="+args[2]+": "+checks+" checks");System.exit(0);
 }
}
