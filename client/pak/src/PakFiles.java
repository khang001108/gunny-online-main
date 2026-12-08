import java.io.*;
import java.util.Hashtable;
import java.util.Enumeration;
import javax.microedition.io.*;
import javax.microedition.io.file.*;

final class PakFiles {
 static int sizeChecks,hashScans,inventoryLists;
 static String directory(String s)throws IOException{if(s==null||!s.startsWith("file:///")||s.indexOf("..")>=0||s.indexOf('\\')>=0||s.indexOf('?')>=0||s.indexOf('#')>=0)throw new IOException("Dùng đường dẫn file:///E:/"+PakProfile.DATA_FOLDER+"/");return s.endsWith("/")?s:s+"/";}
 static FileConnection connection(String path,int mode)throws IOException{return (FileConnection)Connector.open(path,mode);}
 static void mkdir(String path)throws IOException{FileConnection f=connection(directory(path),Connector.READ_WRITE);try{if(!f.exists())f.mkdir();if(!f.isDirectory())throw new IOException("Không phải thư mục PAK");}finally{f.close();}}
 static long size(String path)throws IOException{sizeChecks++;FileConnection f=connection(path,Connector.READ);try{return f.exists()?f.fileSize():-1;}finally{f.close();}}
 static Hashtable inventory(String path)throws IOException{inventoryLists++;FileConnection f=connection(directory(path),Connector.READ);try{Hashtable names=new Hashtable();Enumeration e=f.list("*.gpk",false);int count=0;while(e.hasMoreElements()){String n=(String)e.nextElement();if(++count>4096)return null;names.put(n,Boolean.TRUE);}return names;}finally{f.close();}}
 static InputStream open(String path)throws IOException{FileConnection f=connection(path,Connector.READ);try{InputStream in=f.openInputStream();return new Owned(in,f);}catch(IOException e){f.close();throw e;}}
 static byte[] read(String path,int limit)throws IOException{InputStream in=open(path);try{return read(in,limit);}finally{in.close();}}
 static byte[] read(InputStream in,int limit)throws IOException{if(in==null)throw new IOException("Thiếu chỉ mục PAK");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[2048];int n,total=0;while((n=in.read(b))!=-1){total+=n;if(total>limit)throw new IOException("Tập tin quá lớn");out.write(b,0,n);}return out.toByteArray();}
 static void remove(String path)throws IOException{FileConnection f=connection(path,Connector.READ_WRITE);try{if(f.exists())f.delete();}finally{f.close();}}
 static void write(String path,byte[] b)throws IOException{FileConnection f=connection(path,Connector.READ_WRITE);try{if(f.exists())f.delete();f.create();OutputStream out=f.openOutputStream();try{out.write(b);}finally{out.close();}}finally{f.close();}}
 static void rename(String path,String name)throws IOException{if(!PakCatalog.safe(name))throw new IOException("Sai tên file");FileConnection f=connection(path,Connector.READ_WRITE);try{f.rename(name);}finally{f.close();}}
 static byte[] hash(String path)throws IOException{hashScans++;InputStream in=open(path);try{PakHash h=new PakHash();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)h.update(b,0,n);return h.finish();}finally{in.close();}}
 static final class Owned extends InputStream {
  InputStream in;FileConnection f;Owned(InputStream i,FileConnection c){in=i;f=c;}
  public int read()throws IOException{return in.read();}public int read(byte[] b,int p,int n)throws IOException{return in.read(b,p,n);}public long skip(long n)throws IOException{return in.skip(n);}
  public void close()throws IOException{if(f==null)return;try{in.close();}finally{f.close();f=null;}}
 }
}
