import javax.microedition.lcdui.Image;

/** Stone grades and consumable charms share the existing shop cards. */
final class StoneShop {
 static final int[] PACKS={1,10,50,100,500,1000};
 static final int CONFIRM_PURCHASE=5;
 static final String[] NAMES={"Đá cấp 1","Đá cấp 2","Đá cấp 3","Đá cấp 4","Đá cấp 5",
     "Vé Cường hóa 25%","Bùa bảo vệ","Thiên sứ thánh","Thiên sứ khiết","Thiên sứ sát","Thiên sứ hồi sinh","Xuyên giáp","Đảo gió","Nguyên tử","Khiên phòng hộ","Ngưng Tụ","Vé Cường hóa 15%","Bùa Dung luyện 25%"};
 // Display positions only: preserve all material IDs and network payloads.
 // Legacy inventory and forge code enumerate NAMES; keep those 18 IDs unchanged.
 static final int PET_BASE=NAMES.length;
 static final String[] SHOP_NAMES=new String[PET_BASE+PetItems.COUNT];
 static final int[] ORDER={0,1,2,3,4,16,5,6,7,8,9,10,11,12,13,14,15,17};
 static final int[] SHOP_ORDER=new int[SHOP_NAMES.length];
 static final int[][] GROUPS={{7,8,9,10,11,12,13,14},{0,1,2,3,4,16,5,6,15,17},new int[PetItems.COUNT]};
 static {System.arraycopy(NAMES,0,SHOP_NAMES,0,PET_BASE);System.arraycopy(PetItems.NAMES,0,SHOP_NAMES,PET_BASE,PetItems.COUNT);int n=0;for(int i=0;i<PetItems.COUNT;i++)GROUPS[2][i]=PET_BASE+i;for(int g=0;g<GROUPS.length;g++)for(int i=0;i<GROUPS[g].length;i++)SHOP_ORDER[n++]=GROUPS[g][i];}
 static final String[] GROUP_NAMES={"Đạo cụ","N.liệu","Pet"};
 int group;
 int count(){return GROUPS[group].length;}
 int selectedType(){if(count()==0)return -1;focus=Battle.clamp(focus,0,count()-1);return GROUPS[group][focus];}
 void selectGroup(int g){if(group!=g){group=g;focus=0;infoType=-1;}}

