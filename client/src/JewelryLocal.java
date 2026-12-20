import java.io.*;
import javax.microedition.rms.RecordStore;
/** Combined jewelry, wallet and forge-material journal, recovered before loading profiles. */
final class JewelryLocal {
 static final String STORE="gunny-jewelry1",JOURNAL="gunny-jewelry-journal1";
 JewelryState state=new JewelryState();boolean ready;
 boolean load(){if(ready)return true;try{byte[] b=QuestLocalPayout.read(STORE);if(b!=null)state.decode(b);ready=true;return true;}catch(Exception e){return false;}}
 static void recover()throws IOException{
  if(!OfflineReset.exists(JOURNAL))return;
  try{
   byte[] b=QuestLocalPayout.read(JOURNAL);DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));if(in.readInt()!=0x4a574a31)throw new IOException();
   int n=in.readInt();if(n<1||n>8192)throw new IOException();byte[] items=new byte[n];in.readFully(items);new JewelryState().decode(items);
   n=in.readInt();if(n<1||n>131072)throw new IOException();byte[] forge=new byte[n];in.readFully(forge);if(in.available()!=0)throw new IOException();
   QuestLocalPayout.write(STORE,items);QuestLocalPayout.write(ForgeLocal.JOURNAL,forge);ForgeLocal.recover();RecordStore.deleteRecordStore(JOURNAL);
  }catch(Exception e){throw new IOException("Chưa lưu xong trang sức. Hãy mở lại game.");}
 }
 void transact(PhoneCanvas c,String op,int item,int quantity,int slot,int expected,int grade,int amount,int luck,boolean protect){
  if(c.onlineAccount()||!load())throw new IllegalArgumentException("Chưa đọc được trang sức");
  ForgeLocal.ready(c);JewelryState before=state.copy();int money=c.shoppingMoney;int[] old=new int[8];for(int i=0;i<7;i++)old[i]=c.economy.material(i);old[7]=c.economy.supplies.local[5];boolean durable=false;
  try{
   if(op.equals("buy"))c.shoppingMoney=state.buy(item,quantity,money);
   else if(op.equals("equip"))state.equip(item,slot,Progression.level(c.experience));
   else if(op.equals("forge")){
    int[] stock=new int[8];System.arraycopy(old,0,stock,0,8);state.forge(item,expected,grade,amount,luck,protect,c.economy.random.nextInt(10000),stock);
    c.economy.offlineStones=stock[0];for(int i=1;i<7;i++)c.economy.offlineMaterials[i-1]=stock[i];c.economy.supplies.local[5]=stock[7];
   }else throw new IllegalArgumentException("Sai thao tác trang sức");
   byte[] items=state.encode(),forge=ForgeLocal.state(c);ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);
   out.writeInt(0x4a574a31);out.writeInt(items.length);out.write(items);out.writeInt(forge.length);out.write(forge);out.close();
   QuestLocalPayout.write(JOURNAL,b.toByteArray());durable=true;recover();
  }catch(Exception e){
   if(durable){try{recover();return;}catch(IOException failed){c.app.quit();throw new IllegalArgumentException(failed.getMessage());}}
   state=before;c.shoppingMoney=money;c.economy.offlineStones=old[0];for(int i=1;i<7;i++)c.economy.offlineMaterials[i-1]=old[i];c.economy.supplies.local[5]=old[7];
   throw new IllegalArgumentException(e.getMessage());
  }
 }
}
