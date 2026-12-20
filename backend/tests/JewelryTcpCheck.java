import java.io.*;import java.net.*;import java.nio.file.*;
public final class JewelryTcpCheck {
 static int checks;static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 static JewelryState read(DataInputStream in)throws Exception{JewelryState s=new JewelryState();s.read(in);ok(in.readInt()>=0,"wallet");for(int i=0;i<8;i++)ok(in.readInt()>=0,"material "+i);ok(in.available()==0,"packet consumed");return s;}
 static JewelryState change(PetTcpCheck.Client c,String op,int item,int qty,int slot,int rank,String key)throws Exception{return read(c.call("jeweldo",o->{o.writeUTF(op);o.writeShort(item);o.writeShort(qty);o.writeByte(slot);o.writeByte(rank);o.writeByte(5);o.writeByte(3);o.writeByte(40);o.writeBoolean(true);o.writeUTF(key);}));}
 public static void main(String[] args)throws Exception{
  CloudStore.Memory store=new CloudStore.Memory(true);String email="jewelry@tcp.test";store.register(email,"test-password-123","Jewelry");CloudStore.Profile p=store.profile(store.login(email,"test-password-123").userId);p.experience=Progression.experienceForLevel(50);p.shoppingMoney=999999;JewelryServer.setStock(p,new int[]{0,0,0,0,3,1,1,1});
  try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();server.startTcp("127.0.0.1",0,8);
   for(int kind:new int[]{1,3,4})try(PetTcpCheck.Client c=new PetTcpCheck.Client(server.tcpPort(),kind,email)){
    read(c.call("jewelstock",null));int ring=JewelryCatalog.index(9002);
    if(kind==1){JewelryState s=change(c,"buy",ring,2,-1,0,"buy");ok(s.ids[0]==9002&&s.ids[1]==9002,"separate copies over original protocol");int money=p.shoppingMoney;change(c,"buy",ring,2,-1,0,"buy");ok(p.shoppingMoney==money,"TCP receipt replay");change(c,"equip",0,1,0,0,"equip");s=change(c,"forge",0,1,-1,0,"forge");ok(s.rank[0]==1&&s.rank[1]==0,"real TCP forge");s=change(c,"forge",0,1,-1,0,"forge");ok(s.rank[0]==1,"retry after materials consumed");boolean rejected=false;try{change(c,"forge",0,1,-1,0,"stale");}catch(IllegalArgumentException e){rejected=e.getMessage().startsWith("JEWEL_REJECT:");}ok(rejected,"authoritative rejection marker");}
    else ok(read(c.call("jewelstock",null)).rank[0]==1,"new connection sees saved rank");
   }
  }
  System.out.println("PASS JewelryTcpCheck: "+checks+" checks");
 }
}
