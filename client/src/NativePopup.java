import javax.microedition.lcdui.Image;
/** One asset-backed popup for notices, choices and battle menus. */
final class NativePopup {
    void releaseArt(){frame=button=close=fittedFrame=playerPortrait=searchInput=searchInputFit=null;for(int i=0;i<fittedButtons.length;i++)fittedButtons[i]=null;}

 static final int CONFIRM_QUIT = 8, INVITE_TEAM=30;
 Image itemPortrait;Image playerPortrait;String playerName;int playerLevel;
 final PhoneCanvas c;boolean opened,pausedOffline;int action,selected;String title="",text="";String[] options={"Đóng"};Image frame,button,close;final Image[] fittedButtons=new Image[4];final int[] fittedWidths=new int[4];
 NativePopup(PhoneCanvas canvas){c=canvas;}
 boolean skipHint, hintFocused;
 void open(String heading,String message,String[] choices,int callback){c.gifts.showing=false;playerPortrait=null;itemPortrait=null;title=heading;text=message;options=choices;action=callback;selected=scroll=0;skipHint=hintFocused=false;opened=true;c.toastTicks=0;c.held=0;}
 void playerNotice(String heading,String message,Image portrait,String name,int level,String[] choices,int callback){open(heading,message,choices,callback);playerPortrait=portrait;playerName=name;playerLevel=level;}
 void notice(String heading,String message){open(heading,message,new String[]{"Đóng"},0);}
 void confirmQuit(){
  open("Thoát game","Bạn có muốn thoát game không?",new String[]{"Hủy","Thoát"},CONFIRM_QUIT);
 }
 void resumeOffline(){pausedOffline=false;}
 void dismiss(){if(action==QuestInventory.RETRY)return;if(action==GameEntry.CHOOSE){c.entry.choose(0);return;}if(action==INVITE_TEAM&&!c.net.social.respond(false))return;opened=false;resumeOffline();}
 void pause(){if(c.quests.practice.active){pausedOffline=true;c.game.charging=false;c.fireKey=0;open("Sân luyện tập","Trận tập đã tạm dừng",new String[]{"Tiếp tục","Bảng cự ly (N)","Chơi lại","Về NPC"},70);return;}pausedOffline=!c.onlineBattle();if(pausedOffline){c.game.charging=false;c.fireKey=0;}open("Tạm dừng",c.onlineBattle()?"Trận online vẫn tiếp tục":"Trận đấu đã tạm dừng",new String[]{"Tiếp tục","Bảng cự ly (N)","Thiết lập","Thoát trận"},1);}
 Image searchInput,searchInputFit;
 void renderInput(String heading,String value,int focus){if(frame==null){frame=c.combatRoomArt("settings743-popup");button=c.combatRoomArt("popup751-button");close=c.combatRoomArt("bag715-close");}width=256;height=136;left=32;top=52;choiceCount=2;c.all();c.img(fitFrame(),left,top);c.pcCenter(heading,160,61);c.img(close,263,57);c.pcText("Tên hoặc ID",50,85);if(searchInput==null)searchInput=c.combatRoomArt("auth714-input");if(searchInputFit==null)searchInputFit=NativeUi.fit(searchInput,220*c.s,24*c.s,5*c.s);c.img(searchInputFit,50,99);c.pcText(c.pcShort(value.length()==0?"Nhập tên hoặc ID...":value,206),57,106);for(int i=0;i<2;i++){int w=buttonWidth(i==0?"Nhập":"Tìm"),x=i==0?58:262-w;c.img(fittedButton(i,w),x,153);c.pcCenter(i==0?"Nhập":"Tìm",x+w/2,158);if(focus==i)c.drawSelectionGlow(x-1,152,w+2,24);}}
 int choiceCount=1;int left=32,top=56,width=256,height=128,rows,visibleRows,scroll;String[] lines=new String[64];Image fittedFrame;int frameW,frameH;
 boolean forgePopup(){return c.mode==18&&playerPortrait==null&&options.length<=2;}
 void forgeLayout(String message){
  width=292;rows=0;String remaining=message;
  while(remaining.length()>0&&rows<lines.length){
   int newline=remaining.indexOf('\n'),end=newline<0?remaining.length():newline;
   while(end>1&&c.pcWidth(remaining.substring(0,end))>width-28)end--;
   if(end<remaining.length()&&end!=newline){int space=remaining.lastIndexOf(' ',end);if(space>0)end=space;}
   lines[rows++]=remaining.substring(0,end).trim();
   remaining=remaining.substring(Math.min(remaining.length(),end+(end==newline?1:0))).trim();
  }
  int maxHeight=c.wideLayout==null?224:164;
  int hintSpace=forgeHint()?18:0;
  visibleRows=Math.min(rows,(maxHeight-64-hintSpace)/13);
  if(rows>visibleRows)visibleRows=Math.max(1,(maxHeight-77-hintSpace)/13);
  height=Math.max(88,64+visibleRows*13+(rows>visibleRows?13:0)+hintSpace);
  left=(320-width)/2;top=((c.wideLayout==null?240:180)-height)/2;
  scroll=Battle.clamp(scroll,0,Math.max(0,rows-visibleRows));
 }
 void layout(String heading,String message,String[] choices){
  if(forgePopup()){choiceCount=choices.length;forgeLayout(message);return;}
  choiceCount=choices.length;boolean paged=opened&&action==4;boolean compactSound=c.wideLayout!=null&&GamePresentation.SOUND_TITLE.equals(heading)&&GamePresentation.SOUND_MESSAGE.equals(message)&&choices.length==2;int natural=c.pcWidth(message),wanted=(int)Math.sqrt(Math.max(1,natural)*30)+40;
  int choicesWidth=0;for(int i=0;i<choices.length;i++)choicesWidth=Math.max(choicesWidth,c.pcWidth(choices[i])+28);if(choices.length==2)choicesWidth=choicesWidth*2+36;else choicesWidth+=28;width=paged?256:Battle.clamp(Math.max(choicesWidth,Math.max(c.pcWidth(heading)+60,wanted)),190,292);if(c.wideLayout!=null){if(compactSound)width=Math.max(220,Math.min(236,width));else if(c.mode==6&&choices.length<=2)width=Math.max(288,width);else width=Math.max(256,width);}rows=0;String remaining=message;
  while(remaining.length()>0&&rows<lines.length){int newline=remaining.indexOf('\n'),end=newline<0?remaining.length():newline;while(end>1&&c.pcWidth(remaining.substring(0,end))>width-28)end--;if(end<remaining.length()&&end!=newline){int space=remaining.lastIndexOf(' ',end);if(space>0)end=space;}lines[rows++]=remaining.substring(0,end).trim();remaining=remaining.substring(Math.min(remaining.length(),end+(end==newline?1:0))).trim();}
  visibleRows=Math.min(rows,choices.length>=3?5:10);if(paged)visibleRows=Math.min(rows,c.notices.hasAppeal()?4:5);height=paged?128:Math.max(84,visibleRows*12+(choices.length>=3?110+(choices.length-3)*24:68)+(rows>visibleRows?12:0)+(soloHint()?17:0)+(playerPortrait!=null?66:0));if(c.wideLayout!=null){if(compactSound){visibleRows=Math.min(rows,2);height=88;}else{int fixed=(choices.length>=3?82:58)+(playerPortrait!=null?66:0)+(soloHint()?17:0)+(opened&&action==4&&c.notices.hasAppeal()?14:0);int bodyLimit=(c.mode==6?164:152);visibleRows=Math.min(rows,Math.max(1,(bodyLimit-fixed)/12));height=Math.max(84,Math.min(c.mode==6?176:164,fixed+visibleRows*12+(rows>visibleRows?12:0)));}}left=(320-width)/2;top=((c.wideLayout!=null?180:240)-height)/2;scroll=Battle.clamp(scroll,0,Math.max(0,rows-visibleRows));
 }

