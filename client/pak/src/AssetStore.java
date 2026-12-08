import java.io.*;
import javax.microedition.lcdui.Image;

/** Experiment only. No network I/O here. Cache bounds its own references, not live actors/HUD. */
final class AssetStore {
 static boolean ready;static PakCatalog catalog;static String root;
 static final int BUDGET=512*1024,SLOTS=48,MAX_IMAGE=64*1024;
 private static final String[] keys=new String[SLOTS];private static final Image[] images=new Image[SLOTS];private static final int[] costs=new int[SLOTS];private static final long[] ages=new long[SLOTS];
 static int cacheBytes,hits,misses,opens,activeStreams;static long clock,bytesRead;
 static void mount(String dir,PakCatalog index)throws IOException{clear();root=PakFiles.directory(dir);catalog=index;ready=true;}
 static synchronized void clear(){for(int i=0;i<SLOTS;i++){keys[i]=null;images[i]=null;costs[i]=0;ages[i]=0;}cacheBytes=0;}
 static synchronized InputStream open(String path){try{return checkedOpen(path);}catch(IOException ex){throw new RuntimeException("PAK: "+ex.getMessage());}}
 static InputStream checkedOpen(String path)throws IOException{
  String name=path.startsWith("/")?path.substring(1):path;
  int i=ready?catalog.find(name):-1;if(i<0){InputStream local=AssetStore.class.getResourceAsStream("/"+name);if(local!=null)return local;if(!ready)throw new IOException("Chưa mở dữ liệu PAK");return null;}
  int shard=catalog.shard[i]&65535;String file=root+catalog.packs[shard];InputStream in=position(file,catalog.offsets[i]);activeStreams++;return new Slice(in,file,catalog.offsets[i],catalog.lengths[i],catalog.crc[i]);
 }
 private static InputStream position(String file,int offset)throws IOException{InputStream in=PakFiles.open(file);opens++;try{int left=offset;while(left>0){long n=in.skip(left);if(n>0)left-=(int)n;else{if(in.read()<0)throw new EOFException("PAK bị cắt");left--;}}return in;}catch(IOException e){in.close();throw e;}}
 static synchronized Image image(String path)throws IOException{
  for(int i=0;i<SLOTS;i++)if(path.equals(keys[i])){hits++;ages[i]=++clock;return images[i];}misses++;
  Image result;try{result=decode(path);}catch(OutOfMemoryError low){clear();System.gc();result=decode(path);}
  long pixels=(long)result.getWidth()*result.getHeight()*4+128;if(pixels>MAX_IMAGE)return result;int cost=(int)pixels;
  while(cacheBytes+cost>BUDGET)evict();int slot=-1;for(int i=0;i<SLOTS;i++)if(images[i]==null){slot=i;break;}if(slot<0){slot=oldest();drop(slot);}keys[slot]=path;images[slot]=result;costs[slot]=cost;ages[slot]=++clock;cacheBytes+=cost;return result;
 }
 private static Image decode(String path)throws IOException{InputStream in=checkedOpen(path);if(in==null)throw new IOException("Thiếu "+path);try{return Image.createImage(in);}finally{in.close();}}
 private static int oldest(){int n=0;for(int i=1;i<SLOTS;i++)if(ages[i]<ages[n])n=i;return n;}
 private static void drop(int i){cacheBytes-=costs[i];costs[i]=0;keys[i]=null;images[i]=null;ages[i]=0;}
 private static void evict(){int n=-1;for(int i=0;i<SLOTS;i++)if(images[i]!=null&&(n<0||ages[i]<ages[n]))n=i;if(n>=0)drop(n);}
 static final class Slice extends InputStream {
  InputStream in;final String file;final int offset,total;int left,expected,crc=-1,markLeft,markCrc=-1;byte[] one=new byte[1];boolean closed;
  Slice(InputStream s,String path,int off,int n,int c){in=s;file=path;offset=off;total=left=markLeft=n;expected=c;}
  public int available(){return closed?0:left;}
  public boolean markSupported(){return true;}
  public void mark(int limit){markLeft=left;markCrc=crc;}
  // Codec rewind/loop without retaining a whole MP3. JSR75 has no random-read seek.
  public void reset()throws IOException{if(closed)throw new IOException("PAK đã đóng");in.close();in=position(file,offset+total-markLeft);left=markLeft;crc=markCrc;}
  public int read()throws IOException{int n=read(one,0,1);return n<0?-1:one[0]&255;}
  public int read(byte[] b,int off,int len)throws IOException{if(closed)throw new IOException("PAK đã đóng");if(len==0)return 0;if(left==0)return -1;if(len>left)len=left;int n=in.read(b,off,len);if(n<0)throw new EOFException("PAK thiếu byte");for(int i=off;i<off+n;i++){crc^=b[i]&255;for(int k=0;k<8;k++)crc=(crc>>>1)^((crc&1)!=0?0xedb88320:0);}left-=n;bytesRead+=n;if(left==0&&(crc^-1)!=expected)throw new IOException("CRC sai, kiểm tra lại PAK");return n;}
  public long skip(long n)throws IOException{if(n<=0)return 0;int want=(int)Math.min(n,(long)left),done=0;byte[] b=new byte[Math.min(1024,want)];while(done<want){int got=read(b,0,Math.min(b.length,want-done));if(got<0)break;done+=got;}return done;}
  public void close()throws IOException{if(closed)return;try{byte[] b=new byte[1024];while(left>0)read(b,0,Math.min(left,b.length));}finally{closed=true;activeStreams--;in.close();}}
 }
}
