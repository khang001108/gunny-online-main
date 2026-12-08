import java.io.*;import java.nio.file.*;import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;import java.util.zip.CRC32;
import com.sun.net.httpserver.*;
import org.microemu.app.*;import org.microemu.app.util.DeviceEntry;import org.microemu.device.impl.*;import org.microemu.device.j2se.*;

/** Real local HTTP + real JSR75: atomic activation, corrupt/truncated files, cancellation and repair. */
public final class PakDownloadCheck {
 static int checks;static void ok(boolean v,String s){if(!v)throw new AssertionError(s);checks++;}
 static final class Fixture {
  byte[] body,index;String file;
  Fixture(int seed,int size)throws Exception{body=new byte[size];new Random(seed).nextBytes(body);byte[] hash=PakHash.digest(body);file="effects-"+PakHash.hex(hash)+".gpk";var b=new ByteArrayOutputStream();var d=new DataOutputStream(b);d.writeInt(PakCatalog.MAGIC);d.writeShort(PakCatalog.FORMAT);d.writeShort(PakProfile.WIDTH);d.writeShort(PakProfile.HEIGHT);d.writeUTF(GameRelease.VERSION);d.writeUTF("fixture-"+seed);d.writeShort(1);d.writeUTF(file);d.writeInt(body.length);d.write(hash);d.writeShort(1);d.writeUTF("effect.dat");d.writeShort(0);d.writeInt(0);d.writeInt(body.length);var crc=new CRC32();crc.update(body);d.writeInt((int)crc.getValue());index=b.toByteArray();}
 }
 static volatile Fixture served;static volatile int fault;static final AtomicInteger requests=new AtomicInteger();
 static void serve(HttpExchange e)throws IOException{try{String p=e.getRequestURI().getPath();byte[] data;if(p.endsWith("catalog.gpi")){if(fault==5){e.sendResponseHeaders(404,-1);return;}data=served.index;}else if(p.endsWith(served.file)){requests.incrementAndGet();data=served.body;if(fault==1){data=data.clone();data[0]^=1;}if(fault==2)data=Arrays.copyOf(data,data.length/2);if(fault==3)data=Arrays.copyOf(data,data.length+1);}else{e.sendResponseHeaders(404,-1);return;}e.sendResponseHeaders(200,data.length);try(var out=e.getResponseBody()){if(fault==4&&!p.endsWith("catalog.gpi")){for(int i=0;i<data.length;i+=512){out.write(data,i,Math.min(512,data.length-i));out.flush();try{Thread.sleep(20);}catch(InterruptedException ignored){}}}else out.write(data);}}catch(IOException disconnected){}finally{e.close();}}
 static byte[] active(){return PakSettings.get("gpak-active");}
 public static void main(String[] args)throws Exception{
  Path output=Path.of(args[0]),dir=output.resolve("download-check");Files.createDirectories(dir);
  // Isolated generated fixture directory only; never touch shipped packs or a user's data.
  for(var p:Files.list(dir).toList())if(Files.isRegularFile(p))Files.delete(p);
  var headless=new Headless();var field=Headless.class.getDeclaredField("emulator");field.setAccessible(true);var common=(Common)field.get(headless);common.initParams(new ArrayList<>(List.of("--rms","memory","--appclassloader","system","GunnyMIDlet")),new DeviceEntry("Nokia",null,DeviceImpl.RESIZABLE_LOCATION,true,false),J2SEDevice.class);
  common.registerImplementation("org.microemu.cldc.file.FileSystem",new HashMap<>(Map.of("fsRoot",output.getParent().toString())),true);
  String root="file:///"+output.getFileName()+"/download-check/";
  var server=HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);server.createContext("/",PakDownloadCheck::serve);server.setExecutor(Executors.newCachedThreadPool());server.start();String url="http://127.0.0.1:"+server.getAddress().getPort()+"/";
  try{
   Fixture a=new Fixture(1,8192),b=new Fixture(2,16384),c=new Fixture(3,1024*1024);served=a;
   var worker=new PakInstaller(root,url,null);var mounted=worker.install(true,true);ok(requests.get()==1&&Arrays.equals(Files.readAllBytes(dir.resolve(a.file)),a.body),"first boot downloads missing file through JSR75 streaming");ok(mounted.release.equals("fixture-1"),"first verified catalog activated");byte[] old=active();
   AssetStore.mount(root,mounted);try(var in=AssetStore.checkedOpen("/effect.dat")){ok(Arrays.equals(in.readAllBytes(),a.body)&&in.read()==-1,"indexed slice stops at resource boundary and verifies CRC");}ok(AssetStore.activeStreams==0,"slice closes its FileConnection");
   new PakInstaller(root,url,null).install(true,false);ok(requests.get()==1,"unchanged verified shard is not downloaded twice");
   served=b;for(int f:new int[]{1,2,3}){fault=f;Files.write(dir.resolve(b.file+".part"),new byte[]{1,2,3});var fallback=new PakInstaller(root,url,null).install(true,true);ok(fallback.release.equals("fixture-1")&&Arrays.equals(active(),old),"bad download preserves old activation: mode="+f);ok(!Files.exists(dir.resolve(b.file))&&!Files.exists(dir.resolve(b.file+".part")),"bad/partial pack never published: mode="+f);}
   fault=5;ok(new PakInstaller(root,url,null).install(true,false).release.equals("fixture-1"),"404 index falls back to offline current set");fault=0;
   // Same-size corruption is caught per entry even after the fast verified-size startup.
   byte[] corrupted=a.body.clone();corrupted[100]^=1;Files.write(dir.resolve(a.file),corrupted);AssetStore.mount(root,PakCatalog.parse(a.index));try(var in=AssetStore.checkedOpen("/effect.dat")){in.readAllBytes();throw new AssertionError("CRC corruption accepted");}catch(IOException expected){checks++;}ok(AssetStore.activeStreams==0,"CRC failure closes stream");served=a;int before=requests.get();new PakInstaller(root,url,null).install(true,true);ok(requests.get()==before+1&&Arrays.equals(Files.readAllBytes(dir.resolve(a.file)),a.body),"force verification repairs equal-length corrupted local pack");
   served=c;fault=4;int prior=requests.get();var cancel=new PakInstaller(root,url,null);AtomicReference<Throwable> result=new AtomicReference<>();Thread thread=new Thread(()->{try{cancel.install(true,true);}catch(Throwable e){result.set(e);}});thread.start();long deadline=System.currentTimeMillis()+10000;while(requests.get()==prior&&System.currentTimeMillis()<deadline)Thread.sleep(10);Thread.sleep(80);cancel.cancel();thread.join(5000);ok(!thread.isAlive()&&result.get() instanceof IOException,"user cancellation ends streaming install");ok(Arrays.equals(active(),old)&&!Files.exists(dir.resolve(c.file)),"cancelled download does not activate or expose partial pack");
   served=b;fault=0;before=requests.get();var next=new PakInstaller(root,url,null).install(true,true);ok(next.release.equals("fixture-2")&&requests.get()==before+1&&!Arrays.equals(active(),old),"valid update downloads only changed shard and atomically changes catalog");ok(Files.exists(dir.resolve(a.file)),"previous immutable release retained for rollback");
   byte[] broken=b.index.clone();broken[6]^=1;try{PakCatalog.parse(broken);throw new AssertionError("wrong profile accepted");}catch(IOException expected){checks++;}
   try{PakFiles.directory("file:///e6-pak/../escape/");throw new AssertionError("traversal accepted");}catch(IOException expected){checks++;}
   System.out.println("PASS PakDownloadCheck: "+checks+" checks; real HTTP and JSR75, requests="+requests.get());
  }finally{server.stop(0);}System.exit(0);
 }
}
