package javax.microedition.rms;
public class RecordStore {
 static byte[] data; public static boolean fail;
 public static RecordStore openRecordStore(String name,boolean create){return new RecordStore();}
 public int getNumRecords(){return data==null?0:1;}public byte[] getRecord(int i){return data.clone();}
 public void addRecord(byte[] b,int off,int len)throws Exception{setRecord(1,b,off,len);}
 public void setRecord(int id,byte[] b,int off,int len)throws Exception{if(fail)throw new Exception("disk full");data=new byte[len];System.arraycopy(b,off,data,0,len);}
 public void closeRecordStore(){}
}
