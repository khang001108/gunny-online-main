import javax.microedition.lcdui.Image;

/** Stone grades and consumable charms share the existing shop cards. */
final class StoneShop {
 static final int[] PACKS={1,10,50,100,500,1000};
 static final int CONFIRM_PURCHASE=5;
 static final String[] NAMES={"Đá cấp 1","Đá cấp 2","Đá cấp 3","Đá cấp 4","Đá cấp 5",
     "Vé Cường hóa 25%","Bùa bảo vệ","Thiên sứ thánh","Thiên sứ khiết","Thiên sứ sát","Thiên sứ hồi sinh","Xuyên giáp","Đảo gió","Nguyên tử","Khiên phòng hộ","Ngưng Tụ","Vé Cường hóa 15%","Bùa Dung luyện 25%"};
 // Display positions only: preserve all material IDs and network payloads.
 static final int[] ORDER={0,1,2,3,4,16,5,6,7,8,9,10,11,12,13,14,15,17};
 int selectedType(){return ORDER[focus];}
 final PhoneCanvas c;
 int focus;
 private int confirmedType,confirmedQuantity=1,requestType=-1,requestQuantity;
 final Image[] icons=new Image[NAMES.length];
 String requestKey="",requestQuote="";
 StoneShop(PhoneCanvas canvas){c=canvas;}
 int conversion=-1;
 void convert(int type){conversion=type;c.popup.open("Đổi đá sang xu","Đổi 1 "+NAMES[type]+" lấy "+(100*(1<<type))+" xu mua sắm?",new String[]{"Hủy","Đổi"},31);}
 void confirmConversion(){if(conversion>=0&&conversion<5&&c.mode==8)c.vip.submit("vipuse",13+conversion);}
 int quantity(){return 1;}
 int stock(int type){return type>=7&&type<15?c.angels.count(type-7):c.economy.material(type);}
 int price(int type){return type>=15?c.economy.supplies.price(supplyType(type)):type>=7?AngelRules.PRICES[type-7]:ForgeRules.price(type);}
 int price(){return price(selectedType());}
 Image icon(int type){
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
  c.pcCenter("ĐẠO CỤ & NGUYÊN LIỆU",229,68);
  int first=focus/6*6;
  for(int cell=0;cell<6&&first+cell<NAMES.length;cell++){
   int type=ORDER[first+cell];int[] box=c.shop.box(cell);int x=box[0],y=box[1];
   c.img(c.shop.card,x,y);c.img(icon(type),x+3,y+8);
   if(type==5||type==16||type==17){c.pcText(c.pcShort(type==17?"Dung luyện":"Cường hóa",box[2]-29),x+28,y+1);c.pcText((type==16?15:25)+"%",x+28,y+13);}else if(type>=7&&type<11){c.pcText("Thiên sứ",x+28,y+1);c.pcText(AngelRules.SHORT_NAMES[type-7],x+28,y+13);}else c.pcText(c.pcShort(NAMES[type],box[2]-29),x+28,y+5);c.img(c.shop.money,x+29,y+26);
   c.pcText(""+price(type),x+43,y+26);
   if(focus==first+cell&&c.shop.focus<6)c.drawItemSelection(x,y,box[2],box[3],false);
  }
  c.img(c.shop.previous,151,213);c.img(c.shop.next,284,213);
  c.pcCenter("Có "+stock(selectedType())+" • "+(focus/6+1)+"/"+((NAMES.length+5)/6),229,214);
 }
 void buy(){
  if(c.net.pending.length()>0||c.net.operation.equals("buycraft"))return;
  if(c.net.roomId>0){c.message("Rời phòng trước khi mua vật liệu");return;}
  if(c.onlineAccount()&&!c.net.forgeChanceCap){c.message("Cập nhật máy chủ cường hóa");return;}
  final int type=selectedType();
  c.typing.open("Số lượng mua (1-1000)","1",4,true,false,new InlineText.Done(){public void accept(String value){quantity(type,value);}});
 }
 void quantity(int type,String value){
  try{int count=Integer.parseInt(value);if(count<1||count>1000||type<0||type>=NAMES.length)throw new NumberFormatException();if(c.mode==6&&c.shop.tab==3)c.shop.openStoneCart(type,count);}
  catch(NumberFormatException e){c.popup.notice("Số lượng","Nhập số nguyên từ 1 đến 1000.");}
 }
 void confirmCartPurchase(int type){
  confirmCartPurchase(type,1);
 }
 void confirmCartPurchase(int type,int count){
  if(type<0||type>=NAMES.length||c.mode!=6||c.shop.tab!=3||c.net.roomId>0||c.net.pending.length()>0)return;
  if(count<1||count>1000)return;
  if(type>=15){confirmedType=type;confirmedQuantity=count;confirmPurchase();return;}
  if(type>=7){c.angels.buy(type-7,count);return;}
  confirmedType=type;confirmedQuantity=count;confirmPurchase();
 }
 void confirmPurchase(){
  if(c.mode!=6||c.shop.tab!=3||c.net.roomId>0||c.net.pending.length()>0)return;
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
  if(type>=15)return (type==15?"Bắt buộc dùng 1 Ngưng Tụ cho mỗi lần dung luyện.":type==16?"Vé đỏ Cường hóa 15%: tăng 15% tỷ lệ gốc. Ví dụ 40% thành 46%. Không dùng cho Dung luyện.":"Bùa vàng Dung luyện 25%: cộng 25 điểm % thành công, tối đa 100%. Không dùng cho Cường hóa.")+" Tiêu hao dù thành công hoặc thất bại.\nCó: "+stock(type)+"\nGiá: "+price(type)+" tiền mua sắm.";
  if(type>=7)return AngelRules.description(type-7)+"\nCó: "+c.angels.count(type-7)+"\nGiá: "+price(type)+". Mỗi trận dùng 1 lần.";
  return (type<5?"Tăng tỉ lệ cường hóa theo cấp đá. Tiêu hao kể cả thất bại.":type==5?"Vé đỏ Cường hóa 25%: tăng 25% tỷ lệ gốc. Ví dụ 40% thành 50%. Không dùng cho Dung luyện.":"Không giảm cấp khi rèn thất bại từ +5. Tiêu hao mỗi lần rèn.")+(type<5?"\nĐổi 1 đá: "+(100*(1<<type))+" xu mua sắm. OK trong Túi để đổi.":"")+"\nCó: "+c.economy.material(type)+"\nGiá: "+price(type);
 }
 void info(int type){infoType=infoType==type?-1:type;}
 void drawInfo(int type,int[] anchor){c.tooltip.goods(NAMES[type],type<5?"Đá Lv"+(type+1):"Bùa",description(type),anchor);}
 void key(int key,int dir,boolean ok){
  if(key==-6){info(selectedType());return;}

  if(infoType>=0){infoType=-1;if(key==-6||key==-7||ok)return;}
  if(key==-7){c.shop.leave();return;}
  if(c.shop.focus>=6){
   if((c.shop.focus==12||c.shop.focus==13)&&dir==4){int last=Math.min(5,NAMES.length-1-focus/6*6),cell=c.shop.focus==12?last/2*2:last%2==1?last:last-1;if(cell<0)cell=0;focus=focus/6*6+cell;c.shop.focus=cell;return;}
   if(dir!=0)c.shop.move(dir);
   else if(ok){if(c.shop.focus==12||c.shop.focus==13){int page=focus/6+(c.shop.focus==12?-1:1);focus=Battle.clamp(page,0,(NAMES.length-1)/6)*6;}else c.shop.activate();}
   return;
  }
  int local=focus%6,page=focus/6;
  if(dir==1){if(local%2==1)focus--;else if(page>0)focus=(page-1)*6+Math.min(local+1,5);else{c.shop.focus=20+c.bag.nearestWorn(c.shop.box(local))-31;return;}}
  else if(dir==2){if(local%2==0&&focus+1<NAMES.length)focus++;else if((page+1)*6<NAMES.length&&local%2==1){focus=(page+1)*6;}}
  else if(dir==4){if(local>=2)focus-=2;else{c.shop.focus=19;return;}}
  else if(dir==8){if(local+2<6&&focus+2<NAMES.length)focus+=2;else{c.shop.focus=local%2==0?12:13;return;}}
  else if(ok)buy();
  c.shop.focus=focus%6;
 }
 boolean pointer(int x,int y){
  int first=focus/6*6;
  for(int cell=0;cell<6&&first+cell<NAMES.length;cell++){
   int[] b=c.shop.box(cell);
   if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3]){
    focus=first+cell;c.shop.focus=cell;buy();return true;
   }
  }
  return false;
 }
}
