import java.io.*;import javax.microedition.rms.RecordStore;
/** Durable local payout outbox. Each native RMS record carries an atomic applied receipt. */
final class QuestLocalPayout {
 final PhoneCanvas c;final OfflineQuests q;static final int MARK=0x51525033;
 static final String[] STORES={"gunny-v2","gunny-exp757","gunny-economy780","gunny-wardrobe","gunny-offline-vip","gunny-gifts786"};
 QuestLocalPayout(PhoneCanvas canvas,OfflineQuests quests){c=canvas;q=quests;}
 static int group(int type){return type==0?0:type==1?1:type<=8?2:type==9?4:type==10?5:3;}
 static int offset(int type){return type==0?4:type==1?0:type==2?4:type<=8?399+(type-3)*4:type==9?8:type==10?4:24;}
 static int get(byte[] b,int at){return (b[at]&255)<<24|(b[at+1]&255)<<16|(b[at+2]&255)<<8|b[at+3]&255;}
 static void put(byte[] b,int at,int n){b[at]=(byte)(n>>>24);b[at+1]=(byte)(n>>>16);b[at+2]=(byte)(n>>>8);b[at+3]=(byte)n;}
 static byte[] read(String name)throws Exception{RecordStore rs=RecordStore.openRecordStore(name,true);try{return rs.getNumRecords()>0?rs.getRecord(1):null;}finally{rs.closeRecordStore();}}
 static void write(String name,byte[] data)throws Exception{RecordStore rs=RecordStore.openRecordStore(name,true);try{if(rs.getNumRecords()==0)rs.addRecord(data,0,data.length);else rs.setRecord(1,data,0,data.length);}finally{rs.closeRecordStore();}}
 int current(int type){return type==0?c.coins:type==1?c.experience:type==2?c.economy.offlineStones:type<=8?c.economy.offlineMaterials[type-3]:type==9?c.offlineVip.cards[0]:type==10?c.gifts.bags:c.shoppingMoney;}
 byte[] base(int group)throws IOException{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
  if(group==0){out.writeByte(c.owned>>8);out.writeByte(c.owned>>16);out.writeShort(c.wins);out.writeInt(c.coins);out.writeByte(c.owned);out.writeByte(c.equipped);}
  else if(group==1){out.writeInt(c.experience);out.writeInt(c.wins);out.writeInt(ExperienceRecord.CURVE);}
  else if(group==2){out.writeInt(784);out.writeInt(c.economy.offlineStones);out.writeBoolean(c.economy.offlineClear);for(int i=0;i<130;i++)out.writeByte(c.economy.offlineRanks[i]);for(int i=0;i<130;i++)out.writeShort(c.economy.offlineProgress[i]);for(int i=0;i<6;i++)out.writeInt(c.economy.offlineMaterials[i]);c.economy.writeExtra(out);}
  else if(group==3){for(int i=0;i<12;i++)out.writeShort(c.inventory.offline[i]);out.writeInt(c.shoppingMoney);out.writeByte(c.wornMask);c.inventory.writeExtra(out);}
  else if(group==4){out.writeInt(1);out.writeInt(c.offlineVip.exp);for(int i=0;i<13;i++)out.writeInt(c.offlineVip.cards[i]);}
  else {out.writeInt(c.gifts.level);out.writeInt(c.gifts.bags);out.writeInt(c.gifts.tickets);out.writeLong(c.gifts.until);}
  return bytes.toByteArray();
 }
 void prepare(int[] reward)throws Exception{if(c.onlineAccount()||q.book.payoutId!=0)throw new IllegalStateException("Chưa lưu xong phần thưởng trước.");c.gifts.load();boolean[] groups=new boolean[6];for(int i=0;i<12;i++)if(reward[i]!=0){if((long)current(i)+reward[i]<0||(long)current(i)+reward[i]>(i==1?Integer.MAX_VALUE:999999))throw new IllegalArgumentException("Ví hoặc túi đầy. Chọn mở ít hơn.");groups[group(i)]=true;}for(int i=0;i<6;i++)if(groups[i])write(STORES[i],base(i));}
 boolean recover(){if(q.book.payoutId==0)return true;if(c.onlineAccount())return false;QuestBook b=q.book;int receipt=b.payoutId;try{for(int g=0;g<6;g++){boolean needed=false;for(int i=0;i<12;i++)if(group(i)==g&&b.pendingPayout[i]!=0)needed=true;if(!needed)continue;byte[] data=read(STORES[g]);if(data==null)throw new IOException("Thiếu ví gốc");if(g==1){byte[] migrated=ExperienceRecord.migrate(data);if(migrated!=data){write(STORES[g],migrated);data=migrated;}}if(data.length>=8&&get(data,data.length-8)==MARK&&get(data,data.length-4)==receipt)continue;int len=data.length;if(len>=8&&get(data,len-8)==MARK)len-=8;byte[] next=new byte[len+8];System.arraycopy(data,0,next,0,len);for(int i=0;i<12;i++)if(group(i)==g&&b.pendingPayout[i]!=0){int at=offset(i);long value=(long)get(next,at)+b.pendingPayout[i];if(value<0||value>(i==1?Integer.MAX_VALUE:999999))throw new IOException("Ví đã đầy");put(next,at,(int)value);}put(next,len,MARK);put(next,len+4,receipt);write(STORES[g],next);}
   b.payoutId=0;if(!q.save()){b.payoutId=receipt;return false;}for(int i=0;i<12;i++)b.pendingPayout[i]=0;c.loadSettings();c.loadExperience();c.inventory.load();c.economy.load();c.offlineVip.load();c.gifts.loaded=false;c.gifts.load();return true;
  }catch(Exception e){return false;}
 }
}
