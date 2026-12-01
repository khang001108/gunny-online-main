import java.io.*;import java.net.*;import java.net.http.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.security.*;import java.time.Duration;import java.util.*;import java.util.zip.*;
/** Build-time ZIP/LFS materialization; never needs Supabase credentials. */
public class PrepareDownloads {
 static final Map<String,String> PROFILES=new LinkedHashMap<>();static{PROFILES.put("e6","Gunny-E6-Online-7922");PROFILES.put("e72","Gunny-E72-2009-Online-7922");PROFILES.put("asha","Gunny-Asha302-Lite-Online-7922");}
 static String sha(Path p)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=Files.newInputStream(p)){byte[] b=new byte[65536];for(int n;(n=in.read(b))>=0;)d.update(b,0,n);}return HexFormat.of().formatHex(d.digest());}
 static Map<String,String> sums(String text){Map<String,String> out=new HashMap<>();for(String l:text.split("\\R")){if(l.isBlank())continue;String[] p=l.trim().split("\\s+",2);if(p.length!=2||!p[0].matches("[0-9a-f]{64}")||p[1].contains("/")||p[1].contains("\\"))throw new IllegalArgumentException("Invalid checksum file");out.put(p[1],p[0]);}return out;}
 static void materialize(Path file,boolean offline)throws Exception{
  if(Files.size(file)>1024)return;String pointer=Files.readString(file).replace("\r\n","\n");if(!pointer.startsWith("version https://git-lfs.github.com/spec/v1\n"))return;
  if(offline)throw new IOException("Run git lfs pull before packaging Docker: "+file);
  String oid=pointer.lines().filter(l->l.startsWith("oid sha256:")).findFirst().orElseThrow().substring(11);long size=Long.parseLong(pointer.lines().filter(l->l.startsWith("size ")).findFirst().orElseThrow().substring(5));
  String base=System.getenv().getOrDefault("GUNNY_RELEASE_MEDIA_BASE","https://media.githubusercontent.com/media/khang001108/gunny-online-main/main/public/downloads/");
  Path temp=file.resolveSibling(file.getFileName()+".lfs-download");Files.deleteIfExists(temp);try{HttpRequest request=HttpRequest.newBuilder(URI.create(base+file.getFileName())).timeout(Duration.ofMinutes(10)).GET().build();HttpResponse<Path> response=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build().send(request,HttpResponse.BodyHandlers.ofFile(temp));if(response.statusCode()!=200||Files.size(temp)!=size||!sha(temp).equals(oid))throw new IOException("LFS archive unavailable or checksum mismatch; run git lfs pull: "+file.getFileName());Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(temp);}
 }
 public static void main(String[] args)throws Exception{
  Path dir=Path.of(args[0]).toAbsolutePath().normalize();boolean offline=Arrays.asList(args).contains("--offline");Map<String,String> archives=sums(Files.readString(dir.resolve("SHA256SUMS.txt")));StringBuilder normal=new StringBuilder(),asha=new StringBuilder();
  for(var profile:PROFILES.entrySet()){
   Path archive=dir.resolve(profile.getKey()+".zip");materialize(archive,offline);if(!sha(archive).equals(archives.get(archive.getFileName().toString())))throw new IOException("Archive checksum mismatch: "+archive);
   try(ZipFile zip=new ZipFile(archive.toFile())){
    Set<String> expected=Set.of(profile.getValue()+".jar",profile.getValue()+".jad","SHA256SUMS.txt","HUONG-DAN.txt");for(var it=zip.entries();it.hasMoreElements();)if(!expected.contains(it.nextElement().getName()))throw new IOException("Unexpected ZIP entry");
    Map<String,String> members=sums(new String(zip.getInputStream(zip.getEntry("SHA256SUMS.txt")).readAllBytes(),StandardCharsets.US_ASCII));
    for(String ext:List.of(".jar",".jad")){String name=profile.getValue()+ext;ZipEntry entry=zip.getEntry(name);if(entry==null||entry.getSize()<1||entry.getSize()>512L*1024*1024)throw new IOException("Invalid installer entry");Path target=dir.resolve(name),temp=dir.resolve(name+".unzip");try(InputStream in=zip.getInputStream(entry)){Files.copy(in,temp,StandardCopyOption.REPLACE_EXISTING);}if(!sha(temp).equals(members.get(name))){Files.deleteIfExists(temp);throw new IOException("Installer checksum mismatch: "+name);}Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);(profile.getKey().equals("asha")?asha:normal).append(members.get(name)).append("  ").append(name).append('\n');}
    Map<String,String> jad=new HashMap<>();for(String l:Files.readAllLines(dir.resolve(profile.getValue()+".jad"))){int at=l.indexOf(": ");if(at>0)jad.put(l.substring(0,at),l.substring(at+2));}if(!"7.9.22".equals(jad.get("MIDlet-Version"))||!String.valueOf(Files.size(dir.resolve(profile.getValue()+".jar"))).equals(jad.get("MIDlet-Jar-Size"))||!(profile.getValue()+".jar").equals(jad.get("MIDlet-Jar-URL")))throw new IOException("JAD mismatch");
   }
  }
  Files.writeString(dir.resolve("Gunny-7922-SHA256.txt"),normal);Files.writeString(dir.resolve("Gunny-Asha302-Lite-Online-7922-SHA256.txt"),asha);System.out.println("Verified ZIP releases; JAR/JAD restored for local/OTA compatibility.");
 }
}
