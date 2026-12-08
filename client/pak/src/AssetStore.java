import java.io.*;
import javax.microedition.lcdui.Image;

/** E6 device path: bounded caches, buffered leased cursors, no network I/O. */
final class AssetStore {
 static boolean ready;static PakCatalog catalog;static String root;
 static final int BUDGET=PakProfile.IMAGE_BUDGET,SLOTS=PakProfile.IMAGE_SLOTS,MAX_IMAGE=PakProfile.IMAGE_MAX;
 private static final String[] keys=new String[SLOTS];private static final Image[] images=new Image[SLOTS];private static final int[] costs=new int[SLOTS];private static final long[] ages=new long[SLOTS];
 static int cacheBytes,hits,misses,opens,activeStreams,requests;static long clock,bytesRead;
 static synchronized void leased(boolean opened){activeStreams+=opened?1:-1;}
 private static final int[] CRC=new int[256];
 static{for(int i=0;i<256;i++){int c=i;for(int k=0;k<8;k++)c=(c>>>1)^((c&1)!=0?0xedb88320:0);CRC[i]=c;}}
 static void mount(String dir,PakCatalog index)throws IOException{if(activeStreams!=0)throw new IOException("Còn tài nguyên đang đọc");clear();PakReaders.clear();root=PakFiles.directory(dir);catalog=index;ready=true;}
 static synchronized void clear(){for(int i=0;i<SLOTS;i++){keys[i]=null;images[i]=null;costs[i]=0;ages[i]=0;}cacheBytes=0;E6DrawCache.clear();E6SlopeCache.clear();}
 static void trim(){clear();PakReaders.clear();}
 static InputStream open(String path){try{return checkedOpen(path);}catch(IOException ex){throw new RuntimeException("PAK: "+ex.getMessage());}}
 static InputStream checkedOpen(String path)throws IOException{
  String name=path.startsWith("/")?path.substring(1):path;requests++;
  // A newly loaded atlas must not be pinned by stale cropped-frame cache entries.
  if(!name.endsWith(".mp3")){E6DrawCache.clear();E6SlopeCache.clear();}
  int i=ready?catalog.find(name):-1;if(i<0){InputStream local=AssetStore.class.getResourceAsStream("/"+name);if(local!=null)return local;if(!ready)throw new IOException("Chưa mở dữ liệu PAK");return null;}
  int shard=catalog.shard[i]&65535;String file=root+catalog.packs[shard];PakReaders.Cursor cursor=PakReaders.acquire(file,catalog.offsets[i],catalog.sizes[shard]);leased(true);return new Slice(cursor,catalog.offsets[i],catalog.lengths[i],catalog.crc[i]);
 }
 static Image image(String path)throws IOException{
  synchronized(AssetStore.class){for(int i=0;i<SLOTS;i++)if(path.equals(keys[i])){hits++;ages[i]=++clock;return images[i];}misses++;}
  Image result;try{result=decode(path);}catch(OutOfMemoryError low){clear();System.gc();result=decode(path);}
  long pixels=(long)result.getWidth()*result.getHeight()*4+128;if(pixels>MAX_IMAGE)return result;
  synchronized(AssetStore.class){int cost=(int)pixels;while(cacheBytes+cost>BUDGET)evict();int slot=-1;for(int i=0;i<SLOTS;i++)if(images[i]==null){slot=i;break;}if(slot<0){slot=oldest();drop(slot);}keys[slot]=path;images[slot]=result;costs[slot]=cost;ages[slot]=++clock;cacheBytes+=cost;}return result;
 }
 private static Image decode(String path)throws IOException{InputStream in=checkedOpen(path);if(in==null)throw new IOException("Thiếu "+path);try{return Image.createImage(in);}finally{in.close();}}
 private static int oldest(){int n=0;for(int i=1;i<SLOTS;i++)if(ages[i]<ages[n])n=i;return n;}
 private static void drop(int i){cacheBytes-=costs[i];costs[i]=0;keys[i]=null;images[i]=null;ages[i]=0;}
 private static void evict(){int n=-1;for(int i=0;i<SLOTS;i++)if(images[i]!=null&&(n<0||ages[i]<ages[n]))n=i;if(n>=0)drop(n);}
 static final class Slice extends InputStream {
  PakReaders.Cursor cursor;final int offset,total;int left,expected,crc=-1,markLeft,markCrc=-1;boolean closed;
  Slice(PakReaders.Cursor c,int off,int n,int expectedCrc){cursor=c;offset=off;total=left=markLeft=n;expected=expectedCrc;}
  public int available(){return closed?0:left;}
  public boolean markSupported(){return true;}
  public void mark(int limit){markLeft=left;markCrc=crc;}
  public synchronized void reset()throws IOException{if(closed)throw new IOException("PAK đã đóng");cursor.seek(offset+total-markLeft);left=markLeft;crc=markCrc;}
  public synchronized int read()throws IOException{if(closed)throw new IOException("PAK đã đóng");if(left==0)return -1;int value=cursor.readByte(left);if(value<0)throw new EOFException("PAK thiếu byte");crc=(crc>>>8)^CRC[(crc^value)&255];left--;bytesRead++;if(left==0&&(crc^-1)!=expected)throw new IOException("CRC sai, kiểm tra lại PAK");return value;}
  public synchronized int read(byte[] b,int off,int len)throws IOException{
   if(closed)throw new IOException("PAK đã đóng");if(b==null)throw new NullPointerException();if(off<0||len<0||off>b.length-len)throw new IndexOutOfBoundsException();if(len==0)return 0;if(left==0)return -1;if(len>left)len=left;
   int n=cursor.read(b,off,len,left);if(n<0)throw new EOFException("PAK thiếu byte");int c=crc;for(int i=off;i<off+n;i++)c=(c>>>8)^CRC[(c^b[i])&255];crc=c;left-=n;bytesRead+=n;if(left==0&&(crc^-1)!=expected)throw new IOException("CRC sai, kiểm tra lại PAK");return n;
  }
  public long skip(long n)throws IOException{if(n<=0)return 0;int want=(int)Math.min(n,(long)left),done=0;byte[] b=new byte[Math.min(4096,want)];while(done<want){int got=read(b,0,Math.min(b.length,want-done));if(got<0)break;done+=got;}return done;}
  public synchronized void close()throws IOException{if(closed)return;boolean valid=false;try{byte[] b=new byte[4096];while(left>0)read(b,0,Math.min(left,b.length));valid=(crc^-1)==expected;if(!valid)throw new IOException("CRC sai, kiểm tra lại PAK");}finally{closed=true;leased(false);if(valid)PakReaders.release(cursor);else cursor.destroy();}}
 }
}
