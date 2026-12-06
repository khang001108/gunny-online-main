import java.net.*;import java.nio.file.*;import java.time.*;import java.util.concurrent.*;

/** Two clean MIDP installs share one account and one server-side quest ledger. */
public final class QuestReinstallFixture {
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();store.register("reinstall@test.local","test-password-123","Reinstall Test");var p=store.profile(store.login("reinstall@test.local","test-password-123").userId);
  p.characterChosen=true;p.owned=31;p.coins=100;p.shoppingMoney=200;p.experience=Progression.experienceForLevel(5);
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.quests.clock=Clock.fixed(Instant.parse("2026-12-06T08:00:00Z"),ZoneOffset.UTC);
   int[] delta=new int[QuestData.COUNT];delta[QuestData.PVP_PLAY]=3;delta[QuestData.PVP_WIN]=3;delta[QuestData.KILL]=10;delta[QuestData.HIT]=30;delta[QuestData.FORGE]=20;
   server.quests.event(p.id,"fixture-progress",delta,0);server.startTcp("127.0.0.1",0,8);
   var finished=new CountDownLatch(1);server.http.createContext("/fixture-stop",x->{x.sendResponseHeaders(200,-1);x.close();finished.countDown();});
   Path dir=Path.of(args[0]);Files.createDirectories(dir);Files.writeString(dir.resolve("ports.txt"),server.tcpPort()+"\n"+server.port()+"\n");System.out.println("QUEST_REINSTALL_TCP="+server.tcpPort());finished.await(10,TimeUnit.MINUTES);
  }
 }
}
