import java.io.*;import java.net.*;import java.nio.file.*;

/** Real TCP loadout IDs, authoritative commands and a fixture for the actual client decoder. */
public final class BattlePropsWireCheck {
 static int checks;static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static final class Peer extends TribalTcpCheck.Player {
  int[] kit;
  Peer(int port,String email)throws Exception{super(port,email);kit=new int[]{7,8,9};}
  DataInputStream call(String op,Tcp768Check.Writer writer)throws Exception{
   byte[] body=Tcp768Check.body(op,writer);out.writeInt(TcpGameServer.MAGIC);out.writeByte(1);out.writeInt(flags);out.writeUTF(token);
   int[] k=kit==null?new int[]{0,1,2}:kit;for(int id:k)out.writeByte(id);out.writeInt(body.length);out.write(body);out.flush();
   ok(in.readInt()==200,"TCP status");return Tcp768Check.ok(in.readNBytes(in.readInt()));
  }
 }
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();String email="new-props@tcp.test";store.register(email,"test-password-123","New props");
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   try(var p=new Peer(server.tcpPort(),email)){
    var host=server.sessions.get(p.token);var enemy=Matchmaking680Check.person(store,928);
    var r=server.new Room(host,0,0,-1);r.members[1]=enemy;host.room=enemy.room=r.id;server.rooms.put(r.id,r);r.refreshWaiting();
    var lobby=p.call("loadout",o->{for(int id:p.kit)o.writeByte(id);});
    Path folder=Path.of("D:/gunny/output/battle-props");Files.createDirectories(folder);Files.write(folder.resolve("server-lobby.bin"),lobby.readAllBytes());
    var flags=new ByteArrayOutputStream();var flagOut=new DataOutputStream(flags);
    for(boolean flag:new boolean[]{host.equipment,host.actors,host.modern,host.async,host.events,host.social,host.expansion,host.matchmaking,host.roomFix,host.waitBot,host.items,host.tribal,host.playerUi,host.vip,host.clock793})flagOut.writeBoolean(flag);
    Files.write(folder.resolve("server-lobby-flags.bin"),flags.toByteArray());ok(Battle.validKit(host.kit)&&host.kit[0]==7&&host.kit[2]==9,"new IDs survive TCP header and loadout command");
    for(int i=0;i<AngelRules.COUNT;i++)host.profile.angelCounts[i]=3;r.start();r.phase=1;var b=r.battle;b.explicitHumans=true;b.active=0;b.units[0].human=true;b.wind=17;
    for(int i=0;i<2;i++){b.units[i].maxHp=b.units[i].hp=8000;b.units[i].maxEnergy=b.units[i].energy=600;}
    r.command(host,1,8,0);ok(b.piercingShot,"server executes pierce");r.command(host,2,8,1);ok(b.wind==-17,"server executes wind reversal");r.command(host,3,8,2);ok(!b.nuclearShot&&b.units[0].energy==460,"server rejects nuclear combined with earlier buffs");b.beginTurn(0);r.command(host,4,8,2);ok(b.nuclearShot&&b.units[0].energy==490,"server executes standalone nuclear");
    r.command(host,5,8,2);ok(b.units[0].energy==490,"server rejects spent slot");
    b.piercingShot=true;b.units[0].attackBuff=1000;b.units[1].armorBuff=1000;b.units[1].armorItem=11;b.units[1].kit[0]=10;
    b.ballCount=1;b.balls[0]=b.make(45,60);b.balls[0].x=330*256;b.balls[0].y=170*256;
    Battle.Ball impact=b.make(45,60);impact.x=b.units[1].x*256;impact.y=Battle.targetY(b.units[1])*256;b.impact(impact);b.blasts[b.blastCount-1].time=10;
    var viewer=new GunnyServer.Session();viewer.async=viewer.actors=viewer.expansion=viewer.items=viewer.itemFx=viewer.emptyKit=true;viewer.itemVersion=2;
    var data=new ByteArrayOutputStream();server.snapshot(new DataOutputStream(data),r,0,viewer);
    Files.write(folder.resolve("server-snapshot.bin"),data.toByteArray());
    ok(!r.chunks.isEmpty()||r.chunkFrames!=null,"new states can be captured in playback chunks");
    b.ballCount=b.blastCount=b.bursts=b.settle=0;b.beginTurn(0);
    var u=b.units[0];u.hp=1000;u.maxHp=5000;u.maxEnergy=u.energy=1000;u.itemUsed=0;u.kit[0]=10;u.kit[1]=11;u.kit[2]=12;host.profile.angelCounts[0]=host.profile.angelCounts[1]=1;
    r.command(host,6,3,2);ok(b.boost==50,"authoritative server accepts ordinary buff first");int energy=u.energy;
    r.command(host,7,8,0);ok(u.itemUsed==0&&u.hp==1000&&u.energy==energy,"server rejects angel after other buff without spending");
    b.beginTurn(0);r.command(host,8,8,0);ok(u.itemUsed==1&&b.angelShot==10&&u.hp==1000&&host.profile.angelCounts[0]==1,"server arms angel on fresh turn without instant heal/debit");energy=u.energy;
    r.command(host,9,3,2);r.command(host,10,8,1);ok(b.boost==0&&u.itemUsed==1&&u.energy==energy,"server rejects subsequent ordinary buff and second angel");
    b.beginTurn(0);u.kit[0]=1;u.itemUsed=0;u.energy=1000;u.rage=100;host.arsenal=true;host.profile.owned|=1<<4;
    r.command(host,11,8,0);ok(b.freezeShot,"server arms ice as exclusive throw");energy=u.energy;int weapon=u.weapon,hp=u.hp;
    r.command(host,12,3,3);r.command(host,13,3,5);r.command(host,14,5,4);
    ok(b.freezeShot&&!b.pow&&u.hp==hp&&u.energy==energy&&u.rage==100&&u.weapon==weapon,"authoritative ice blocks healing, POW and weapon switching without debit");
    b.beginTurn(0);u.flyCooldown=0;u.itemUsed=0;u.energy=1000;r.command(host,15,3,4);ok(b.fly,"server arms exclusive plane");energy=u.energy;
    r.command(host,16,3,2);r.command(host,17,8,0);ok(b.fly&&!b.freezeShot&&b.boost==0&&u.itemUsed==0&&u.energy==energy,"plane cannot be canceled into damage buff or ice");
   }
  }
  System.out.println("PASS BattlePropsWireCheck: "+checks+" checks, actual TCP and server snapshot exported");
 }
}
