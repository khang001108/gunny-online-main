import java.io.*;
import javax.microedition.io.*;
import javax.microedition.io.file.FileConnection;

/** Runs before game creation. A failed update cannot replace the active catalog. */
final class PakInstaller {
 interface Progress{void show(String message);}
 final String dir,url;final Progress progress;volatile boolean cancelled;private volatile Connection network;private volatile InputStream input;private volatile long touched;private volatile boolean finished;
 PakInstaller(String root,String server,Progress listener)throws IOException{dir=PakFiles.directory(root);url=server.trim();if(url.length()>0&&!(url.startsWith("https://")||url.startsWith("http://")))throw new IOException("URL phải là http(s)");progress=listener;}
 synchronized void cancel(){cancelled=true;try{if(input!=null)input.close();}catch(Exception ignored){}try{if(network!=null)network.close();}catch(Exception ignored){}}
 void check()throws IOException{if(cancelled)throw new IOException("Đã hủy");}
 void say(String text)throws IOException{check();if(progress!=null)progress.show(text);}
 byte[] bundled()throws IOException{InputStream in=PakInstaller.class.getResourceAsStream("/pak/catalog.gpi");try{return PakFiles.read(in,PakCatalog.MAX_CATALOG);}finally{if(in!=null)in.close();}}
 byte[] current()throws IOException{
  byte[] record=PakSettings.get("gpak-active");if(record!=null)try{DataInputStream d=new DataInputStream(new ByteArrayInputStream(record));String root=d.readUTF(),name=d.readUTF();if(root.equals(dir)&&PakCatalog.safe(name)){byte[] data=PakFiles.read(dir+name,PakCatalog.MAX_CATALOG);PakCatalog.parse(data);if(name.equals(PakHash.hex(PakHash.digest(data))+".gpi"))return data;}}catch(Exception ignored){}
  // The catalog shipped inside this client is authoritative for the manual bundle.
  return bundled();
 }
 private HttpConnection connect(String name)throws IOException{
  if(url.length()==0)throw new IOException("Chưa đặt URL dữ liệu");check();touched=System.currentTimeMillis();HttpConnection h=(HttpConnection)Connector.open((url.endsWith("/")?url:url+"/")+name,Connector.READ,true);network=h;check();if(h.getResponseCode()!=HttpConnection.HTTP_OK)throw new IOException("Máy chủ PAK trả HTTP "+h.getResponseCode());input=h.openInputStream();touched=System.currentTimeMillis();return h;
 }
 private void disconnect(){try{if(input!=null)input.close();}catch(Exception ignored){}try{if(network!=null)network.close();}catch(Exception ignored){}input=null;network=null;}
 byte[] remote()throws IOException{try{connect("catalog.gpi");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[2048];int n;while((n=input.read(b))!=-1){check();touched=System.currentTimeMillis();if(out.size()+n>PakCatalog.MAX_CATALOG)throw new IOException("Chỉ mục tải về quá lớn");out.write(b,0,n);}byte[] data=out.toByteArray();PakCatalog.parse(data);return data;}finally{disconnect();}}
 private void download(PakCatalog c,int p)throws IOException{
  String name=c.packs[p],part=dir+name+".part";say("Đang tải "+(p+1)+"/"+c.packs.length+": "+name.substring(0,Math.min(22,name.length())));
  FileConnection f=null;OutputStream out=null;
  try{
   PakFiles.remove(part);f=PakFiles.connection(part,Connector.READ_WRITE);f.create();out=f.openOutputStream();HttpConnection h=connect(name);long advertised=h.getLength();if(advertised>=0&&advertised!=c.sizes[p])throw new IOException("Sai dung lượng tải về");PakHash hash=new PakHash();byte[] b=new byte[4096];int n,total=0;
   while((n=input.read(b))!=-1){check();touched=System.currentTimeMillis();if(n>c.sizes[p]-total)throw new IOException("PAK tải về quá lớn");out.write(b,0,n);hash.update(b,0,n);total+=n;}
   out.close();out=null;f.close();f=null;if(total!=c.sizes[p]||!PakHash.equal(hash.finish(),c.hashes[p]))throw new IOException("PAK tải về sai SHA-256");check();PakFiles.remove(dir+name);PakFiles.rename(part,name);
  }finally{if(out!=null)try{out.close();}catch(Exception ignored){}if(f!=null)try{f.close();}catch(Exception ignored){}disconnect();try{PakFiles.remove(part);}catch(Exception ignored){}}
 }
 PakCatalog ensure(byte[] data,boolean force)throws IOException{
  PakCatalog c=PakCatalog.parse(data);String id=PakHash.hex(PakHash.digest(data));byte[] mark=PakSettings.get("gpak-verified");String expected=dir+id;boolean verified=!force&&mark!=null&&new String(mark,"UTF-8").equals(expected);
  // Ordinary startup lists files once; length and CRC are checked when each shard/resource is opened.
  // Do not SHA-scan ~150 MiB on an ARM phone before showing the first game screen.
  java.util.Hashtable inventory=null;if(!force)try{inventory=PakFiles.inventory(dir);}catch(IOException unsupported){}
  for(int p=0;p<c.packs.length;p++){say("Kiểm tra PAK "+(p+1)+"/"+c.packs.length);boolean valid=inventory!=null?inventory.containsKey(c.packs[p]):PakFiles.size(dir+c.packs[p])==c.sizes[p];if(valid&&force)valid=PakHash.equal(PakFiles.hash(dir+c.packs[p]),c.hashes[p]);if(!valid)download(c,p);}
  check();String name=id+".gpi";if(PakFiles.size(dir+name)!=data.length)PakFiles.write(dir+name,data);else if(!PakHash.equal(PakHash.digest(PakFiles.read(dir+name,PakCatalog.MAX_CATALOG)),PakHash.digest(data)))PakFiles.write(dir+name,data);
  // RecordStore.setRecord is the commit point; immutable previous release files are retained.
  PakSettings.put("gpak-active",PakSettings.strings(dir,name,false));PakSettings.put("gpak-verified",(force||verified?expected:expected+":crc-on-read").getBytes("UTF-8"));return c;
 }
 PakCatalog install(boolean update,boolean force)throws IOException{
  PakReaders.clear();PakFiles.mkdir(dir);final PakInstaller self=this;finished=false;touched=System.currentTimeMillis();Thread watchdog=new Thread(new Runnable(){public void run(){while(!self.finished&&!self.cancelled){try{Thread.sleep(500);}catch(Exception ignored){}if(self.network!=null&&System.currentTimeMillis()-self.touched>30000){self.cancel();break;}}}});watchdog.start();
  try{
   byte[] old=current();if(update&&url.length()>0){try{byte[] next=remote();return ensure(next,force);}catch(IOException failed){check();say("Chưa cập nhật được; kiểm tra bộ đang có...");}}
   return ensure(old,force);
  }finally{finished=true;disconnect();}
 }
}
