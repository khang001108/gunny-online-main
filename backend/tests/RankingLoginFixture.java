import java.net.*;import java.nio.file.*;import java.util.concurrent.*;

/** Loopback-only real TCP fixture, including every original and shared costume. */
public final class RankingLoginFixture {
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();
  for(int sex=0;sex<2;sex++)for(int suit=0;suit<MaleSuitCatalog.COUNT;suit++){
   String email="rank-"+sex+"-"+suit+"@test.local";
   store.register(email,"test-password-123","Rank "+sex+" "+suit);
   var p=store.profile(store.login(email,"test-password-123").userId);
   p.characterChosen=true;p.gender=sex;p.skin=suit;p.custom=false;p.wornMask=3;p.owned=1;
   p.wins=100-sex*16-suit;p.experience=Progression.experienceForLevel(20);p.coins=12345;p.shoppingMoney=23456;
   if(suit>=10)MaleSuitCatalog.grant(p.maleSuits,suit);else p.wardrobe[sex*6]|=1<<suit;
  }
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.startTcp("127.0.0.1",0,16);var finished=new CountDownLatch(1);
   server.http.createContext("/fixture-stop",x->{x.sendResponseHeaders(200,-1);x.close();finished.countDown();});
   Path out=Path.of(args[0]);Files.createDirectories(out);
   Files.writeString(out.resolve("ports.txt"),server.tcpPort()+"\n"+server.port()+"\n");
   System.out.println("RANKING_FIXTURE_TCP="+server.tcpPort());finished.await(5,TimeUnit.MINUTES);
  }
 }
}

