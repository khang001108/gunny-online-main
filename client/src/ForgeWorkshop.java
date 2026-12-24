import javax.microedition.lcdui.Image;
import javax.microedition.rms.RecordStore;
import java.io.*;
/** Native PC store artwork, fitted proportionally once at build time for each handset. */
final class ForgeWorkshop {
 static final int CONFIRM=-84;
 static final String FEE_STORE="gunny-fusion-fee-day",TRANSFER_FEE_STORE="gunny-transfer-fee-day";
 int skippedTransferDay=-1;boolean transferDayLoaded;
 int skippedFeeDay=-1;boolean feeDayLoaded;
 int feeAmount(){return c.economy.supplies.settings[4]*quantity;}
 int today(){return QuestBook.day(System.currentTimeMillis());}
 boolean skipFeeToday(){if(!feeDayLoaded){feeDayLoaded=true;try{RecordStore r=RecordStore.openRecordStore(FEE_STORE,true);try{if(r.getNumRecords()>0)skippedFeeDay=new DataInputStream(new ByteArrayInputStream(r.getRecord(1))).readInt();}finally{r.closeRecordStore();}}catch(Exception ignored){}}return skippedFeeDay==today();}
 void rememberFeeToday(){skippedFeeDay=today();feeDayLoaded=true;try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream data=new DataOutputStream(bytes);data.writeInt(skippedFeeDay);byte[] b=bytes.toByteArray();RecordStore r=RecordStore.openRecordStore(FEE_STORE,true);try{if(r.getNumRecords()==0)r.addRecord(b,0,b.length);else r.setRecord(1,b,0,b.length);}finally{r.closeRecordStore();}}catch(Exception ignored){}}
 boolean skipTransferToday(){if(!transferDayLoaded){transferDayLoaded=true;try{RecordStore r=RecordStore.openRecordStore(TRANSFER_FEE_STORE,true);try{if(r.getNumRecords()>0)skippedTransferDay=new DataInputStream(new ByteArrayInputStream(r.getRecord(1))).readInt();}finally{r.closeRecordStore();}}catch(Exception ignored){}}return skippedTransferDay==today();}
 void rememberTransferToday(){skippedTransferDay=today();transferDayLoaded=true;try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream data=new DataOutputStream(bytes);data.writeInt(skippedTransferDay);byte[] b=bytes.toByteArray();RecordStore r=RecordStore.openRecordStore(TRANSFER_FEE_STORE,true);try{if(r.getNumRecords()==0)r.addRecord(b,0,b.length);else r.setRecord(1,b,0,b.length);}finally{r.closeRecordStore();}}catch(Exception ignored){}}
 final ForgeScreen forge;final PhoneCanvas c;
 int grade=1,quantity=1,charm,selection,focus,stage,sourceKind,source=-1,target=-1;
 int sourceRank,sourceProgress,targetRank,targetProgress;
 long transferFxStart,transferFxUntil;int fxKind,fxSource=-1,fxTarget=-1,fxRank;
 final int[] kinds=new int[ForgeRules.SLOTS],items=new int[ForgeRules.SLOTS];int count;
 String requestKey="",sentOperation="",requestQuote="";
 static final int[] FUSION_ITEMS={0,1,2,3,4,15,17};
 final Image[][] tabArt=new Image[3][2];final Image[] stones=new Image[5],smallStones=new Image[5],smallSupplies=new Image[5];
 Image ingredient,result,arrows,transferSlot,fusionAction,transferAction,fusionPercent,fusionFill;
 ForgeWorkshop(ForgeScreen f){forge=f;c=f.c;}
 int height(){return c.wideLayout==null?240:180;}
 int top(){return forge.gridY();}
 int pageSize(){return ForgeScreen.PAGE_SIZE;}
 boolean sending(){return c.net.operation.equals("fusepc")||c.net.operation.equals("transferpc")||c.net.pending.equals("fusepc")||c.net.pending.equals("transferpc");}
 boolean locked(){return sending()||requestKey.length()>0;}
 void reset(){if(locked())return;selection=focus=stage=0;source=target=-1;quantity=1;if(forge.tab==1)grade=1;transferFxUntil=0;}
 int rank(int kind,int item){return ForgeRules.rank(c.economy.ranks(),c.gender,kind,item);}
 int progress(int kind,int item){return c.economy.progress()[ForgeRules.index(c.gender,kind,item)];}
 String rate(){int n=ForgeExchangeRules.chance(grade,charm,c.economy.supplies.settings);return n/100+(n%100==0?"":"."+(n%100<10?"0":"")+n%100);}
 void refresh(){count=0;for(int kind=0;kind<7;kind++)if(ForgeRules.allowed(kind)&&(stage==0||kind==sourceKind))for(int item=0;item<GarmentCatalog.count(c.gender,kind);item++)if(c.inventory.owns(kind,item)&&(kind!=0||ShopCatalog.weapon(item))&&(stage==0?rank(kind,item)>0:item!=source&&rank(kind,item)<sourceRank)){kinds[count]=kind;items[count++]=item;}selection=Math.min(selection,Math.max(0,count-1));}
 void releaseArt(){ingredient=result=arrows=transferSlot=fusionAction=transferAction=fusionPercent=fusionFill=null;for(int i=0;i<5;i++)stones[i]=smallStones[i]=smallSupplies[i]=null;for(int i=0;i<3;i++)tabArt[i][0]=tabArt[i][1]=null;}
 void load(){if(stones[0]!=null)return;for(int i=0;i<5;i++){stones[i]=c.combatRoomArt("forgepc-stone-"+i);smallStones[i]=NativeUi.fit(stones[i],16*c.s,16*c.s,0);if(i==0)smallSupplies[0]=c.stoneShop.icon(15);}for(int i=0;i<3;i++)for(int j=0;j<2;j++)tabArt[i][j]=c.combatRoomArt("forgepc-tab-"+i+"-"+j);
  ingredient=c.combatRoomArt("forgepc-fusion-ingredient");result=NativeUi.fit(forge.equipment,45*c.s,44*c.s,3*c.s);arrows=c.combatRoomArt("forgepc-transfer-arrows");transferSlot=NativeUi.fit(forge.equipment,46*c.s,47*c.s,3*c.s);fusionAction=c.combatRoomArt("forgepc-fusion-action");transferAction=c.combatRoomArt("forgepc-transfer-action");}
 // Original open-ended PC tabs touch each other and meet the workspace rim.
 static final int TAB_WIDTH=26,TAB_HEIGHT=46;
 int tabX(){return forge.contentX(35)-TAB_WIDTH+2;}
 int tabY(int i){return forge.panelY()+6+i*(TAB_HEIGHT-1);}
 int tabAt(int position){return position==0?0:position==1?2:1;}
 int nextTab(int current,int direction){return tabAt((tabAt(current)+direction+3)%3);}
 int tabLeft(int position){return tabX()+(tabAt(position)==forge.tab?0:-2);}
 void inactiveTabs(){
  load();for(int i=0;i<3;i++){int id=tabAt(i);if(id!=forge.tab)c.img(tabArt[id][1],tabLeft(i),tabY(i));}
 }
 void activeTab(){
  load();int selected=tabAt(forge.tab),x=tabX(),y=tabY(selected);
  Image panel=forge.tab==0?forge.left:forge.themeLeft;
  c.part(panel,4,y+4-forge.panelY(),4,TAB_HEIGHT-8,forge.contentX(35),y+4,false);
  c.img(tabArt[forge.tab][0],x,y);
  if(forge.tabsFocused){int pos=tabAt(forge.tabSelection);c.drawSelectionGlow(tabLeft(pos),tabY(pos),TAB_WIDTH,TAB_HEIGHT);}
 }
 boolean tabPointer(int x,int y){for(int i=0;i<3;i++){int left=tabLeft(i);if(x>=left&&x<left+TAB_WIDTH&&y>=tabY(i)&&y<tabY(i)+TAB_HEIGHT){forge.changeTab(tabAt(i));return true;}}return false;}

 String selectedName(){if(forge.tab==1){int type=FUSION_ITEMS[selection];return type==17?"Bùa vàng 25% x"+c.economy.material(type):StoneShop.NAMES[type];}return count>0?c.bag.itemName(kinds[selection],items[selection]):"Chưa có món phù hợp";}
 void draw(){
  forge.load();load();c.economy.supplies.refresh();if(forge.tab==2)refresh();selection=Math.min(selection,Math.max(0,(forge.tab==1?FUSION_ITEMS.length:count)-1));
  forge.beginPage(selectedName());
  try{
   if(forge.tab==1)drawFusion();else drawTransfer();
   c.img(forge.tab==1?fusionAction:transferAction,forge.contentX(69),actionY());
   if(requestKey.length()>0)c.pcCenter("Thử lại",forge.contentX(103),actionY()+5);
   if(focus==1&&!forge.tabsFocused)c.drawSelectionGlow(forge.contentX(69),actionY(),68,20);
   int size=forge.tab==1?FUSION_ITEMS.length:count,first=selection/pageSize()*pageSize();
   for(int n=0;n<pageSize();n++){
    int i=first+n;Image icon=null;String amount=null;
    if(i<size){if(forge.tab==1){int type=FUSION_ITEMS[i];icon=c.stoneShop.icon(type);amount=GiftBag.quantity(c.economy.material(type));}else icon=c.bag.itemIcon(kinds[i],items[i]);}
    forge.gridSlot(n,icon,amount,focus==0&&i==selection&&size>0);

   }
   forge.pages(selection/pageSize(),size);
   if(forge.info)drawInfo();forge.drawTouchGhost();
  }finally{forge.endPage();}
 }
 // Same black item tooltip used by the Strengthen tab and the bag.
 int[] infoAnchor(){
  if(focus==0){int n=selection%pageSize();return new int[]{forge.gridX(n),forge.gridRowY(n),25,25};}
  if(forge.tab==1&&(focus==3||focus==4))return new int[]{forge.contentX(focus==4?fusionSupplyX():charmIconX()),suppliesY(),focus==4?16:charmCheckX()+10-charmIconX(),16};
  return new int[]{forge.contentX(69),actionY(),68,20};
 }
 void drawInfo(){
  int[] anchor=infoAnchor();
  if(forge.tab==1){
   int type=focus==0?FUSION_ITEMS[selection]:focus==3?17:focus==4?15:-1;
   if(type>=0&&type<5){
    String detail=type==4?"Đá Lv5 là cấp tối đa.":"Dung luyện 4 đá Lv"+(type+1)+" thành 1 đá Lv"+(type+2)+".";
    if(type<4){int chance=ForgeExchangeRules.chance(type+1,charm,c.economy.supplies.settings);detail+="\nTỷ lệ: "+formatChance(chance)+"%.";}
    c.tooltip.goods(StoneShop.NAMES[type],"Đá cường hóa",detail+"\nCó: "+c.economy.material(type),anchor);return;
   }
   if(type==15||type==17){c.tooltip.goods(StoneShop.NAMES[type],type==15?"Nguyên liệu":"Bùa dung luyện",c.stoneShop.description(type),anchor);return;}
   c.tooltip.goods("Dung luyện đá","Tiệm rèn","4 đá cùng cấp + 1 Ngưng Tụ.\nTỷ lệ: "+rate()+"%.\nBùa vàng: +25 điểm %.\nTối đa 100%.\nThất bại mất 2 đá.\nPhí: "+c.economy.supplies.settings[4]+" xu/lần.\nBùa, xu và Ngưng Tụ vẫn tiêu hao.\nQ: đổi số lần.",anchor);return;
  }
  if(focus==0&&count>0){c.tooltip.draw(kinds[selection],items[selection],anchor);return;}
  c.tooltip.goods("Di chuyển cường hóa","Tiệm rèn","Hai trang bị cùng loại.\nNguồn phải có cấp cao hơn món nhận.\nNguồn về +1.\nChuyển cấp rèn sang món nhận.\nTiến độ về 0.\nPhí: 40.000 xu.\nKhông hoán đổi hay hoàn đá.",anchor);
 }
 String formatChance(int chance){return chance/100+(chance%100==0?"":"."+(chance%100<10?"0":"")+chance%100);}
 void workRow(int normal,String text,int rowFocus){c.pcText(c.pcShort(text,128),forge.contentX(40),forge.workY(normal));if(focus==rowFocus&&!forge.tabsFocused)c.drawSelectionGlow(forge.contentX(39),forge.workY(normal)-1,106,13);}
 int workTop(){return forge.panelY();}
 int actionY(){return workTop()+(forge.compact()?(forge.tab==1?125:129):151);}
 int rateY(){return resultY()+result.getHeight()/c.s;}
 int suppliesY(){return workTop()+(forge.compact()?107:133);}
 static final int FUSION_RATE_W=68;
 int feeX(){return 68;}
 int fusionSupplyX(){return 40;}
 int charmIconX(){return 139;}
 int charmCheckX(){return 156;}
 void drawFusionFx(int rx,int ry,int rw,int rh){
  long now=System.currentTimeMillis();if(now>=forge.successUntil||now<forge.animStart)return;
  int elapsed=(int)(now-forge.animStart),frame=Math.min(5,elapsed*6/1100);
  c.part(forge.glow,frame*60,0,60,60,rx+rw/2-30,ry+rh/2-30,false);
  for(int i=0;i<4;i++){int phase=(elapsed/100+i*2)%8;int dx=phase<3?phase*20:phase<5?40:phase<7?40-(phase-4)*20:0;int dy=phase<3?0:phase<5?(phase-2)*20:phase<7?40:20;c.img(forge.star,rx+rw/2-23+dx,ry+rh/2-23+dy);}
 }
 void fusionRateBar(){
  if(fusionPercent==null){fusionPercent=NativeUi.fit(forge.percent,FUSION_RATE_W*c.s,10*c.s,3*c.s);fusionFill=NativeUi.fit(forge.fill,(FUSION_RATE_W-6)*c.s,6*c.s,2*c.s);}
  int x=feeX(),y=suppliesY()+3,chance=ForgeExchangeRules.chance(grade,charm,c.economy.supplies.settings);
  c.img(fusionPercent,forge.contentX(x),y);int w=(FUSION_RATE_W-6)*chance/10000;
  if(w>0)c.part(fusionFill,0,0,w,6,forge.contentX(x+3),y+2,false);
  String value=formatChance(chance)+"%",label="Tỉ lệ: "+value;
  if(c.pcWidth(label)>FUSION_RATE_W-2)label=value;
  c.pcCenter(label,forge.contentX(x+FUSION_RATE_W/2),y);
 }

 int resultX(){return forge.contentX(35)+67-result.getWidth()/c.s/2;}
 int resultY(){return workTop()+(forge.compact()?85:99)-result.getHeight()/c.s/2;}
 int ingredientX(int i){return forge.contentX((forge.compact()?51:41)+i*(forge.compact()?28:34));}
 void drawFusion(){
  int y=workTop();
  int owned=c.economy.material(grade-1),ingredientsY=y+(forge.compact()?20:23);
  for(int i=0;i<4;i++){int x=ingredientX(i);c.img(ingredient,x,ingredientsY);if(owned>i)forge.centerIcon(smallStones[grade-1],x,ingredientsY,22,22);}
  int rx=resultX(),ry=resultY(),rw=result.getWidth()/c.s,rh=result.getHeight()/c.s;
  c.img(result,rx,ry);forge.centerIcon(stones[grade],rx,ry,rw,rh);drawFusionFx(rx,ry,rw,rh);
  fusionRateBar();
  int supply=suppliesY(),fee=feeX();
  forge.centerIcon(smallSupplies[0],forge.contentX(fusionSupplyX()),supply,16,16);
  forge.centerIcon(c.stoneShop.icon(17),forge.contentX(charmIconX()),supply,16,16);
  c.ui.checkbox(charm==5,forge.contentX(charmCheckX()),supply+3,10);
  if(!forge.tabsFocused){
   if(focus==2)c.drawSelectionGlow(forge.contentX(fee),supply,FUSION_RATE_W,16);
   else if(focus==3)c.drawSelectionGlow(forge.contentX(charmIconX()),supply,charmCheckX()+10-charmIconX(),16);
   else if(focus==4)c.drawSelectionGlow(forge.contentX(fusionSupplyX()),supply,16,16);
  }
 }

 boolean transferFxActive(){return fxSource>=0&&fxTarget>=0&&System.currentTimeMillis()<transferFxUntil;}
 void startTransferFx(){
  fxKind=sourceKind;fxSource=source;fxTarget=target;fxRank=sourceRank;
  transferFxStart=System.currentTimeMillis();transferFxUntil=transferFxStart+1100;
  forge.animStart=transferFxStart;forge.successUntil=0;forge.riseStart=0;
  forge.resultKind=1;forge.resultUntil=transferFxStart+1800;forge.info=false;c.toastTicks=0;
 }
 void drawTransfer(){
  int y=workTop(),sx=forge.contentX(40),tx=forge.contentX(120),sy=y+36;
  boolean fx=transferFxActive();long now=System.currentTimeMillis();
  c.pcCenter("Di chuyển thuộc tính",forge.contentX(103),y+8);
  c.img(transferSlot,sx,sy);c.img(transferSlot,tx,sy);c.img(arrows,forge.contentX(90),y+51);
  if(fx||source>=0)forge.centerIcon(c.bag.itemIcon(fx?fxKind:sourceKind,fx?fxSource:source),sx,sy,46,47);else c.pcCenter("Trang bị",forge.contentX(63),y+54);
  if(fx||target>=0)forge.centerIcon(c.bag.itemIcon(fx?fxKind:sourceKind,fx?fxTarget:target),tx,sy,46,47);else c.pcCenter("Trang bị",forge.contentX(143),y+54);
  c.pcCenter(fx?"+1":source<0?"Nguồn":"+"+sourceRank,forge.contentX(63),y+85);
  c.pcCenter(fx?"+"+fxRank:target<0?"Nhận":"+"+targetRank,forge.contentX(143),y+85);
  if(!forge.compact())c.pcCenter("Di chuyển thuộc tính",forge.contentX(103),y+103);
  String feeLabel="Chi phí:",feeText="40.000";
  int feeWidth=c.pcWidth(feeLabel)+5+14+c.pcWidth(feeText),feeLeft=forge.contentX(103)-feeWidth/2,feeY=y+(forge.compact()?111:119);
  c.pcText(feeLabel,feeLeft,feeY);feeLeft+=c.pcWidth(feeLabel)+5;
  if(c.walletCoin!=null)c.img(c.walletCoin,feeLeft,feeY-1);
  c.pcText(feeText,feeLeft+14,feeY);
  if(fx){
   forge.drawForgeBurst(tx+23,sy+23,now,transferFxStart);
   forge.drawRankRise(fxRank,tx+23,sy+23,now,transferFxStart);
   forge.drawRankRise(1,sx+23,sy+23,now,transferFxStart);
  }
 }
 void previewFusionStone(){if(selection>=0&&selection<4)grade=selection+1;}
 void pick(){if(forge.tab==2&&transferFxActive())return;if(forge.tab==1){if(selection<4){previewFusionStone();focus=3;}else if(selection==6){focus=3;}else forge.info=true;return;}refresh();if(count==0)return;if(stage==0){sourceKind=kinds[selection];source=items[selection];sourceRank=rank(sourceKind,source);sourceProgress=progress(sourceKind,source);target=-1;stage=1;selection=0;}else{target=items[selection];targetRank=rank(sourceKind,target);targetProgress=progress(sourceKind,target);focus=1;}}
 void quantity(){if(locked())return;c.quests.gifts.quantityPicker.openCustom("Số lần dung luyện",1000,new InlineText.Done(){public void accept(String value){try{int n=Integer.parseInt(value);if(n<1||n>1000)throw new NumberFormatException();quantity=n;}catch(NumberFormatException e){c.popup.notice("Số lượng","Nhập từ 1 đến 1000.");}}});}
 void check(){
  if(c.net.roomId>0)throw new IllegalArgumentException("Rời phòng trước khi rèn");
  if(c.onlineAccount()&&c.net.forgeExchangeVersion<3)throw new IllegalArgumentException("Cần cập nhật máy chủ Tiệm Rèn");
  if(forge.tab==1)ForgeExchangeRules.fusion(grade,quantity,charm,c.economy.material(grade-1),c.economy.material(grade),c.onlineAccount()?c.economy.supplies.online:c.economy.supplies.local,c.coins,c.economy.supplies.settings);
  else{
   if(source<0||target<0)throw new IllegalArgumentException("Chọn đủ món nguồn và món nhận");
   ForgeExchangeRules.transfer(sourceKind,source,target,sourceRank,sourceProgress,targetRank,targetProgress);
   if(c.coins<40000)throw new IllegalArgumentException("Cần 40.000 xu để dịch chuyển");
   if(rank(sourceKind,source)!=sourceRank||progress(sourceKind,source)!=sourceProgress||rank(sourceKind,target)!=targetRank||progress(sourceKind,target)!=targetProgress)throw new IllegalArgumentException("Cấp rèn đã thay đổi, hãy chọn lại");
  }
 }
 void confirm(){
  if(sending()||forge.tab==2&&transferFxActive())return;
  if(requestKey.length()>0){submit();return;}
  if(forge.tab==1){if(System.currentTimeMillis()<forge.nextAt)return;try{check();if(skipFeeToday()){submit();return;}c.popup.open("Dung luyện đá","Phí dung luyện: "+feeAmount()+" xu",new String[]{"Hủy","Thực hiện"},CONFIRM);}catch(IllegalArgumentException e){c.popup.notice("Tiệm rèn",e.getMessage());}return;}
  try{
   check();if(skipTransferToday()){submit();return;}String detail="Nguồn: "+c.bag.itemName(sourceKind,source)+"\n+"+sourceRank+" → +1\nNhận: "+c.bag.itemName(sourceKind,target)+"\n+"+targetRank+" → +"+sourceRank+"\nPhí: 40.000\nTiến độ về 0. Chỉ chuyển cấp rèn.\nKhông hoán đổi, cộng dồn hay hoàn đá.";
   c.popup.open("Dịch chuyển cường hóa",detail,new String[]{"Hủy","Thực hiện"},CONFIRM);
  }catch(IllegalArgumentException e){c.popup.notice("Tiệm rèn",e.getMessage());}
 }
 void submit(){
  if(sending()||c.net.pending.length()>0)return;
  try{
   if(requestKey.length()==0)check();
   if(c.onlineAccount()){
    if(requestKey.length()==0){requestKey=c.nextEconomyKey();requestQuote=c.economy.supplies.quote();}
    sentOperation=forge.tab==1?"fusepc":"transferpc";
    c.net.exchangeCharm=charm;c.net.forgeQuote=requestQuote;c.net.exchangeGrade=grade;c.net.exchangeQuantity=quantity;c.net.exchangeKind=sourceKind;c.net.exchangeSource=source;c.net.exchangeTarget=target;
    c.net.exchangeRank=sourceRank;c.net.exchangeProgress=sourceProgress;c.net.exchangeTargetRank=targetRank;c.net.exchangeTargetProgress=targetProgress;
    c.net.forgeExchangeKey=requestKey;c.net.request(sentOperation);
   }else{
    if(forge.tab==1){if(!c.economy.fuseStones(grade,quantity,charm))return;}
    else c.economy.transferForge(sourceKind,source,target,sourceRank,sourceProgress,targetRank,targetProgress);
    complete();
   }
  }catch(IllegalArgumentException e){c.popup.notice("Tiệm rèn",e.getMessage());}
 }
 void complete(){
  boolean fusion=sentOperation.equals("fusepc")||sentOperation.length()==0&&forge.tab==1;
  if(!fusion)startTransferFx();
  requestKey="";sentOperation="";source=target=-1;stage=0;forge.refresh();ForgeSupplies stock=c.economy.supplies;
  if(fusion){
   if(stock.attempts<1||stock.successes<0||stock.successes>stock.attempts){c.popup.notice("Tiệm rèn","Kết quả dung luyện không hợp lệ. Hãy tải lại túi.");return;}
   focus=1;forge.info=false;forge.animStart=System.currentTimeMillis();forge.nextAt=forge.animStart+1100;
   forge.resultKind=stock.successes>0?1:-1;forge.successUntil=stock.successes>0?forge.animStart+1100:0;forge.resultUntil=forge.animStart+1800;
   if(stock.attempts==1)c.message(stock.successes==1?"Nhận 1 đá Lv"+(grade+1):"Thất bại: mất 2 đá");
   else c.message("Thành công: "+stock.successes+" / Thất bại: "+(stock.attempts-stock.successes));
   return;
  }
  selection=focus=0;
 }
 void failed(boolean definitive){if(definitive){requestKey="";sentOperation="";c.economy.supplies.loaded=false;if(forge.tab==2){source=target=-1;stage=selection=0;}}focus=1;}
 void nextPage(){
  if(locked())return;
  int size=forge.tab==1?FUSION_ITEMS.length:count,pages=Math.max(1,(size+pageSize()-1)/pageSize());
  if(pages>1)selection=((selection/pageSize()+1)%pages)*pageSize();
  focus=0;if(forge.tab==1)previewFusionStone();
 }
 void key(int key,int dir,boolean ok){
  if(locked()){if(ok&&!sending())submit();else if(!sending()&&key==-7)forge.leave();return;}
  if(key==-6){forge.info=!forge.info;return;}
  if(forge.info){forge.info=false;if(key==-7||ok)return;}
  if(forge.tab==1&&(key=='q'||key=='Q')){quantity();return;}
  if(key==-7){if(forge.tab==2&&stage>0){reset();return;}forge.leave();return;}
  if(key==32){nextPage();return;}
  if(dir==1&&focus==0&&selection%ForgeScreen.GRID_COLUMNS==0){forge.focusTabs();return;}
  if(dir!=0){
   if(focus==0){int size=forge.tab==1?FUSION_ITEMS.length:count;if(dir==4){if(selection>=ForgeScreen.GRID_COLUMNS)selection-=ForgeScreen.GRID_COLUMNS;else focus=forge.tab==1?3:1;}else if(dir==8){if(selection+ForgeScreen.GRID_COLUMNS<size)selection+=ForgeScreen.GRID_COLUMNS;else focus=forge.tab==1?3:1;}else selection=Battle.clamp(selection+(dir==1?-1:1),0,Math.max(0,size-1));if(forge.tab==1&&focus==0)previewFusionStone();}
   else if(forge.tab==1){
    if(dir==8)focus=1;
    else if(dir==4){focus=focus==1?3:0;if(focus==0)previewFusionStone();}
    else if(dir==1){if(focus==3)focus=2;else if(focus==2)focus=4;else{forge.tabsFocused=true;forge.tabSelection=forge.tab;}}
    else if(dir==2){focus=focus==4?2:focus==2?3:0;if(focus==0)previewFusionStone();}
   }
   else if(dir==4)focus=0;else if(dir==1||dir==2)focus=focus==1?(dir==1?2:3):1;else focus=0;
  }else if(ok){if(focus==0)pick();else if(focus==1)confirm();else if(forge.tab==1){if(focus==2)quantity();else if(focus==3)charm=charm==0?5:0;else forge.info=true;}else{selection=Battle.clamp(selection+(focus==2?-pageSize():pageSize()),0,Math.max(0,count-1));focus=0;}}
 }
 void touchItem(int slot,boolean drop){if(locked())return;int index=selection/pageSize()*pageSize()+slot,limit=forge.tab==1?FUSION_ITEMS.length:count;if(index<0||index>=limit)return;boolean again=forge.info&&focus==0&&selection==index;selection=index;focus=0;if(drop||again){forge.info=false;pick();}else{if(forge.tab==1)previewFusionStone();forge.info=true;}}
 void pointer(int x,int y){
  if(locked()){if(!sending()&&x>=forge.contentX(69)&&x<forge.contentX(137)&&y>=actionY()&&y<actionY()+20)submit();return;}
  if(forge.info){forge.info=false;return;}
  if(forge.closeHit(x,y)){forge.leave();return;}
  x-=ForgeScreen.CONTENT_OFFSET_X; // Match the translated content, not the fixed sidebar/header.
  if(x>=69&&x<137&&y>=actionY()&&y<actionY()+20){focus=1;confirm();return;}
  int slot=forge.gridIndex(x+ForgeScreen.CONTENT_OFFSET_X,y);if(slot>=0){int index=selection/pageSize()*pageSize()+slot;if(index<(forge.tab==1?FUSION_ITEMS.length:count)){selection=index;focus=0;pick();}return;}
  int direction=forge.pageDirection(x+ForgeScreen.CONTENT_OFFSET_X,y);if(direction!=0){selection=Battle.clamp(selection+direction*pageSize(),0,Math.max(0,(forge.tab==1?FUSION_ITEMS.length:count)-1));focus=0;if(forge.tab==1)previewFusionStone();return;}
  if(x<39||x>=170)return;
  if(forge.tab==1&&y>=suppliesY()&&y<suppliesY()+16){
   if(x>=charmIconX()&&x<charmCheckX()+10){focus=3;charm=charm==0?5:0;}
   else if(x>=fusionSupplyX()&&x<fusionSupplyX()+17){focus=4;forge.info=true;}
   else if(x>=feeX()&&x<feeX()+FUSION_RATE_W){focus=2;quantity();}
   return;
  }
  else if(forge.tab==2&&y>=workTop()+36&&y<workTop()+83){if(x>=40&&x<86)reset();else if(x>=120&&x<166&&source>=0){stage=1;focus=0;}}
 }
}
