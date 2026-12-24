import java.io.*;
import javax.microedition.rms.RecordStore;
/** Actual results recorded on this device; never invent bot match history. */
final class OfflineRankStats {
 final int[] damage=new int[BotRoster.COUNT+1],wins=new int[BotRoster.COUNT+1];
 OfflineRankStats(){try{RecordStore r=RecordStore.openRecordStore("gunny-offline-rank-v1",true);try{if(r.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(r.getRecord(1)));if(in.readInt()!=1)return;for(int i=0;i<damage.length;i++){damage[i]=Math.max(0,in.readInt());wins[i]=Math.max(0,in.readInt());}}}finally{r.closeRecordStore();}}catch(Exception ignored){}}
 void record(PhoneCanvas c){Battle b=c.game;for(int a=0;a<b.unitCount;a++){int id=a==0?0:c.localBotIds[a]+1;if(a>0&&c.localBotIds[a]<0||id<0||id>=damage.length)continue;damage[id]=(int)Math.min(2147483647L,(long)damage[id]+Math.max(0,b.damage[a]));if(b.winner==(b.teams?b.units[a].team:a))wins[id]=Math.min(2147483647,wins[id]+1);}save();}
 void save(){try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);out.writeInt(1);for(int i=0;i<damage.length;i++){out.writeInt(damage[i]);out.writeInt(wins[i]);}RecordStore r=RecordStore.openRecordStore("gunny-offline-rank-v1",true);try{byte[] data=b.toByteArray();if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);}finally{r.closeRecordStore();}}catch(Exception ignored){}}
}
