import java.io.*;import java.net.*;import java.nio.file.*;
/** Actual TCP API kind 3, plus an old kind-1 client on the same server. */
public final class PetTcpCheck {
 static int checks;static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 interface Writer{void write(DataOutputStream out)throws Exception;}
 static final class Client implements AutoCloseable{
  final Socket socket;final DataInputStream in;final DataOutputStream out;final int kind;String token="";
  Client(int port,int kind,String email)throws Exception{this.kind=kind;socket=new Socket("127.0.0.1",port);socket.setSoTimeout(10000);in=new DataInputStream(socket.getInputStream());out=new DataOutputStream(socket.getOutputStream());token=call("login",o->{o.writeUTF(email);o.writeUTF("test-password-123");}).readUTF();}
  DataInputStream call(String op,Writer writer)throws Exception{
   ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream payload=new DataOutputStream(b);payload.writeInt(GunnyServer.MAGIC);payload.writeUTF(op);if(writer!=null)writer.write(payload);byte[] bytes=b.toByteArray();
   out.writeInt(GameRelease.WIRE_MAGIC);out.writeByte(kind);out.writeInt(0x3ffff);out.writeUTF(token);out.write(new byte[]{0,1,2});out.writeInt(bytes.length);out.write(bytes);out.flush();ok(in.readInt()==200,"TCP HTTP status");int len=in.readInt();DataInputStream response=new DataInputStream(new ByteArrayInputStream(in.readNBytes(len)));int status=response.readUnsignedByte();if(status!=0)throw new IllegalArgumentException(response.readUTF());return response;
  }
  PetState change(String op,int pet,int item,int quantity,String key)throws Exception{return read(call("petdo",o->{o.writeUTF(op);o.writeByte(pet);o.writeByte(item);o.writeShort(quantity);o.writeUTF(key);}));}
  PetState read(DataInputStream in)throws Exception{PetState p=new PetState();p.read(in);int money=in.readInt();ok(money>=0&&in.available()==0,"full pet bag and wallet frame");return p;}
  public void close()throws IOException{socket.close();}
 }
 public static void main(String[] args)throws Exception{
  CloudStore.Memory store=new CloudStore.Memory(true);for(String email:new String[]{"pets@tcp.test","legacy@tcp.test"}){store.register(email,"test-password-123",email.startsWith("pets")?"Pet TCP":"Old TCP");CloudStore.Profile p=store.profile(store.login(email,"test-password-123").userId);p.experience=Progression.experienceForLevel(30);p.shoppingMoney=10000;}
  try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   store.register("petfx@tcp.test","test-password-123","Pet FX");
   try(Client fx=new Client(server.tcpPort(),4,"petfx@tcp.test")){
    ok(server.sessions.get(fx.token).pets&&server.sessions.get(fx.token).petFx,"kind 4 negotiates original Pet impact extension");
   }

   try(Client pet=new Client(server.tcpPort(),3,"pets@tcp.test");Client old=new Client(server.tcpPort(),1,"legacy@tcp.test")){
    ok(server.sessions.get(pet.token).pets&&!server.sessions.get(old.token).pets,"new pets protocol never silently extends old packets");
    PetState p=pet.read(pet.call("petstock",null));ok(p.empty(),"new account starts without Offline pet data");p=pet.change("adopt",0,0,1,"adopt");ok(p.active==0,"real account adoption");pet.change("buy",0,0,1,"food");p=pet.change("feed",0,0,1,"eat");ok(p.items[0]==0&&p.gp[0]==5000,"original food XP and server-side debit");p=pet.change("feed",0,0,1,"eat");ok(p.items[0]==0&&p.gp[0]==5000,"lost response retry after last food was consumed");
    boolean rejected=false;try{pet.change("feed",0,0,1,"eat-again");}catch(IllegalArgumentException e){rejected=e.getMessage().startsWith("PET_REJECT:");}ok(rejected,"known rejection distinguished from ambiguous service failure");
    old.call("profile",null);ok(!server.sessions.get(old.token).pets,"old account remains on its original protocol");
    // Real room authority/sequence handling for new pet commands, with no HTTP shortcut.
    GunnyServer.Session session=server.sessions.get(pet.token);GunnyServer.Room room=server.new Room(session,0,0,0,false);room.ground=server.new Ground(0);room.battle=new Battle(room.ground);room.battle.start(true);room.battle.active=0;room.phase=1;session.room=room.id;session.sequence=0;server.rooms.put(room.id,room);
    PetState fighter=new PetState();fighter.change("adopt",0,0,1,30,10000);fighter.gp[0]=PetPcCatalog.XP[7];fighter.equipped[0][0]=25;PetCombat.bind(room.battle,0,fighter);room.battle.units[0].pet.mp=100;
    room.command(session,1,9,0);ok(room.battle.units[0].pet.projectile==25&&room.battle.units[0].pet.mp==80,"authoritative room accepts pet command kind 9");room.command(session,1,9,0);ok(room.battle.units[0].pet.mp==80,"same room sequence cannot debit pet MP twice");
    room.battle.balls[0]=room.battle.make(45,60);room.battle.ballCount=1;
    try(DataOutputStream snapshot=new DataOutputStream(Files.newOutputStream(Path.of("backend/build/pet-snapshot.bin")))){server.snapshot(snapshot,room,0,session);}
    session.pets=false;try(DataOutputStream snapshot=new DataOutputStream(Files.newOutputStream(Path.of("backend/build/pet-legacy-snapshot.bin")))){server.snapshot(snapshot,room,0,session);}session.pets=true;
    session.petFx=true;room.battle.blastCount=1;room.battle.blasts[0]=new Battle.Blast();room.battle.blasts[0].petSkill=25;room.battle.blasts[0].weapon=room.battle.units[0].weapon;
    try(DataOutputStream snapshot=new DataOutputStream(Files.newOutputStream(Path.of("backend/build/pet-fx-snapshot.bin")))){server.snapshot(snapshot,room,0,session);}
    session.room=0;server.rooms.remove(room.id);
    Files.write(Path.of("backend/build/pet-tcp-state.bin"),pet.read(pet.call("petstock",null)).encode());
   }
   try(Client reconnect=new Client(server.tcpPort(),3,"pets@tcp.test")){PetState p=reconnect.read(reconnect.call("petstock",null));ok(p.gp[0]==5000&&p.items[0]==0&&p.active==0,"new TCP session sees the same pet bag");}
  }
  System.out.println("PASS PetTcpCheck: "+checks+" checks");
 }
}
