import javax.microedition.lcdui.Image;
/** Native PC store artwork, fitted proportionally once at build time for each handset. */
final class ForgeWorkshop {
 static final int CONFIRM=-84;
 final ForgeScreen forge;final PhoneCanvas c;
 int grade=1,quantity=1,charm,selection,focus,stage,sourceKind,source=-1,target=-1;
 int sourceRank,sourceProgress,targetRank,targetProgress;
 final int[] kinds=new int[ForgeRules.SLOTS],items=new int[ForgeRules.SLOTS];int count;
 String requestKey="",sentOperation="",requestQuote="";
 final Image[][] tabArt=new Image[3][2];final Image[] stones=new Image[5],smallSupplies=new Image[5];
 ForgeWorkshop(ForgeScreen f){forge=f;c=f.c;}
 int height(){return c.wideLayout==null?240:180;}
 int top(){return forge.gridY();}
 int pageSize(){return 25;}
 boolean sending(){return c.net.operation.equals("fusepc")||c.net.operation.equals("transferpc")||c.net.pending.equals("fusepc")||c.net.pending.equals("transferpc");}
 boolean locked(){return sending()||requestKey.length()>0;}
 void reset(){if(locked())return;selection=focus=stage=0;source=target=-1;quantity=1;}
 int rank(int kind,int item){return ForgeRules.rank(c.economy.ranks(),c.gender,kind,item);}
 int progress(int kind,int item){return c.economy.progress()[ForgeRules.index(c.gender,kind,item)];}
 String rate(){int n=ForgeExchangeRules.chance(grade,charm,c.economy.supplies.settings);return n/100+(n%100==0?"":"."+(n%100<10?"0":"")+n%100);}
 void refresh(){count=0;for(int kind=0;kind<7;kind++)if(ForgeRules.allowed(kind)&&(stage==0||kind==sourceKind))for(int item=0;item<GarmentCatalog.count(c.gender,kind);item++)if(c.inventory.owns(kind,item)&&(kind!=0||ShopCatalog.weapon(item))&&(stage==0?rank(kind,item)>0:item!=source&&rank(kind,item)<sourceRank)){kinds[count]=kind;items[count++]=item;}selection=Math.min(selection,Math.max(0,count-1));}
 void releaseArt(){for(int i=0;i<5;i++)stones[i]=smallSupplies[i]=null;for(int i=0;i<3;i++)tabArt[i][0]=tabArt[i][1]=null;}
 void load(){if(stones[0]!=null)return;for(int i=0;i<5;i++){stones[i]=c.combatRoomArt("forgepc-stone-"+i);Image icon=c.stoneShop.icon(15+i);if(icon!=null)smallSupplies[i]=NativeUi.fit(icon,12*c.s,12*c.s,0);}for(int i=0;i<3;i++)for(int j=0;j<2;j++)tabArt[i][j]=c.combatRoomArt("forgepc-tab-"+i+"-"+j);}
 int tabY(int i){return (forge.compact()?25:57)+i*(forge.compact()?47:51);}
 void tabs(){load();for(int i=0;i<3;i++){c.img(tabArt[i][i==forge.tab?0:1],6,tabY(i));if((forge.tabsFocused?forge.tabSelection:forge.tab)==i)c.drawSelectionGlow(6,tabY(i),26,46);}}
 boolean tabPointer(int x,int y){if(x<4||x>=33)return false;for(int i=0;i<3;i++)if(y>=tabY(i)&&y<tabY(i)+46){forge.changeTab(i);return true;}return false;}
 String selectedName(){if(forge.tab==1){int type=selection<5?selection:selection+10;return StoneShop.NAMES[type];}return count>0?c.bag.itemName(kinds[selection],items[selection]):"Chưa có món phù hợp";}
 void draw(){
  forge.load();load();c.economy.supplies.refresh();if(forge.tab==2)refresh();selection=Math.min(selection,Math.max(0,(forge.tab==1?10:count)-1));
  forge.beginPage(selectedName());
  try{
   if(forge.tab==1)drawFusion();else drawTransfer();
   forge.actionButton(requestKey.length()>0?"Thử lại":forge.tab==1?"Dung luyện":"Dịch chuyển",focus==1);
   int size=forge.tab==1?10:count,first=selection/25*25;
   for(int n=0;n<25;n++){
    int i=first+n;Image icon=null;String amount=null;
    if(i<size){if(forge.tab==1){int type=i<5?i:i+10;icon=c.stoneShop.icon(type);amount=GiftBag.quantity(c.economy.material(type));}else icon=c.bag.itemIcon(kinds[i],items[i]);}
    forge.gridSlot(n,icon,amount,focus==0&&i==selection&&size>0);
    if(forge.tab==1&&i>=6&&i<10&&i!=8)c.pcText((i-5)*5+"%",forge.gridX(n)+1,forge.gridRowY(n)+3);
   }
   forge.pages(selection/25,size);
  }finally{forge.endPage();}
 }
 void workRow(int normal,String text,int rowFocus){c.pcText(c.pcShort(text,104),40,forge.workY(normal));if(focus==rowFocus&&!forge.tabsFocused)c.drawSelectionGlow(39,forge.workY(normal)-1,106,13);}
 void drawFusion(){
  c.pcCenter("Dung luyện đá",91,forge.workY(57));c.img(forge.material,40,forge.workY(72));c.img(forge.material,94,forge.workY(72));
  c.img(stones[grade-1],54,forge.workY(83));c.img(stones[grade],107,forge.workY(83));c.pcCenter("Lv"+grade+" x4",67,forge.workY(108));c.pcCenter("Lv"+(grade+1),120,forge.workY(108));
  forge.rateBar(ForgeExchangeRules.chance(grade,charm,c.economy.supplies.settings));forge.workHint("Phí: "+c.economy.supplies.settings[4]*quantity+" xu");
  c.img(smallSupplies[0],40,forge.workY(157));c.pcText(c.pcShort("Ngưng Tụ: "+c.economy.supplies.count(0),89),55,forge.workY(158));if(focus==4&&!forge.tabsFocused)c.drawSelectionGlow(39,forge.workY(155),106,14);
  c.img(charm>0?forge.on:forge.off,40,forge.workY(173));c.pcText(c.pcShort("May "+charm*5+"%"+(charm>0?" ("+c.economy.supplies.count(charm)+")":""),89),55,forge.workY(174));if(focus==3&&!forge.tabsFocused)c.drawSelectionGlow(39,forge.workY(171),106,14);
  workRow(187,"Số lần: "+quantity+" [sửa]",2);
 }
 void drawTransfer(){
  c.pcCenter("Dịch chuyển",91,forge.workY(57));c.img(forge.equipment,40,forge.workY(72));c.img(forge.equipment,94,forge.workY(72));
  if(source>=0)c.img(c.bag.itemIcon(sourceKind,source),54,forge.workY(83));if(target>=0)c.img(c.bag.itemIcon(sourceKind,target),108,forge.workY(83));
  c.pcCenter(source<0?"Nguồn":"+"+sourceRank,67,forge.workY(108));c.pcCenter(target<0?"Nhận":"+"+targetRank,120,forge.workY(108));
  forge.rateBar(10000);forge.workHint(stage==0?"Chọn món nguồn":target<0?"Chọn món nhận":"Sẵn sàng dịch chuyển");
  workRow(157,"Nguồn về +1",-1);workRow(173,"Phí: 40.000 xu",-1);workRow(187,"Cùng loại, cấp thấp",-1);
 }
 void pick(){if(forge.tab==1){if(selection<4)grade=selection+1;else if(selection==4)c.popup.notice("Đá Lv5","Lv5 là cấp tối đa.");else if(selection>=6){int next=selection-5;charm=charm==next?0:next;}else c.popup.notice("Ngưng Tụ",c.stoneShop.description(15));return;}refresh();if(count==0)return;if(stage==0){sourceKind=kinds[selection];source=items[selection];sourceRank=rank(sourceKind,source);sourceProgress=progress(sourceKind,source);target=-1;stage=1;selection=0;}else{target=items[selection];targetRank=rank(sourceKind,target);targetProgress=progress(sourceKind,target);focus=1;}}
 void quantity(){if(locked())return;c.typing.open("Số lần dung luyện (1-1000)",""+quantity,4,true,false,new InlineText.Done(){public void accept(String value){try{int n=Integer.parseInt(value);if(n<1||n>1000)throw new NumberFormatException();quantity=n;}catch(NumberFormatException e){c.popup.notice("Số lượng","Nhập từ 1 đến 1000.");}}});}
 void check(){
  if(c.net.roomId>0)throw new IllegalArgumentException("Rời phòng trước khi rèn");
  if(c.onlineAccount()&&!c.net.forgeExchangeCap)throw new IllegalArgumentException("Cần cập nhật máy chủ Tiệm Rèn");
  if(forge.tab==1)ForgeExchangeRules.fusion(grade,quantity,charm,c.economy.material(grade-1),c.economy.material(grade),c.onlineAccount()?c.economy.supplies.online:c.economy.supplies.local,c.coins,c.economy.supplies.settings);
  else{
   if(source<0||target<0)throw new IllegalArgumentException("Chọn đủ món nguồn và món nhận");
   ForgeExchangeRules.transfer(sourceKind,source,target,sourceRank,sourceProgress,targetRank,targetProgress);
   if(c.coins<40000)throw new IllegalArgumentException("Cần 40.000 xu để dịch chuyển");
   if(rank(sourceKind,source)!=sourceRank||progress(sourceKind,source)!=sourceProgress||rank(sourceKind,target)!=targetRank||progress(sourceKind,target)!=targetProgress)throw new IllegalArgumentException("Cấp rèn đã thay đổi, hãy chọn lại");
  }
 }
 void confirm(){
  if(sending())return;
  if(requestKey.length()>0){submit();return;}
  try{
   check();String detail=forge.tab==1?"Dung luyện "+quantity+" lần. Tỷ lệ "+rate()+"%. Mỗi lần dùng 4 đá Lv"+grade+", 1 Ngưng Tụ"+(charm>0?", 1 bùa "+charm*5+"%":"")+" và "+c.economy.supplies.settings[4]+" xu. Thành công nhận 1 đá Lv"+(grade+1)+"; thất bại chỉ mất 2 đá. Ngưng Tụ, bùa, xu luôn bị trừ.":
    c.bag.itemName(sourceKind,source)+" +"+sourceRank+" → +1\n"+c.bag.itemName(sourceKind,target)+" +"+targetRank+" → +"+sourceRank+"\nPhí: 40.000 xu. Chỉ chuyển cấp cường hóa; tiến độ về 0. Không hoán đổi, không cộng dồn hay hoàn đá.";
   c.popup.open(forge.tab==1?"Dung luyện đá":"Dịch chuyển cường hóa",detail,new String[]{"Hủy","Thực hiện"},CONFIRM);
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
    if(forge.tab==1)c.economy.fuseStones(grade,quantity,charm);
    else c.economy.transferForge(sourceKind,source,target,sourceRank,sourceProgress,targetRank,targetProgress);
    complete();
   }
  }catch(IllegalArgumentException e){c.popup.notice("Tiệm rèn",e.getMessage());}
 }
 void complete(){requestKey="";sentOperation="";source=target=-1;stage=selection=focus=0;forge.refresh();ForgeSupplies stock=c.economy.supplies;c.popup.notice(forge.tab==1?"Kết quả dung luyện":"Dịch chuyển thành công",forge.tab==1?"Thành công: "+stock.successes+"/"+stock.attempts+". Thất bại: "+(stock.attempts-stock.successes)+". Đã nhận "+stock.successes+" đá cấp kế, tiêu hao "+2*(stock.attempts+stock.successes)+" đá nguyên liệu. Ngưng Tụ, bùa đã chọn và xu đã trừ theo số lần.":"Món nguồn về +1. Món nhận đã nhận cấp cường hóa. Phí: 40.000 xu.");}
 void failed(boolean definitive){if(definitive){requestKey="";sentOperation="";c.economy.supplies.loaded=false;if(forge.tab==2){source=target=-1;stage=selection=0;}}focus=1;}
 void key(int key,int dir,boolean ok){
  if(locked()){if(ok&&!sending())submit();else if(!sending()&&key==-7)forge.leave();return;}
  if(key==-7){if(forge.tab==2&&stage>0){reset();return;}forge.leave();return;}
  if(key==-6){if(focus==0&&forge.tab==1){int type=selection<5?selection:selection+10;c.popup.notice(StoneShop.NAMES[type],c.stoneShop.description(type));}else if(focus==0&&forge.tab==2&&count>0)c.popup.notice("Trang bị",c.bag.itemName(kinds[selection],items[selection])+" +"+rank(kinds[selection],items[selection]));else c.popup.notice("Tiệm rèn",forge.tab==1?"4 đá cùng cấp và 1 Ngưng Tụ mỗi lần. Chọn một bùa tùy ý ở túi bên phải; tối đa 100%. Thất bại mất 2 đá; Ngưng Tụ, bùa và xu vẫn tiêu hao.":"Nguồn cao hơn món nhận cùng loại. Phí 40.000 xu. Nguồn về +1, không hoán đổi.");return;}
  if(key==32){focus=focus==0?1:0;return;}
  if(dir!=0){
   if(focus==0){int size=forge.tab==1?10:count;if(dir==4){if(selection>=5)selection-=5;else focus=1;}else if(dir==8){if(selection+5<size)selection+=5;else focus=1;}else selection=Battle.clamp(selection+(dir==1?-1:1),0,Math.max(0,size-1));}
   else if(forge.tab==1){if(dir==2)focus=0;else if(dir==1){forge.tabsFocused=true;forge.tabSelection=forge.tab;}else if(dir==4)focus=focus==1?2:focus==2?3:focus==3?4:0;else focus=focus==4?3:focus==3?2:1;}
   else if(dir==4)focus=0;else if(dir==1||dir==2)focus=focus==1?(dir==1?2:3):1;else focus=0;
  }else if(ok){if(focus==0)pick();else if(focus==1)confirm();else if(forge.tab==1){if(focus==2)quantity();else if(focus==3)charm=(charm+1)%5;else c.popup.notice("Ngưng Tụ",c.stoneShop.description(15));}else{selection=Battle.clamp(selection+(focus==2?-pageSize():pageSize()),0,Math.max(0,count-1));focus=0;}}
 }
 void pointer(int x,int y){
  if(locked()){if(!sending()&&x>=52&&x<130&&y>=forge.workY(198)&&y<forge.workY(198)+21)submit();return;}
  if(x>=289&&y<(forge.compact()?25:33)){forge.leave();return;}
  if(x>=52&&x<130&&y>=forge.workY(198)&&y<forge.workY(198)+21){focus=1;confirm();return;}
  if(x>=154&&x<284&&y>=forge.gridY()&&y<forge.gridY()+130){int index=selection/25*25+(y-forge.gridY())/26*5+(x-154)/26;if(index<(forge.tab==1?10:count)){selection=index;focus=0;pick();}return;}
  if(y>=forge.navY()&&y<forge.navY()+16){if(x>=150&&x<185||x>=265&&x<300){selection=Battle.clamp(selection+(x<185?-pageSize():pageSize()),0,Math.max(0,(forge.tab==1?10:count)-1));focus=0;}return;}
  if(x<39||x>=146)return;
  if(forge.tab==1){if(y>=forge.workY(185)&&y<forge.workY(198)){focus=2;quantity();return;}if(y>=forge.workY(171)&&y<forge.workY(171)+14){focus=3;charm=(charm+1)%5;return;}if(y>=forge.workY(155)&&y<forge.workY(155)+14){focus=4;c.popup.notice("Ngưng Tụ",c.stoneShop.description(15));return;}}
  else if(y>=forge.workY(72)&&y<forge.workY(72)+53){if(x<94)reset();else if(source>=0){stage=1;focus=0;}}
 }
}
