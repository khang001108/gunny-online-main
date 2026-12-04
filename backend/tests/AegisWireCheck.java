import java.io.*;import java.net.*;import java.nio.file.*;
public final class AegisWireCheck {
 static int checks;static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 public static void main(String[] args)throws Exception{
  Path output=Path.of("D:/gunny/output/aegis");Files.createDirectories(output);
  var store=new CloudStore.Memory();String email="aegis-wire@tcp.test";store.register(email,"test-password-123","Aegis Wire");
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   try(var peer=new TribalTcpCheck.Player(server.tcpPort(),email)){
    var host=server.sessions.get(peer.token);host.profile.giftBags=50;store.rewardRandom.setSeed(123);
    for(int i=0;i<50&&host.profile.angelCounts[8]==0;i++){final int n=i;var response=peer.call("giftopenexp",out->{out.writeByte(1);out.writeUTF("aegis-gift-"+n);});byte[] payload=response.readAllBytes();if(host.profile.angelCounts[8]>0)Files.write(output.resolve("gift-response.bin"),payload);}
    int stock=host.profile.angelCounts[8];ok(stock>=5&&stock<=10,"actual gift RPC grants 5-10 Aegis");
    host.kit[0]=15;host.kit[1]=11;host.kit[2]=12;var room=server.new Room(host,0,1,-1);server.rooms.put(room.id,room);host.room=room.id;for(int i=1;i<4;i++)room.selectedBots[i]=14+i;room.start();room.phase=1;var b=room.battle;b.active=0;b.explicitHumans=true;for(int i=0;i<4;i++){b.units[i].human=true;b.units[i].x=80+i*130;b.units[i].y=room.ground.surface(b.units[i].x,0);}b.units[0].energy=1000;
    room.command(host,1,8,0);ok(b.units[0].aegisHits==3&&host.profile.angelCounts[8]==stock-1,"room command debits exactly one authoritative Aegis");room.command(host,1,8,0);ok(host.profile.angelCounts[8]==stock-1,"network retry never spends again");
    int hp=b.units[0].hp;for(int i=0;i<2;i++){var ball=new Battle.Ball();ball.owner=1;ball.weapon=0;ball.radius=18;ball.damage=100;ball.x=b.units[0].x*256;ball.y=Battle.targetY(b.units[0])*256;b.impact(ball);}ok(b.units[0].hp==hp&&b.units[0].aegisHits==1,"two individual incoming rays consumed two charges");
    for(int i=2;i<4;i++){var ball=new Battle.Ball();ball.owner=0;ball.angel=i==2?11:12;ball.x=b.units[i].x*256;ball.y=Battle.targetY(b.units[i])*256;AngelRules.impact(b,ball);}
    var viewer=new GunnyServer.Session();viewer.async=viewer.actors=viewer.expansion=viewer.equipment=viewer.items=viewer.itemFx=viewer.emptyKit=true;viewer.itemVersion=2;
    try(var out=new DataOutputStream(Files.newOutputStream(output.resolve("snapshot.bin")))){
     out.writeInt(room.count);for(int i=0;i<room.count;i++){var a=room.avatars[i];out.writeInt(a.sex);out.writeInt(a.skin);out.writeInt(a.wornMask);for(int k=0;k<6;k++)out.writeInt(a.look[k]);}server.snapshot(out,room,0,viewer);
    }
   }
  }
  System.out.println("PASS AegisWireCheck: "+checks+" checks and actual gift / snapshot fixtures");
 }
}