 int buttonWidth(String label){return Battle.clamp(c.pcWidth(label)+28,52,(choiceCount==2||c.wideLayout!=null&&choiceCount>=3)?(width-36)/2:width-28);}
 int choiceX(int count,int index,int w){return count==2||c.wideLayout!=null&&count>=3?left+width*(2*(index%2)+1)/4-w/2:(320-w)/2;}
 int choiceY(int count,int index){if(c.wideLayout!=null)return top+height-30-(count>=3?(1-index/2)*24:0);return opened&&action==4?buttonY(count,index):top+height-31-(count>=3?(count-1-index)*24:0);}
 static int buttonY(int count,int index){return count==1?153:count==2?124+index*25:108+index*24;}
 int choiceAt(String[] choices,int x,int y){for(int i=0;i<choices.length;i++){int w=buttonWidth(choices[i]),bx=choiceX(choices.length,i,w),by=choiceY(choices.length,i);if(x>=bx&&x<bx+w&&y>=by&&y<by+22)return i;}return -1;}
 Image fittedButton(int index,int width){if(fittedButtons[index]!=null&&fittedWidths[index]==width)return fittedButtons[index];int sw=button.getWidth(),h=button.getHeight(),w=width*c.s,cap=8*c.s;int[] source=new int[sw*h],pixels=new int[w*h];button.getRGB(source,0,sw,0,0,sw,h);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int sx=x<cap?x:x>=w-cap?sw-(w-x):sw/2;pixels[y*w+x]=source[y*sw+sx];}fittedWidths[index]=width;return fittedButtons[index]=Image.createRGBImage(pixels,w,h,true);}
 Image fitFrame(){if(fittedFrame!=null&&frameW==width&&frameH==height)return fittedFrame;int sw=frame.getWidth(),sh=frame.getHeight(),w=width*c.s,h=height*c.s,edge=6*c.s,header=25*c.s;int[] src=new int[sw*sh],dst=new int[w*h];frame.getRGB(src,0,sw,0,0,sw,sh);for(int y=0;y<h;y++){int sy=y<header?y:y>=h-edge?sh-h+y:header+(y-header)*(sh-header-edge)/(h-header-edge);for(int x=0;x<w;x++){int sx=x<edge?x:x>=w-edge?sw-w+x:edge+(x-edge)*(sw-2*edge)/(w-2*edge);dst[y*w+x]=src[sy*sw+sx];}}frameW=width;frameH=height;return fittedFrame=Image.createRGBImage(dst,w,h,true);}
 void render(String heading,String message,String[] choices,int focus){if(frame==null){frame=c.combatRoomArt("settings743-popup");button=c.combatRoomArt("popup751-button");close=c.combatRoomArt("bag715-close");}layout(heading,message,choices);if(forgePopup()){renderForge(heading,choices,focus);return;}if(c.wideLayout!=null){c.wideLayout.popup(heading,choices,focus);return;}c.all();c.img(fitFrame(),left,top);c.pcCenter(c.pcShort(heading,width-62),160,top+9);if(opened&&action!=4)c.img(close,left+width-25,top+5);int y=top+31;if(itemPortrait!=null)c.img(itemPortrait,left+5,y);if(playerPortrait!=null){c.img(playerPortrait,left+18,y);c.pcText(c.pcShort(playerName,width-100),left+80,y+10);c.pcText("Lv "+playerLevel,left+80,y+28);y+=66;}for(int row=0;row<visibleRows;row++)c.pcCenter(lines[scroll+row],160,y+row*12);if(rows>visibleRows)c.pcCenter((scroll+1)+"/"+(rows-visibleRows+1)+" • ↑↓",160,top+height-44);if(opened&&action==4&&c.notices.hasAppeal())c.pcCenter(c.pcShort("Khiếu nại: "+c.notices.appeals[c.notices.index]+" (trái)",222),160,139);for(int i=0;i<choices.length;i++){int by=choiceY(choices.length,i),w=buttonWidth(choices[i]),bx=choiceX(choices.length,i,w);c.img(fittedButton(i,w),bx,by);c.pcCenter(c.pcShort(choices[i],w-28),bx+w/2,by+5);if(focus==i)c.drawSelectionGlow(bx-1,by-1,w+2,23);}}
 void renderForge(String heading,String[] choices,int focus){
  c.all();if(c.wideLayout!=null)c.wideLayout.direct=true;
  try{
   c.img(fitFrame(),left,top);c.pcCenter(c.pcShort(heading,width-62),160,top+9);c.img(close,left+width-25,top+5);
   if(fusionHint()){int x=left+14,y=top+31;String label="Dung luyện sẽ mất:";c.pcText(label,x,y);x+=c.pcWidth(label)+5;if(c.walletCoin==null)c.walletCoin=c.combatRoomArt("wallet-coin");c.img(c.walletCoin,x,y-1);c.pcText(""+c.forge.workshop.feeAmount(),x+14,y);}
   else for(int row=0;row<visibleRows;row++){
    String line=lines[scroll+row];int x=left+14,y=top+31+row*13;
    if(transferHint()&&line.equals("Phí: 40.000")){String label="Phí:";c.pcText(label,x,y);x+=c.pcWidth(label)+5;if(c.walletCoin!=null)c.img(c.walletCoin,x,y-1);c.pcText("40.000",x+14,y);}
    else c.pcText(line,x,y);
   }
   if(rows>visibleRows)c.pcCenter("Chạm trên / dưới để cuộn  "+(scroll+1)+"/"+(rows-visibleRows+1),160,top+height-(forgeHint()?62:44));
   for(int i=0;i<choices.length;i++){int by=choiceY(choices.length,i),w=buttonWidth(choices[i]),bx=choiceX(choices.length,i,w);c.img(fittedButton(i,w),bx,by);c.pcCenter(choices[i],bx+w/2,by+5);if(focus==i)c.drawSelectionGlow(bx-1,by-1,w+2,23);}
  }finally{if(c.wideLayout!=null)c.wideLayout.direct=false;}
 }
 boolean soloHint(){return opened&&action==DungeonScreen.CONFIRM_SOLO;}
 boolean fusionHint(){return opened&&action==ForgeWorkshop.CONFIRM&&c.mode==18&&c.forge.tab==1;}
 boolean transferHint(){return opened&&action==ForgeWorkshop.CONFIRM&&c.mode==18&&c.forge.tab==2;}
 boolean forgeHint(){return fusionHint()||transferHint();}
 boolean hasHint(){return soloHint()||forgeHint();}
 String hintLabel(){return forgeHint()?"Không hiện lại trong ngày":"Không nhắc nữa";}
 int hintY(){return top+height-49;}
 static final int RANGE=-48;
 int rangePage; boolean rangeFromPause;
 boolean rangeOpen(){return opened&&action==RANGE;}
 boolean rangeBattle(){return c.mode==1||c.mode==3;}
 void openRange(boolean fromPause){
  if(!rangeBattle())return;
  // Never swallow the release of a shot already being charged.
  if(c.fireKey!=0||c.pressTouch==1||(c.isLocalTurn()&&c.game.charging))return;
  rangeFromPause=fromPause;rangePage=0;
  c.held=c.cameraHeld=0;c.pressTouch=-1;
  pausedOffline=!c.onlineBattle();
  open("Bảng cự ly","",new String[]{"Trở về"},RANGE);
 }
 void closeRange(boolean back){
  if(back&&rangeFromPause&&rangeBattle()){pause();selected=1;}
  else{opened=false;resumeOffline();}
  rangeFromPause=false;
 }
 void draw(){
  if(!opened)return;
  if(action==QuestInventory.QUANTITY){c.quests.gifts.quantityPicker.draw();return;}
  if(rangeOpen()){if(!rangeBattle())closeRange(false);else ForceTableHF48.draw(c,rangePage);return;}
  if(c.gifts.showing){c.gifts.draw();return;}
  render(title,text,options,hintFocused?-1:selected);
  if(hasHint()){
   int x=left+20,y=hintY();
   if(forgeHint()&&c.wideLayout!=null)c.wideLayout.direct=true;
   c.ui.checkbox(skipHint,x,y,12);
   c.pcText(hintLabel(),x+15,y+1);
   if(hintFocused)c.drawSelectionGlow(x-2,y-2,16,14);
   if(forgeHint()&&c.wideLayout!=null)c.wideLayout.direct=false;
  }
 }
 void choose(){
  if(action>=97&&action<=102){int callback=action,index=selected;opened=false;c.jewels.choose(callback,index);return;}
  if(action==96){int slot=selected;opened=false;c.pets.battleSkill(slot);return;}
  if(action==95){int index=selected;opened=false;if("feed".equals(c.bag.pet.confirmOp))c.bag.pet.feedChoose(index);else if(index==1)c.bag.pet.confirm();return;}
  if(action==ForgeWorkshop.CONFIRM){boolean apply=selected==1,rememberFusion=fusionHint()&&skipHint,rememberTransfer=transferHint()&&skipHint;opened=false;if(apply){if(rememberFusion)c.forge.workshop.rememberFeeToday();if(rememberTransfer)c.forge.workshop.rememberTransferToday();c.forge.workshop.submit();}return;}
  if(action==Attendance.CALLBACK){int choice=selected;opened=false;if(choice==0)c.quests.attendance.claim();return;}
  if(action==QuestInventory.USE||action==QuestInventory.QUANTITY||action==QuestInventory.RETRY||action==QuestInventory.OVERFLOW||action==QuestInventory.QUEST_OVERFLOW){int callback=action,index=selected;opened=false;c.quests.gifts.choose(callback,index);return;}
  if(action==OfflineReset.CONFIRM){boolean reset=selected==1;dismiss();if(reset&&c.presentation.canResetOffline()){try{OfflineReset.schedule();c.app.quit();}catch(Exception e){notice("Khôi phục","Không lưu được yêu cầu. Dữ liệu vẫn giữ nguyên.");}}return;}
  if(action==GameEntry.CHOOSE){c.entry.choose(selected);return;}
  if(action==INVITE_TEAM){if(c.net.social.respond(selected==0))opened=false;return;}
  if((action==2||action==3&&selected==1&&c.onlineBattle())&&c.net.pending.length()>0)return;
  if(action==CONFIRM_QUIT){
   boolean quit=selected==1;
   dismiss();
   if(quit)c.app.quit();
   return;
  }
  if(action==HomeScreen.CONFIRM_OFFLINE){
   if(selected==1&&c.onlineAccount()&&!c.net.request("logout"))return;
   dismiss();
   return;
  }
  int callback=action,index=selected;if((callback==70||callback==1)&&index==1){openRange(true);return;}opened=false;if(callback==70){resumeOffline();if(index==2){QuestPractice p=c.quests.practice;p.start(p.lesson,p.survival,p.weapon,p.map);}else if(index==3)c.quests.practice.leave();}else if(callback==34){if(index==1)c.dungeon.beginPicker(true);}else if(callback==32){if(index==1&&c.net.request("logout"))c.presentation.settings=false;}else if(callback==31){if(index==1)c.stoneShop.confirmConversion();}else if(callback==DungeonScreen.CONFIRM_LEAVE_CAMPAIGN){if(index==1)c.dungeon.confirmLeaveWaiting();}else if(callback==DungeonScreen.CONFIRM_SOLO){if(index==0)c.dungeon.confirmSolo(skipHint);}else if(callback==StoneShop.CONFIRM_PURCHASE){if(index==1)c.stoneShop.confirmPurchase();}else if(callback==1){if(index==0)resumeOffline();else if(index==2)c.presentation.settings=true;else if(index==3)open("Thoát trận","Bạn muốn rời trận đang chơi?",new String[]{"Ở lại","Thoát trận"},3);}else if(callback==3){resumeOffline();if(index==1){if(c.onlineBattle())c.net.request(c.net.roomKind==3?"dungeonretreat":c.net.roomKind==1?"leave":"pvpretreat");else c.returnOfflineEncounter(false);}}else if(callback==4){c.notices.confirm();}else if(callback==2){c.net.departureVersion=c.net.departure.alertVersion;c.net.departureFinish=index==1;c.net.request("departure");}
 }
 void key(int key,int dir,boolean ok){
  if(action==QuestInventory.QUANTITY){c.quests.gifts.quantityPicker.key(key,dir,ok);return;}
  if(rangeOpen()){
   if(!rangeBattle()){closeRange(false);return;}
   if(key=='n'||key=='N'||key=='0'||key==-7||key==-6||ok)closeRange(true);
   else if(dir!=0)rangePage=1-rangePage;
   return;
  }
  if((action==1||action==70)&&(key=='n'||key=='N')){openRange(true);return;}
  if(c.gifts.showing){if(ok||key==-6||key==-7){c.gifts.closeResult();return;}if(key=='9'||dir==2||dir==8)c.gifts.nextRewards();else if(dir==1||dir==4)c.gifts.changePage(-1);return;}
  if(action==GameEntry.CHOOSE&&key=='0'){dismiss();return;}
  layout(title,text,options);
  if(rows>visibleRows&&(dir==4||dir==8)&&(!forgeHint()||!hintFocused)){int next=Battle.clamp(scroll+(dir==4?-1:1),0,rows-visibleRows);if(next!=scroll||!forgeHint()){scroll=next;return;}hintFocused=true;return;}
  if(action==4&&key==-6&&c.notices.hasAppeal()){c.notices.appeal();return;}
  if(key==-7){if(action!=2&&action!=4)dismiss();return;}
  if(hasHint()){
   if(dir==4){hintFocused=true;return;}
   if(dir==8){hintFocused=false;return;}
   if(hintFocused&&(ok||key==-6)){skipHint=!skipHint;return;}
   if(dir!=0)hintFocused=false;
  }
  if(dir!=0)selected=(selected+options.length+(dir==4||dir==1?-1:1))%options.length;else if(ok||key==-6)choose();
 }
 void pointer(int x,int y){
  if(action==QuestInventory.QUANTITY){c.quests.gifts.quantityPicker.point(x,y);return;}
  if(rangeOpen()){
   if(!rangeBattle()){closeRange(false);return;}
   if(c.wideLayout!=null){if(x>=286&&y>=8&&y<25||y>=160&&y<174&&x>=112&&x<208)closeRange(true);else if(y>=160&&y<174){if(x>=12&&x<112)rangePage=0;else if(x>=208&&x<308)rangePage=1;}return;}
   if(x>=286&&y>=8&&y<30||y>=208&&y<232&&x>=112&&x<208)closeRange(true);
   else if(y>=208&&y<232){if(x>=12&&x<112)rangePage=0;else if(x>=208&&x<308)rangePage=1;}
   return;
  }
  if(c.gifts.showing){c.gifts.resultPointer(x,y);return;}
  layout(title,text,options);
  if(action==4&&c.notices.hasAppeal()&&x>=48&&x<272&&y>=135&&y<150){c.notices.appeal();return;}
  if(x>=left+width-25&&x<left+width-4&&y>=top+5&&y<top+25){if(action!=2&&action!=4)dismiss();return;}
  if(hasHint()&&x>=left+18&&x<left+38+c.pcWidth(hintLabel())&&y>=hintY()-2&&y<hintY()+14){
   skipHint=!skipHint;
   hintFocused=true;
   return;
  }
  int hit=choiceAt(options,x,y);if(hit>=0){selected=hit;choose();return;}
  if(forgePopup()&&rows>visibleRows&&x>=left+10&&x<left+width-10&&y>=top+30&&y<top+height-32){int mid=(top+30+top+height-32)/2;scroll=Battle.clamp(scroll+(y<mid?-1:1),0,rows-visibleRows);}
 }
}
