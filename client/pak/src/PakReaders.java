import java.io.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;

/** Four idle file cursors, leased exclusively; never shared with another/audio reader. */
final class PakReaders {
 static final int IDLE_LIMIT=PakProfile.READERS,BUFFER=PakProfile.READ_BUFFER;
 private static final Cursor[] idle=new Cursor[IDLE_LIMIT];
 static int connections,streamOpens,reads;static long skipBytes;private static long age;
 static Cursor acquire(String path,int offset,int expectedSize)throws IOException{
  Cursor c=null;synchronized(PakReaders.class){for(int i=0;i<idle.length;i++)if(idle[i]!=null&&idle[i].path.equals(path)){c=idle[i];idle[i]=null;break;}}
  if(c==null)c=new Cursor(path,expectedSize);try{c.seek(offset);return c;}catch(IOException e){c.destroy();throw e;}
 }
 static synchronized void release(Cursor c){
  if(c.dead)return;c.age=++age;int slot=-1;for(int i=0;i<idle.length;i++)if(idle[i]==null){slot=i;break;}
  if(slot<0){slot=0;for(int i=1;i<idle.length;i++)if(idle[i].age<idle[slot].age)slot=i;idle[slot].destroy();}idle[slot]=c;
 }
 static synchronized void clear(){for(int i=0;i<idle.length;i++)if(idle[i]!=null){idle[i].destroy();idle[i]=null;}}
 static final class Cursor {
  final String path;FileConnection file;InputStream in;final byte[] buffer=new byte[BUFFER];int begin,end,position;long age;boolean dead;
  Cursor(String p,int expectedSize)throws IOException{path=p;file=PakFiles.connection(p,Connector.READ);connections++;AssetStore.opens++;try{if(file.fileSize()!=expectedSize)throw new IOException("PAK sai dung lượng — dùng Kiểm tra lại");restart();}catch(IOException ex){destroy();throw ex;}}
  private void restart()throws IOException{if(in!=null)in.close();in=file.openInputStream();streamOpens++;begin=end=position=0;}
  void seek(int target)throws IOException{
   int bufferedStart=position-begin;if(target>=bufferedStart&&target<=bufferedStart+end){begin=target-bufferedStart;position=target;return;}
   if(target<position)restart();int skip=target-position;int buffered=Math.min(skip,end-begin);begin+=buffered;position+=buffered;skip-=buffered;
   if(skip>0){begin=end=0;while(skip>0){long n=in.skip(skip);if(n>0){skip-=(int)n;position+=(int)n;skipBytes+=n;}else{int amount=in.read(buffer,0,Math.min(skip,buffer.length));reads++;if(amount<0)throw new EOFException("PAK bị cắt");if(amount==0)continue;position+=amount;skip-=amount;skipBytes+=amount;}}}
  }
  private int fill(int maximum)throws IOException{begin=0;int n=in.read(buffer,0,Math.min(buffer.length,maximum));reads++;end=Math.max(0,n);return n;}
  int readByte(int available)throws IOException{if(dead)throw new IOException("Con trỏ PAK đã đóng");if(begin==end&&fill(available)<0)return -1;position++;return buffer[begin++]&255;}
  int read(byte[] b,int off,int len,int available)throws IOException{
   if(dead)throw new IOException("Con trỏ PAK đã đóng");if(len==0)return 0;
   if(begin==end&&len>=buffer.length){int n=in.read(b,off,len);reads++;if(n>0)position+=n;return n;}
   if(begin==end&&fill(available)<0)return -1;int n=Math.min(len,end-begin);System.arraycopy(buffer,begin,b,off,n);begin+=n;position+=n;return n;
  }
  void destroy(){if(dead)return;dead=true;try{if(in!=null)in.close();}catch(Exception ignored){}try{if(file!=null)file.close();}catch(Exception ignored){}in=null;file=null;}
 }
}
