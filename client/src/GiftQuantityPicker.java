import javax.microedition.lcdui.Image;
/** Quantity selection uses the same rail, gradient and thumb as Settings. */
final class GiftQuantityPicker {
 final PhoneCanvas c;final QuestInventory inventory;
 int max,value=1,focus,fragment=-1,total;boolean dragging;
 String title;InlineText.Done custom;
 Image frame,rail,fill,empty,thumb,input,button,close;
 GiftQuantityPicker(PhoneCanvas c,QuestInventory inventory){this.c=c;this.inventory=inventory;}
 void releaseArt(){frame=rail=fill=empty=thumb=input=button=close=null;custom=null;dragging=false;}
 int y(){return (c.viewHeight()-114)/2;}
 void setup(String heading,int count){
  c.stopSliderHold();title=heading;max=Math.max(1,count);total=max;value=1;focus=0;dragging=false;
  c.popup.open(title,"",new String[]{"Xác nhận"},QuestInventory.QUANTITY);
 }
 void open(int count){
  custom=null;fragment=-1;
  if(inventory.legacy&&(DungeonGiftRules.bag(inventory.selected)||GiftBoxRules.special(inventory.selected)))count=Math.min(count,DungeonGiftRules.BATCH);
  setup("Mở nhiều quà",count);
 }
 void openParcel(String heading,int count,int groupTotal){
  custom=null;fragment=-1;
  if(inventory.legacy&&(DungeonGiftRules.bag(inventory.selected)||GiftBoxRules.special(inventory.selected)))count=Math.min(count,DungeonGiftRules.BATCH);
  setup(heading,count);total=Math.max(max,groupTotal);
 }
 void exchange(int species,int count){custom=null;fragment=species;setup("Đổi mảnh Pet sang xu",count);}
 void openCustom(String heading,int count,InlineText.Done action){fragment=-1;custom=action;setup(heading,count);}
 void load(){
  if(frame!=null&&frame.getWidth()==288*c.s)return;
  frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),288,114,c.s);
  rail=c.combatRoomArt("settingspc-rail");empty=c.combatRoomArt("settingspc-empty");fill=c.combatRoomArt("settingspc-fill");thumb=c.combatRoomArt("settingspc-thumb");
  input=NativeUi.fit(c.combatRoomArt("bagpc-input"),66*c.s,20*c.s,3*c.s);
  button=NativeUi.fit(c.combatRoomArt("popup751-button"),88*c.s,20*c.s,4*c.s);
  close=NativeUi.fit(c.combatRoomArt("bag715-close"),16*c.s,16*c.s,2*c.s);
 }
 int mark(int index){return Math.max(1,(int)(((long)max*index+2)/4));}
 int percent(){return max<=1?100:value==1?0:(int)((long)value*100/max);}
 void draw(){
  boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;
  try{
   load();int y=y();c.img(frame,16,y);c.pcCenter(c.pcShort(title,232),160,y+8);c.img(close,282,y+5);
   c.pcText((custom==null?"Có: ":"Tối đa: ")+total+(total>max?"  •  Lô: "+max:""),32,y+29);
   // Draw real selectable quantities at quarter-track ticks, without duplicate labels.
   int previous=-1;
   for(int i=0;i<=4;i++){
    int amount=mark(i);
    if(i<4&&(amount==previous||amount==max))continue;
    String label=""+amount;int x=49+112*i/4;
    if(c.pcWidth(label)<=26)c.pcCenter(label,x,y+41);
    else c.bag.small360(label,x,y+41,26);
    previous=amount;
   }
   SettingsPanel.drawSlider(c,rail,empty,fill,thumb,28,y+51,percent(),true);
   c.img(input,218,y+52);c.pcCenter(""+value,251,y+57);
   c.img(button,116,y+84);c.pcCenter("Xác nhận",160,y+89);
   if(focus==1)c.drawItemSelection(218,y+52,66,20,false);
   if(focus==2)c.drawSelectionGlow(116,y+84,88,20);
  }finally{if(wide)c.wideLayout.direct=old;}
 }
 void adjust(int delta){value=Battle.clamp(value+delta,1,max);}
 void setAt(int x){value=Math.max(1,(int)(((long)Battle.clamp(x-49,0,112)*max+56)/112));}
 void type(){c.typing.open("Số lượng 1-"+max,""+value,6,true,false,new InlineText.Done(){public void accept(String text){try{int next=Integer.parseInt(text);if(next<1||next>max){c.message("Số lượng từ 1 đến "+max);return;}value=next;}catch(NumberFormatException e){c.message("Nhập số lượng hợp lệ");}}});}
 void confirm(){
  c.popup.opened=false;dragging=false;
  if(custom!=null){InlineText.Done done=custom;custom=null;done.accept(""+value);return;}
  if(fragment>=0){int species=fragment;fragment=-1;c.pets.submit("fragmentexchange",species,0,value);c.bag.list();}
  else inventory.open(value);
 }
 void key(int key,int dir,boolean ok){
  if(key==-7){c.popup.dismiss();return;}
  if(dir==1||dir==2){
   if(focus>=2)focus=2;
   else adjust(dir==1?-1:1);
  }else if(key>='1'&&key<='4')value=mark(key-'0');
  else if(dir==4||dir==8)focus=(focus+(dir==4?2:1))%3;
  else if(key==-6)confirm();
  else if(ok){if(focus==1)type();else confirm();}
 }
 void point(int x,int py){
  int y=y();
  if(x>=282&&x<298&&py>=y+5&&py<y+21){c.popup.dismiss();return;}
  if(py>=y+84&&py<y+104&&x>=116&&x<204){confirm();return;}
  if(py>=y+35&&py<y+76){
   if(x>=211){focus=1;type();}
   else{focus=0;if(py<y+51){value=mark(Battle.clamp((x-49+14)/28,0,4));}else{dragging=true;setAt(x);}}
  }
 }
 boolean move(int x){if(!c.popup.opened||c.popup.action!=QuestInventory.QUANTITY||!dragging)return false;setAt(x);return true;}
}
