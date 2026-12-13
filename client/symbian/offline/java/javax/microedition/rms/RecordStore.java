package javax.microedition.rms;
import nativegunny.Host;
/** Native atomic per-record files; original journals/receipts remain unchanged. */
public final class RecordStore {
    private final int handle;private boolean closed;private RecordStore(int h){handle=h;}
    public static RecordStore openRecordStore(String name,boolean create)throws RecordStoreException{
        int h=Host.command(50,create?1:0,0,0,0,0,0,0,0,name);if(h<0)throw new RecordStoreException("Cannot open "+name);return new RecordStore(h);}
    public void closeRecordStore(){if(!closed)Host.command(59,handle,0,0,0,0,0,0,0,null);closed=true;}
    private void check()throws RecordStoreException{if(closed)throw new RecordStoreException("Closed store");}
    public int getNumRecords()throws RecordStoreException{check();return Host.command(51,handle,0,0,0,0,0,0,0,null);}
    public int getNextRecordID()throws RecordStoreException{check();return Host.command(52,handle,0,0,0,0,0,0,0,null);}
    public byte[] getRecord(int id)throws RecordStoreException{check();int len=Host.command(53,handle,id,0,0,0,0,0,0,null);if(len<0)throw new RecordStoreException("Missing record");byte[] b=new byte[len];if(Host.call(54,new int[]{handle,id},b,null,null)!=len)throw new RecordStoreException("Read failed");return b;}
    public int addRecord(byte[] b,int off,int len)throws RecordStoreException{int id=getNextRecordID();setRecord(id,b,off,len);return id;}
    public void setRecord(int id,byte[] b,int off,int len)throws RecordStoreException{check();if(off<0||len<0||off>(b==null?0:b.length)-len)throw new RecordStoreException("Invalid record");if(Host.call(55,new int[]{handle,id,off,len},b,null,null)<0)throw new RecordStoreException("Cannot save record");}
    public void deleteRecord(int id)throws RecordStoreException{check();if(Host.command(56,handle,id,0,0,0,0,0,0,null)<0)throw new RecordStoreException("Cannot delete record");}
    public static void deleteRecordStore(String name)throws RecordStoreException{if(Host.command(57,0,0,0,0,0,0,0,0,name)<0)throw new RecordStoreException("Cannot delete store");}
    public static String[] listRecordStores(){int n=Host.command(58,0,0,0,0,0,0,0,0,null);String[] names=new String[n];for(int i=0;i<n;i++)names[i]=Host.text(58,i,null);return names;}
}
