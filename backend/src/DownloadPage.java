import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.zip.ZipFile;

/** Render release sizes from the files actually served, including after manual builds. */
final class DownloadPage {
 static String size(long bytes){return String.format(Locale.ROOT,"%.2f MiB",bytes/1048576.0).replace('.',',');}
 static String render(Path root,String html)throws IOException{
  html=html.replace("{{VERSION}}",GameRelease.VERSION);
  for(String profile:new String[]{"e72","e6"}){
   Path file=root.resolve("downloads/"+profile+".zip");String key=profile.toUpperCase(Locale.ROOT);
   long bytes=Files.size(file),jar=0;
   try(var zip=new ZipFile(file.toFile())){var entries=zip.entries();while(entries.hasMoreElements()){var e=entries.nextElement();if(e.getName().endsWith(".jar"))jar=e.getSize();}}
   if(jar<=0)throw new IOException("Missing installer in "+file);
   long disk=((bytes+jar*2+104857599)/104857600)*100;
   html=html.replace("{{"+key+"_SIZE}}",size(bytes)).replace("{{"+key+"_BYTES}}",Long.toString(bytes))
    .replace("{{"+key+"_JAR}}",size(jar)).replace("{{"+key+"_DISK}}",disk+" MiB");
  }
  return html;
 }
}
