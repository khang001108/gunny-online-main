import java.io.*;
import javax.microedition.lcdui.*;
import javax.microedition.rms.RecordStore;

/** Bind raw MIDP key codes; emulator/controller buttons work when delivered as key events. */
final class KeyBindings {
 final PhoneCanvas c;
 static final int[] DEFAULT={52,54,50,56,32,-6,-7,'q','w','e','r','t','b','v','f','z','x','c','i','s','*','h','@','p','l'};
 static final String[] LABEL={"Trái / di chuyển","Phải / di chuyển","Lên / tăng góc","Xuống / giảm góc","OK / giữ lực / bắn","Phím mềm trái / camera","Trở về / tạm dừng","Buff +2","Buff ba tia","Buff sát thương","Hồi HP","Bay","POW","Bỏ lượt","Đổi vũ khí","Đạo cụ 1","Đạo cụ 2","Đạo cụ 3","Ba lô tại sảnh (X)","Cửa hàng tại sảnh (Z)","Thiết lập tại sảnh (B)","Đấu bot","Biểu cảm","Túi trang bị","Túi thời trang"};
 final int[] keys=new int[DEFAULT.length];final boolean[] custom=new boolean[DEFAULT.length];
 boolean opened,awaitRelease;int capture=-1,selected,first;String error="";
 Image panel,capturePanel,button,close,previous,next;
 KeyBindings(PhoneCanvas canvas){c=canvas;defaults();try{RecordStore r=RecordStore.openRecordStore("gunny-keybindings",true);if(r.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(r.getRecord(1)));if(in.readInt()==1){int count=in.readUnsignedByte();for(int i=0;i<count;i++){boolean changed=in.readBoolean();int value=in.readInt();if(i<keys.length){custom[i]=changed;keys[i]=value;}}}in.close();}r.closeRecordStore();}catch(Exception ignored){}}
 void defaults(){for(int i=0;i<keys.length;i++){keys[i]=DEFAULT[i];custom[i]=false;}}
 void save(){try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);out.writeInt(1);out.writeByte(keys.length);for(int i=0;i<keys.length;i++){out.writeBoolean(custom[i]);out.writeInt(keys[i]);}out.close();RecordStore r=RecordStore.openRecordStore("gunny-keybindings",true);byte[] data=b.toByteArray();if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);r.closeRecordStore();}catch(Exception ignored){}}
 int map(int raw){for(int i=0;i<keys.length;i++)if(custom[i]&&keys[i]==raw)return DEFAULT[i];return raw;}
 String name(int action){for(int i=0;i<DEFAULT.length;i++)if(DEFAULT[i]==action)return nameAt(i);return ""+action;}
 String nameAt(int index){int key=keys[index];if(!custom[index]){if(index==0)return "Trái";if(index==1)return "Phải";if(index==2)return "Lên";if(index==3)return "Xuống";if(index==4)return "OK/Space";if(index==5)return "Mềm trái";if(index==6)return "Mềm phải";}
  if(custom[index]&&key>127)return "#"+key;
  try{String label=c.getKeyName(key);if(label!=null&&label.length()>0)return label;}catch(Exception ignored){}
  return key>=33&&key<127?""+(char)key:"#"+key;
 }
 int height(){return c.wideLayout==null?224:164;}
 int top(){return 8;}
 int rowY(){return top()+44;}
 int visible(){return (height()-88)/17;}
 int footerY(){return top()+height()-28;}
 String displayName(int i){return !custom[i]&&i>=18&&i<=20?(i==18?"X":i==19?"Z":"B"):nameAt(i);}
 void open(){opened=true;capture=-1;selected=first=0;error="";c.held=c.fireKey=c.cameraHeld=0;c.pressTouch=-1;c.repaint();}
 void leave(){opened=false;capture=-1;awaitRelease=false;error="";c.held=c.fireKey=c.cameraHeld=0;}
 void beginCapture(int index,boolean keyboard){selected=index;capture=index;awaitRelease=keyboard;error="";c.held=c.fireKey=c.cameraHeld=0;c.pressTouch=-1;}
 void keepVisible(){if(selected>=keys.length)return;if(selected<first)first=selected;if(selected>=first+visible())first=selected-visible()+1;first=Battle.clamp(first,0,Math.max(0,keys.length-visible()));}
 boolean press(int raw){
  if(!opened)return false;
  if(capture>=0){
   if(awaitRelease)return true;
   if(raw==27){capture=-1;error="";return true;}
   int index=capture;
   for(int i=0;i<keys.length;i++)if(i!=index&&custom[i]&&keys[i]==raw){error="Đã gán cho "+LABEL[i]+". Chọn phím khác.";return true;}
   keys[index]=raw;custom[index]=true;capture=-1;save();return true;
  }
  int mapped=map(raw),dir=c.direction(mapped);
  if(raw==27||mapped==-7){leave();return true;}
  if(dir==4||dir==8){selected=(selected+(dir==4?keys.length+1:1))%(keys.length+2);keepVisible();}
  else if(dir==1||dir==2){if(selected>=keys.length)selected=selected==keys.length?keys.length+1:keys.length;else{selected=Battle.clamp(selected+(dir==1?-visible():visible()),0,keys.length-1);keepVisible();}}
  else if(c.fire(mapped)||mapped==-6){if(selected==keys.length){defaults();save();}else if(selected==keys.length+1)leave();else beginCapture(selected,true);}
  return true;
 }
 boolean release(int raw){if(!opened)return false;awaitRelease=false;return true;}
 void pointer(int x,int y){
  if(capture>=0){int cy=(c.wideLayout==null?240:180)/2;if(x>=260&&x<281&&y>=cy-50&&y<cy-30||x>=105&&x<215&&y>=cy+23&&y<cy+45){capture=-1;error="";}return;}
  if(x>=277&&x<302&&y>=top()+5&&y<top()+26){leave();return;}
  if(y>=footerY()&&y<footerY()+22){if(x>=45&&x<155){defaults();save();selected=keys.length;}else if(x>=165&&x<275)leave();return;}
  if(y>=top()+height()-44&&y<footerY()){if(x>=17&&x<57){selected=Battle.clamp(first-visible(),0,keys.length-1);first=selected;keepVisible();}else if(x>=263&&x<303){selected=Battle.clamp(first+visible(),0,keys.length-1);first=selected;keepVisible();}return;}
  if(x>=24&&x<296&&y>=rowY()&&y<rowY()+visible()*17){int i=first+(y-rowY())/17;if(i<keys.length)beginCapture(i,false);}
 }
 void load(){if(panel!=null)return;panel=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),292,height(),c.s);capturePanel=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),248,110,c.s);button=NativeUi.fit(c.combatRoomArt("popup751-button"),110*c.s,22*c.s,5*c.s);close=c.combatRoomArt("bag715-close");previous=c.combatRoomArt("shop716-previous");next=c.combatRoomArt("shop716-next");}
 void draw(){
  if(!opened)return;load();c.all();if(c.wideLayout!=null)c.wideLayout.direct=true;
  try{
   c.img(panel,14,top());c.pcCenter("Gán phím điều khiển",160,top()+9);c.img(close,277,top()+5);
   c.pcText("Chọn chức năng để đổi phím",26,top()+31);c.pcText("Phím",254,top()+31);
   for(int row=0;row<visible()&&first+row<keys.length;row++){int i=first+row,y=rowY()+row*17;c.pcText(c.pcShort(LABEL[i],196),26,y+2);c.pcCenter(c.pcShort(displayName(i),64),261,y+2);if(i==selected)c.drawSelectionGlow(23,y,274,17);}
   c.img(previous,22,top()+height()-45);c.img(next,276,top()+height()-45);c.pcCenter((first+1)+"-"+Math.min(keys.length,first+visible())+" / "+keys.length,160,top()+height()-43);
   c.img(button,45,footerY());c.pcCenter("Mặc định",100,footerY()+5);c.img(button,165,footerY());c.pcCenter("Đóng",220,footerY()+5);
   if(selected>=keys.length)c.drawSelectionGlow(selected==keys.length?44:164,footerY()-1,112,24);
   if(capture>=0){int y=((c.wideLayout==null?240:180)-110)/2;c.img(capturePanel,36,y);c.pcCenter("Nhấn phím mới",160,y+9);c.img(close,260,y+5);c.pcCenter(c.pcShort(LABEL[capture],220),160,y+32);c.pcCenter(c.pcShort(error.length()>0?error:"Hiện tại: "+displayName(capture),220),160,y+47);c.pcCenter(error.length()>0?"Nhấn phím khác để gán":"Nhấn phím muốn gán • Esc: hủy",160,y+62);c.img(button,105,y+78);c.pcCenter("Hủy",160,y+83);}
  }finally{if(c.wideLayout!=null)c.wideLayout.direct=false;}
 }
 String help(){return name(52)+"/"+name(54)+": di chuyển; "+name(50)+"/"+name(56)+": góc. Giữ "+name(32)+": lấy lực, thả để bắn. "+name('z')+"/"+name('x')+"/"+name('c')+": đạo cụ; "+name('q')+"/"+name('w')+"/"+name('e')+"/"+name('r')+"/"+name('t')+": buff; "+name('b')+": POW; "+name('v')+": bỏ lượt.";}
}
