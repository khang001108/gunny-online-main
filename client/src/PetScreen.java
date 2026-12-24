import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
/** Mobile pet bag composed of original PC components; keyboard and pointer share bounds. */
final class PetScreen {
 final BagScreen bag;final PhoneCanvas c;final PetLocal local=new PetLocal();PetState data=local;
 final PetAnimation anim=new PetAnimation();final PetPreviewArt preview=new PetPreviewArt();
 long motionAt=-1,idleAt;int motion,animChoice=-1;
 Image skillCell;final Image[] squareSkills=new Image[PetUiSkillIcons.PIC.length],roundSkills=new Image[PetUiSkillIcons.PIC.length];
 final Image[] receiveIcons=new Image[PetPcCatalog.COUNT],icons=new Image[PetPcCatalog.COUNT],skillIcons=new Image[PetUiSkillIcons.PIC.length],goods=new Image[PetItems.COUNT+PetPcCatalog.COUNT],miniGoods=new Image[PetItems.COUNT+PetPcCatalog.COUNT];Image goodsCell,goodsHeader,gearCell,goodsPrev,goodsNext,rightPanel,rightPanelSource;boolean shop;int goodsChoice,quantity=1;String confirmOp;int confirmItem,confirmQuantity;Image star,petNext,petPrev,heartFill,wheelArt;final Image[] pcArt=new Image[12];boolean pcWide;boolean opened,skills;int choice,focus,skill,slot;String note="";
 Image movingGoods;int moveItem=-1,moveSlot=-1,movePet=-1,moveX,moveY,moveToX,moveToY,moveFromSize,moveToSize;boolean moveRemove;long moveAt;
 String moveToken="";boolean moveOnline;
 int tipKind=-1,tipIndex;int[] tipBox;long tipAt;
 void clearTip(){tipKind=-1;tipBox=null;}
 void tip(int kind,int index,int[] box){tipKind=kind;tipIndex=index;tipBox=box;tipAt=System.currentTimeMillis();}
 int[] gearBox(PcPetLayout l,int i){int side=l.wide?15:19;return new int[]{l.x+7,l.y(116)+i*(side+(l.wide?1:2)),side,side};}
 int[] heartBox(PcPetLayout l,int i){int base=l.wide?140:138;return new int[]{l.x+(26+i*11)*l.w/base,l.y+(l.wide?85:107),10*l.w/base,l.wide?9:11};}
 int[] learnedBox(PcPetLayout l,int i){int side=l.wide?16:20;return new int[]{l.x+5+(i%4)*(side+2),l.y(342)+(i/4)*(side+2),side,side};}
 static String hungerPercent(int value){return ""+(value/100)+(value%100==0?"":"."+(value%100/10));}
 void drawTip(){
  if(tipKind<0||tipBox==null||System.currentTimeMillis()-tipAt<0)return;
  int i=tipIndex;String name,cat,d;
  if(tipKind==0){name=PetPcCatalog.NAMES[i];cat="Thú cưng";d=data.owns(i)?"Lv "+data.level(i)+" | "+data.stars[i]+" sao\nHP: "+data.stat(i,0)+"\nCông: "+data.stat(i,1)+" | Thủ: "+data.stat(i,2)+"\nNhanh: "+data.stat(i,3)+" | May: "+data.stat(i,4):"Chưa nhận nuôi. Yêu cầu nhân vật Lv25.";}
  else if(tipKind==2&&i<0){name="Ô trang bị";cat="Trang bị Pet";d="Chưa có trang bị.";}
  else if(tipKind==3){int k=PetPcCatalog.index(i);if(k<0)return;name=PetPcCatalog.SKILL_NAME[k];cat="Kỹ năng Pet";d=(PetPcCatalog.active(i)?"Chủ động":"Bị động")+"\nMP: "+PetPcCatalog.MP[k]+" | CD: "+PetPcCatalog.COOLDOWN[k]+"\n"+PetPcCatalog.DESCRIPTION[k];}
  else if(i>=PetItems.COUNT){int pet=i-PetItems.COUNT;name="Mảnh "+PetPcCatalog.NAMES[pet];cat="Mảnh mở pet";d="Ghép đủ 10 mảnh để mở pet.\nCó: "+data.fragments[pet]+"/10\n"+(shop?"Giá: 125 tiền/mảnh":"Bấm lần 2 để ghép pet.");}
  else {if(i<0||i>=PetItems.COUNT)return;name=PetItems.NAMES[i];cat=PetItems.food(i)?"Thức ăn Pet":i==3?"Tăng sao Pet":"Trang bị Pet";if(PetItems.food(i))d="EXP: +"+PetItems.EXP[i]+"\nĐộ vui vẻ: +"+hungerPercent(PetItems.HUNGER[i])+"%";else if(i==PetItems.DEW)d=starDescription();else {int[] a=PetItems.STATS[i];d="Yêu cầu Lv "+PetItems.LEVEL[i]+"\nCông: +"+a[0]+" | Thủ: +"+a[1]+"\nNhanh: +"+a[2]+" | May: +"+a[3];}d+="\n"+(tipKind==2?"Đang trang bị":shop?"Giá: "+PetItems.PRICE[i]:"Có: "+data.items[i]);}
  c.tooltip.goods(name,cat,d,tipBox);
 }
 PetScreen(BagScreen b){bag=b;c=b.c;}
 void open(){cancelMove();clearTip();preview.clear();anim.clear();motionAt=-1;idleAt=System.currentTimeMillis();animChoice=-1;opened=true;skills=false;focus=0;skill=slot=0;note="";shop=false;goodsChoice=0;data=c.pets.state();if(c.onlineAccount())c.pets.refresh();else if(!local.load())note="Không đọc được dữ liệu Pet";}
 void release(){cancelMove();PetPackedData.release();clearTip();preview.clear();anim.clear();motionAt=-1;animChoice=-1;skillCell=null;for(int i=0;i<squareSkills.length;i++)squareSkills[i]=roundSkills[i]=null;opened=skills=false;star=petNext=petPrev=heartFill=wheelArt=null;for(int i=0;i<pcArt.length;i++)pcArt[i]=null;for(int i=0;i<icons.length;i++){icons[i]=null;receiveIcons[i]=null;}for(int i=0;i<skillIcons.length;i++)skillIcons[i]=null;for(int i=0;i<goods.length;i++){goods[i]=miniGoods[i]=null;}goodsCell=goodsHeader=gearCell=goodsPrev=goodsNext=rightPanel=rightPanelSource=null;shop=false;}
 boolean allowed(){return c.pets.ready();}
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
  if(pcWide!=wide){for(int i=0;i<pcArt.length;i++)pcArt[i]=null;pcWide=wide;heartFill=wheelArt=gearCell=null;}
  String[] keys={"panel-clear","cell","equip0","equip1","equip2","lock","heart","star","btn","skill","exp"};
  for(int i=0;i<keys.length;i++)if(pcArt[i]==null)pcArt[i]=c.combatRoomArt("pcpet-"+keys[i]+(wide?"-wide":""));
  for(int i=choice/4*4;i<Math.min(choice/4*4+4,PetPcCatalog.COUNT);i++)if(icons[i]==null)icons[i]=c.combatRoomArt("pcpet-icon-"+i);
 }
 void pcButton(String label,int[] b,boolean selected){c.img(pcArt[8],b[0],b[1]);c.pcCenter(c.pcShort(label,b[2]-3),b[0]+b[2]/2,b[1]+1);if(selected)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
 void draw(){boolean wide=bag.wideBag(),old=wide&&c.wideLayout.direct;
  data=c.pets.state();bag.drawPetFrame();if(wide)c.wideLayout.direct=true;try{
   PcPetLayout l=new PcPetLayout(wide);int t=top(),h=height();c.clip(0,0,320,h);pcLoad(wide);
   skills=false;
   if(pcArt[0]==null){c.pcCenter("Thiếu asset Pet",77,l.y+35);return;}
   if(pcArt[11]==null)pcArt[11]=NativeUi.fit(pcArt[0],l.w*c.s,pcArt[0].getHeight(),0);
   c.img(pcArt[11],l.x,l.y);
   int[] wheel=l.wheelPanel();if(wheelArt==null){Image original=c.combatRoomArt("pcpet-wheel-original");if(original!=null)wheelArt=NativeUi.fit(original,wheel[2]*c.s,wheel[3]*c.s,0);}c.img(wheelArt,wheel[0],wheel[1]);
   if(!allowed()){c.pcCenter(Progression.level(c.experience)<25?"Yêu cầu Lv25":"Đang tải Pet...",l.x+l.w/2,l.y(160));return;}
   drawGoods();
   boolean owned=data.owns(choice);int lv=data.level(choice);
   for(int i=0;i<4;i++){int[] b=l.cell(i);c.img(pcArt[1],b[0],b[1]);int pet=choice/4*4+i;if(i<4&&pet<PetPcCatalog.COUNT){c.img(icons[pet],b[0]+1,b[1]+1);if(!data.owns(pet))c.pcCenter("+",b[0]+12,b[1]+(wide?10:16));if(data.active==pet)c.pcText("*",b[0]+2,b[1]+1);if(pet==choice)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}}
   String name=PetPcCatalog.NAMES[choice];c.pcText(c.pcShort(name,89),l.x+3,l.y(77));
   for(int i=0;i<3;i++){int[] b=gearBox(l,i);if(gearCell==null&&goodsCell!=null)gearCell=NativeUi.fit(goodsCell,b[2]*c.s,b[3]*c.s,2*c.s);c.img(gearCell,b[0],b[1]);if(data.gear[i]>=0&&!(movingGoods!=null&&!moveRemove&&moveSlot==i))drawGoodsIcon(data.gear[i],b[0]+1,b[1]+1,b[2]-2,b[3]-2);else c.pcCenter(i==0?"VK":i==1?"Nón":"Áo",b[0]+b[2]/2,b[1]+(b[3]-10)/2);}
   for(int i=0;i<(owned?data.stars[choice]:1);i++)c.img(pcArt[7],l.x+42+i*9,l.y(115));
   drawOriginalPet(l);
   // Original PC growth and equipped item properties, with happiness penalty.
   String[] props={"HP","Công","Thủ","Nhanh","May"};for(int i=0;i<5;i++){int yy=l.y(113+i*29);c.pcText(props[i],l.x+l.w*266/438+3,yy);String value=""+(owned?data.stat(choice,i):PetState.growthStat(choice,i,1,1));c.pcText(value,l.x+l.w-2-c.pcWidth(value),yy);}
   if(owned)pcButton(data.active==choice?"Thu":"Chọn",l.button(1),focus==1);else{int[] receive=l.button(1);pcButton("",receive,focus==1);Image receiveIcon=icons[choice];if(receiveIcon!=null){if(receiveIcons[choice]==null)receiveIcons[choice]=NativeUi.fit(receiveIcon,11*c.s,11*c.s,0);Image small=receiveIcons[choice];c.img(small,receive[0]+2,receive[1]+1);}c.pcText(data.fragments[choice]+"/10",receive[0]+15,receive[1]+2);}


   
   int hearts=owned?(data.hunger[choice]*3+9999)/10000:0;for(int i=0;i<hearts;i++){int[] b=heartBox(l,i);if(heartFill==null)heartFill=NativeUi.fit(pcArt[6],b[2]*c.s,b[3]*c.s,0);c.img(heartFill,b[0],b[1]);}
   c.pcText(""+lv,l.x(49),l.y(263));
   int cur=owned?data.gp[choice]:0,lo=PetPcCatalog.XP[lv-1],hi=lv<50?PetPcCatalog.XP[lv]:lo;int fill=lv==50?63:owned?Math.min(63,Math.max(0,(int)((long)(cur-lo)*63/Math.max(1,hi-lo)))):0;
   if(fill>0&&pcArt[10]!=null)c.part(pcArt[10],0,0,fill,wide?3:4,l.x(52),l.y(288),false);
   if(petNext==null)petNext=NativeUi.fit(c.combatRoomArt("bagpc-next"),20*c.s,(wide?12:15)*c.s,0);if(petPrev==null)petPrev=NativeUi.fit(c.combatRoomArt("bagpc-prev"),20*c.s,(wide?12:15)*c.s,0);int[] prevPet=l.petArrow(false),nextPet=l.petArrow(true);c.img(petPrev,prevPet[0],prevPet[1]+(prevPet[3]-(wide?12:15))/2);c.img(petNext,nextPet[0],nextPet[1]+(nextPet[3]-(wide?12:15))/2);
   int[] learned=owned?PetPcCatalog.learned(choice,lv):new int[0];for(int i=0;i<Math.min(8,learned.length);i++){int[] b=learnedBox(l,i);if(skillCell==null||skillCell.getWidth()!=b[2]*c.s){Image original=c.combatRoomArt("bagpc-cell");if(original!=null)skillCell=NativeUi.fit(original,b[2]*c.s,b[3]*c.s,2*c.s);}c.img(skillCell,b[0],b[1]);drawSkillIcon(learned[i],b[0]+2,b[1]+2,b[2]-4,false);}
   for(int i=0;i<4;i++){int[] b=l.wheel(i);int id=owned?data.equipped[choice][i]:0;if(id!=0)drawSkillIcon(id,b[0]+1,b[1]+1,b[2]-2,true);else c.pcCenter(owned&&i<PetPcCatalog.slots(lv)?"+":"-",b[0]+b[2]/2,b[1]+(b[3]-10)/2);}
   if(focus==0){int[] b=l.cell(choice%4);c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
   if(focus==9&&learned.length>0){int[] b=learnedBox(l,Math.min(skill,Math.min(8,learned.length)-1));c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
   if(focus==10){int[] b=l.wheel(slot);c.g.setColor(0xffdc76);c.g.drawArc(c.ox+b[0]*c.s,c.oy+b[1]*c.s,b[2]*c.s-1,b[3]*c.s-1,0,360);}
   drawMove();
   if(focus>=6&&focus<=8){int[] b=gearBox(l,focus-6);c.drawItemSelection(b[0],b[1],b[2],b[3],false);}
   drawTip();
  }finally{if(wide)c.wideLayout.direct=old;c.all();if(wide)c.wideLayout.control(0,0,320,180,0,0,320,180);}}
 Image skillIcon(int id,int side,boolean round){
  int idx=PetUiSkillIcons.index(id);if(idx<0)return null;
  if(skillIcons[idx]==null)skillIcons[idx]=c.combatRoomArt("petui-skill-"+PetUiSkillIcons.PIC[idx]);
  Image original=skillIcons[idx];if(original==null)return null;
  Image[] cache=round?roundSkills:squareSkills;
  if(cache[idx]==null||cache[idx].getWidth()!=side*c.s)cache[idx]=round?NativeUi.circle(Image.createImage(original,2*c.s,2*c.s,original.getWidth()-4*c.s,original.getHeight()-4*c.s,0),side*c.s):original.getWidth()==side*c.s&&original.getHeight()==side*c.s?original:NativeUi.fit(original,side*c.s,side*c.s,0);
  return cache[idx];
 }
 void drawSkillIcon(int id,int x,int y,int side,boolean round){Image image=skillIcon(id,side,round);if(image!=null)c.img(image,x,y);else c.pcCenter("?",x+side/2,y+(side-10)/2);}
 void drawSmallSkill(int id,int x,int y){drawSkillIcon(id,x,y,14,false);}

 void drawOriginalPet(PcPetLayout l){
  anim.level(data.level(choice));long now=System.currentTimeMillis();if(animChoice!=choice){preview.clear();anim.clear();animChoice=choice;motionAt=-1;idleAt=now;}
  int action=0;long age=Math.max(0,now-idleAt);boolean loop=true;
  if(motionAt>=0&&now>=motionAt){long elapsed=now-motionAt;int duration=motion==1?1200:PetCombat.attackDuration(choice,data.level(choice));if(elapsed<duration){action=motion;age=elapsed;loop=motion==1;}else{motionAt=-1;anim.releaseAttack();}}
  int ax=l.x+64,ay=l.y(248);Graphics g=c.g;int x=g.getClipX(),y=g.getClipY(),w=g.getClipWidth(),h=g.getClipHeight();int clipTop=l.y(l.wide?129:107);g.clipRect(c.ox+(l.x+26)*c.s,c.oy+clipTop*c.s,74*c.s,(l.y(250)-clipTop)*c.s);
  try{boolean drawn=choice<4&&data.level(choice)<40&&!l.wide&&action<2&&preview.draw(c,choice,action,age,ax,ay);if(!drawn)drawn=anim.draw(c,choice,action,age,loop,ax,ay,false);if(!drawn)c.img(icons[choice],ax-10,ay-21);}finally{g.setClip(x,y,w,h);}
 }
 void back(){clearTip();bag.leave();}
 void act(int n){
  if(!allowed()){if(c.onlineAccount())c.pets.refresh();else c.popup.notice("Thú cưng","Yêu cầu nhân vật cấp 25.");return;}
  if(n==1){if(data.owns(choice))c.pets.submit("toggle",choice,0,1);else ask("adopt",0,1,0);}
  else if(n==2){if(goodsChoice<0)return;if(shop)inputQuantity(goodsChoice>=PetItems.COUNT?"fragmentbuy":"buy",goodsChoice,1000);else if(goodsChoice>=PetItems.COUNT){choice=goodsChoice-PetItems.COUNT;ask("adopt",0,1,0);}else if(PetItems.food(goodsChoice))feedMenu(goodsChoice);else if(goodsChoice==PetItems.DEW)starMenu();else equipGoods(goodsChoice,false);}
  else if(n==4){shop=!shop;focus=5;goodsChoice=0;clearTip();}
  else if(n==3){focus=9;skill=slot=0;}
  
 }
 String starDescription(){
  String text="Mỗi viên: +10 điểm nâng sao.\n1→2: 480 | 2→3: 2.000 | 3→4: 20.000.";
  if(data.owns(choice))text+="\nPet: "+data.stars[choice]+" sao | "+data.starExp[choice]+"/"+data.starCap(choice);
  return text+"\nBấm lần 2 để nhập số lượng.";
 }
 void starMenu(){
  if(!data.owns(choice)){c.message("Nhận nuôi Pet trước");return;}
  if(data.stars[choice]>=4){c.message("Pet này không dùng công thức nâng lên 4 sao.");return;}
  int max=Math.min(1000,Math.min(data.items[PetItems.DEW],(data.starCap(choice)-data.starExp[choice]+9)/10));
  if(max<1){c.message("Cần Linh Lộ Đơn");return;}
  inputQuantity("star",PetItems.DEW,max);
 }
 void inputQuantity(final String op,final int item,final int max){
  if(max<1){c.message("Không đủ vật phẩm");return;}
  final int pet=op.equals("fragmentbuy")?item-PetItems.COUNT:choice;
  c.quests.gifts.quantityPicker.openCustom(op.equals("buy")||op.equals("fragmentbuy")?"Số lượng mua":op.equals("star")?"Linh Lộ: "+data.starExp[choice]+"/"+data.starCap(choice):"Số thức ăn",max,new InlineText.Done(){public void accept(String value){
   try{int q=Integer.parseInt(value);if(q<1||q>max){c.message("Số lượng: 1-"+max);return;}c.pets.submit(op,pet,item,q);}catch(NumberFormatException e){c.message("Số lượng không hợp lệ");}
  }});
 }
 void feedMenu(int item){if(!data.owns(choice)){c.message("Nhận nuôi trước");return;}if(data.items[item]<1){c.message("Không đủ thức ăn");return;}confirmOp="feed";confirmItem=item;c.popup.open("Cho Pet ăn","Chọn số lượng thức ăn",new String[]{"Dùng 1","Dùng hết","Đủ lên cấp","Nhập số lượng"},95);}
 void feedChoose(int option){int item=confirmItem;confirmOp=null;int max=Math.min(1000,data.items[item]);if(max<1)return;if(option==3){inputQuantity("feed",item,max);return;}int q=1;if(option==1)q=max;else if(option==2){int lv=data.level(choice);if(lv>=Math.min(PetPcCatalog.MAX_LEVEL,Progression.level(c.experience))){c.message("Pet đã đạt giới hạn cấp");return;}q=(PetPcCatalog.XP[lv]-data.gp[choice]+PetItems.EXP[item]-1)/PetItems.EXP[item];if(q>max){c.message("Không đủ thức ăn lên cấp");return;}q=Math.max(1,q);}c.pets.submit("feed",choice,item,q);}
 void ask(String op,int item,int q,int price){confirmOp=op;confirmItem=item;confirmQuantity=q;String text=op.equals("adopt")?"Ghép 10 mảnh "+PetPcCatalog.NAMES[choice]+"\nĐang có "+data.fragments[choice]+"/10":op.equals("buy")?"Mua "+PetItems.NAMES[item]+" x"+q:op.equals("feed")?"Cho "+PetPcCatalog.NAMES[choice]+" ăn x"+q:op.equals("star")?"Dùng Linh Lộ Đơn x"+q:"Mặc / tháo "+PetItems.NAMES[item];if(price>0)text+="\nChi phí: "+price+" tiền mua sắm";c.popup.open("Thú cưng",text,new String[]{"Hủy","Đồng ý"},95);if(op.equals("adopt"))c.popup.itemPortrait=fragmentIcon(choice);}
 void confirm(){if(confirmOp!=null&&(opened||c.mode==8)){String op=confirmOp;confirmOp=null;c.pets.submit(op,choice,confirmItem,confirmQuantity);}}
 void skillAct(){int[] a=PetPcCatalog.learned(choice,data.level(choice));if(a.length>0)c.pets.submit("skill",choice,slot,a[skill]);}
 Image fragmentIcon(int species){int id=PetItems.COUNT+species;if(goods[id]==null)goods[id]=c.combatRoomArt("petfragment-"+species);return goods[id];}
 void drawGoodsIcon(int id,int x,int y,int w,int h){if(goods[id]==null)goods[id]=c.combatRoomArt(id>=PetItems.COUNT?"petfragment-"+(id-PetItems.COUNT):"petitem-"+id);if(goods[id]!=null){int oldX=c.g.getClipX(),oldY=c.g.getClipY(),oldW=c.g.getClipWidth(),oldH=c.g.getClipHeight();c.g.clipRect(c.ox+x*c.s,c.oy+y*c.s,w*c.s,h*c.s);if(w<22){int side=Math.min(w,h);if(miniGoods[id]==null||miniGoods[id].getWidth()!=side*c.s)miniGoods[id]=NativeUi.fit(goods[id],side*c.s,side*c.s,0);c.img(miniGoods[id],x+(w-side)/2,y+(h-side)/2);}else c.img(goods[id],x+(w-22)/2,y+(h-22)/2);c.g.setClip(oldX,oldY,oldW,oldH);}}
 static final int GOODS_SHIFT=36;
 int goodsLeft(){PcPetLayout l=new PcPetLayout(bag.wideBag());return l.x+l.w+1;}
 int[] goodsBox(int i){boolean wide=bag.wideBag();int left=goodsLeft()+4,side=wide?22:23;return new int[]{left+(i%5)*(307-left-side)/4,(wide?38:64)+(i%25/5)*(wide?23:28),side,wide?22:27};}
 void drawGoodsPanel(Image raw,boolean wide){
  int sourceY=wide?21:30,height=wide?133:169,width=310-goodsLeft();
  if(rightPanel==null||rightPanelSource!=raw){Image inset=Image.createImage(raw,145*c.s,sourceY*c.s,144*c.s,(wide?137:160)*c.s,0);rightPanel=NativeUi.fit(inset,width*c.s,height*c.s,4*c.s);rightPanelSource=raw;}
  c.img(rightPanel,goodsLeft(),wide?23:38);
 }
 int stock(int id){return id>=PetItems.COUNT?data.fragments[id-PetItems.COUNT]:data.items[id];}
 String goodsName(int id){return id>=PetItems.COUNT?"Mảnh "+PetPcCatalog.NAMES[id-PetItems.COUNT]:PetItems.NAMES[id];}
 int goodsCount(){if(shop)return PetItems.COUNT;int n=0;for(int i=0;i<PetItems.COUNT;i++)if(stock(i)>0)n++;return n;}
 int goodsId(int index){if(shop)return index>=0&&index<PetItems.COUNT?index:-1;for(int i=0;i<PetItems.COUNT;i++)if(stock(i)>0&&index--==0)return i;return -1;}
 int goodsIndex(int id){for(int i=0,n=goodsCount();i<n;i++)if(goodsId(i)==id)return i;return -1;}
 int goodsPosition(){int i=goodsIndex(goodsChoice);if(i<0){goodsChoice=goodsId(0);return 0;}return i;}
 int[] itemBox(int id){int pos=goodsIndex(id);return goodsBox(pos<0?0:pos%25);}
 void cancelMove(){movingGoods=null;moveItem=moveSlot=movePet=-1;moveAt=0;}
 void equipGoods(int id,boolean remove){
  if(id<4||id>=PetItems.COUNT)return;if(moveItem>=0)return;
  PcPetLayout l=new PcPetLayout(bag.wideBag());moveSlot=PetItems.SLOT[id];if(moveSlot<0)return;
  int[] b=remove?gearBox(l,moveSlot):itemBox(id);moveFromSize=Math.min(b[2],b[3])-2;moveX=b[0]+(b[2]-moveFromSize)/2;moveY=b[1]+(b[3]-moveFromSize)/2;moveItem=id;movePet=choice;moveRemove=remove;moveOnline=c.onlineAccount();moveToken=c.net.token;
  c.pets.submit("gear",choice,id,1);
 }
 void finishMove(){
  if(moveItem<0)return;data=c.pets.state();if(!opened||choice!=movePet||moveOnline!=c.onlineAccount()||!moveToken.equals(c.net.token)){cancelMove();return;}
  if((!moveRemove&&data.gear[moveSlot]!=moveItem)||(moveRemove&&data.gear[moveSlot]==moveItem)){cancelMove();return;}
  int[] b;if(moveRemove){goodsChoice=moveItem;focus=5;b=itemBox(moveItem);}else{focus=6+moveSlot;b=gearBox(new PcPetLayout(bag.wideBag()),moveSlot);}
  if(goods[moveItem]==null)goods[moveItem]=c.combatRoomArt("petitem-"+moveItem);
  movingGoods=goods[moveItem];moveToSize=Math.min(b[2],b[3])-2;moveToX=b[0]+(b[2]-moveToSize)/2;moveToY=b[1]+(b[3]-moveToSize)/2;moveAt=System.currentTimeMillis();if(movingGoods==null)cancelMove();clearTip();
 }
 void drawMove(){if(movingGoods==null)return;long age=System.currentTimeMillis()-moveAt;if(age>=320){cancelMove();return;}int x=moveX+(int)((moveToX-moveX)*age/320),y=moveY+(int)((moveToY-moveY)*age/320);int size=moveFromSize+(int)((moveToSize-moveFromSize)*age/320);drawGoodsIcon(moveItem,x,y,size,size);}
 void changeGoodsPage(int delta){int pages=Math.max(1,(goodsCount()+24)/25),page=goodsPosition()/25;goodsChoice=goodsId(((page+delta+pages)%pages)*25);focus=5;clearTip();}
 void drawGoods(){
  boolean wide=bag.wideBag();String suffix=wide?"-wide":"";
  if(goodsCell==null){int[] b=goodsBox(0);goodsCell=NativeUi.fit(c.combatRoomArt("bagpc-cell"+suffix),b[2]*c.s,b[3]*c.s,2*c.s);}if(goodsHeader==null){Image original=c.combatRoomArt("bagpc-input"+suffix);goodsHeader=NativeUi.fit(original,(302-goodsLeft())*c.s,original.getHeight(),3*c.s);}
  int position=goodsPosition(),count=goodsCount();
  c.img(goodsHeader,goodsLeft()+4,wide?25:43);c.pcCenter(c.pcShort((shop?"Shop: ":"Túi: ")+(goodsChoice<0?"Trống":goodsName(goodsChoice)),298-goodsLeft()),(goodsLeft()+310)/2,wide?28:46);
  for(int cell=0;cell<25;cell++){int i=goodsId(position/25*25+cell);int[] b=goodsBox(cell);c.img(goodsCell,b[0],b[1]);if(i>=0){if(!(movingGoods!=null&&moveRemove&&moveItem==i))drawGoodsIcon(i,b[0]+1,b[1]+1,b[2]-2,b[3]-2);bag.small360(shop?""+(i>=PetItems.COUNT?125:PetItems.PRICE[i]):GiftBag.quantity(stock(i)),b[0]+b[2]/2,b[1]+b[3]-9,b[2]);if(i==goodsChoice&&focus==5)c.drawItemSelection(b[0],b[1],b[2],b[3],false);}}
  if(goodsPrev==null)goodsPrev=NativeUi.fit(c.combatRoomArt("bagpc-prev"),20*c.s,(wide?12:15)*c.s,0);if(goodsNext==null)goodsNext=NativeUi.fit(c.combatRoomArt("bagpc-next"),20*c.s,(wide?12:15)*c.s,0);c.img(goodsPrev,goodsLeft()+4,wide?156:210);c.img(goodsNext,288,wide?156:210);
  c.pcCenter("(space) "+(position/25+1)+"/"+Math.max(1,(count+24)/25),(goodsLeft()+310)/2,wide?158:212);
 }
 int[] learned(){return data.owns(choice)?PetPcCatalog.learned(choice,data.level(choice)):new int[0];}
 void focusTip(){PcPetLayout l=new PcPetLayout(bag.wideBag());if(focus==5){if(goodsChoice>=0)tip(1,goodsChoice,itemBox(goodsChoice));}else if(focus>=6&&focus<=8)tip(2,data.gear[focus-6],gearBox(l,focus-6));else if(focus==9){int[] a=learned();if(a.length>0){skill=Math.max(0,Math.min(skill,Math.min(8,a.length)-1));tip(3,a[skill],learnedBox(l,skill));}}else if(focus==10){int id=data.equipped[choice][slot];if(id!=0)tip(3,id,l.wheel(slot));}else tip(0,choice,l.cell(choice%4));}
 void learnedActivate(){int[] a=learned();if(a.length==0)return;skill=Math.min(skill,Math.min(8,a.length)-1);int id=a[skill];if(tipKind==3&&tipIndex==id){clearTip();int max=PetPcCatalog.slots(data.level(choice)),target=-1;for(int i=0;i<max;i++)if(data.equipped[choice][i]==id){target=i;break;}if(target<0)for(int i=0;i<max;i++)if(data.equipped[choice][i]==0){target=i;break;}if(target<0)target=Math.min(slot,max-1);slot=target;c.pets.submit("skill",choice,target,id);}else tip(3,id,learnedBox(new PcPetLayout(bag.wideBag()),skill));}
 void activate(){
  if(focus==0){focus=5;clearTip();goodsPosition();return;}
  if(focus==1){clearTip();act(1);return;}
  if(focus==5&&goodsChoice>=0){if(tipKind==1&&tipIndex==goodsChoice){clearTip();act(2);}else focusTip();return;}
  if(focus>=6&&focus<=8){int id=data.gear[focus-6];if(id>=0&&tipKind==2&&tipIndex==id){clearTip();equipGoods(id,true);}else focusTip();return;}
  if(focus==9){learnedActivate();return;}
  if(focus==10){int id=data.equipped[choice][slot];if(id!=0){clearTip();c.pets.submit("skill",choice,slot,id);}return;}
 }
 void key(int key,int dir,boolean ok){
  if(key==-7||key=='b'||key=='B'){back();return;}
  if(!allowed()){if(ok)c.pets.refresh();return;}
  if(key==-6){if(tipKind>=0)clearTip();else focusTip();return;}
  if(key==32){changeGoodsPage(1);return;}
  if(ok){activate();return;}clearTip();
  if(focus==0){if(dir==1)choice=(choice+PetPcCatalog.COUNT-1)%PetPcCatalog.COUNT;if(dir==2)choice=(choice+1)%PetPcCatalog.COUNT;if(dir==8){focus=5;goodsPosition();}return;}
  if(focus==5){int pos=goodsPosition(),n=goodsCount();if(dir==1){if(pos%5==0){focus=6;return;}pos--;}if(dir==2)pos=Math.min(n-1,pos+1);if(dir==4){if(pos<5){focus=0;return;}pos-=5;}if(dir==8)pos=Math.min(n-1,pos+5);goodsChoice=goodsId(pos);return;}
  if(focus>=6&&focus<=8){if(dir==2){focus=5;goodsPosition();}if(dir==4)focus=focus==6?0:focus-1;if(dir==8)focus=focus==8?1:focus+1;return;}
  if(focus==1){if(dir==4)focus=8;if(dir==8){focus=9;skill=0;}if(dir==2)focus=5;return;}
  if(focus==9){int n=Math.min(8,learned().length);if(dir==1)skill=Math.max(0,skill-1);if(dir==2){if(skill%4==3||skill>=n-1){focus=10;slot=0;}else skill++;}if(dir==4){if(skill<4)focus=1;else skill-=4;}if(dir==8)skill=Math.min(Math.max(0,n-1),skill+4);return;}
  if(focus==10){if(dir==1){if(slot%2==0){focus=9;skill=Math.max(0,Math.min(3,learned().length-1));}else slot--;}if(dir==2)slot=Math.min(3,slot+1);if(dir==4){if(slot<2)focus=1;else slot-=2;}if(dir==8)slot=Math.min(3,slot+2);}
 }
 void pointer(int x,int y){
  if(BagScreen.contains(bag.box(38),x,y)){back();return;}if(!allowed())return;
  PcPetLayout l=new PcPetLayout(bag.wideBag());
  int pageY=bag.wideBag()?153:207;if(y>=pageY&&y<pageY+17){if(x>=goodsLeft()+4&&x<goodsLeft()+24){changeGoodsPage(-1);return;}if(x>=286&&x<310){changeGoodsPage(1);return;}}
  int pos=goodsPosition();for(int cell=0;cell<25;cell++){int id=goodsId(pos/25*25+cell);if(id<0)break;if(l.hit(goodsBox(cell),x,y)){if(focus!=5||goodsChoice!=id)clearTip();focus=5;goodsChoice=id;activate();return;}}
  for(int i=0;i<4;i++)if(l.hit(l.cell(i),x,y)){int pet=choice/4*4+i;if(pet<PetPcCatalog.COUNT){cancelMove();clearTip();choice=pet;focus=0;}return;}
  if(l.hit(l.petArrow(false),x,y)||l.hit(l.petArrow(true),x,y)){boolean next=l.hit(l.petArrow(true),x,y);cancelMove();clearTip();int pages=(PetPcCatalog.COUNT+3)/4;choice=((choice/4+(next?1:pages-1))%pages)*4;focus=0;return;}
  for(int i=0;i<3;i++)if(l.hit(gearBox(l,i),x,y)){if(focus!=6+i)clearTip();focus=6+i;activate();return;}
  int[] a=learned();for(int i=0;i<Math.min(8,a.length);i++)if(l.hit(learnedBox(l,i),x,y)){if(focus!=9||skill!=i)clearTip();focus=9;skill=i;activate();return;}
  for(int i=0;i<4;i++)if(l.hit(l.wheel(i),x,y)&&data.owns(choice)){clearTip();focus=10;slot=i;activate();return;}
  
  if(l.hit(l.button(1),x,y)){focus=1;activate();return;}
  if(x>=l.x+26&&x<l.x+100&&y>=l.y(129)&&y<l.y(250)){animChoice=choice;motion=2;motionAt=System.currentTimeMillis();c.presentation.cue(PetFullSounds.event(choice,data.level(choice)));}
 }
}
