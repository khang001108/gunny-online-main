import java.io.*;
import javax.microedition.rms.RecordStore;
/** Local VIP test inventory. Never read from, sent to, or overwritten by Online. */
final class OfflineVip {
 final int[] cards=new int[13];int exp,wingOwned,wingEquipped=-1;
 void load(){try{RecordStore r=RecordStore.openRecordStore("gunny-offline-vip",true);try{if(r.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(r.getRecord(1)));if(in.readInt()!=1)return;exp=Math.min(VipRules.TOTAL,Math.max(0,in.readInt()));for(int i=0;i<cards.length;i++)cards[i]=Math.min(999999,Math.max(0,in.readInt()));}}finally{r.closeRecordStore();}}catch(Exception ignored){}}
 boolean save(){try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);out.writeInt(1);out.writeInt(exp);for(int i=0;i<cards.length;i++)out.writeInt(cards[i]);out.close();byte[] data=b.toByteArray();RecordStore r=RecordStore.openRecordStore("gunny-offline-vip",true);try{if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);}finally{r.closeRecordStore();}return true;}catch(Exception e){return false;}}
 int overflow(int type){return Math.max(0,(type==12?VipRules.TOTAL:(type+1)*100)-Math.max(0,VipRules.TOTAL-exp));}
 boolean use(int type){if(type<0||type>=cards.length||cards[type]<=0)return false;int old=exp;cards[type]--;exp=type==12?VipRules.TOTAL:Math.min(VipRules.TOTAL,exp+(type+1)*100);if(!save()){exp=old;cards[type]++;return false;}return true;}
}
