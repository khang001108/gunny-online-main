import java.io.*;
import java.util.Enumeration;
import java.util.Vector;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import javax.microedition.io.file.FileSystemRegistry;
import javax.microedition.lcdui.*;

/** Native MIDP folder browser. Card I/O stays off the UI thread; no game PNGs are needed. */
final class PakFolderPicker implements CommandListener {
 static final int MAX_FOLDERS=512;
 final PakBoot owner;final List list=new List("Chọn thư mục PAK",List.IMPLICIT);
 final Command open=new Command("Mở",Command.ITEM,1),choose=new Command("Dùng thư mục này",Command.OK,2),up=new Command("Lên một cấp",Command.BACK,1),roots=new Command("Bộ nhớ / thẻ nhớ",Command.SCREEN,3),cancel=new Command("Hủy",Command.CANCEL,4);
 String path;String[] targets=new String[0];volatile boolean busy;boolean active;int generation;
 PakFolderPicker(PakBoot boot){owner=boot;list.setSelectCommand(open);list.addCommand(cancel);list.setCommandListener(this);}
 void show(){active=true;browse(null);}
 void close(){active=false;generation++;busy=false;Display.getDisplay(owner.app).setCurrent(owner.form);}
 static String parent(String dir){if(dir==null)return null;String p=dir.endsWith("/")?dir.substring(0,dir.length()-1):dir;int slash=p.lastIndexOf('/');return slash<8?null:p.substring(0,slash+1);}
 static String child(String dir,String name)throws IOException{
  if(name==null||!name.endsWith("/")||name.length()<2||name.indexOf('/')!=name.length()-1||name.indexOf('\\')>=0||name.equals("./")||name.equals("../"))throw new IOException("Tên thư mục không hợp lệ");
  return dir+name;
 }
 // JSR75 accepts unescaped Unicode paths. Escape the complete URI if it contains a literal %/#/?.
 static String ioUrl(String raw)throws IOException{
  if(raw.indexOf('%')<0&&raw.indexOf('#')<0&&raw.indexOf('?')<0)return raw;
  byte[] bytes=raw.getBytes("UTF-8");String hex="0123456789ABCDEF";StringBuffer out=new StringBuffer();
  for(int i=0;i<bytes.length;i++){int c=bytes[i]&255;if(c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='/'||c==':'||c=='-'||c=='_'||c=='.'||c=='~')out.append((char)c);else{out.append('%');out.append(hex.charAt(c>>>4));out.append(hex.charAt(c&15));}}
  return out.toString();
 }
 public void commandAction(Command command,Displayable screen){
  if(command==cancel){close();return;}if(busy||!active)return;
  if(command==roots){browse(null);return;}if(command==up){browse(parent(path));return;}
  if(command==choose){select();return;}
  if(command==open||command==List.SELECT_COMMAND){int i=list.getSelectedIndex();if(i<0||i>=targets.length)return;if(path!=null&&i==0)select();else if(targets[i]!=null)browse(targets[i]);}
 }
 void browse(final String dir){
  if(busy)return;busy=true;final int token=++generation;path=dir;targets=new String[0];list.deleteAll();list.append("Đang đọc thư mục...",null);list.removeCommand(choose);list.removeCommand(up);list.removeCommand(roots);
  if(dir!=null){list.addCommand(up);list.addCommand(roots);}list.setTicker(dir==null?null:new Ticker(dir.substring(8)));Display.getDisplay(owner.app).setCurrent(list);
  new Thread(new Runnable(){public void run(){FileConnection file=null;try{
   Vector names=new Vector();boolean clipped=false;
   if(dir==null){Enumeration e=FileSystemRegistry.listRoots();while(e.hasMoreElements()&&names.size()<64)names.addElement((String)e.nextElement());}
   else{file=PakFiles.connection(ioUrl(dir),Connector.READ);if(!file.exists()||!file.isDirectory())throw new IOException("Thư mục không còn tồn tại");Enumeration e=file.list();while(e.hasMoreElements()){String n=(String)e.nextElement();if(!n.endsWith("/")||n.equals("./")||n.equals("../"))continue;if(names.size()==MAX_FOLDERS){clipped=true;break;}names.addElement(n);}}
   // Small, bounded directory-only list; files/PAK payloads are never loaded by the picker.
   String[] sorted=new String[names.size()];names.copyInto(sorted);for(int i=1;i<sorted.length;i++){String value=sorted[i];int j=i-1;while(j>=0&&sorted[j].toLowerCase().compareTo(value.toLowerCase())>0){sorted[j+1]=sorted[j];j--;}sorted[j+1]=value;}
   final String[] labels=new String[sorted.length+(dir==null?0:1)+(clipped?1:0)],urls=new String[labels.length];int offset=0;
   if(dir!=null){labels[0]="[Dùng thư mục này]";offset=1;}
   for(int i=0;i<sorted.length;i++){labels[offset+i]=(dir==null?"Bộ nhớ ":"")+sorted[i];urls[offset+i]=dir==null?"file:///"+sorted[i]:child(dir,sorted[i]);}
   if(clipped)labels[labels.length-1]="(Chỉ hiện 512 thư mục đầu)";
   Display.getDisplay(owner.app).callSerially(new Runnable(){public void run(){if(!active||generation!=token)return;list.deleteAll();for(int i=0;i<labels.length;i++)list.append(labels[i],null);targets=urls;if(labels.length==0)list.append("Không có bộ nhớ khả dụng",null);if(dir!=null)list.addCommand(choose);busy=false;}});
  }catch(final Throwable ex){Display.getDisplay(owner.app).callSerially(new Runnable(){public void run(){if(!active||generation!=token)return;busy=false;targets=new String[0];list.deleteAll();list.append("Không đọc được thư mục",null);String message=ex instanceof SecurityException?"Cho phép ứng dụng đọc bộ nhớ rồi thử lại.":"Không mở được thư mục: "+ex.toString();Alert alert=new Alert("Chọn thư mục",message,null,AlertType.ERROR);alert.setTimeout(Alert.FOREVER);Display.getDisplay(owner.app).setCurrent(alert,list);}});}finally{if(file!=null)try{file.close();}catch(Exception ignored){}}}}).start();
 }
 void select(){
  if(path==null||busy)return;busy=true;final String selected=path;final int token=++generation;
  new Thread(new Runnable(){public void run(){FileConnection file=null;try{final String url=PakFiles.directory(ioUrl(selected));if(url.length()>owner.folder.getMaxSize())throw new IOException("Đường dẫn quá dài");file=PakFiles.connection(url,Connector.READ);if(!file.exists()||!file.isDirectory())throw new IOException("Thư mục không còn tồn tại");Display.getDisplay(owner.app).callSerially(new Runnable(){public void run(){if(!active||generation!=token)return;busy=false;active=false;owner.acceptFolder(url);}});}catch(final Throwable ex){Display.getDisplay(owner.app).callSerially(new Runnable(){public void run(){if(!active||generation!=token)return;busy=false;Alert a=new Alert("Chọn thư mục","Không chọn được thư mục: "+ex.toString(),null,AlertType.ERROR);a.setTimeout(Alert.FOREVER);Display.getDisplay(owner.app).setCurrent(a,list);}});}finally{if(file!=null)try{file.close();}catch(Exception ignored){}}}}).start();
 }
}
