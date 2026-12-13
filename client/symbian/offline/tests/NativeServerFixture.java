import java.net.InetSocketAddress;
import java.nio.file.*;
/** Loopback-only backend with disposable accounts; never uses Supabase/live users. */
public final class NativeServerFixture {
 public static void main(String[] args)throws Exception {
  Path folder=Path.of(args[0]);Files.createDirectories(folder);
  var store=new CloudStore.Memory(true);store.register("native-host@test.invalid","native-test-123","Native Host");store.register("native-guest@test.invalid","native-test-123","Native Guest");
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of(args[1]),store)){
   server.startTcp("127.0.0.1",0,16);Files.writeString(folder.resolve("port.txt"),""+server.tcpPort());System.out.println("native fixture listening on loopback "+server.tcpPort());
   long until=System.currentTimeMillis()+3600000;boolean shot=false;
   while(System.currentTimeMillis()<until&&!Files.exists(folder.resolve("stop"))){for(var room:server.rooms.values())if(room.battle!=null&&room.battle.shotSerial>0)shot=true;Files.writeString(folder.resolve("status.json"),"{\"rooms\":"+server.rooms.size()+",\"shotSeen\":"+shot+",\"connections\":"+server.tcp.active.get()+"}");Thread.sleep(200);}
  }
 }
}
