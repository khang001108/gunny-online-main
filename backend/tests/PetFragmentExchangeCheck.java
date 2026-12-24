import java.io.*;
import java.net.*;
import java.nio.file.*;

public final class PetFragmentExchangeCheck {
 static int checks;
 static void ok(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  CloudStore.Memory store=new CloudStore.Memory(true);
  String email="shards@tcp.test";store.register(email,"test-password-123","Shard Exchange");
  String id=store.login(email,"test-password-123").userId;CloudStore.Profile p=store.profile(id);p.coins=100;p.shoppingMoney=1000;
  try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   try(PetTcpCheck.Client c=new PetTcpCheck.Client(server.tcpPort(),6,email)){
    try{c.change("fragmentgrant",0,0,5,"unauthorized");throw new AssertionError("Expected permission rejection");}catch(IllegalArgumentException expected){checks++;}
    ok(PetServer.state(p).fragments[0]==0,"Normal accounts cannot grant fragments");
    p.testCheats=true;c.change("fragmentgrant",0,0,5,"grant");c.change("fragmentgrant",0,0,5,"grant");
    ok(PetServer.state(p).fragments[0]==5,"Admin grant is durable and idempotent");
    c.change("adopt",0,0,1,"claim");ok(PetServer.state(p).owns(0)&&PetServer.state(p).fragments[0]==1,"Four shards grant one base pet at any owner level");
    for(int retry=0;retry<2;retry++){
     DataInputStream in=c.call("petdo",out->{out.writeUTF("fragmentexchange");out.writeByte(0);out.writeByte(0);out.writeShort(1);out.writeUTF("exchange");});
     PetState state=new PetState();state.read(in);ok(in.readInt()==1000&&in.readInt()==900&&in.available()==0,"Exchange returns shopping and ordinary wallets separately");
     ok(state.owns(0)&&state.fragments[0]==0&&p.coins==900,"Retry never doubles the shard debit or 800-coin credit");
    }
    c.change("fragmentgrant",0,0,1,"one-more");p.coins=999999;
    try{c.change("fragmentexchange",0,0,1,"full-wallet");throw new AssertionError("Expected full wallet rejection");}catch(IllegalArgumentException expected){checks++;}
    ok(PetServer.state(p).fragments[0]==1&&p.coins==999999,"Full ordinary wallet preserves the fragment");
   }
  }
  System.out.println("PASS PetFragmentExchangeCheck: "+checks+" checks");
 }
}
