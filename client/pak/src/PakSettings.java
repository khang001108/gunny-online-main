import java.io.*;
import javax.microedition.rms.RecordStore;

final class PakSettings {
 static byte[] get(String key){RecordStore r=null;try{r=RecordStore.openRecordStore(key,false);return r.getRecord(1);}catch(Exception e){return null;}finally{if(r!=null)try{r.closeRecordStore();}catch(Exception ignored){}}}
 static void put(String key,byte[] data)throws IOException{RecordStore r=null;try{r=RecordStore.openRecordStore(key,true);if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);}catch(Exception e){throw new IOException("Không lưu được cấu hình PAK: "+e);}finally{if(r!=null)try{r.closeRecordStore();}catch(Exception ignored){}}}
 static byte[] strings(String a,String b,boolean flag)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(out);d.writeUTF(a);d.writeUTF(b);d.writeBoolean(flag);return out.toByteArray();}
}
