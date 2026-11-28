import java.net.*;
import java.nio.file.*;
import java.io.*;

/** Final snapshots preserve last playback segment then deliver server HP/winner. */
public final class FinalSnapshotHF46Check {
 static int checks;
 static void ok(boolean x,String why){if(!x)throw new AssertionError(why);checks++;}
 static DataInputStream packet(GunnyServer.Room room,GunnyServer.Session s,int completed,int cached)throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  room.chunkPacket(new DataOutputStream(bytes),s,0,room.battle.turn,completed,cached);
  return new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
 }
 static void finalState(DataInputStream in,int expectedTurn)throws Exception{
  ok(in.readUnsignedByte()==0,"authoritative snapshot stage");
  ok(in.readInt()==expectedTurn,"turn");
  in.skipBytes(1+2+2+2);ok(in.readByte()==0&&in.readBoolean(),"server winner and over");
  in.skipBytes(4+2+4+4+2+1+2+2+2+2);int buffs=in.readUnsignedByte();in.skipBytes(buffs);
  in.skipBytes(6);ok(in.readUnsignedShort()==2000,"winner HP preserved");
  in.skipBytes(17*2);in.readBoolean();
  in.skipBytes(6);ok(in.readUnsignedShort()==0,"loser HP zero");
 }
 public static void main(String[] args)throws Exception{
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),new CloudStore.Memory())){
   server.clock.shutdownNow();
   var player=new GunnyServer.Session();player.id="test";player.profile=new CloudStore.Profile("test","test");player.profile.name="test";player.prefetch=player.chunks=player.async=true;player.lastSeen=System.currentTimeMillis();
   var room=server.new Room(player,0,0,-1);room.ground=room.newGround(0);room.battle=new Battle(room.ground);room.battle.start(true);room.battle.units[0].hp=2000;room.battle.units[1].hp=0;room.battle.units[1].dead=true;
   room.battle.winner=0;room.battle.over=true;room.phase=2;int turn=room.battle.turn;
   room.chunkBegin(3);room.chunkFlush(true);ok(room.chunks.size()==1&&room.chunkTerminal,"terminal chunk created");
   var pending=packet(room,player,-1,-1);ok(pending.readUnsignedByte()==4,"last animation still delivered");ok(!room.checkpointActive(player),"no premature checkpoint");ok(pending.readInt()==0,"terminal index");
   finalState(packet(room,player,0,0),turn);ok(room.checkpointActive(player),"final ACK path available");
   finalState(packet(room,player,-1,-1),turn);ok(room.checkpointActive(player),"repeated poll safe");
   player.checkpointRoom=player.checkpointTurn=-1;player.chunkDelivered=-1;room.chunks.clear();room.chunkTerminal=false;
   finalState(packet(room,player,-1,-1),turn);ok(room.checkpointActive(player),"missing terminal recovered");
  }
  System.out.println("PASS FinalSnapshotHF46Check: "+checks+" checks");
 }
}
