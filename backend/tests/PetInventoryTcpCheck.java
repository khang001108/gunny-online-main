import java.net.*;import java.nio.file.*;import java.io.*;
public final class PetInventoryTcpCheck {
 static int checks;static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{
  CloudStore.Memory store=new CloudStore.Memory(true);String email="pieces@tcp.test";store.register(email,"test-password-123","Fragments");String id=store.login(email,"test-password-123").userId;CloudStore.Profile profile=store.profile(id);profile.shoppingMoney=10000;profile.experience=Progression.experienceForLevel(25);
  try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   try(PetTcpCheck.Client client=new PetTcpCheck.Client(server.tcpPort(),6,email)){
    ok(server.sessions.get(client.token).petInventory,"kind 6 negotiates inventory extension");
    PetState p=client.change("fragmentbuy",13,0,4,"pieces");ok(p.fragments[13]==4&&profile.shoppingMoney==9500,"server authoritatively prices fragments");p=client.change("fragmentbuy",13,0,4,"pieces");ok(p.fragments[13]==4&&profile.shoppingMoney==9500,"fragment purchase retry cannot double debit/grant");
    p=client.change("adopt",13,0,1,"combine");ok(p.owns(13)&&p.fragments[13]==0&&p.active==-1,"combine debits four fragments without automatic activation");p=client.change("adopt",13,0,1,"combine");ok(p.owns(13)&&p.fragments[13]==0,"combine response retry remains idempotent");
    p=client.change("aux",0,15,1,"aux");ok(p.auxiliary==15,"auxiliary selection persisted on authenticated profile");p=client.read(client.call("petstock",null));ok(p.encode().length==1360&&p.auxiliary==15,"V4 stock response contains auxiliary and fragment data");
   }
   try(PetTcpCheck.Client old=new PetTcpCheck.Client(server.tcpPort(),5,email)){DataInputStream in=old.call("petstock",null);ok(in.readInt()==3,"old kind-5 client receives original V3 schema");ok(PetServer.state(profile).auxiliary==15,"legacy read does not erase modern profile fields");}
  }
  System.out.println("PASS PetInventoryTcpCheck: "+checks+" checks");
 }
}
