import java.io.*;import java.net.*;import java.net.http.*;import java.nio.file.*;import java.util.*;
public final class ForgeWireCheck {
 interface Packet {void write(DataOutputStream out)throws Exception;}
 static int checks;
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static byte[] call(GunnyServer server,GunnyServer.Session session,String op,Packet packet)throws Exception{var b=new ByteArrayOutputStream();packet.write(new DataOutputStream(b));var result=new ByteArrayOutputStream();Crafting.handle(server,op,session,new DataInputStream(new ByteArrayInputStream(b.toByteArray())),new DataOutputStream(result));return result.toByteArray();}
 static void bad(GunnyServer s,GunnyServer.Session u,String op,Packet packet)throws Exception{try{call(s,u,op,packet);throw new AssertionError("Expected rejection");}catch(IllegalArgumentException e){checks++;}}
 static Packet fusion(int charm,String quote,String key){return out->{out.writeByte(2);out.writeShort(4);out.writeByte(charm);out.writeUTF(quote);out.writeUTF(key);};}
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();store.register("forge-wire@test.local","test-password-123","Forger");var p=store.profile(store.login("forge-wire@test.local","test-password-123").userId);
  Files.createDirectories(ForgeAdmin.file().getParent());Files.deleteIfExists(ForgeAdmin.file());ForgeAdmin.active=ForgeExchangeRules.DEFAULT.clone();
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store,new AdminData(store),"local-forge-admin-test",true)){
   server.admin.tasks.shutdownNow();server.clock.shutdownNow();
   var u=new GunnyServer.Session();u.id=p.id;u.profile=p;u.expansion=true;p.gender=0;p.owned=3;p.shoppingMoney=5000;p.coins=900000;p.craftStones[0]=100;Arrays.fill(p.forgeSupplies,100);
   var http=HttpClient.newHttpClient();String base="http://127.0.0.1:"+server.port();
   ok(http.send(HttpRequest.newBuilder(URI.create(base+"/admin/api/forge-settings")).build(),HttpResponse.BodyHandlers.ofString()).statusCode()==401,"Admin settings require login");
   var login=http.send(HttpRequest.newBuilder(URI.create(base+"/admin/api/login")).header("Origin",base).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString("{\"password\":\"local-forge-admin-test\"}")).build(),HttpResponse.BodyHandlers.ofString());
   ok(login.statusCode()==200,"Admin local login");String cookie=login.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
   var get=http.send(HttpRequest.newBuilder(URI.create(base+"/admin/api/forge-settings")).header("Cookie",cookie).build(),HttpResponse.BodyHandlers.ofString());ok(get.statusCode()==200&&get.body().contains("luck20Price"),"New GET settings endpoint");
   var page=http.send(HttpRequest.newBuilder(URI.create(base+"/admin/")).build(),HttpResponse.BodyHandlers.ofString());ok(page.statusCode()==200&&page.body().contains("id=\"forgeFields\""),"Admin editor served");
   String quote=ForgeAdmin.quote(ForgeAdmin.active);var once=fusion(5,quote,"once");call(server,u,"fusepc",once);
   ok(p.craftStones[0]==84&&p.craftStones[1]==4&&p.forgeSupplies[0]==96&&p.forgeSupplies[6]==96&&p.coins==896000,"100% after additive charm succeeds and charges all four attempts");
   var cfg=ForgeAdmin.map(ForgeAdmin.active);cfg.put("fee",2000);cfg.put("rate2",0);var savedHttp=http.send(HttpRequest.newBuilder(URI.create(base+"/admin/api/forge-settings-save")).header("Cookie",cookie).header("Origin",base).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(Json.write(Map.of("settings",cfg)))).build(),HttpResponse.BodyHandlers.ofString());ok(savedHttp.statusCode()==200&&ForgeAdmin.active[4]==2000,"POST settings applies live and persists");
   call(server,u,"fusepc",once);ok(p.coins==896000&&p.craftStones[1]==4,"Old quote retry returns original transaction after admin change");
   bad(server,u,"fusepc",fusion(5,quote,"stale-quote"));String current=ForgeAdmin.quote(ForgeAdmin.active);call(server,u,"fusepc",fusion(0,current,"failure"));
   ok(p.craftStones[0]==76&&p.craftStones[1]==4&&p.coins==888000&&p.forgeSupplies[0]==92&&p.forgeSupplies[6]==96,"0% fails, consumes two stones, mandatory condenser/fee, no unselected charm");
   bad(server,u,"fusepc",fusion(0,current.replace("2000","0"),"tamper"));
   call(server,u,"forgegoods",out->{out.writeByte(0);out.writeShort(3);out.writeUTF(current);out.writeUTF("goods");});ok(p.shoppingMoney==4850&&p.forgeSupplies[0]==95,"New supplies purchase uses server price");
   call(server,u,"forgegoods",out->{out.writeByte(5);out.writeShort(2);out.writeUTF(current);out.writeUTF("red15-buy");});call(server,u,"forgegoods",out->{out.writeByte(6);out.writeShort(2);out.writeUTF(current);out.writeUTF("gold25-buy");});
   ok(p.shoppingMoney==4150&&p.forgeSupplies[5]==102&&p.forgeSupplies[6]==98,"Wire buys red15 and gold25 into different slots");
   bad(server,u,"forgegoods",out->{out.writeByte(1);out.writeShort(1);out.writeUTF(current);out.writeUTF("old-goods");});bad(server,u,"fusepc",fusion(2,current,"old-fusion"));
   p.forgeLevels[0]=2;p.stones=10;p.luckyCharms=3;
   Packet red15=out->{out.writeByte(0);out.writeByte(0);out.writeByte(0);out.writeByte(2);out.writeByte(1);out.writeByte(1);out.writeBoolean(true);out.writeBoolean(false);out.writeUTF("red15-use");out.writeByte(15);};
   call(server,u,"forgechance",red15);call(server,u,"forgechance",red15);ok(p.stones==9&&p.forgeSupplies[5]==101&&p.forgeSupplies[6]==98&&p.luckyCharms==3,"Explicit red15 wire consumption and retry are isolated");
   var stock=call(server,u,"forgestock",out->{});var tail=new DataInputStream(new ByteArrayInputStream(stock,stock.length-8,8));ok(tail.readInt()==101&&tail.readInt()==98,"Extended stock response appends both new counts after legacy payload");
   p.forgeLevels[0]=15;p.forgeLevels[1]=5;p.forgeProgress[0]=0;p.forgeProgress[1]=3;
   Packet transfer=out->{out.writeByte(0);out.writeByte(0);out.writeByte(0);out.writeByte(1);out.writeByte(15);out.writeShort(0);out.writeByte(5);out.writeShort(3);out.writeUTF("carry");};
   call(server,u,"transferpc",transfer);call(server,u,"transferpc",transfer);ok(p.forgeLevels[0]==1&&p.forgeLevels[1]==15&&p.forgeProgress[1]==0&&p.coins==848000,"Wire transfer costs 40000 once, source +1, no progress copied");
   u.room=1;bad(server,u,"fusepc",fusion(0,current,"in-room"));ok(call(server,u,"forgestock",out->{}).length>1200,"Read-only stock can load in a room");u.room=0;
   bad(server,u,"fusestones",out->{});bad(server,u,"transferforge",out->{});
   var saved=ForgeAdmin.active.clone();ForgeAdmin.active=ForgeExchangeRules.DEFAULT.clone();ForgeAdmin.load();ok(Arrays.equals(saved,ForgeAdmin.active),"Admin settings survive reload");
   cfg.put("fee",-1);try{ForgeAdmin.operation("forge-settings-save",Map.of("settings",cfg));throw new AssertionError("Invalid fee accepted");}catch(IllegalArgumentException e){ok(Arrays.equals(saved,ForgeAdmin.active),"Invalid admin change does not alter live config");}
  }finally{Files.deleteIfExists(ForgeAdmin.file());ForgeAdmin.active=ForgeExchangeRules.DEFAULT.clone();}
  System.out.println("PASS ForgeWireCheck: "+checks+" checks");
 }
}
