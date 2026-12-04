import java.io.*;import java.net.*;import java.nio.file.*;
public final class AngelEconomyWireCheck {
 static int checks;static void ok(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();String email="angel-stock@tcp.test";store.register(email,"test-password-123","Angel Stock");
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   try(var peer=new TribalTcpCheck.Player(server.tcpPort(),email)){
    var host=server.sessions.get(peer.token);host.profile.shoppingMoney=10000;
    var state=peer.call("angelstock",o->{});for(int i=0;i<AngelRules.COUNT;i++)ok(state.readInt()==0,"new accounts start with zero angels");ok(state.readInt()==10000&&state.available()==0,"exact stock response");
    for(int i=0;i<4;i++){final int item=i;var bought=peer.call("angelbuy",o->{o.writeByte(item);o.writeShort(1);o.writeUTF("purchase:"+item);});for(int k=0;k<AngelRules.COUNT;k++)ok(bought.readInt()==(k<=i?1:0),"TCP purchase counts");bought.readInt();ok(bought.available()==0,"purchase response consumed");peer.call("angelbuy",o->{o.writeByte(item);o.writeShort(1);o.writeUTF("purchase:"+item);});}
    ok(host.profile.shoppingMoney==9750,"all prices and duplicate purchase protection");
    for(int i=4;i<AngelRules.COUNT;i++){final int item=i;peer.call("angelbuy",o->{o.writeByte(item);o.writeShort(10);o.writeUTF("bulk:"+item);});peer.call("angelbuy",o->{o.writeByte(item);o.writeShort(10);o.writeUTF("bulk:"+item);});ok(host.profile.angelCounts[i]==10,"counted new item bulk purchase and retry");}
    ok(host.profile.shoppingMoney==7250,"bulk combat-item total");
    peer.call("buycraft",o->{o.writeByte(0);o.writeShort(7);o.writeUTF("bulk-stones");});int stones=host.profile.stones;peer.call("buycraft",o->{o.writeByte(0);o.writeShort(7);o.writeUTF("bulk-stones");});ok(stones>=7&&host.profile.stones==stones&&host.profile.shoppingMoney==7250-7*ForgeRules.price(0),"bulk stones over actual TCP are charged once");
    host.kit[0]=10;host.kit[1]=11;host.kit[2]=14;var room=server.new Room(host,0,1,-1);server.rooms.put(room.id,room);host.room=room.id;for(int i=1;i<4;i++)room.selectedBots[i]=14+i;room.start();room.phase=1;var b=room.battle;b.active=0;b.explicitHumans=true;b.units[0].human=true;b.units[0].hp=1000;b.units[0].maxHp=12000;b.units[0].maxEnergy=b.units[0].energy=1000;
    boolean flat=false;for(int point:room.ground.spawnPoints()){int x=point&1023,y=(point>>10)&511;if(x>=300)continue;if(room.ground.surface(x-6,y-18)==y&&room.ground.surface(x+6,y-18)==y){b.units[0].x=x;b.units[0].y=y;flat=true;break;}}ok(flat,"deterministic flat firing point for self-heal fixture");for(int i=1;i<4;i++)b.units[i].x=400+i*40;
    Path output=Path.of("D:/gunny/output/angels");Files.createDirectories(output);
    b.shotObserver=()->{room.captureShot();try{var v=new GunnyServer.Session();v.async=v.actors=v.expansion=v.items=v.itemFx=v.emptyKit=true;v.itemVersion=2;var bytes=new ByteArrayOutputStream();server.snapshot(new DataOutputStream(bytes),room,0,v);Files.write(output.resolve("server-shot-start.bin"),bytes.toByteArray());}catch(IOException e){throw new IllegalStateException(e);}};
    room.command(host,1,8,0);ok(b.angelShot==10&&host.profile.angelCounts[0]==1&&b.units[0].hp==1000,"selecting only holds angel; no debit or immediate heal");
    room.command(host,2,1,0);room.command(host,3,2,-(1+90*128+25));ok(host.profile.angelCounts[0]==0&&b.units[0].angelCounts[0]==0&&b.bursts==1,"actual throw consumes one authoritative item");room.command(host,3,2,-(1+90*128+25));ok(host.profile.angelCounts[0]==0,"repeated network command cannot consume twice");
    int stock=store.angelDebit(host.id,0,room.match+":0:10")[0];ok(stock==0,"database receipt retry remains zero");
    for(int tick=0;tick<150&&b.units[0].angelHoly==0;tick++)b.tick();ok(b.units[0].angelHoly==2&&b.units[0].hp==4000,"server physical throw heals only on collision");
    var viewer=new GunnyServer.Session();viewer.async=viewer.actors=viewer.expansion=viewer.items=viewer.itemFx=viewer.emptyKit=true;viewer.itemVersion=2;var bytes=new ByteArrayOutputStream();server.snapshot(new DataOutputStream(bytes),room,0,viewer);Files.write(output.resolve("server-snapshot.bin"),bytes.toByteArray());
   }
  }
  System.out.println("PASS AngelEconomyWireCheck: "+checks+" checks");
 }
}
