import java.io.*;import java.net.*;import java.nio.file.*;
/** Real full-pet TCP negotiation, account persistence and legacy projection. */
public final class FullPetTcpCheck {
 static int checks;static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{
 CloudStore.Memory store=new CloudStore.Memory(true);store.register("full@tcp.test","test-password-123","Full pets");String id=store.login("full@tcp.test","test-password-123").userId;CloudStore.Profile profile=store.profile(id);profile.experience=Progression.experienceForLevel(70);profile.shoppingMoney=999999;
 try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
 server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
 try(PetTcpCheck.Client c=new PetTcpCheck.Client(server.tcpPort(),5,"full@tcp.test")){
 ok(server.sessions.get(c.token).fullPets,"full kind-5 negotiation");
 for(int i=0;i<27;i++){PetState p=c.change("adopt",i,0,1,"adopt:"+i);ok(p.owns(i)&&p.encode().length==1248,"source family persisted "+i);}
 PetState state=c.read(c.call("petstock",null));for(int i=0;i<27;i++)ok(state.owns(i),"complete online bag "+i);
 c.change("toggle",26,0,1,"select:last");
 PetState trained=PetServer.state(profile);trained.gp[26]=PetPcCatalog.XP[59];trained.hunger[26]=5000;trained.upgradeSkills(26,1);profile.petState=java.util.HexFormat.of().formatHex(trained.encode());
 PetState bought=c.change("buy",26,84,2,"buy:modern");ok(bought.items[84]==2,"full protocol buys last source equipment");PetState dressed=c.change("gear",26,84,1,"gear:modern");ok(dressed.gear[2]==84&&dressed.items[84]==1,"full protocol equips modern level-60 item");c.change("buy",26,88,2,"buy:food");PetState fed=c.change("feed",26,88,1,"feed:food");ok(fed.items[88]==1&&fed.hunger[26]==5060,"full protocol feeds additional source food");
 }
 try(PetTcpCheck.Client old=new PetTcpCheck.Client(server.tcpPort(),3,"full@tcp.test")){
 PetState projected=old.read(old.call("petstock",null));ok(projected.active==-1,"old client hides new active family");for(int i=0;i<4;i++)ok(projected.owns(i),"classic projection survives");ok(PetServer.state(profile).owns(26),"legacy read cannot destroy new pet");ok(projected.gear[2]==-1&&PetServer.state(profile).gear[2]==84,"legacy projection hides unsupported gear without unequipping it");
 }
 }
 System.out.println("PASS FullPetTcpCheck: "+checks+" checks");
 }
}
