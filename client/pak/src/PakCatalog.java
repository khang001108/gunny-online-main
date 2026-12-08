import java.io.*;

/** Sorted, compact index. Offsets address raw bytes in small immutable split shards. */
final class PakCatalog {
 static final int MAGIC=0x47504b31,FORMAT=2,MAX_CATALOG=512*1024,MAX_PACK=3*1024*1024;
 String release;String[] packs,names;int[] sizes,offsets,lengths,crc;short[] shard;byte[][] hashes;
 static boolean safe(String s){if(s.length()<1||s.length()>120||s.indexOf("..")>=0)return false;for(int i=0;i<s.length();i++){char c=s.charAt(i);if(!(c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='-'||c=='_'||c=='.'))return false;}return true;}
 static PakCatalog parse(byte[] data)throws IOException{
  if(data.length>MAX_CATALOG)throw new IOException("Chỉ mục quá lớn");
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(data));PakCatalog c=new PakCatalog();
  if(in.readInt()!=MAGIC||in.readUnsignedShort()!=FORMAT||in.readUnsignedShort()!=PakProfile.WIDTH||in.readUnsignedShort()!=PakProfile.HEIGHT||!in.readUTF().equals(GameRelease.VERSION))throw new IOException("PAK không khớp bản "+PakProfile.LABEL+" này — chép đủ bộ dữ liệu mới");
  c.release=in.readUTF();if(!safe(c.release))throw new IOException("Sai mã dữ liệu");int count=in.readUnsignedShort();if(count<1||count>512)throw new IOException("Sai số PAK");
  c.packs=new String[count];c.sizes=new int[count];c.hashes=new byte[count][];
  for(int i=0;i<count;i++){String name=in.readUTF();if(!safe(name)||!name.endsWith(".gpk"))throw new IOException("Sai tên PAK");for(int j=0;j<i;j++)if(name.equals(c.packs[j]))throw new IOException("Trùng PAK");c.packs[i]=name;c.sizes[i]=in.readInt();if(c.sizes[i]<1||c.sizes[i]>MAX_PACK)throw new IOException("Sai kích thước PAK");c.hashes[i]=new byte[32];in.readFully(c.hashes[i]);if(!name.endsWith(PakHash.hex(c.hashes[i])+".gpk"))throw new IOException("Sai định danh PAK");}
  count=in.readUnsignedShort();if(count<1||count>8192)throw new IOException("Sai số tài nguyên");c.names=new String[count];c.shard=new short[count];c.offsets=new int[count];c.lengths=new int[count];c.crc=new int[count];
  for(int i=0;i<count;i++){String name=in.readUTF();if(!safe(name)||i>0&&c.names[i-1].compareTo(name)>=0)throw new IOException("Sai thứ tự chỉ mục");c.names[i]=name;int p=in.readUnsignedShort(),off=in.readInt(),len=in.readInt();if(p>=c.packs.length||off<0||len<1||len>c.sizes[p]||off>c.sizes[p]-len)throw new IOException("Tài nguyên vượt PAK");c.shard[i]=(short)p;c.offsets[i]=off;c.lengths[i]=len;c.crc[i]=in.readInt();}
  if(in.read()!=-1)throw new IOException("Dữ liệu thừa trong chỉ mục");return c;
 }
 int find(String name){int lo=0,hi=names.length-1;while(lo<=hi){int m=(lo+hi)>>>1,k=names[m].compareTo(name);if(k==0)return m;if(k<0)lo=m+1;else hi=m-1;}return -1;}
}
