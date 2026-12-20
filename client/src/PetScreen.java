import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
/** Mobile pet bag composed of original PC components; keyboard and pointer share bounds. */
final class PetScreen {
 final BagScreen bag;final PhoneCanvas c;final PetLocal local=new PetLocal();PetState data=local;
 final PetAnimation anim=new PetAnimation();final PetPreviewArt preview=new PetPreviewArt();
 long motionAt=-1,idleAt;int motion,animChoice=-1;
 Image skillCell;final Image[] squareSkills=new Image[PetUiSkillIcons.PIC.length],roundSkills=new Image[PetUiSkillIcons.PIC.length];
 final Image[] icons=new Image[PetPcCatalog.COUNT],skillIcons=new Image[PetUiSkillIcons.PIC.length],goods=new Image[PetItems.COUNT],miniGoods=new Image[PetItems.COUNT];Image goodsCell,goodsHeader,gearCell,goodsPrev,goodsNext;boolean shop;int goodsChoice,quantity=1;String confirmOp;int confirmItem,confirmQuantity;Image star,petNext;final Image[] pcArt=new Image[12];boolean pcWide;boolean opened,skills;int choice,focus,skill,slot;String note="";
 int tipKind=-1,tipIndex;int[] tipBox;long tipAt;
 void clearTip(){tipKind=-1;tipBox=null;}
 void tip(int kind,int index,int[] box){tipKind=kind;tipIndex=index;tipBox=box;tipAt=System.currentTimeMillis();}
 int[] gearBox(PcPetLayout l,int i){return new int[]{l.x+3,l.y(119+i*46),22,l.wide?15:19};}
 int[] learnedBox(PcPetLayout l,int i){int side=l.wide?16:18;return new int[]{l.x+5+(i%4)*(side+2),l.y(342)+(i/4)*(side+2),side,side};}
 static String hungerPercent(int value){return ""+(value/100)+(value%100==0?"":"."+(value%100/10));}
 void drawTip(){
  if(tipKind<0||tipBox==null||System.currentTimeMillis()-tipAt<0)return;
  int i=tipIndex;String name,cat,d;
  if(tipKind==0){name=PetPcCatalog.NAMES[i];cat="Thú cưng";d=data.owns(i)?"Lv "+data.level(i)+" | "+data.stars[i]+" sao\nHP: "+data.stat(i,0)+"\nCông: "+data.stat(i,1)+" | Thủ: "+data.stat(i,2)+"\nNhanh: "+data.stat(i,3)+" | May: "+data.stat(i,4):"Chưa nhận nuôi. Yêu cầu nhân vật Lv25.";}
  else if(tipKind==2&&i<0){name="Ô trang bị";cat="Trang bị Pet";d="Chưa có trang bị.";}
  else if(tipKind==3){int k=PetPcCatalog.index(i);if(k<0)return;name=PetPcCatalog.SKILL_NAME[k];cat="Kỹ năng Pet";d="MP: "+PetPcCatalog.MP[k]+" | CD: "+PetPcCatalog.COOLDOWN[k]+"\n"+PetPcCatalog.DESCRIPTION[k];}
  else {if(i<0||i>=PetItems.COUNT)return;name=PetItems.NAMES[i];cat=PetItems.food(i)?"Thức ăn Pet":i==3?"Tăng sao Pet":"Trang bị Pet";if(PetItems.food(i))d="EXP: +"+PetItems.EXP[i]+"\nĐộ vui vẻ: +"+hungerPercent(PetItems.HUNGER[i])+"%";else if(i==3)d="Dùng để tăng sao Pet.";else {int[] a=PetItems.STATS[i];d="Yêu cầu Lv "+PetItems.LEVEL[i]+"\nCông: +"+a[0]+" | Thủ: +"+a[1]+"\nNhanh: +"+a[2]+" | May: +"+a[3];}d+="\n"+(tipKind==2?"Đang trang bị":shop?"Giá: "+PetItems.PRICE[i]:"Có: "+data.items[i]);}
  c.tooltip.goods(name,cat,d,tipBox);
 }
 PetScreen(BagScreen b){bag=b;c=b.c;}
 void open(){clearTip();preview.clear();anim.clear();motionAt=-1;idleAt=System.currentTimeMillis();animChoice=-1;opened=true;skills=false;focus=0;skill=slot=0;note="";shop=false;goodsChoice=0;data=c.pets.state();if(c.onlineAccount())c.pets.refresh();else if(!local.load())note="Không đọc được dữ liệu Pet";}
 void release(){clearTip();preview.clear();anim.clear();motionAt=-1;animChoice=-1;skillCell=null;for(int i=0;i<squareSkills.length;i++)squareSkills[i]=roundSkills[i]=null;opened=skills=false;star=petNext=null;for(int i=0;i<pcArt.length;i++)pcArt[i]=null;for(int i=0;i<icons.length;i++)icons[i]=null;for(int i=0;i<skillIcons.length;i++)skillIcons[i]=null;for(int i=0;i<goods.length;i++){goods[i]=miniGoods[i]=null;}goodsCell=goodsHeader=gearCell=goodsPrev=goodsNext=null;shop=false;}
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
 void loadArt(){if(star==null)star=c.combatRoomArt("petpc-star");for(int i=choice/4*4;i<Math.min(choice/4*4+4,PetPcCatalog.COUNT);i++)if(icons[i]==null)icons[i]=c.combatRoomArt("petui-icon-"+i);}
 void pcLoad(boolean wide){
  if(pcWide!=wide){for(int i=0;i<pcArt.length;i++)pcArt[i]=null;pcWide=wide;}
  String[] keys={"panel","cell","equip0","equip1","equip2","lock","heart","star","btn","skill","exp"};
  for(int i=0;i<keys.length;i++)if(pcArt[i]==null)pcArt[i]=c.combatRoomArt("pcpet-"+keys[i]+(wide?"-wide":""));
  for(int i=choice/4*4;i<Math.min(choice/4*4+4,PetPcCatalog.COUNT);i++)if(icons[i]==null)icons[i]=c.combatRoomArt("pcpet-icon-"+i);
 }
 void pcButton(String label,int[] b,boolean selected){c.img(pcArt[8],b[0],b[1]);c.pcCenter(c.pcShort(label,b[2]-3),b[0]+b[2]/2,b[1]+1);if(selected)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
 void draw(){boolean wide=bag.wideBag(),old=wide&&c.wideLayout.direct;
  data=c.pets.state();bag.drawPetFrame();if(wide)c.wideLayout.direct=true;try{
   PcPetLayout l=new PcPetLayout(wide);int t=top(),h=height();c.clip(0,0,320,h);pcLoad(wide);
   if(skills){c.drawMenuBackground();c.img(bag.petFrame(wide),3,wide?2:8);bag.drawClose();c.pcText("Kỹ năng Pet",14,wide?9:18);drawSkills(t,h);return;}
   if(pcArt[0]==null){c.pcCenter("Thiếu asset Pet",77,l.y+35);return;}
   if(pcArt[11]==null)pcArt[11]=NativeUi.fit(pcArt[0],l.w*c.s,pcArt[0].getHeight(),0);
   c.img(pcArt[11],l.x,l.y);
   if(!allowed()){c.pcCenter(Progression.level(c.experience)<25?"Yêu cầu Lv25":"Đang tải Pet...",l.x+l.w/2,l.y(160));return;}
   drawGoods();
   boolean owned=data.owns(choice);int lv=data.level(choice);
   for(int i=0;i<5;i++){int[] b=l.cell(i);c.img(pcArt[1],b[0],b[1]);int pet=choice/4*4+i;if(i<4&&pet<PetPcCatalog.COUNT){c.img(icons[pet],b[0]+1,b[1]+1);if(!data.owns(pet))c.pcCenter("+",b[0]+12,b[1]+(wide?10:16));if(data.active==pet)c.pcText("*",b[0]+2,b[1]+1);if(pet==choice)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}}
   String name=PetPcCatalog.NAMES[choice];c.pcText(c.pcShort(name,89),l.x+3,l.y(77));
   for(int i=0;i<3;i++){int[] b=gearBox(l,i);if(gearCell==null&&goodsCell!=null)gearCell=NativeUi.fit(goodsCell,b[2]*c.s,b[3]*c.s,2*c.s);c.img(gearCell,b[0],b[1]);if(data.gear[i]>=0)drawGoodsIcon(data.gear[i],b[0]+1,b[1]+1,b[2]-2,b[3]-2);else c.pcCenter(i==0?"VK":i==1?"Nón":"Áo",b[0]+b[2]/2,b[1]+(b[3]-10)/2);}
   for(int i=0;i<(owned?data.stars[choice]:3);i++)c.img(pcArt[7],l.x+37+i*9,l.y(115));
   drawOriginalPet(l);
   // Original PC growth and equipped item properties, with happiness penalty.
   String[] props={"HP","Công","Thủ","Nhanh","May"};for(int i=0;i<5;i++){int yy=l.y(113+i*29);if(wide){bag.small360(props[i],l.x+104+l.extra(),yy,38);bag.small360(""+data.stat(choice,i),l.x+127+l.extra(),yy,26);}else{c.pcText(props[i],l.x+86+l.extra(),yy);bag.small360(""+data.stat(choice,i),l.x+121+l.extra(),yy,32);}}
   pcButton(owned?(data.active==choice?"Thu":"Chọn"):"Nhận",l.button(1),focus==1);

   pcButton(shop?"Mua":goodsChoice<3?"Cho ăn":goodsChoice==3?"Lên sao":"Mặc/bỏ",l.button(2),focus==2);
   
   int hearts=owned?(data.hunger[choice]*3+9999)/10000:0;for(int i=0;i<hearts;i++)c.img(pcArt[6],l.x(83+i*35),l.y(251));
   c.pcText(""+lv,l.x(49),l.y(263));
   int cur=owned?data.gp[choice]:0,lo=PetPcCatalog.XP[lv-1],hi=lv<50?PetPcCatalog.XP[lv]:lo;int fill=lv==50?63:owned?Math.min(63,Math.max(0,(int)((long)(cur-lo)*63/Math.max(1,hi-lo)))):0;
   if(fill>0&&pcArt[10]!=null)c.part(pcArt[10],0,0,fill,wide?3:4,l.x(52),l.y(288),false);
   if(petNext==null)petNext=NativeUi.fit(c.combatRoomArt("bagpc-next"),18*c.s,10*c.s,0);int[] pageBox=l.cell(4);c.img(petNext,pageBox[0]+2,pageBox[1]+2);c.pcCenter((choice/4+1)+"/7",pageBox[0]+11,pageBox[1]+(wide?8:14));
   int[] learned=owned?PetPcCatalog.learned(choice,lv):new int[0];for(int i=0;i<Math.min(8,learned.length);i++){int[] b=learnedBox(l,i);if(skillCell==null||skillCell.getWidth()!=b[2]*c.s){Image original=c.combatRoomArt("bagpc-cell");if(original!=null)skillCell=NativeUi.fit(original,b[2]*c.s,b[3]*c.s,2*c.s);}c.img(skillCell,b[0],b[1]);drawSkillIcon(learned[i],b[0]+2,b[1]+2,b[2]-4,false);}
   for(int i=0;i<4;i++){int[] b=l.wheel(i);int id=owned?data.equipped[choice][i]:0;if(id!=0)drawSkillIcon(id,b[0]+1,b[1]+1,b[2]-2,true);else c.pcCenter(owned&&i<PetPcCatalog.slots(lv)?"+":"-",b[0]+7,b[1]+2);}
   if(focus==3){int[] b=l.button(3);c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
   if(focus>=6&&focus<=8){int[] b=gearBox(l,focus-6);c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
   drawTip();
  }finally{if(wide)c.wideLayout.direct=old;c.all();if(wide)c.wideLayout.control(0,0,320,180,0,0,320,180);}}
 Image skillIcon(int id,int side,boolean round){
  int idx=PetUiSkillIcons.index(id);if(idx<0)return null;
  if(skillIcons[idx]==null)skillIcons[idx]=c.combatRoomArt("petui-skill-"+PetUiSkillIcons.PIC[idx]);
  Image original=skillIcons[idx];if(original==null)return null;
  Image[] cache=round?roundSkills:squareSkills;
  if(cache[idx]==null||cache[idx].getWidth()!=side*c.s)cache[idx]=round?NativeUi.circle(original,side*c.s):original.getWidth()==side*c.s&&original.getHeight()==side*c.s?original:NativeUi.fit(original,side*c.s,side*c.s,0);
  return cache[idx];
 }
 void drawSkillIcon(int id,int x,int y,int side,boolean round){Image image=skillIcon(id,side,round);if(image!=null)c.img(image,x,y);else c.pcCenter("?",x+side/2,y+(side-10)/2);}
 void drawSmallSkill(int id,int x,int y){drawSkillIcon(id,x,y,14,false);}

 void drawOriginalPet(PcPetLayout l){
  anim.level(data.level(choice));long now=System.currentTimeMillis();if(animChoice!=choice){preview.clear();anim.clear();animChoice=choice;motionAt=-1;idleAt=now;}
  int action=0;long age=Math.max(0,now-idleAt);boolean loop=true;
  if(motionAt>=0&&now>=motionAt){long elapsed=now-motionAt;int duration=motion==1?1200:PetCombat.attackDuration(choice,data.level(choice));if(elapsed<duration){action=motion;age=elapsed;loop=motion==1;}else{motionAt=-1;anim.releaseAttack();}}
  int ax=l.x+59,ay=l.y(248);Graphics g=c.g;int x=g.getClipX(),y=g.getClipY(),w=g.getClipWidth(),h=g.getClipHeight();int clipTop=l.y(l.wide?129:107);g.clipRect(c.ox+(l.x+26)*c.s,c.oy+clipTop*c.s,66*c.s,(l.y(250)-clipTop)*c.s);
  try{boolean drawn=choice<4&&data.level(choice)<40&&!l.wide&&action<2&&preview.draw(c,choice,action,age,ax,ay);if(!drawn)drawn=anim.draw(c,choice,action,age,loop,ax,ay,false);if(!drawn)c.img(icons[choice],ax-10,ay-21);}finally{g.setClip(x,y,w,h);}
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
  else if(n==2){if(shop)inputQuantity("buy",goodsChoice,1000);else if(PetItems.food(goodsChoice))feedMenu(goodsChoice);else if(goodsChoice==3)c.pets.submit("star",choice,3,1);else c.pets.submit("gear",choice,goodsChoice,1);}
  else if(n==4){focus=5;}
  else if(n==3){if(data.owns(choice)){skills=true;skill=slot=0;preview.clear();anim.clear();}else c.message("Nhận nuôi trước");}
  
 }
 void inputQuantity(final String op,final int item,final int max){
  if(max<1){c.message("Không đủ vật phẩm");return;}
  final int pet=choice;
  c.typing.open(op.equals("buy")?"Số lượng mua":"Số thức ăn", "1",4,true,false,new InlineText.Done(){public void accept(String value){
   try{int q=Integer.parseInt(value);if(q<1||q>max){c.message("Số lượng: 1-"+max);return;}c.pets.submit(op,pet,item,q);}catch(NumberFormatException e){c.message("Số lượng không hợp lệ");}
  }});
 }
 void feedMenu(int item){if(!data.owns(choice)){c.message("Nhận nuôi trước");return;}if(data.items[item]<1){c.message("Không đủ thức ăn");return;}confirmOp="feed";confirmItem=item;c.popup.open("Cho Pet ăn","Chọn số lượng thức ăn",new String[]{"Dùng 1","Dùng hết","Đủ lên cấp","Nhập số lượng"},95);}
 void feedChoose(int option){int item=confirmItem;confirmOp=null;int max=Math.min(1000,data.items[item]);if(max<1)return;if(option==3){inputQuantity("feed",item,max);return;}int q=1;if(option==1)q=max;else if(option==2){int lv=data.level(choice);if(lv>=Math.min(PetPcCatalog.MAX_LEVEL,Progression.level(c.experience))){c.message("Pet đã đạt giới hạn cấp");return;}q=(PetPcCatalog.XP[lv]-data.gp[choice]+PetItems.EXP[item]-1)/PetItems.EXP[item];if(q>max){c.message("Không đủ thức ăn lên cấp");return;}q=Math.max(1,q);}c.pets.submit("feed",choice,item,q);}
 void ask(String op,int item,int q,int price){confirmOp=op;confirmItem=item;confirmQuantity=q;String text=op.equals("adopt")?"Nhận "+PetPcCatalog.NAMES[choice]:op.equals("buy")?"Mua "+PetItems.NAMES[item]+" x"+q:op.equals("feed")?"Cho "+PetPcCatalog.NAMES[choice]+" ăn x"+q:op.equals("star")?"Dùng Linh Lộ Đơn x"+q:"Mặc / tháo "+PetItems.NAMES[item];if(price>0)text+="\nChi phí: "+price+" tiền mua sắm";c.popup.open("Thú cưng",text,new String[]{"Hủy","Đồng ý"},95);}
 void confirm(){if(opened&&confirmOp!=null){String op=confirmOp;confirmOp=null;c.pets.submit(op,choice,confirmItem,confirmQuantity);}}
 void skillAct(){int[] a=PetPcCatalog.learned(choice,data.level(choice));if(a.length>0)c.pets.submit("skill",choice,slot,a[skill]);}
 void drawGoodsIcon(int id,int x,int y,int w,int h){if(goods[id]==null)goods[id]=c.combatRoomArt("petitem-"+id);if(goods[id]!=null){int oldX=c.g.getClipX(),oldY=c.g.getClipY(),oldW=c.g.getClipWidth(),oldH=c.g.getClipHeight();c.g.clipRect(c.ox+x*c.s,c.oy+y*c.s,w*c.s,h*c.s);if(w<22){int side=Math.min(w,h);if(miniGoods[id]==null||miniGoods[id].getWidth()!=side*c.s)miniGoods[id]=NativeUi.fit(goods[id],side*c.s,side*c.s,0);c.img(miniGoods[id],x+(w-side)/2,y+(h-side)/2);}else c.img(goods[id],x+(w-22)/2,y+(h-22)/2);c.g.setClip(oldX,oldY,oldW,oldH);}}
 static final int GOODS_SHIFT=18;
 int[] goodsBox(int i){int[] b=bag.box(i%25);b[0]+=GOODS_SHIFT;return b;}
 void changeGoodsPage(int delta){int pages=(PetItems.COUNT+24)/25;goodsChoice=((goodsChoice/25+delta+pages)%pages)*25;focus=5;clearTip();}
 void drawGoods(){
  boolean wide=bag.wideBag();String suffix=wide?"-wide":"";
  if(goodsCell==null)goodsCell=c.combatRoomArt("bagpc-cell"+suffix);if(goodsHeader==null)goodsHeader=c.combatRoomArt("bagpc-input"+suffix);
  c.img(goodsHeader,153+GOODS_SHIFT,wide?25:43);c.pcCenter(c.pcShort((shop?"Shop: ":"Túi: ")+PetItems.NAMES[goodsChoice],124),221+GOODS_SHIFT,wide?28:46);
  for(int cell=0;cell<25;cell++){int i=goodsChoice/25*25+cell;int[] b=goodsBox(cell);c.img(goodsCell,b[0],b[1]);if(i<PetItems.COUNT){drawGoodsIcon(i,b[0]+1,b[1]+1,b[2]-2,b[3]-2);bag.small360(shop?""+PetItems.PRICE[i]:GiftBag.quantity(data.items[i]),b[0]+b[2]/2,b[1]+b[3]-9,b[2]);if(i==goodsChoice)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}}
  if(goodsPrev==null)goodsPrev=NativeUi.fit(c.combatRoomArt("bagpc-prev"),14*c.s,10*c.s,0);if(goodsNext==null)goodsNext=NativeUi.fit(c.combatRoomArt("bagpc-next"),14*c.s,10*c.s,0);c.img(goodsPrev,171,wide?156:210);c.img(goodsNext,294,wide?156:210);
  c.pcCenter((shop?"Mua / ":"Dùng / ")+"OK "+(goodsChoice/25+1)+"/"+((PetItems.COUNT+24)/25),238,wide?158:212);
 }
 void key(int key,int dir,boolean ok){
  if(key==-7||key=='b'||key=='B'){clearTip();back();return;}
  if(!skills&&allowed()&&key==-6){PcPetLayout l=new PcPetLayout(bag.wideBag());if(tipKind>=0)clearTip();else if(focus==5)tip(1,goodsChoice,goodsBox(goodsChoice));else if(focus>=6&&focus<=8)tip(2,data.gear[focus-6],gearBox(l,focus-6));else tip(0,choice,l.cell(choice%4));return;}
  if(!skills&&allowed()&&ok){PcPetLayout l=new PcPetLayout(bag.wideBag());if(focus==5){if(tipKind==1&&tipIndex==goodsChoice){clearTip();act(2);}else tip(1,goodsChoice,goodsBox(goodsChoice));return;}if(focus==0){if(tipKind==0&&tipIndex==choice){clearTip();act(1);}else tip(0,choice,l.cell(choice%4));return;}if(focus>=6&&focus<=8){int i=focus-6,id=data.gear[i];if(tipKind==2&&tipIndex==id&&id>=0){clearTip();c.pets.submit("gear",choice,id,1);}else tip(2,id,gearBox(l,i));return;}}
  clearTip();
  if(!skills&&allowed()&&focus>=6&&focus<=8){PcPetLayout l=new PcPetLayout(bag.wideBag());if(dir==1||dir==2){focus=0;tip(0,choice,l.cell(choice%4));return;}if(dir==4)focus=Math.max(6,focus-1);if(dir==8)focus=Math.min(8,focus+1);tip(2,data.gear[focus-6],gearBox(l,focus-6));return;}
  if(!skills&&allowed()&&focus==0&&dir==4){focus=6;PcPetLayout l=new PcPetLayout(bag.wideBag());tip(2,data.gear[0],gearBox(l,0));return;}

  if(key==-7||key=='b'||key=='B'){back();return;}if(!skills&&(key=='l'||key=='L')){bag.petTab(1);return;}
  if(!allowed()){if(ok)c.pets.refresh();return;}
  if(!skills&&key=='0'){quantity=quantity==1?10:quantity==10?100:1;return;}
  if(!skills&&focus==5){if(dir==1){if(goodsChoice%5==0){focus=2;return;}goodsChoice--;}if(dir==2)goodsChoice=Math.min(PetItems.COUNT-1,goodsChoice+1);if(dir==4)goodsChoice=Math.max(0,goodsChoice-5);if(dir==8)goodsChoice=Math.min(PetItems.COUNT-1,goodsChoice+5);if(ok)tip(1,goodsChoice,goodsBox(goodsChoice));return;}
  if(skills){int n=PetPcCatalog.learned(choice,data.level(choice)).length;if(n==0){if(ok)back();return;}if(dir==4)skill=Math.max(0,skill-1);if(dir==8)skill=Math.min(n-1,skill+1);if(dir==1)slot=(slot+PetPcCatalog.slots(data.level(choice))-1)%PetPcCatalog.slots(data.level(choice));if(dir==2)slot=(slot+1)%PetPcCatalog.slots(data.level(choice));if(ok)skillAct();return;}
  if(focus==0){if(key=='0'&&!ok){animChoice=choice;motion=1;motionAt=System.currentTimeMillis();return;}if(dir==1||dir==4)choice=(choice+PetPcCatalog.COUNT-1)%PetPcCatalog.COUNT;if(dir==2)choice=(choice+1)%PetPcCatalog.COUNT;if(dir==8||ok)focus=1;}
  else{if(dir==1)focus=focus==1?0:focus-1;if(dir==2)focus=focus>=3?5:focus+1;if(dir==4||dir==8)focus=0;if(ok)act(focus);}
 }
 void pointer(int x,int y){int previousTip=tipKind,previousIndex=tipIndex;clearTip();int t=top(),h=height(),by=footer();
  
  if(BagScreen.contains(bag.box(38),x,y)){if(skills)back();else bag.leave();return;}
  if(!allowed()){if(y>=by)back();return;}
  if(skills){if(y>=by&&y<by+19){if(x<103)slot=(slot+1)%PetPcCatalog.slots(data.level(choice));else if(x<196)skillAct();else if(x<288)back();}else if(x>=14&&x<139&&y>=t+17&&y<t+89){int n=PetPcCatalog.learned(choice,data.level(choice)).length,start=Math.min(Math.max(0,n-4),Math.max(0,skill-1));skill=Math.min(n-1,start+(y-t-17)/18);}return;}
  int pageY=bag.wideBag()?153:207;if(y>=pageY&&y<pageY+17){if(x>=171&&x<188){changeGoodsPage(-1);return;}if(x>=292&&x<310){changeGoodsPage(1);return;}}
  for(int cell=0;cell<25;cell++){int i=goodsChoice/25*25+cell;if(i>=PetItems.COUNT)break;int[] b=goodsBox(cell);if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3]){if(goodsChoice==i&&focus==5&&previousTip==1&&previousIndex==i)act(2);else tip(1,i,b);goodsChoice=i;focus=5;return;}}
  if(x>=150+GOODS_SHIFT&&y>=(bag.wideBag()?153:207)){quantity=quantity==1?10:quantity==10?100:1;return;}
  PcPetLayout l=new PcPetLayout(bag.wideBag());for(int i=0;i<4;i++)if(l.hit(l.cell(i),x,y)){int pet=choice/4*4+i;if(pet<PetPcCatalog.COUNT){choice=pet;focus=0;tip(0,pet,l.cell(i));}return;}if(l.hit(l.cell(4),x,y)){choice=((choice/4+1)*4)%PetPcCatalog.COUNT;focus=0;return;}
  for(int i=0;i<3;i++)if(l.hit(gearBox(l,i),x,y)){focus=6+i;int id=data.gear[i];if(id>=0&&previousTip==2&&previousIndex==id)c.pets.submit("gear",choice,id,1);else tip(2,id,gearBox(l,i));return;}
  int[] learned=data.owns(choice)?PetPcCatalog.learned(choice,data.level(choice)):new int[0];for(int i=0;i<Math.min(8,learned.length);i++)if(l.hit(learnedBox(l,i),x,y)){tip(3,learned[i],learnedBox(l,i));return;}
  
  for(int n=1;n<=3;n++){int[] b=l.button(n);if(l.hit(b,x,y)){focus=n;act(n);return;}}
  for(int i=0;i<4;i++)if(l.hit(l.wheel(i),x,y)&&data.owns(choice)){skills=true;skill=0;slot=Math.min(i,PetPcCatalog.slots(data.level(choice))-1);preview.clear();anim.clear();return;}
  if(x>=l.x+26&&x<l.x+92&&y>=l.y(129)&&y<l.y(250)){animChoice=choice;motion=2;motionAt=System.currentTimeMillis();c.presentation.cue(PetFullSounds.event(choice,data.level(choice)));return;}

 }
}
