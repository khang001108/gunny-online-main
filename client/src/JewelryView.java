import javax.microedition.lcdui.Image;
/** Inventory view assembled from the same PC bag skin and cells as equipment. */
final class JewelryView {
 final JewelryAccount a;final PhoneCanvas c;boolean opened;int filter=-1,selection,count;final int[] list=new int[JewelryState.CAPACITY];
 Image cell,prev,next;
 JewelryView(JewelryAccount account){a=account;c=a.c;}
 void open(int slot){filter=slot;selection=0;opened=true;refresh();}
 void refresh(){count=0;JewelryState s=a.state();for(int i=0;i<JewelryState.CAPACITY;i++)if(s.catalog(i)>=0&&(filter<0||s.type(i)==JewelryState.category(filter)))list[count++]=i;if(selection>=count)selection=Math.max(0,count-1);}
 void close(){opened=false;c.bag.list();}
 int top(){return c.wideLayout!=null?38:57;}
 int dy(){return c.wideLayout!=null?23:27;}
 void draw(){
  a.refresh();refresh();boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;
  try{
   c.all();c.drawMenuBackground();c.bag.load();c.img(c.bag.petFrame(wide),3,wide?2:8);c.bag.drawClose();
   c.pcText("Túi trang sức",16,wide?9:18);
   if(cell==null)cell=c.combatRoomArt(wide?"bagpc-cell-wide":"bagpc-cell");
   c.pcText(filter<0?"Trang sức":JewelryState.slotName(filter),155,wide?25:43);
   JewelryState s=a.state();int page=selection/25;
   for(int j=0;j<25;j++){
    int x=156+j%5*27,y=top()+j/5*dy(),n=page*25+j;
    c.img(cell,x,y);
    if(n<count){int inst=list[n];c.img(a.icon(s.catalog(inst),s.rank[inst]),x+1,y+1);c.bag.small360("+"+s.rank[inst],x+12,y+14,23);if(s.worn(inst)>=0)c.pcText("*",x,y);if(n==selection)c.drawItemSelection(x,y,25,25,false);}
   }
   int y=wide?161:213;c.pcCenter((page+1)+"/"+Math.max(1,(count+24)/25),224,y);
   c.pcText(count+" món / "+JewelryState.CAPACITY,15,wide?145:199);
   if(count>0){
    int inst=list[selection],catalog=s.catalog(inst);c.img(a.icon(catalog,s.rank[inst]),23,wide?33:52);c.pcText(c.pcShort(JewelryCatalog.NAMES[catalog],94),48,wide?36:55);
    String[] text={"Công","Thủ","Nhanh","May","HP %"};
    for(int i=0;i<5;i++){int ty=(wide?65:89)+i*13;c.pcText(text[i],17,ty);c.pcText(""+s.stat(inst,i),94,ty);}
    c.pcCenter("+"+s.rank[inst],75,wide?49:72);
    c.pcText(s.worn(inst)>=0?"Đang đeo":"Chưa đeo",18,wide?132:176);
   }else{c.pcCenter("Chưa có trang sức",76,wide?79:108);c.pcCenter("Shop > Trang bị",76,wide?96:125);c.pcCenter("> T.sức",76,wide?110:139);}
   c.pcText("OK: Chọn / J: tất cả",13,wide?164:215);
  }finally{if(wide)c.wideLayout.direct=old;c.all();}
 }
 void key(int key,int dir,boolean ok){
  if(key==-7||key=='b'||key=='B'){close();return;}
  if(key=='j'||key=='J'){filter=-1;selection=0;refresh();return;}
  if(dir!=0){int step=dir==1?-1:dir==2?1:dir==4?-5:5;selection=Battle.clamp(selection+step,0,Math.max(0,count-1));return;}
  if(ok||key==-6){if(count>0)a.itemMenu(list[selection],filter);}
 }
 void pointer(int x,int y){
  if(x>=286&&y<(c.wideLayout!=null?28:38)){close();return;}
  if(x>=156&&x<291&&y>=top()&&y<top()+dy()*5){int n=selection/25*25+(y-top())/dy()*5+(x-156)/27;if(n<count){boolean same=selection==n;selection=n;if(same)a.itemMenu(list[selection],filter);}return;}
  if(y>=(c.wideLayout!=null?157:209)){if(x<155){filter=-1;selection=0;refresh();}else selection=Battle.clamp(selection+(x<224?-25:25),0,Math.max(0,count-1));}
 }
}
