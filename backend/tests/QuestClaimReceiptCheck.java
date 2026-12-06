import java.io.*;import java.net.*;import java.nio.file.*;import java.time.*;import java.util.*;import java.util.concurrent.*;

/** Receipt results must remain truthful across devices, wire versions and races. */
public final class QuestClaimReceiptCheck {
 static int checks;static synchronized void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static byte[] call(QuestService q,GunnyServer.Session s,String op,int slot,String ticket)throws Exception{var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);if(!op.startsWith("questattend")){out.writeByte(0);out.writeByte(0);if(slot>=0){out.writeByte(slot);out.writeUTF(ticket);}}var result=new ByteArrayOutputStream();for(int retry=0;retry<5;retry++){try{result.reset();q.handle(op,s,new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),new DataOutputStream(result));return result.toByteArray();}catch(IllegalStateException busy){if(retry==4||!busy.getMessage().startsWith("Sổ nhiệm vụ đang bận"))throw busy;Thread.yield();}}throw new AssertionError("Unreachable");}
 static boolean granted(byte[] reply){ok(reply.length>=2&&reply[reply.length-2]==0x52,"New claim response identifies receipt result");return reply[reply.length-1]!=0;}
 static QuestBook load(QuestService q,String id)throws Exception{return QuestService.decode(Json.str(q.db.call(id,"load",Map.of()),"state"));}
 static int gifts(QuestBook b){int total=0;for(var p:b.parcels)if(p!=null)total+=p.quantity;return total;}
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();var s=Expansion780Check.session(store,"ReceiptTester",5);s.profile.coins=100;s.profile.shoppingMoney=200;
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();var q=server.quests;q.clock=Clock.fixed(Instant.parse("2026-12-06T08:00:00Z"),ZoneOffset.UTC);
   call(q,s,"quests3",-1,"");var b=load(q,s.id);String ticket=QuestService.ticket(b,b.rows[15]);
   ok(granted(call(q,s,"questclaim3",15,ticket)),"First claim announces a new award");int quantity=gifts(load(q,s.id)),coins=s.profile.coins,money=s.profile.shoppingMoney;
   ok(!granted(call(q,s,"questclaim3",15,ticket)),"Retry acknowledges an already applied receipt");
   var fresh=new QuestService(server);fresh.clock=q.clock;var other=new GunnyServer.Session();other.id=s.id;other.profile=store.profile(s.id);
   call(fresh,other,"quests3",-1,"");ok(load(fresh,s.id).rows[15].claimed,"Fresh device/service loads claimed state from account ledger");
   ok(!granted(call(fresh,other,"questclaim3",15,ticket)),"Another device cannot announce a second award");
   call(fresh,other,"questclaim2",15,ticket);call(fresh,other,"questclaim",15,ticket);
   ok(gifts(load(q,s.id))==quantity&&s.profile.coins==coins&&s.profile.shoppingMoney==money,"Legacy/current clients share the same receipt without duplicate goods or money");
   int[] progress=new int[QuestData.COUNT];progress[QuestData.PVP_WIN]=3;q.event(s.id,"test-combat",progress,0);b=load(q,s.id);String concurrent=QuestService.ticket(b,b.rows[17]);
   var pool=Executors.newFixedThreadPool(8);try{
    var start=new CountDownLatch(1);List<Future<Boolean>> jobs=new ArrayList<>();
    for(int i=0;i<8;i++)jobs.add(pool.submit(()->{start.await();return granted(call(q,s,"questclaim3",17,concurrent));}));start.countDown();int awards=0;for(var job:jobs)if(job.get())awards++;ok(awards==1,"Concurrent claim reports exactly one newly applied award");
   }finally{pool.shutdownNow();}
   int after=gifts(load(q,s.id));ok(after>quantity&&load(q,s.id).rows[17].claimed,"Concurrent claim stores parcels and completion together");
   var attendance=Executors.newFixedThreadPool(8);try{
    var start=new CountDownLatch(1);List<Future<Boolean>> jobs=new ArrayList<>();for(int i=0;i<8;i++)jobs.add(attendance.submit(()->{start.await();var in=new DataInputStream(new ByteArrayInputStream(call(q,s,"questattendance",-1,"")));in.readInt();in.readInt();in.readUnsignedByte();return in.readBoolean();}));start.countDown();int awarded=0;for(var job:jobs)if(job.get())awarded++;ok(awarded==1,"Concurrent daily check-in also announces only one award");
   }finally{attendance.shutdownNow();}
   b=load(q,s.id);ok(b.attendanceCount==1&&gifts(b)==after+2,"Only two attendance gifts and one check-in are persisted");
   q.clock=Clock.offset(q.clock,Duration.ofDays(1));call(q,s,"quests3",-1,"");ok(load(q,s.id).rows[15].ready(),"Next real server day legitimately opens the daily login mission");
   ok(!granted(call(q,s,"questclaim3",15,ticket)),"Yesterday's receipt cannot award again after rollover");b=load(q,s.id);ok(granted(call(q,s,"questclaim3",15,QuestService.ticket(b,b.rows[15]))),"Today's own receipt can award once");
  }
  System.out.println("PASS QuestClaimReceiptCheck: "+checks+" checks");
 }
}
