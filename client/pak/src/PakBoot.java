import java.io.*;
import java.util.Enumeration;
import javax.microedition.lcdui.*;
import javax.microedition.io.file.FileSystemRegistry;

/** Native MIDP setup needs no game PNG and stays responsive during external data I/O. */
final class PakBoot implements CommandListener,PakInstaller.Progress,Runnable {
 final GunnyMIDlet app;final Form form=new Form("Gunny E6 PAK • Thử nghiệm");
 final TextField folder=new TextField("Thư mục dữ liệu", "",220,TextField.ANY),server=new TextField("URL PAK trên server","",220,TextField.URL);
 final ChoiceGroup options=new ChoiceGroup("Cập nhật",Choice.MULTIPLE,new String[]{"Tự kiểm tra dữ liệu mới khi mở game"},null);
 final StringItem status=new StringItem("", "Giải nén thư mục GunnyE6PAK vào bộ nhớ máy/thẻ nhớ. Cho phép game đọc/ghi file. Bản JAR cũ được giữ riêng.");
 final Command play=new Command("Chơi",Command.OK,1),verify=new Command("Kiểm tra lại",Command.SCREEN,2),exit=new Command("Thoát",Command.EXIT,3),cancel=new Command("Hủy tải",Command.STOP,1);
 volatile boolean busy;boolean force;PakInstaller worker;
 PakBoot(GunnyMIDlet m){app=m;folder.setString(defaultDir(m));String u=m.getAppProperty("Gunny-Asset-URL");server.setString(u==null?"":u);options.setSelectedIndex(0,true);
  byte[] saved=PakSettings.get("gpak-settings");if(saved!=null)try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(saved));folder.setString(in.readUTF());server.setString(in.readUTF());options.setSelectedIndex(0,in.readBoolean());}catch(Exception ignored){}
  form.append(status);form.append(folder);form.append(server);form.append(options);form.addCommand(play);form.addCommand(verify);form.addCommand(exit);form.setCommandListener(this);
 }
 static String defaultDir(GunnyMIDlet m){String s=m.getAppProperty("Gunny-Asset-Dir");if(s!=null&&s.length()>0)return s;s=System.getProperty("fileconn.dir.memorycard");if(s!=null&&s.length()>0)return (s.endsWith("/")?s:s+"/")+"GunnyE6PAK/";try{Enumeration roots=FileSystemRegistry.listRoots();String first=null;while(roots.hasMoreElements()){String r=(String)roots.nextElement();if(first==null)first=r;if(r.toUpperCase().startsWith("E:"))return "file:///"+r+"GunnyE6PAK/";}if(first!=null)return "file:///"+first+"GunnyE6PAK/";}catch(Throwable ignored){}return "file:///E:/GunnyE6PAK/";}
 public void commandAction(Command c,Displayable d){if(c==exit){app.quit();return;}if(c==cancel){if(worker!=null)worker.cancel();return;}if(busy)return;busy=true;force=c==verify;form.removeCommand(play);form.removeCommand(verify);form.addCommand(cancel);new Thread(this).start();}
 public void show(final String text){Display.getDisplay(app).callSerially(new Runnable(){public void run(){status.setText(text);}});}
 public void run(){try{String dir=PakFiles.directory(folder.getString());String url=server.getString().trim();PakSettings.put("gpak-settings",PakSettings.strings(dir,url,options.isSelected(0)));worker=new PakInstaller(dir,url,this);PakCatalog index=worker.install(options.isSelected(0),force);if(worker.cancelled)return;AssetStore.mount(dir,index);Display.getDisplay(app).callSerially(new Runnable(){public void run(){app.startApp();}});}catch(Throwable e){show("Không mở được dữ liệu: "+e.toString()+"\nKiểm tra đường dẫn và quyền đọc/ghi file. Có thể chép trọn bộ PAK từ ZIP để chơi offline.");}finally{worker=null;busy=false;Display.getDisplay(app).callSerially(new Runnable(){public void run(){form.removeCommand(cancel);form.addCommand(play);form.addCommand(verify);}});}}
}
