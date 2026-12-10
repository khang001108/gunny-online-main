import java.io.*;import javax.microedition.lcdui.Image;import javax.microedition.rms.RecordStore;
/** Levelled expedition bags. Offline rewards use a recoverable inventory journal. */
final class GiftBag {
 final PhoneCanvas c;final Image[] art=new Image[3],boxArt=new Image[4];Image gold;final Image[] rewardArt=new Image[4];boolean loaded,showing,stockLoaded;long stockRetry;
 int level=1,bags,tickets,requestType,requestQuantity=1,rewardPage;long until;String requestKey="";int[] rewards=new int[0];int aegisBefore=-1,aegisAfter;
 static final int MARK=0x47465432;final int[] tiers=new int[3],onlineTiers=new int[3];int onlineLo=10,onlineHi=35,onlineVip=10;
 final int[] special=new int[4],onlineSpecial=new int[4];int[] overflow=new int[0]; boolean convert,overflowPrompted;String overflowKey="";
 int pendingStone=-1,pendingStoneAfter;final int[] before=new int[AngelRules.COUNT],after=new int[AngelRules.COUNT];
 GiftBag(PhoneCanvas canvas){c=canvas;}
 void releaseArt(){for(int i=0;i<boxArt.length;i++)boxArt[i]=null;for(int i=0;i<art.length;i++)art[i]=null;gold=null;clearRewardArt();showing=false;}
 Image boxIcon(int index){if(index<0||index>=boxArt.length)return null;if(boxArt[index]==null)boxArt[index]=c.combatRoomArt("gift-box-"+index);return boxArt[index];}
 Image icon(int type){if(GiftBoxRules.special(type))return boxIcon(type-6);int k=DungeonGiftRules.bag(type)||GiftBoxRules.special(type)?1:type;if(art[k]==null)art[k]=c.combatRoomArt("gift786-"+k);return art[k];}
 void resetOnline(){stockLoaded=false;stockRetry=0;onlineLo=10;onlineHi=35;onlineVip=10;for(int i=0;i<3;i++)onlineTiers[i]=0;for(int i=0;i<4;i++)onlineSpecial[i]=0;overflow=new int[0];overflowKey="";loaded=false;requestKey="";}
 void invalidateStock(){stockLoaded=false;stockRetry=0;overflowPrompted=false;}
 void tick(){if(c.onlineAccount()){if(c.mode==8&&c.net.giftTiersCap&&!stockLoaded&&System.currentTimeMillis()>=stockRetry&&!c.net.busy&&c.net.pending.length()==0){stockRetry=System.currentTimeMillis()+10000;c.net.request(c.net.giftBoxesCap?"giftboxstock":"giftstock");}}else if(pendingStone>=0)recoverLoot();if(c.mode==8&&!c.popup.opened&&!c.typing.active()&&!overflowPrompted&&(!c.onlineAccount()||stockLoaded)){if(!c.onlineAccount())load();if(overflow.length>0)offerOverflow();}}
 void readStock(DataInputStream in)throws IOException{int n=in.readInt();if(n<0||n>999999)throw new IOException("Sai túi quà");int[] next=new int[3];for(int i=0;i<3;i++){next[i]=in.readInt();if(next[i]<0||next[i]>999999)throw new IOException("Sai túi quà");}int lo=in.readUnsignedShort(),hi=in.readUnsignedShort(),vip=in.readUnsignedByte();if(lo<1||hi<lo||hi>300||vip>100)throw new IOException("Sai cấu hình quà");c.economy.giftBags=n;System.arraycopy(next,0,onlineTiers,0,3);onlineLo=lo;onlineHi=hi;onlineVip=vip;stockLoaded=true;if(c.mode==8)c.bag.list();}
 void load(){if(!loaded){loaded=true;level=1;bags=tickets=0;until=0;aegisBefore=pendingStone=-1;for(int i=0;i<3;i++)tiers[i]=0;for(int i=0;i<4;i++)special[i]=0;overflow=new int[0];try{RecordStore rs=RecordStore.openRecordStore("gunny-gifts786",true);try{if(rs.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(rs.getRecord(1)));level=in.readInt();bags=in.readInt();tickets=in.readInt();until=in.readLong();if(in.available()>=8){int old=in.readInt(),end=in.readInt();if(old!=QuestLocalPayout.MARK){aegisBefore=old;aegisAfter=end;if(in.available()>=4&&in.readInt()==MARK){for(int i=0;i<3;i++)tiers[i]=in.readInt();pendingStone=in.readInt();pendingStoneAfter=in.readInt();for(int i=0;i<AngelRules.COUNT;i++){before[i]=in.readInt();after[i]=in.readInt();}if(in.available()>=4&&in.readInt()==0x47425831){for(int i=0;i<4;i++)special[i]=in.readInt();overflow=readPairs(in,28);}}}}}}finally{rs.closeRecordStore();}}catch(Exception ignored){c.message("Chưa đọc được túi quà Offline");}}
  if(recoverAegis())recoverLoot();}
 void writeState(DataOutputStream out)throws IOException{out.writeInt(level);out.writeInt(bags);out.writeInt(tickets);out.writeLong(until);out.writeInt(aegisBefore);out.writeInt(aegisAfter);out.writeInt(MARK);for(int i=0;i<3;i++)out.writeInt(tiers[i]);out.writeInt(pendingStone);out.writeInt(pendingStoneAfter);for(int i=0;i<AngelRules.COUNT;i++){out.writeInt(before[i]);out.writeInt(after[i]);}out.writeInt(0x47425831);for(int i=0;i<4;i++)out.writeInt(special[i]);out.writeByte(overflow.length/2);for(int i=0;i<overflow.length;i+=2){out.writeByte(overflow[i]);out.writeInt(overflow[i+1]);}}
 boolean save(){try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);writeState(out);out.close();QuestLocalPayout.write("gunny-gifts786",bytes.toByteArray());return true;}catch(Exception ignored){c.message("Chưa lưu được quà Offline");return false;}}
 boolean recoverAegis(){if(aegisBefore<0||c.onlineAccount())return true;c.angels.load();int value=c.angels.offline[AegisRules.STOCK];if(value==aegisBefore){c.angels.offline[AegisRules.STOCK]=aegisAfter;if(!c.angels.save(false,c.shoppingMoney,c.shoppingMoney)){c.angels.offline[AegisRules.STOCK]=value;return false;}}else if(value!=aegisAfter){c.message("Chưa khôi phục được quà Aegis.");return false;}int before=aegisBefore;aegisBefore=-1;if(!save()){aegisBefore=before;return false;}return true;}
 boolean recoverLoot(){if(pendingStone<0)return true;if(c.onlineAccount())return false;
  c.angels.load();int current=c.economy.offlineMaterials[0];if(current!=pendingStone&&current!=pendingStoneAfter)return false;
  for(int i=0;i<AngelRules.COUNT;i++)if(c.angels.offline[i]!=before[i]&&c.angels.offline[i]!=after[i])return false;
  try{c.economy.offlineMaterials[0]=pendingStoneAfter;QuestLocalPayout.write("gunny-economy780",c.quests.gifts.payout.base(2));}catch(Exception e){c.economy.offlineMaterials[0]=current;return false;}
  int[] backup=new int[AngelRules.COUNT];System.arraycopy(c.angels.offline,0,backup,0,backup.length);System.arraycopy(after,0,c.angels.offline,0,after.length);
  if(!c.angels.save(false,c.shoppingMoney,c.shoppingMoney)){System.arraycopy(backup,0,c.angels.offline,0,backup.length);return false;}
  int was=pendingStone;pendingStone=-1;if(!save()){pendingStone=was;return false;}return true;}
 int value(int type){if(GiftBoxRules.special(type)){if(c.onlineAccount())return onlineSpecial[type-6];load();return special[type-6];}if(c.onlineAccount())return type==0?c.economy.giftLevel:type==1?c.economy.giftBags:type==2?c.economy.vipTickets:onlineTiers[type-3];load();return type==0?level:type==1?bags:type==2?tickets:tiers[type-3];}
 String name(int type){if(GiftBoxRules.special(type))return GiftBoxRules.NAMES[type-6];return type==0?"Hòm cấp "+value(0):DungeonGiftRules.bag(type)?"Túi quà phó bản Lv"+DungeonGiftRules.tier(type):"Thẻ VIP cũ";}
 boolean visible(int type){if(GiftBoxRules.special(type)&&c.onlineAccount()&&!c.net.giftBoxesCap)return false;if(c.onlineAccount()&&!c.net.giftCap)return false;if(type>=3&&c.onlineAccount()&&(!c.net.giftTiersCap||!stockLoaded))return false;return type==0?value(0)<=70:type==2&&!c.onlineAccount()?false:value(type)>0;}
 static String quantity(int n){return n>=1000?""+(n/1000)+"k":""+n;}
 void awardOffline(){awardOffline(0);}
 void awardOffline(int difficulty){load();if(pendingStone>=0||aegisBefore>=0){c.message("Hãy lưu quà trước khi nhận thêm.");return;}int t=DungeonGiftRules.type(DungeonGiftRules.level(difficulty));int old=value(t),idx=GiftBoxRules.drop(c.game.rand(100)),prior=special[idx];setCount(t,Math.min(999999,old+1));special[idx]=Math.min(999999,prior+1);if(!save()){setCount(t,old);special[idx]=prior;}}
 void setCount(int type,int n){if(GiftBoxRules.special(type))special[type-6]=n;else if(type==1)bags=n;else tiers[type-3]=n;}
 boolean fullStone(){return c.economy.material(1)>=999999;}
 String capacityNotice(){return "Nếu kho đầy, có thể đổi phần dư thành xu.";}
 void use(int type){if(c.onlineAccount()&&(c.net.inBattle||c.net.roomId>0&&c.net.phase!=0)){c.popup.notice("Sử dụng quà","Không mở quà khi đang trong trận");return;}
  if(type==0&&Progression.level(c.experience)<value(0)){c.popup.notice(name(type),"Cần đạt Lv "+value(0)+" để mở hòm");return;}
  if(DungeonGiftRules.bag(type)||GiftBoxRules.special(type)){c.quests.gifts.useLegacy(type);return;}
  if(c.onlineAccount()&&c.net.giftBoxesCap){openBoxOnline(type,1);return;}if(!c.onlineAccount()&&type==0){try{GiftBoxLocal.open(this,0,1);}catch(Exception e){c.popup.notice("Chưa mở được quà",e.getMessage());}return;}
  if(c.onlineAccount()){if(!c.net.giftCap||!c.net.giftExpCap){c.message("Cập nhật máy chủ HF14 để mở quà EXP VIP");return;}if(c.net.busy||c.net.pending.length()>0)return;if(requestKey.length()==0||requestType!=type||requestQuantity!=1){requestType=type;requestQuantity=1;requestKey=c.nextEconomyKey();}c.net.request("giftopenexp");return;}
  load();if(pendingStone>=0||aegisBefore>=0){c.popup.notice("Đang lưu quà","Hãy thử lại trước khi mở quà tiếp.");return;}if(type!=0||level>70)return;
  int lv=level++,stone=Math.min(50+c.game.rand(51),999999-c.economy.offlineStones),coin=Math.min(100*lv,999999-c.coins);c.economy.offlineStones+=stone;c.coins+=coin;
  int[] next=new int[6];int n=0;if(lv<70){next[n++]=0;next[n++]=level;}if(coin>0){next[n++]=1;next[n++]=coin;}if(stone>0){next[n++]=2;next[n++]=stone;}rewards=new int[n];System.arraycopy(next,0,rewards,0,n);c.economy.save();c.saveSettings();save();c.bag.list();show(type);
 }
 void openOffline(int type,int quantity)throws Exception{load();if(!DungeonGiftRules.bag(type)||quantity<1||quantity>DungeonGiftRules.BATCH||value(type)<quantity)throw new IllegalArgumentException("Sai số lượng túi quà");if(pendingStone>=0||aegisBefore>=0||c.quests.local.book.payoutId!=0)throw new IllegalArgumentException("Chưa lưu xong quà trước. Thử lại.");
  c.angels.load();int lv=DungeonGiftRules.tier(type),lo=DungeonGiftRules.stone(20,lv),hi=DungeonGiftRules.stone(70,lv),stone=0;int[] props=new int[9];
  for(int i=0;i<quantity;i++){stone+=lo+c.game.rand(hi-lo+1);for(int j=0;j<9;j++)if(c.game.rand(100)<DungeonGiftRules.chance(lv,j))props[j]+=1+c.game.rand(DungeonGiftRules.max(lv));}
  int[] next=new int[20];int n=0;pendingStone=c.economy.offlineMaterials[0];stone=Math.min(stone,999999-pendingStone);pendingStoneAfter=pendingStone+stone;if(stone>0){next[n++]=3;next[n++]=stone;}
  for(int j=0;j<9;j++){before[j]=c.angels.offline[j];props[j]=Math.min(props[j],999999-before[j]);after[j]=before[j]+props[j];if(props[j]>0){next[n++]=DungeonGiftRules.reward(j);next[n++]=props[j];}}
  int old=valueWithoutLoad(type);setCount(type,old-quantity);if(!save()){setCount(type,old);pendingStone=-1;throw new IOException("Chưa lưu được túi quà; chưa trừ quà.");}
  if(!recoverLoot()){c.popup.notice("Đang lưu quà","Túi đã mở. Phần thưởng đang chờ lưu; thử lại trước khi dùng vật phẩm.");return;}
  rewards=new int[n];System.arraycopy(next,0,rewards,0,n);c.bag.list();show(type);
 }
 int valueWithoutLoad(int type){return GiftBoxRules.special(type)?special[type-6]:type==1?bags:tiers[type-3];}
 void openMany(int type,int quantity){if(c.net.giftBoxesCap){openBoxOnline(type,quantity);return;}boolean tier=DungeonGiftRules.bag(type);if(tier&&!c.net.giftTiersCap){c.popup.notice("Mở quà","Cập nhật backend và SQL túi quà theo cấp.");return;}if(!tier&&!c.net.giftBatchCap){c.popup.notice("Mở nhiều quà","Cập nhật máy chủ để mở nhiều quà.");return;}if(quantity<1||quantity>value(type)||tier&&quantity>DungeonGiftRules.BATCH){c.message("Sai số lượng quà");return;}if(c.net.busy||c.net.pending.length()>0){c.message("Đang xử lý. Thử lại sau một chút.");return;}if(requestKey.length()==0||requestType!=type||requestQuantity!=quantity)requestKey=c.nextEconomyKey();requestType=type;requestQuantity=quantity;c.net.request(tier?"giftmanytiers":"giftmany");}
 int pages(){return Math.max(1,(rewards.length/2+3)/4);}
 void clearRewardArt(){for(int i=0;i<rewardArt.length;i++)rewardArt[i]=null;}
 void nextRewards(){changePage(1);}
 void changePage(int direction){if(pages()>1){rewardPage=(rewardPage+direction+pages())%pages();clearRewardArt();}}
 void read(DataInputStream in,boolean exp)throws IOException{int count=in.readUnsignedByte();if(count>19)throw new IOException("Sai quà");int[] next=new int[count*2];for(int i=0;i<next.length;i+=2){next[i]=in.readUnsignedByte();next[i+1]=in.readInt();if((next[i]>5&&(next[i]<10||next[i]>27))||next[i+1]<1)throw new IOException("Sai phần thưởng");}if(exp){c.vip.read(in);c.angels.read("angelstock",in);}rewards=next;requestKey="";show(requestType);c.bag.list();}
 // Quest parcel rewards use a different ID space; normalize only for display.
 static final int QUEST_REWARD=30;
 void showQuest(int[] counts){rewards=GiftBoxRules.pairs(counts);for(int i=0;i<rewards.length;i+=2)rewards[i]+=QUEST_REWARD;showResult("Đã mở quà");}
 void show(int type){showResult(type==0?"Hòm quà theo cấp":DungeonGiftRules.bag(type)||GiftBoxRules.special(type)?name(type):"Sử dụng thẻ VIP");}
 void showResult(String heading){rewardPage=0;clearRewardArt();if(rewards.length==0){c.popup.notice(heading,"Đã mở quà. Không có vật phẩm nhận thêm.");return;}c.popup.notice(heading,"Bạn nhận được vật phẩm sau:");showing=true;}
 String rewardName(int type,int n){if(type>=QUEST_REWARD)return QuestGifts.NAMES[type-QUEST_REWARD];if(type==28)return c.bag.itemName(n/100,n%100);if(type==9||type>=6&&type<=8)return GiftBoxRules.name(type);int stock=DungeonGiftRules.stock(type);return stock>=0?AngelRules.NAMES[stock]:type>=10&&type<=18?VipRules.cardName(type-10):type==0?"Hòm quà Lv "+n:type==1?"Xu":type==2?"Đá cường hóa Lv1":type==3?"Đá cường hóa Lv2":type==4?"Thẻ VIP cũ":"VIP cũ (lịch sử)";}
 Image walletIcon(boolean money){if(c.walletCoin==null)c.walletCoin=c.combatRoomArt("wallet-coin");if(c.walletMoney==null)c.walletMoney=c.combatRoomArt("wallet-money");return money?c.walletMoney:c.walletCoin;}
 Image rewardIcon(int type,int amount){
  if(type>=QUEST_REWARD){int t=type-QUEST_REWARD;if(t==0)return walletIcon(false);if(t==1)return null;if(t>=2&&t<=6)return c.stoneShop.icon(t-2);if(t==7||t==8)return c.stoneShop.icon(t-2);if(t==9)return c.vip.cardIcon(0);if(t==10)return icon(1);return walletIcon(true);}
  if(type==28)return c.bag.itemIcon(amount/100,amount%100);
  if(type==9)return walletIcon(true);if(type==1)return walletIcon(false);
  int grade=GiftBoxRules.grade(type);if(grade>=0)return c.stoneShop.icon(grade);
  int stock=DungeonGiftRules.stock(type);return stock>=0?c.loadout.icon(AngelRules.IDS[stock]):type>=10&&type<=18?c.vip.cardIcon(type-10):type==0?icon(0):type>=4?icon(2):null;
 }
 Image fittedReward(int slot,int type,int amount){Image im=rewardArt[slot];if(im!=null)return im;im=rewardIcon(type,amount);if(im==null)return null;int w=im.getWidth(),h=im.getHeight(),max=24*c.s;if(w>max||h>max){int dw=Math.max(1,Math.min(max,w*max/h)),dh=Math.max(1,h*dw/w);im=NativeUi.fit(im,dw,dh,0);}rewardArt[slot]=im;return im;}
 String rewardQuantity(int type,int amount){return type==0?"Nhận trong Túi":type==28?"x1":type==QUEST_REWARD+1?"+"+amount+" EXP":type>=10&&type<=18?"x"+amount+" / +"+((type-9)*100)+" EXP":"x"+amount;}
 Image gold(){if(gold==null)gold=c.combatRoomArt("result-gold");return gold;}
 String dungeonDescription(){return dungeonDescription(1);}
 String dungeonDescription(int lv){boolean online=c.onlineAccount();int lo=DungeonGiftRules.stone(online?onlineLo:20,lv),hi=DungeonGiftRules.stone(online?onlineHi:70,lv);StringBuffer b=new StringBuffer("Đá Lv2 x"+lo+"-"+hi+".");if(online)b.append("\nThẻ VIP: ").append(onlineVip).append("%.");b.append("\nMỗi đạo cụ x1-").append(DungeonGiftRules.max(lv)).append(":");b.append("\nThánh/Khiết/Sát: ").append(DungeonGiftRules.chance(lv,0)).append("% mỗi loại");b.append("\nHồi sinh: ").append(DungeonGiftRules.chance(lv,3)).append("%");for(int j=4;j<9;j++)b.append("\n").append(AngelRules.NAMES[j]).append(": ").append(DungeonGiftRules.chance(lv,j)).append("%");return b.toString();}
 static int[] readPairs(DataInputStream in,int max)throws IOException{int n=in.readUnsignedByte();if(n>max)throw new IOException("Sai quà");int[] p=new int[n*2];for(int i=0;i<p.length;i+=2){p[i]=in.readUnsignedByte();p[i+1]=in.readInt();if(p[i]>28||p[i+1]<=0)throw new IOException("Sai quà");}return p;}
 void readBoxStock(DataInputStream in)throws IOException{readStock(in);for(int i=0;i<4;i++){onlineSpecial[i]=in.readInt();if(onlineSpecial[i]<0||onlineSpecial[i]>999999)throw new IOException("Sai hộp quà");}overflow=readPairs(in,28);overflowKey=in.readUTF();if(c.mode==8)c.bag.list();}
 void openBoxOnline(int type,int count){if(!stockLoaded){c.message("Đang tải túi quà, thử lại.");return;}if(overflow.length>0){offerOverflow();return;}if(count<1||count>DungeonGiftRules.BATCH||count>value(type)||(type==9||type==0)&&count!=1){c.popup.notice("Mở quà","Số lượng không hợp lệ (thời trang mở từng hộp).");return;}if(c.net.busy||c.net.pending.length()>0)return;if(requestKey.length()==0||requestType!=type||requestQuantity!=count)requestKey=c.nextEconomyKey();requestType=type;requestQuantity=count;c.net.request("giftboxopen");}
 void finishBox(int type){overflowPrompted=false;show(type);}
 void closeResult(){showing=false;clearRewardArt();c.popup.dismiss();if(overflow.length>0&&!overflowPrompted)offerOverflow();}
 void offerOverflow(){overflowPrompted=true;StringBuffer msg=new StringBuffer("Vật phẩm đã đầy, còn dư:\n");for(int i=0;i<overflow.length;i+=2)msg.append(GiftBoxRules.name(overflow[i])).append(" x").append(overflow[i+1]).append('\n');long n=GiftBoxRules.overflowValue(overflow);if(n==0)msg.append("Xu vượt giới hạn không thể đổi thành xu.\n");msg.append("Đổi toàn bộ phần dư thành ").append(Math.min(n,Math.max(0,999999-c.coins))).append(" xu?");if(c.coins+n>999999)msg.append("\nVí xu giới hạn 999.999. Phần vượt sẽ mất nếu đổi.");c.popup.open("Túi vật phẩm đầy",msg.toString(),new String[]{"Đổi xu","Bỏ phần dư","Để sau"},QuestInventory.OVERFLOW);}
 void resolveOverflow(boolean yes){if(overflow.length==0)return;try{if(c.onlineAccount()){if(c.net.busy||c.net.pending.length()>0){offerOverflow();return;}convert=yes;c.net.request("giftboxresolve");}else GiftBoxLocal.resolve(this,yes);}catch(Exception e){c.popup.notice("Chưa đổi được",e.getMessage());}}
 void converted(int amount,boolean yes){overflowPrompted=false;if(yes&&amount>0){rewards=new int[]{1,amount};showResult("Đã đổi phần dư");}else c.popup.notice("Phần thưởng",yes?"Đã đổi phần dư: 0 xu.":"Đã bỏ phần dư.");}
 int resultTop(){return c.wideLayout==null?18:8;}
 int resultHeight(){return c.wideLayout==null?204:164;}
 int pageY(){return resultTop()+resultHeight()-49;}
 int okY(){return resultTop()+resultHeight()-31;}
 void draw(){NativePopup p=c.popup;if(p.frame==null){p.frame=c.combatRoomArt("settings743-popup");p.button=c.combatRoomArt("popup751-button");p.close=c.combatRoomArt("bag715-close");}p.width=292;p.height=resultHeight();p.left=14;p.top=resultTop();p.choiceCount=1;p.rows=p.visibleRows=0;
  c.all();boolean oldDirect=c.wideLayout!=null&&c.wideLayout.direct;if(c.wideLayout!=null)c.wideLayout.direct=true;
  try{
   c.img(p.fitFrame(),p.left,p.top);c.pcCenter(c.pcShort(p.title,250),160,p.top+9);c.pcCenter("Bạn nhận được vật phẩm sau:",160,p.top+31);
   int rowH=c.wideLayout==null?45:34,step=rowH+(c.wideLayout==null?5:3),first=p.top+(c.wideLayout==null?58:42);
   for(int i=0;i<4&&rewardPage*4+i<rewards.length/2;i++){
    int at=(rewardPage*4+i)*2,type=rewards[at],amount=rewards[at+1],x=25+i%2*136,y=first+i/2*step;
    c.rect(x,y,133,rowH,0x8c693a);Image im=fittedReward(i,type,amount);if(im!=null)c.img(im,x+4+(24-im.getWidth()/c.s)/2,y+(rowH-im.getHeight()/c.s)/2);else if(type==QUEST_REWARD+1)c.pcCenter("EXP",x+16,y+(rowH-10)/2);
    String name=rewardName(type,amount);int cut=name.length();while(cut>1&&c.pcWidth(name.substring(0,cut))>96)cut--;if(cut<name.length()){int space=name.lastIndexOf(' ',cut);if(space>0)cut=space;}
    c.pcText(c.pcShort(name.substring(0,cut),96),x+31,y+2);if(cut<name.length())c.pcText(c.pcShort(name.substring(cut).trim(),96),x+31,y+12);
    c.pcText(c.pcShort(rewardQuantity(type,amount),96),x+31,y+rowH-12);
   }
   if(pages()>1)c.pcCenter("<  9: "+(rewardPage+1)+"/"+pages()+"  >",160,pageY());
   int w=p.buttonWidth("Đồng ý"),x=(320-w)/2,y=okY();c.img(p.fittedButton(0,w),x,y);c.pcCenter("Đồng ý",160,y+5);c.drawSelectionGlow(x-1,y-1,w+2,24);
  }finally{if(c.wideLayout!=null)c.wideLayout.direct=oldDirect;}
 }
 void resultPointer(int x,int y){if(pages()>1&&y>=pageY()-3&&y<okY()-2){changePage(x<135?-1:1);return;}int w=c.popup.buttonWidth("Đồng ý");if(x>=(320-w)/2-2&&x<=(320+w)/2+2&&y>=okY()-2&&y<=okY()+24)closeResult();}
}