 final PhoneCanvas c;
 int focus;
 private int confirmedType,confirmedQuantity=1,requestType=-1,requestQuantity;
 final Image[] icons=new Image[SHOP_NAMES.length];
 String requestKey="",requestQuote="";
 StoneShop(PhoneCanvas canvas){c=canvas;}
 int conversion=-1;
 void convert(int type){conversion=type;c.popup.open("Đổi đá sang xu","Đổi 1 "+NAMES[type]+" lấy "+(100*(1<<type))+" xu mua sắm?",new String[]{"Hủy","Đổi"},31);}
 void confirmConversion(){if(conversion>=0&&conversion<5&&c.mode==8)c.vip.submit("vipuse",13+conversion);}
 int quantity(){return 1;}
 int stock(int type){return type>=PET_BASE?c.pets.state().items[type-PET_BASE]:type>=7&&type<15?c.angels.count(type-7):c.economy.material(type);}
 int price(int type){return type>=PET_BASE?PetItems.PRICE[type-PET_BASE]:type>=15?c.economy.supplies.price(supplyType(type)):type>=7?AngelRules.PRICES[type-7]:ForgeRules.price(type);}
 int price(){return price(selectedType());}
 Image icon(int type){
  if(type>=PET_BASE){if(icons[type]==null)icons[type]=c.combatRoomArt("petitem-"+(type-PET_BASE));return icons[type];}
  if(type>=0&&type<5){if(icons[type]==null)icons[type]=c.combatRoomArt("forgepc-stone-"+type);return icons[type];}
  if(type==5||type==16){if(icons[type]==null)icons[type]=c.combatRoomArt("forgepc-strength-luck"+(type==5?25:15));return icons[type];}
  if(type==17){if(icons[type]==null)icons[type]=c.combatRoomArt("forgepc-luck-scroll");return icons[type];}
  if(type==15){if(icons[type]==null)icons[type]=c.combatRoomArt("forgepc-supply-0");return icons[type];}
  if(type>=7)return c.loadout.icon(AngelRules.IDS[type-7]);
  if(icons[type]==null)icons[type]=c.combatRoomArt("craft-material-"+type);
  return icons[type];
 }
 void draw(){
  c.economy.supplies.refresh();
  if(group==2){if(c.onlineAccount())c.pets.refresh();else c.pets.ready();}
  for(int i=0;i<3;i++){
   int[] b=c.shop.box(8+i);
   c.img(group==i?c.shop.activeSubTab:c.shop.subTab,b[0]+7,b[1]);
   c.pcCenter(GROUP_NAMES[i],b[0]+b[2]/2,68);
   if(c.shop.focus==8+i)c.shop.drawShopFocus(8+i,b,false);
  }
  if(count()==0){c.pcCenter("Chưa có vật phẩm",229,130);return;}
  int first=focus/6*6;
  for(int cell=0;cell<6&&first+cell<count();cell++){
   int type=GROUPS[group][first+cell];int[] box=c.shop.box(cell);int x=box[0],y=box[1];
   c.img(c.shop.card,x,y);c.img(icon(type),x+3,y+8);
   if(c.wideLayout!=null){
    String title=type==5||type==16||type==17?(type==17?"DL ":"CH ")+(type==16?15:25)+"%":type>=7&&type<11?AngelRules.SHORT_NAMES[type-7]:SHOP_NAMES[type];
    c.pcText(c.pcShort(title,box[2]-29),x+28,y+5);
   }else if(type==5||type==16||type==17){c.pcText(c.pcShort(type==17?"Dung luyện":"Cường hóa",box[2]-29),x+28,y+1);c.pcText((type==16?15:25)+"%",x+28,y+13);}else if(type>=7&&type<11){c.pcText("Thiên sứ",x+28,y+1);c.pcText(AngelRules.SHORT_NAMES[type-7],x+28,y+13);}else c.pcText(c.pcShort(SHOP_NAMES[type],box[2]-29),x+28,y+5);c.img(c.shop.money,x+29,y+26);
   c.pcText(""+price(type),x+43,y+26);
   if(c.shop.pickedProps[type]>0)c.pcText("("+c.shop.pickedProps[type]+")",x+3,y+26);
   if(focus==first+cell&&c.shop.focus<6)c.shop.drawShopFocus(cell,box,false);
  }
  c.img(c.shop.previous,151,213);c.img(c.shop.next,284,213);
  c.pcCenter("Có "+stock(selectedType())+" • "+(focus/6+1)+"/"+((count()+5)/6),229,214);
 }
 void buy(){c.shop.openPropCart();}
 void quantity(int type,String value){
  try{int count=Integer.parseInt(value);if(count<1||count>1000||type<0||type>=SHOP_NAMES.length)throw new NumberFormatException();if(c.mode==6&&c.shop.tab==3)c.shop.openStoneCart(type,count);}
  catch(NumberFormatException e){c.popup.notice("Số lượng","Nhập số nguyên từ 1 đến 1000.");}
 }
 void confirmCartPurchase(int type){
  confirmCartPurchase(type,1);
 }
 void confirmCartPurchase(int type,int count){
  if(type<0||type>=SHOP_NAMES.length||c.mode!=6||c.shop.tab!=3&&!c.shop.batchBuying||c.net.roomId>0||c.net.pending.length()>0)return;
  if(count<1||count>1000)return;
  if(type>=PET_BASE){c.pets.submit("buy",0,type-PET_BASE,count);return;}
  if(type>=15){confirmedType=type;confirmedQuantity=count;confirmPurchase();return;}
  if(type>=7){c.angels.buy(type-7,count);return;}
  confirmedType=type;confirmedQuantity=count;confirmPurchase();
 }
 void confirmPurchase(){
  if(c.mode!=6||c.shop.tab!=3&&!c.shop.batchBuying||c.net.roomId>0||c.net.pending.length()>0)return;
  if(confirmedType>=15){
   if(c.onlineAccount()){
    if(c.net.forgeExchangeVersion<3||!c.economy.supplies.loaded){c.popup.notice("Nguyên liệu rèn","Cần cập nhật máy chủ và tải giá Tiệm Rèn.");return;}
    if(requestKey.length()>0&&(requestType!=confirmedType||requestQuantity!=confirmedQuantity))return;
    if(requestKey.length()==0){requestKey=c.nextEconomyKey();requestType=confirmedType;requestQuantity=confirmedQuantity;requestQuote=c.economy.supplies.quote();}
    c.net.forgeQuote=requestQuote;c.net.forgeGoodsKey=requestKey;c.net.forgeGoodsType=supplyType(confirmedType);c.net.forgeGoodsQuantity=confirmedQuantity;c.net.request("forgegoods");
   }else{try{if(c.economy.supplies.buy(supplyType(confirmedType),confirmedQuantity))c.message("Đã mua nguyên liệu rèn");}catch(IllegalArgumentException e){c.popup.notice("Thông báo",e.getMessage());}}
   return;
  }
  if(c.onlineAccount()){
   if(!c.net.forgeChanceCap)return;
   if(requestKey.length()>0&&(requestType!=confirmedType||requestQuantity!=confirmedQuantity)){c.popup.notice("Đang xác nhận","Thử lại giao dịch vật liệu trước khi mua số lượng khác.");return;}
   if(requestKey.length()==0){
    requestKey=c.nextEconomyKey();requestType=confirmedType;requestQuantity=confirmedQuantity;
   }
   c.net.craftMaterial=confirmedType;c.net.stoneQuantity=confirmedQuantity;c.net.economyKey=requestKey;
   c.net.request("buycraft");
  }else if(c.economy.buyMaterial(confirmedType,confirmedQuantity))c.message("Đã mua "+confirmedQuantity+" "+NAMES[confirmedType]);
 }
 static int supplyType(int type){return type==15?0:type==16?5:type==17?6:-1;}
 int infoType=-1;
 String description(int type){
  if(type>=PET_BASE){int i=type-PET_BASE;int[] a=PetItems.STATS[i];return (i<3?"EXP: +"+PetItems.EXP[i]+"\nĐộ vui vẻ: +"+(PetItems.HUNGER[i]/100)+"%":i==3?"Dùng để tăng sao Pet.":"Yêu cầu Lv "+PetItems.LEVEL[i]+"\nCông: +"+a[0]+" | Thủ: +"+a[1]+"\nNhanh: +"+a[2]+" | May: +"+a[3])+"\nCó: "+stock(type)+"\nGiá: "+price(type);}

  if(type>=15)return (type==15?"Bắt buộc dùng 1 Ngưng Tụ cho mỗi lần dung luyện.":type==16?"Vé đỏ Cường hóa 15%: tăng 15% tỷ lệ gốc. Ví dụ 40% thành 46%. Không dùng cho Dung luyện.":"Bùa vàng Dung luyện 25%: cộng 25 điểm % thành công, tối đa 100%. Không dùng cho Cường hóa.")+" Tiêu hao dù thành công hoặc thất bại.\nCó: "+stock(type)+"\nGiá: "+price(type)+" tiền mua sắm.";
  if(type>=7)return AngelRules.description(type-7)+"\nCó: "+c.angels.count(type-7)+"\nGiá: "+price(type)+". Mỗi trận dùng 1 lần.";
  return (type<5?"Tăng tỉ lệ cường hóa theo cấp đá. Tiêu hao kể cả thất bại.":type==5?"Vé đỏ Cường hóa 25%: tăng 25% tỷ lệ gốc. Ví dụ 40% thành 50%. Không dùng cho Dung luyện.":"Không giảm cấp khi rèn thất bại từ +5. Tiêu hao mỗi lần rèn.")+(type<5?"\nĐổi 1 đá: "+(100*(1<<type))+" xu mua sắm. OK trong Túi để đổi.":"")+"\nCó: "+c.economy.material(type)+"\nGiá: "+price(type);
 }
 void info(int type){infoType=infoType==type?-1:type;}
 void drawInfo(int type,int[] anchor){c.tooltip.goods(SHOP_NAMES[type],type>=PET_BASE?"Pet":type<5?"Đá Lv"+(type+1):"Bùa",description(type),anchor);}
 void key(int key,int dir,boolean ok){
  if(key==-6){if(count()>0)info(selectedType());return;}

  if(infoType>=0){infoType=-1;if(key==-6||key==-7||ok)return;}
  if(key==-7){c.shop.leave();return;}
  if(count()==0){c.shop.focus=8+group;return;}
  if(c.shop.focus>=6){
   if((c.shop.focus==12||c.shop.focus==13)&&dir==4){int last=Math.min(5,count()-1-focus/6*6),cell=c.shop.focus==12?last/2*2:last%2==1?last:last-1;if(cell<0)cell=0;focus=focus/6*6+cell;c.shop.focus=cell;return;}
   if(dir!=0)c.shop.move(dir);
   else if(ok){if(c.shop.focus==12||c.shop.focus==13){int page=focus/6+(c.shop.focus==12?-1:1);focus=Battle.clamp(page,0,(count()-1)/6)*6;}else c.shop.activate();}
   return;
  }
  int local=focus%6,page=focus/6;
  if(dir==1){if(local%2==1)focus--;else if(page>0)focus=(page-1)*6+Math.min(local+1,5);else{c.shop.focus=20+c.bag.nearestWorn(c.shop.box(local))-31;return;}}
  else if(dir==2){if(local%2==0&&focus+1<count())focus++;else if((page+1)*6<count()&&local%2==1){focus=(page+1)*6;}}
  else if(dir==4){if(local>=2)focus-=2;else{c.shop.focus=8+group;return;}}
  else if(dir==8){if(local+2<6&&focus+2<count())focus+=2;else{c.shop.focus=local%2==0?12:13;return;}}
  else if(ok)c.shop.chooseProp(selectedType());
  c.shop.focus=focus%6;
 }
 boolean pointer(int x,int y){
  int first=focus/6*6;
  for(int cell=0;cell<6&&first+cell<count();cell++){
   int[] b=c.shop.box(cell);
   if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3]){
    focus=first+cell;c.shop.focus=cell;c.shop.chooseProp(selectedType());return true;
   }
  }
  return false;
 }
}
