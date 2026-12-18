import java.io.*;
import javax.microedition.rms.RecordStore;
/** Offline Pet state with a recoverable journal shared with the shopping wallet. */
final class PetLocal extends PetState {
 static final String STORE="gunny-pet-offline-v1",JOURNAL="gunny-pet-journal2";
 boolean ready;
 boolean load(){if(ready)return true;try{byte[] b=QuestLocalPayout.read(STORE);if(b!=null)decode(b);ready=true;return true;}catch(Exception e){return false;}}
 boolean save(){if(!ready)return false;try{QuestLocalPayout.write(STORE,encode());return true;}catch(Exception e){return false;}}
 static void recover()throws IOException{
  if(!OfflineReset.exists(JOURNAL))return;
  try{
   byte[] b=QuestLocalPayout.read(JOURNAL);if(b==null)throw new IOException("Empty pet journal");
   DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));if(in.readInt()!=0x50544a32)throw new IOException("Pet journal");
   int n=in.readInt();if(n<0||n>8192)throw new IOException("Pet length");byte[] pet=new byte[n];in.readFully(pet);new PetState().decode(pet);
   n=in.readInt();if(n<28||n>32768)throw new IOException("Wallet length");byte[] wallet=new byte[n];in.readFully(wallet);if(in.available()!=0)throw new IOException("Pet journal trailing");
   QuestLocalPayout.write(STORE,pet);QuestLocalPayout.write("gunny-wardrobe",wallet);RecordStore.deleteRecordStore(JOURNAL);
  }catch(Exception e){throw new IOException("Chưa lưu xong thú cưng. Hãy mở lại game.");}
 }
 void transact(PhoneCanvas c,String op,int pet,int item,int count){
  if(c.onlineAccount()||!load())throw new IllegalArgumentException("Chưa đọc được túi Pet.");
  ForgeLocal.ready(c);byte[] old;try{old=encode();}catch(IOException e){throw new IllegalArgumentException("Không đọc được Pet.");}
  int before=c.shoppingMoney;boolean durable=false;
  try{
   c.shoppingMoney=change(op,pet,item,count,Progression.level(c.experience),before);
   byte[] state=encode(),wallet=c.quests.gifts.payout.base(3);ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);
   o.writeInt(0x50544a32);o.writeInt(state.length);o.write(state);o.writeInt(wallet.length);o.write(wallet);o.close();
   QuestLocalPayout.write(JOURNAL,b.toByteArray());durable=true;recover();
  }catch(Exception e){
   if(durable){try{recover();return;}catch(IOException failed){c.app.quit();throw new IllegalArgumentException(failed.getMessage());}}
   c.shoppingMoney=before;try{decode(old);}catch(IOException ignored){}throw new IllegalArgumentException(e.getMessage());
  }
 }
}
