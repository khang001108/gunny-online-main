import java.io.*;
import javax.microedition.lcdui.Image;
/** Owns account isolation, original icon cache, purchases and the gold-popup forge controls. */
final class JewelryAccount {
 final PhoneCanvas c;final JewelryLocal local=new JewelryLocal();JewelryState online=new JewelryState();
 final JewelryView view;boolean loaded,cap;String token="",key="",op="";int item,quantity=1,slot=-1,expected,grade=1,amount=1,lucky;boolean protect;
 int sendGrade,sendAmount,sendLucky;boolean sendProtect;
 int menuInstance=-1,menuSlot=-1,buyItem=-1,buyQuantity=1,buyMode,buyRoom;boolean buyOnline;String buyToken="";
 final Image[] cache=new Image[16];final int[] cacheKeys=new int[16];int cacheAt;
 JewelryAccount(PhoneCanvas canvas){c=canvas;view=new JewelryView(this);for(int i=0;i<16;i++)cacheKeys[i]=-1;}
 JewelryState state(){if(!c.onlineAccount()){local.load();return local.state;}reset();return online;}
 void reset(){if(!token.equals(c.net.token)){token=c.net.token;loaded=false;key="";online=new JewelryState();}}
 void refresh(){if(!c.onlineAccount()){local.load();return;}reset();if(cap&&!loaded&&!c.net.busy&&c.net.pending.length()==0)c.net.request("jewelstock");}
 boolean ready(){if(!c.onlineAccount())return local.load();reset();if(!cap){c.message("Máy chủ chưa cập nhật Trang sức");return false;}if(!loaded){refresh();c.message("Đang tải trang sức");return false;}return true;}
 int bonus(int n){return state().total(n);}
 Image icon(int catalog,int rank){
  if(catalog<0||catalog>=JewelryCatalog.COUNT)return null;int id=JewelryShop.icon(catalog,rank);
  for(int i=0;i<16;i++)if(cacheKeys[i]==id)return cache[i];
  Image im=c.combatRoomArt("jewelry-"+id);cacheKeys[cacheAt]=id;cache[cacheAt]=im;cacheAt=(cacheAt+1)%16;return im;
 }
 Image equippedIcon(int slot){JewelryState s=state();int n=s.gear[slot];return n<0?null:icon(s.catalog(n),s.rank[n]);}
 void buy(int catalog){
  if(catalog<0||catalog>=JewelryCatalog.COUNT||c.typing.active()||c.popup.opened||c.net.busy||c.net.pending.length()>0||!ready())return;buyItem=catalog;buyMode=c.mode;buyRoom=c.net.roomId;buyOnline=c.onlineAccount();buyToken=c.net.token;c.bag.info=false;
  int capacity=0;JewelryState current=state();for(int i=0;i<JewelryState.CAPACITY;i++)if(current.ids[i]==0)capacity++;
  int freeInCart=capacity-c.shop.jewelQuantityExcept(catalog);int max=Math.min(freeInCart,c.shoppingMoney/JewelryCatalog.PRICE[catalog]);
  if(max<1){c.message(freeInCart<1?"Túi trang sức đã đầy":"Chưa đủ tiền mua sắm");return;}
  c.quests.gifts.quantityPicker.openCustom(JewelryCatalog.NAMES[catalog],max,new InlineText.Done(){public void accept(String value){
   try{if(!buyContext())return;buyQuantity=Integer.parseInt(value);if(buyQuantity<1||buyQuantity>JewelryState.CAPACITY)throw new Exception();
    if((long)JewelryCatalog.PRICE[buyItem]*buyQuantity>c.shoppingMoney){c.popup.notice("Trang sức","Chưa đủ tiền mua sắm");return;}
    int free=0;JewelryState stock=state();for(int i=0;i<JewelryState.CAPACITY;i++)if(stock.ids[i]==0)free++;
    if(buyQuantity+c.shop.jewelQuantityExcept(buyItem)>free){c.popup.notice("Trang sức","Túi trang sức không đủ ô trống");return;}
    c.shop.queueJewelry(buyItem,buyQuantity);
   }catch(Exception e){c.popup.notice("Trang sức","Số lượng không hợp lệ");}
  }});
 }
 boolean buyContext(){return c.mode==buyMode&&c.net.roomId==buyRoom&&c.onlineAccount()==buyOnline&&buyToken.equals(c.net.token);}
 String details(int catalog,int rank){
  String[] labels={"Công","Thủ","Nhanh","May","HP %"};String text=JewelryCatalog.NAMES[catalog]+" +"+rank+"\nGốc / hiện tại";
  for(int i=0;i<5;i++)text+="\n"+labels[i]+": "+JewelryCatalog.stat(catalog,0,i)+" / "+JewelryCatalog.stat(catalog,rank,i);
  if(rank<15){text+="\nCấp +"+(rank+1)+": ";for(int i=0;i<5;i++)text+=(i>0?" / ":"")+JewelryCatalog.stat(catalog,rank+1,i);}
  return text;
 }
 void info(int catalog){c.bag.infoKind=9;c.bag.infoItem=catalog;c.bag.info=true;}
 void openSlot(int slot){if(!ready())return;view.open(slot);}
 int equipSlot(int instance,int preferred){
  JewelryState s=state();int cat=s.type(instance);if(cat!=8&&cat!=9&&cat!=14)return -1;
  if(preferred>=0)return preferred<5&&JewelryState.category(preferred)==cat?preferred:-1;
  int first=cat==9?0:cat==8?2:4,other=cat==9?1:cat==8?3:-1;
  return s.gear[first]>=0&&other>=0&&s.gear[other]<0?other:first;
 }
 void equipDirect(int instance,boolean remove){
  if(!ready())return;
  if(c.onlineAccount()&&(c.net.inBattle||c.net.roomId>0&&c.net.phase>0)){c.message("Không thay đồ khi đang trong trận");return;}
  if(c.net.busy||c.net.pending.length()>0||key.length()>0){c.message("Chờ lưu trang sức hiện tại");return;}
  JewelryState s=state();if(s.catalog(instance)<0)return;
  int target=remove?s.worn(instance):equipSlot(instance,-1);if(target<0)return;
  c.bag.prepareJewelryMove(instance,target,remove);
  submit("equip",remove?-1:instance,1,target);
 }
 void itemMenu(int instance,int targetSlot){
  JewelryState s=state();if(s.catalog(instance)<0)return;menuInstance=instance;menuSlot=targetSlot;
  if(menuSlot<0){int cat=s.type(instance);menuSlot=cat==9?0:cat==8?2:4;int other=cat==9?1:cat==8?3:-1;if(s.gear[menuSlot]>=0&&other>=0&&s.gear[other]<0)menuSlot=other;}
  c.popup.open("Trang sức",details(s.catalog(instance),s.rank[instance]),new String[]{"Trang bị","Tháo","Cường hóa","Đóng"},98);
 }
 void forgeMenu(){
  if(key.length()>0){c.popup.open("Trang sức","Giao dịch đang chờ xác nhận",new String[]{"Đóng","Thử lại"},102);return;}
  JewelryState s=state();if(s.catalog(menuInstance)<0)return;if(s.rank[menuInstance]>=15){c.popup.notice("Cường hóa","Trang sức đã đạt +15");return;}
  int chance=ForgeRules.chance(s.rank[menuInstance],grade,amount,lucky);
  c.popup.open("Cường hóa trang sức",JewelryCatalog.NAMES[s.catalog(menuInstance)]+" +"+s.rank[menuInstance]+"\nTỷ lệ: "+chance/100+"."+chance%100+"%\nBảo vệ: "+(protect?"Có":"Không")+"\nThất bại từ +5 sẽ tụt 1 cấp nếu không bảo vệ.",new String[]{"Đá Lv"+grade,"Số đá: "+amount,"Bùa / bảo vệ","Cường hóa"},99);
 }
 void choose(int action,int choice){
  if(action==102){if(choice==1&&!c.net.busy&&c.net.pending.length()==0)c.net.request("jeweldo");return;}
  if(action==97){if(choice==1&&buyContext())submit("buy",buyItem,buyQuantity,-1);return;}
  if(action==98){
   if(choice==0)submit("equip",menuInstance,1,menuSlot);
   else if(choice==1){int worn=state().worn(menuInstance);if(worn<0)c.message("Món này chưa đeo");else submit("equip",-1,1,worn);}
   else if(choice==2)forgeMenu();return;
  }
  if(action==99){
   if(choice==0){grade=grade%5+1;forgeMenu();}
   else if(choice==1){amount=amount%3+1;forgeMenu();}
   else if(choice==2)c.popup.open("Bùa cường hóa","Bùa và đá đều bị tiêu hao khi rèn.",new String[]{"May 15%: "+(lucky==15||lucky==40?"Có":"Không"),"May 25%: "+(lucky==25||lucky==40?"Có":"Không"),"Bảo vệ: "+(protect?"Có":"Không"),"Quay lại"},100);
   else c.popup.open("Xác nhận cường hóa","Dùng "+amount+" đá Lv"+grade+"\nBùa may mắn: "+lucky+"%\nBảo vệ: "+(protect?"Có":"Không")+"\nKhông hoàn nguyên liệu nếu thất bại.",new String[]{"Hủy","Rèn"},101);
   return;
  }
  if(action==100){if(choice==0)lucky=lucky==0?15:lucky==15?0:lucky==25?40:25;else if(choice==1)lucky=lucky==0?25:lucky==25?0:lucky==15?40:15;else if(choice==2)protect=!protect;if(choice==3)forgeMenu();else choose(99,2);return;}
  if(action==101){if(choice==1)submit("forge",menuInstance,1,-1);else forgeMenu();}
 }
 void submit(String command,int selected,int qty,int targetSlot){
  try{
   if(!ready())return;
   if(key.length()>0&&(!op.equals(command)||item!=selected||quantity!=qty||slot!=targetSlot))throw new IllegalArgumentException("Hãy thử lại giao dịch trang sức đang chờ");
   if(c.onlineAccount()&&(c.net.busy||c.net.pending.length()>0))return;
   if(key.length()==0){op=command;item=selected;quantity=qty;slot=targetSlot;expected=command.equals("forge")?state().rank[item]:0;sendGrade=grade;sendAmount=amount;sendLucky=lucky;sendProtect=protect;}
   if(!c.onlineAccount()){
    local.transact(c,op,item,quantity,slot,expected,grade,amount,lucky,protect);c.bag.list();view.refresh();if(op.equals("equip"))c.bag.finishJewelryMove();if(op.equals("forge")&&c.mode==18&&c.forge.kind==9)c.forge.complete();c.message(op.equals("forge")?(local.state.rank[item]>expected?"Cường hóa thành công":"Cường hóa thất bại"):"Đã lưu trang sức");return;
   }
   if(key.length()==0)key=c.nextEconomyKey();c.net.request("jeweldo");
  }catch(IllegalArgumentException e){c.bag.cancelJewelryMove();if(c.mode==18)c.forge.failed();c.popup.notice("Trang sức",e.getMessage());}
 }
 void write(String action,DataOutputStream out)throws IOException{
  if(!action.equals("jeweldo"))return;out.writeUTF(op);out.writeShort(item);out.writeShort(quantity);out.writeByte(slot);out.writeByte(expected);out.writeByte(sendGrade);out.writeByte(sendAmount);out.writeByte(sendLucky);out.writeBoolean(sendProtect);out.writeUTF(key);
 }
 void read(String action,DataInputStream in)throws IOException{
  JewelryState s=new JewelryState();s.read(in);int money=in.readInt();int[] stock=new int[8];for(int i=0;i<8;i++){stock[i]=in.readInt();if(stock[i]<0||stock[i]>999999)throw new IOException("Jewelry forge stock");}
  if(money<0||money>999999)throw new IOException("Jewelry wallet");online=s;loaded=true;token=c.net.token;c.shoppingMoney=money;
  c.bag.list();view.refresh();
  c.economy.onlineStones=stock[0];for(int i=1;i<7;i++)c.economy.onlineMaterials[i-1]=stock[i];c.economy.supplies.online[5]=stock[7];
  if(action.equals("jeweldo")){key="";if(op.equals("equip"))c.bag.finishJewelryMove();if(op.equals("forge")&&c.mode==18&&c.forge.kind==9)c.forge.complete();c.message(op.equals("forge")?(s.rank[item]>expected?"Cường hóa thành công":"Cường hóa thất bại"):"Đã lưu trang sức Online");}
 }
 void rejected(boolean confirmed){c.bag.cancelJewelryMove();if(confirmed){key="";loaded=false;}if(c.mode==18&&c.forge.kind==9)c.forge.failed();}
}
