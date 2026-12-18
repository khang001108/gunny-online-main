import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
/** Mobile pet bag composed of original PC components; keyboard and pointer share bounds. */
final class PetScreen {
 final BagScreen bag;final PhoneCanvas c;final PetLocal local=new PetLocal();PetState data=local;
 final PetAnimation anim=new PetAnimation();final PetPreviewArt preview=new PetPreviewArt();
 long motionAt=-1,idleAt;int motion,animChoice=-1;
 final Image[] icons=new Image[4],skillIcons=new Image[PetUiSkillIcons.PIC.length],goods=new Image[PetItems.COUNT],miniGoods=new Image[PetItems.COUNT];Image goodsCell,goodsHeader;boolean shop;int goodsChoice,quantity=1;String confirmOp;int confirmItem,confirmQuantity;Image star;final Image[] pcArt=new Image[12];boolean pcWide;boolean opened,skills;int choice,focus,skill,slot;String note="";
 PetScreen(BagScreen b){bag=b;c=b.c;}
 void open(){preview.clear();anim.clear();motionAt=-1;idleAt=System.currentTimeMillis();animChoice=-1;opened=true;skills=false;focus=0;skill=slot=0;note="";shop=false;goodsChoice=0;data=c.pets.state();if(c.onlineAccount())c.pets.refresh();else if(!local.load())note="Không đọc được dữ liệu Pet";}
 void release(){preview.clear();anim.clear();motionAt=-1;animChoice=-1;opened=skills=false;star=null;for(int i=0;i<pcArt.length;i++)pcArt[i]=null;for(int i=0;i<4;i++)icons[i]=null;for(int i=0;i<skillIcons.length;i++)skillIcons[i]=null;for(int i=0;i<goods.length;i++){goods[i]=miniGoods[i]=null;}goodsCell=goodsHeader=null;shop=false;}
 boolean allowed(){return c.pets.ready()&&Progression.level(c.experience)>=25;}
 int height(){return bag.wideBag()?180:240;}
 int top(){return bag.wideBag()?26:42;}
 int footer(){return height()-(bag.wideBag()?24:30);}
 void title(String value,int x,int y,int w){c.rect(x,y,w,13,0x765130);c.pcCenter(c.pcShort(value,w-4),x+w/2,y+1);}
 void bar(String label,int x,int y,int w,int value,int cap,int color){
  c.pcText(label,x,y);int bx=x+33,bw=w-33;
  c.rect(bx,y,bw,11,0x745538);c.rect(bx+1,y+1,bw-2,9,0x40301e);
  int fill=cap<=0?0:(int)((long)Math.max(0,Math.min(cap,value))*(bw-4)/cap);if(fill>0)c.rect(bx+2,y+2,fill,7,color);
  c.pcCenter(cap<=0?"-":(int)((long)100*Math.max(0,Math.min(cap,value))/cap)+"%",bx+bw/2,y);
 }
 void loadArt(){if(star==null)star=c.combatRoomArt("petpc-star");for(int i=0;i<4;i++)if(icons[i]==null)icons[i]=c.combatRoomArt("petui-icon-"+i);}
 void pcLoad(boolean wide){
  if(pcWide!=wide){for(int i=0;i<pcArt.length;i++)pcArt[i]=null;pcWide=wide;}
  String[] keys={"panel","cell","equip0","equip1","equip2","lock","heart","star","btn","skill","exp"};
  for(int i=0;i<keys.length;i++)if(pcArt[i]==null)pcArt[i]=c.combatRoomArt("pcpet-"+keys[i]+(wide?"-wide":""));
  for(int i=0;i<4;i++)if(icons[i]==null)icons[i]=c.combatRoomArt("pcpet-icon-"+i);
 }
 void pcButton(String label,int[] b,boolean selected){c.img(pcArt[8],b[0],b[1]);c.pcCenter(c.pcShort(label,b[2]-3),b[0]+b[2]/2,b[1]+1);if(selected)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
 void draw(){boolean wide=bag.wideBag(),old=wide&&c.wideLayout.direct;
  data=c.pets.state();bag.drawPetFrame();if(wide)c.wideLayout.direct=true;try{
   PcPetLayout l=new PcPetLayout(wide);int t=top(),h=height();c.clip(0,0,320,h);pcLoad(wide);
   if(skills){c.drawMenuBackground();c.img(bag.petFrame(wide),3,wide?2:8);bag.drawClose();c.pcText("Kỹ năng Pet",14,wide?9:18);drawSkills(t,h);return;}
   if(pcArt[0]==null){c.pcCenter("Thiếu asset Pet",77,l.y+35);return;}
   c.img(pcArt[0],l.x,l.y);
   if(!allowed()){c.pcCenter(Progression.level(c.experience)<25?"Yêu cầu Lv25":"Đang tải Pet...",l.x+l.w/2,l.y(160));return;}
   drawGoods();
   boolean owned=data.owns(choice);int lv=data.level(choice);
   for(int i=0;i<5;i++){int[] b=l.cell(i);c.img(pcArt[1],b[0],b[1]);if(i<4){c.img(icons[i],b[0]+1,b[1]+1);if(!data.owns(i))c.pcCenter("+",b[0]+12,b[1]+(wide?10:16));if(data.active==i)c.pcText("*",b[0]+2,b[1]+1);if(i==choice)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}}
   String name=PetPcCatalog.NAMES[choice];c.pcText(c.pcShort(name,89),l.x+3,l.y(77));
   for(int i=0;i<3;i++){int yy=l.y(121+i*46);c.img(pcArt[2+i],l.x+3,yy);if(data.gear[i]>=0)drawGoodsIcon(data.gear[i],l.x+3,yy,14,15);else bag.small360(i==0?"VK":i==1?"Nón":"Áo",l.x+10,yy+2,13);}
   for(int i=0;i<(owned?data.stars[choice]:3);i++)c.img(pcArt[7],l.x+18+i*9,l.y(115));
   drawOriginalPet(l);
   // Original PC growth and equipped item properties, with happiness penalty.
   String[] props={"HP","Công","Thủ","Nhanh","May"};for(int i=0;i<5;i++){int yy=l.y(113+i*29);if(wide){bag.small360(props[i],l.x+104,yy,38);bag.small360(""+data.stat(choice,i),l.x+127,yy,26);}else{c.pcText(props[i],l.x+86,yy);bag.small360(""+data.stat(choice,i),l.x+121,yy,32);}}
   pcButton(owned?(data.active==choice?"Thu":"Chọn"):"Nhận",l.button(1),focus==1);
   pcButton(shop?"Mua":goodsChoice<3?"Cho ăn":goodsChoice==3?"Lên sao":"Mặc/bỏ",l.button(2),focus==2);
   int[] test=l.button(4);pcButton(shop?"Túi Pet":"Shop",test,focus==4);
   int hearts=owned?(data.hunger[choice]*3+9999)/10000:0;for(int i=0;i<hearts;i++)c.img(pcArt[6],l.x(83+i*35),l.y(251));
   c.pcText(""+lv,l.x(49),l.y(263));
   int cur=owned?data.gp[choice]:0,lo=PetPcCatalog.XP[lv-1],hi=lv<50?PetPcCatalog.XP[lv]:lo;int fill=lv==50?63:owned?Math.min(63,Math.max(0,(int)((long)(cur-lo)*63/Math.max(1,hi-lo)))):0;
   if(fill>0&&pcArt[10]!=null)c.part(pcArt[10],0,0,fill,wide?3:4,l.x(52),l.y(288),false);
   int[] learned=owned?PetPcCatalog.learned(choice,lv):new int[0];for(int i=0;i<Math.min(8,learned.length);i++){int xx=l.x+5+(i%4)*18,yy=l.y(342)+(i/4)*(wide?16:19);c.img(pcArt[9],xx,yy);drawSmallSkill(learned[i],xx,yy);}
   for(int i=0;i<4;i++){int[] b=l.wheel(i);int id=owned?data.equipped[choice][i]:0;if(id!=0)drawSmallSkill(id,b[0],b[1]);else c.pcCenter(owned&&i<PetPcCatalog.slots(lv)?"+":"-",b[0]+7,b[1]+2);}
   if(focus==3){int[] b=l.button(3);c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
  }finally{if(wide)c.wideLayout.direct=old;c.all();if(wide)c.wideLayout.control(0,0,320,180,0,0,320,180);}}
 void drawSmallSkill(int id,int x,int y){int idx=PetUiSkillIcons.index(id);if(idx>=0){if(skillIcons[idx]==null)skillIcons[idx]=c.combatRoomArt("petui-skill-"+PetUiSkillIcons.PIC[idx]);if(skillIcons[idx]!=null){c.img(skillIcons[idx],x,y);return;}}c.pcCenter(""+id,x+7,y+2);}
 void drawOriginalPet(PcPetLayout l){
  long now=System.currentTimeMillis();if(animChoice!=choice){preview.clear();anim.clear();animChoice=choice;motionAt=-1;idleAt=now;}
  int action=0;long age=Math.max(0,now-idleAt);boolean loop=true;
  if(motionAt>=0&&now>=motionAt){long elapsed=now-motionAt;int duration=motion==1?1200:PetAnimationData.DURATION[choice][2];if(elapsed<duration){action=motion;age=elapsed;loop=motion==1;}else{motionAt=-1;anim.releaseAttack();}}
  int ax=l.x+49,ay=l.y(248);Graphics g=c.g;int x=g.getClipX(),y=g.getClipY(),w=g.getClipWidth(),h=g.getClipHeight();int clipTop=l.y(l.wide?129:107);g.clipRect(c.ox+(l.x+17)*c.s,c.oy+clipTop*c.s,66*c.s,(l.y(250)-clipTop)*c.s);
  try{boolean drawn=!l.wide&&action<2&&preview.draw(c,choice,action,age,ax,ay);if(!drawn)drawn=anim.draw(c,choice,action,age,loop,ax,ay,false);if(!drawn)c.img(icons[choice],ax-10,ay-21);}finally{g.setClip(x,y,w,h);}
 }
 void drawSkills(int t,int h){
  int[] a=PetPcCatalog.learned(choice,data.level(choice));if(a.length==0){c.button("Trở về",105,footer(),90,19,true);return;}
  skill=Math.max(0,Math.min(skill,a.length-1));int idx=PetPcCatalog.index(a[skill]);int start=Math.min(Math.max(0,a.length-4),Math.max(0,skill-1));
  title("Đã học "+a.length,13,t+1,126);title("Chi tiết kỹ năng",151,t+1,135);
  for(int i=0;i<4&&start+i<a.length;i++){int id=PetPcCatalog.index(a[start+i]),y=t+17+i*18;if(start+i==skill)c.rect(14,y-1,124,17,0xc19756);c.pcText(c.pcShort(PetPcCatalog.SKILL_NAME[id],121),16,y+1);}
  int sy=t+91;c.pcText("Ô "+(slot+1)+"/"+PetPcCatalog.slots(data.level(choice)),16,sy);c.pcText(data.equipped[choice][slot]==a[skill]?"Đã gắn":"Chưa gắn",16,sy+12);
  c.pcText(c.pcShort(PetPcCatalog.SKILL_NAME[idx],130),154,t+17);c.pcText("MP "+PetPcCatalog.MP[idx]+" | CD "+PetPcCatalog.COOLDOWN[idx],154,t+30);
  String d=PetPcCatalog.DESCRIPTION[idx];int maxRows=bag.wideBag()?6:8;
  for(int row=0;row<maxRows&&d.length()>0;row++){int n=d.length();while(n>1&&c.pcWidth(d.substring(0,n))>130)n--;if(n<d.length()){int k=d.lastIndexOf(' ',n);if(k>0)n=k;}String line=d.substring(0,n);d=d.substring(n).trim();if(row==maxRows-1&&d.length()>0)line=c.pcShort(line+"...",130);c.pcText(line,154,t+45+row*11);}
  c.button("Đổi ô",11,footer(),90,19,false);c.button("Gắn / bỏ",104,footer(),90,19,true);c.button("Trở về",197,footer(),90,19,false);
 }
 void back(){if(skills){skills=false;focus=0;}else bag.leave();}
 void act(int n){
  if(!allowed()){if(c.onlineAccount())c.pets.refresh();else c.popup.notice("Thú cưng","Yêu cầu nhân vật cấp 25.");return;}
  if(n==1){if(data.owns(choice))c.pets.submit("toggle",choice,0,1);else ask("adopt",0,1,data.empty()?0:500);}
  else if(n==2){if(shop)ask("buy",goodsChoice,quantity,PetItems.PRICE[goodsChoice]*quantity);else if(goodsChoice<3)ask("feed",goodsChoice,quantity,0);else if(goodsChoice==3)ask("star",3,quantity,0);else ask("gear",goodsChoice,1,0);}
  else if(n==3){if(data.owns(choice)){skills=true;skill=slot=0;preview.clear();anim.clear();}else c.message("Nhận nuôi trước");}
  else if(n==4){shop=!shop;focus=5;}
 }
 void ask(String op,int item,int q,int price){confirmOp=op;confirmItem=item;confirmQuantity=q;String text=op.equals("adopt")?"Nhận "+PetPcCatalog.NAMES[choice]:op.equals("buy")?"Mua "+PetItems.NAMES[item]+" x"+q:op.equals("feed")?"Cho "+PetPcCatalog.NAMES[choice]+" ăn x"+q:op.equals("star")?"Dùng Linh Lộ Đơn x"+q:"Mặc / tháo "+PetItems.NAMES[item];if(price>0)text+="\nChi phí: "+price+" tiền mua sắm";c.popup.open("Thú cưng",text,new String[]{"Hủy","Đồng ý"},95);}
 void confirm(){if(opened&&confirmOp!=null){String op=confirmOp;confirmOp=null;c.pets.submit(op,choice,confirmItem,confirmQuantity);}}
 void skillAct(){int[] a=PetPcCatalog.learned(choice,data.level(choice));if(a.length>0)c.pets.submit("skill",choice,slot,a[skill]);}
 void drawGoodsIcon(int id,int x,int y,int w,int h){if(goods[id]==null)goods[id]=c.combatRoomArt("petitem-"+id);if(goods[id]!=null){int oldX=c.g.getClipX(),oldY=c.g.getClipY(),oldW=c.g.getClipWidth(),oldH=c.g.getClipHeight();c.g.clipRect(c.ox+x*c.s,c.oy+y*c.s,w*c.s,h*c.s);if(w<22){int side=Math.min(w,h);if(miniGoods[id]==null||miniGoods[id].getWidth()!=side*c.s)miniGoods[id]=NativeUi.fit(goods[id],side*c.s,side*c.s,0);c.img(miniGoods[id],x+(w-side)/2,y+(h-side)/2);}else c.img(goods[id],x+(w-22)/2,y+(h-22)/2);c.g.setClip(oldX,oldY,oldW,oldH);}}
 void drawGoods(){
  boolean wide=bag.wideBag();String suffix=wide?"-wide":"";
  if(goodsCell==null)goodsCell=c.combatRoomArt("bagpc-cell"+suffix);if(goodsHeader==null)goodsHeader=c.combatRoomArt("bagpc-input"+suffix);
  c.img(goodsHeader,wide?153:153,wide?25:43);bag.small360(c.pcShort((shop?"Shop: ":"Túi: ")+PetItems.NAMES[goodsChoice],123),221,wide?28:46,124);
  for(int i=0;i<25;i++){int[] b=bag.box(i);c.img(goodsCell,b[0],b[1]);if(i<PetItems.COUNT){drawGoodsIcon(i,b[0]+1,b[1]+1,b[2]-2,b[3]-2);bag.small360(shop?""+PetItems.PRICE[i]:GiftBag.quantity(data.items[i]),b[0]+b[2]/2,b[1]+b[3]-9,b[2]);if(i==goodsChoice)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}}
  bag.small360((shop?"Mua / ":"Dùng / ")+"x"+quantity+" (0: đổi)",220,wide?158:212,131);
 }
 void key(int key,int dir,boolean ok){
  if(key==-7||key=='b'||key=='B'){back();return;}if(!skills&&(key=='#'||key=='p'||key=='P')){shop=!shop;focus=5;return;}if(!skills&&(key=='l'||key=='L')){bag.petTab(1);return;}
  if(!allowed()){if(ok)c.pets.refresh();return;}
  if(!skills&&key=='0'){quantity=quantity==1?10:quantity==10?100:1;return;}
  if(!skills&&focus==5){if(dir==1){if(goodsChoice%5==0){focus=2;return;}goodsChoice--;}if(dir==2)goodsChoice=Math.min(PetItems.COUNT-1,goodsChoice+1);if(dir==4)goodsChoice=Math.max(0,goodsChoice-5);if(dir==8)goodsChoice=Math.min(PetItems.COUNT-1,goodsChoice+5);if(ok)act(2);return;}
  if(skills){int n=PetPcCatalog.learned(choice,data.level(choice)).length;if(n==0){if(ok)back();return;}if(dir==4)skill=Math.max(0,skill-1);if(dir==8)skill=Math.min(n-1,skill+1);if(dir==1)slot=(slot+PetPcCatalog.slots(data.level(choice))-1)%PetPcCatalog.slots(data.level(choice));if(dir==2)slot=(slot+1)%PetPcCatalog.slots(data.level(choice));if(ok)skillAct();return;}
  if(focus==0){if(key=='0'&&!ok){animChoice=choice;motion=1;motionAt=System.currentTimeMillis();return;}if(dir==1||dir==4)choice=(choice+3)%4;if(dir==2)choice=(choice+1)%4;if(dir==8||ok)focus=1;}
  else{if(dir==1)focus=focus==1?0:focus-1;if(dir==2)focus=focus==4?5:focus+1;if(dir==4||dir==8)focus=0;if(ok)act(focus);}
 }
 void pointer(int x,int y){int t=top(),h=height(),by=footer();
  
  if(BagScreen.contains(bag.box(38),x,y)){if(skills)back();else bag.leave();return;}
  if(!allowed()){if(y>=by)back();return;}
  if(skills){if(y>=by&&y<by+19){if(x<103)slot=(slot+1)%PetPcCatalog.slots(data.level(choice));else if(x<196)skillAct();else if(x<288)back();}else if(x>=14&&x<139&&y>=t+17&&y<t+89){int n=PetPcCatalog.learned(choice,data.level(choice)).length,start=Math.min(Math.max(0,n-4),Math.max(0,skill-1));skill=Math.min(n-1,start+(y-t-17)/18);}return;}
  for(int i=0;i<PetItems.COUNT;i++){int[] b=bag.box(i);if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3]){if(goodsChoice==i&&focus==5)act(2);goodsChoice=i;focus=5;return;}}
  if(x>=150&&y>=(bag.wideBag()?153:207)){quantity=quantity==1?10:quantity==10?100:1;return;}
  PcPetLayout l=new PcPetLayout(bag.wideBag());for(int i=0;i<4;i++)if(l.hit(l.cell(i),x,y)){choice=i;focus=0;return;}
  for(int n=1;n<=4;n++){int[] b=l.button(n);if(l.hit(b,x,y)){focus=n;act(n);return;}}
  for(int i=0;i<4;i++)if(l.hit(l.wheel(i),x,y)&&data.owns(choice)){skills=true;skill=0;slot=Math.min(i,PetPcCatalog.slots(data.level(choice))-1);preview.clear();anim.clear();return;}
  if(x>=l.x+17&&x<l.x+83&&y>=l.y(129)&&y<l.y(250)){animChoice=choice;motion=2;motionAt=System.currentTimeMillis();c.presentation.cue(PetPcCatalog.ATTACK_AUDIO[choice]);return;}

 }
}
