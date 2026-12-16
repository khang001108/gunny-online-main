import javax.microedition.rms.RecordStore;
import java.io.*;
/** Offline per-character wardrobe selection (ownership stays in gunny-wardrobe). */
final class OfflineOutfits {
    static int[] read() throws Exception {
        int[] a=GenderOutfits.empty();RecordStore r=RecordStore.openRecordStore("gunny-outfits-v1",true);
        try{if(r.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(r.getRecord(1)));if(in.readInt()!=0x4f555431)throw new IOException("Sai trang phục");for(int i=0;i<a.length;i++)a[i]=in.readInt();in.close();}}finally{r.closeRecordStore();}return a;
    }
    static void save(int[] a)throws Exception{
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);out.writeInt(0x4f555431);for(int i=0;i<a.length;i++)out.writeInt(a[i]);out.close();byte[] bytes=b.toByteArray();
        RecordStore r=RecordStore.openRecordStore("gunny-outfits-v1",true);try{if(r.getNumRecords()==0)r.addRecord(bytes,0,bytes.length);else r.setRecord(1,bytes,0,bytes.length);}finally{r.closeRecordStore();}
    }
    static boolean change(final PhoneCanvas c,int sex){
        int oldSex=c.gender;int[] a;
        try{a=read();GenderOutfits.capture(a,oldSex,c.skin,c.wornMask,c.look,c.customLook);save(a);}catch(Exception e){c.message("Không lưu được trang bị. Thử lại.");return false;}
        c.gender=sex;int[] next=GenderOutfits.restore(a,sex,c.skin,c.wornMask,c.look,c.customLook,new GenderOutfits.Owned(){public boolean owns(int kind,int id){return id>=0&&GarmentCatalog.valid(c.gender,kind,id)&&c.inventory.owns(kind,id);}});
        c.skin=next[0];c.wornMask=next[1];System.arraycopy(next,2,c.look,0,6);c.customLook=next[8]!=0;return true;
    }
}
