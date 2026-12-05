import java.nio.file.*;import java.io.*;import java.util.*;
/** Persisted, live forge settings. An accepted operation keeps one immutable quote. */
final class ForgeAdmin {
 static final String[] KEYS={"rate1","rate2","rate3","rate4","fee","condenserPrice","luck5Price","luck10Price","luck15Price","luck20Price"};
 static volatile int[] active=ForgeExchangeRules.DEFAULT.clone();
 static Path file(){return BalanceAdmin.file().resolveSibling("forge.json");}
 static String quote(int[] v){StringBuilder b=new StringBuilder();for(int i=0;i<v.length;i++){if(i>0)b.append(',');b.append(v[i]);}return b.toString();}
 static Map<String,Object> map(int[] v){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<v.length;i++)m.put(KEYS[i],v[i]);return m;}
 static int[] config(Map<String,Object> m){if(m==null)throw new IllegalArgumentException("Thiếu cấu hình rèn");int[] v=new int[10];for(int i=0;i<10;i++)v[i]=BalanceAdmin.number(m,KEYS[i],0,i<4?10000:999999);return ForgeExchangeRules.validate(v);}
 static void load()throws IOException{if(Files.exists(file()))active=config(Json.obj(Json.parse(Files.readString(file()))));}
 static synchronized Object operation(String op,Map<String,Object> input)throws IOException{
  if(op.equals("forge-settings"))return Map.of("active",map(active),"defaults",map(ForgeExchangeRules.DEFAULT));
  int[] v=config(Json.obj(input.get("settings")));Path p=file();Files.createDirectories(p.getParent());Path tmp=Files.createTempFile(p.getParent(),"forge-",".tmp");
  try{Files.writeString(tmp,Json.write(map(v)));try{Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
  active=v;return Map.of("active",map(v));
 }
}
