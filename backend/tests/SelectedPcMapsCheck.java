import java.net.*;
import java.nio.file.*;
public class SelectedPcMapsCheck {
 public static void main(String[] args)throws Exception {
  int checks=0;
  if(!Files.readString(Path.of("client/src/MapCatalog.java")).equals(Files.readString(Path.of("backend/src/MapCatalog.java"))))throw new AssertionError("Client/server map catalog differs");
  if(GameRelease.accepts(0x474e5967))throw new AssertionError("Old clients lack the selected PC map assets");
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),new CloudStore.Memory())) {
   server.clock.shutdownNow();
   for(int index=0;index<MapCatalog.PVP_COUNT;index++)for(int seed=0;seed<128;seed++)for(int players:new int[]{2,4,6}) {
    int map=MapCatalog.pvpId(index);var ground=server.new Ground(map);var battle=new Battle(ground);battle.seed=seed;battle.start(false);
    if(players==4)battle.configureTeam(1);if(players==6)battle.configureOnlineTeam();
    for(int i=0;i<players;i++) {
     var u=battle.units[i];
     if(u.y>=Battle.H||!ground.solid(u.x-2,u.y)&&!ground.solid(u.x+2,u.y))throw new AssertionError("Bad spawn map="+map+" seed="+seed+" players="+players+" actor="+i+" xy="+u.x+","+u.y);
     checks++;
    }
   }
  }
  System.out.println("PASS SelectedPcMapsCheck: "+checks+" spawns");
 }
}
