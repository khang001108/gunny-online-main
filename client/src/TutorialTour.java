/** Local onboarding state. Existing story IDs and server protocol stay unchanged. */
final class TutorialTour {
 static final long STARTED=1L<<25,DONE=1L<<26;
 static final int[] TEXT_NPC={1,0,1,0,1,1,1,1,1,1,0,2,2};
 static final String[] TEXT={"Không sao, bạn làm lại được!|Mình sẽ cùng bạn luyện tập thêm lần nữa.","Đây là danh sách phòng Online.|Bạn có thể chọn phòng hoặc nhập số phòng để vào.|~Đấu đơn: tìm đối thủ 1v1.|~Tổ đội: tập hợp đồng đội để đấu với phòng khác.|Tạo phòng, chọn bản đồ rồi mời bạn bè.|~G hoặc biểu tượng Chat: mở chat Online. Enter: nhập nội dung khi cửa sổ chat mở.|~@ trong trận: mở bảng biểu cảm. Bạn có thể xem bạn bè và gửi lời mời qua biểu tượng bắt tay.","Đây là phòng chờ Online.|~Chủ phòng: dùng Mời để mời bạn bè. Chọn ô chờ để quản lý vị trí.|Khách: nhấn Chuẩn bị. Chủ phòng: Bắt đầu để tìm đội đối thủ.|~G: chat. Enter: nhập nội dung. @: biểu cảm trong trận.|Hãy phối hợp với đồng đội và không để quá lượt nhé!","Đây là sảnh chiến đấu!|Chọn một thẻ để vào phòng hoặc nhập số phòng.|~Đấu đơn: tìm đối thủ 1v1. Tổ đội: tìm đồng đội và đấu 3v3.|~Tạo phòng: bạn là chủ phòng và có quyền quản lý ô chờ.|Mình sẽ giới thiệu Mia với bạn. Mia sẽ cùng bạn tập chiến đấu nhé!|~Bạn chọn Tạo phòng thường để mình cùng bắt đầu nhé!","Chào bạn, mình là Mia! Mình sẽ cùng bạn làm quen với phòng chờ nhé.|~Bạn thử chọn Mời rồi chọn một Bot trong danh sách nhé.|Bạn và Bot trong phòng là đồng đội.","Hay quá! Bạn đã có một đồng đội rồi.|~Giờ mình thử chọn ô của Bot, rồi nhấn OK hoặc X để mời bạn ấy ra nhé.","Bạn làm tốt lắm! Giờ mình thử quản lý ô chờ nhé.|~Bạn chọn ô trống, nhấn phím mềm trái hoặc X để đóng ô nhé.","Ô chờ đã đóng. Bot sẽ không tự vào ô này.|~Bạn thử nhấn phím mềm trái hoặc X lần nữa để mở ô nhé.","Giỏi lắm! Giờ mình cùng vào sân tập thử vài phát nhé.|~Bạn chọn Bắt đầu để tìm trận luyện tập 1v1 nhé.","Tuyệt vời! Bạn đã hoàn thành luyện tập rồi.|Từ đây mình sẽ chuyển bạn cho Chỉ huy Tom hướng dẫn tiếp nhé!","Đây là bảng xếp hạng.|Bạn có thể xem cấp độ của các chiến binh Bot khi Offline.|Online sẽ hiển thị thành tích người chơi thật.|Khi muốn, bạn có thể trở về sảnh gặp Tom nhé!","Chào bạn, mình là Chỉ huy Tom! Mia đã bàn giao việc hướng dẫn cho mình.|~Bạn nhấn C hoặc chọn biểu tượng Nhiệm vụ ở sảnh nhé.|Ở đó bạn có thể xem mục tiêu, tiến độ và phần thưởng của từng nhiệm vụ.","Từ hôm nay bạn đã là một chiến binh Gunny rồi đấy!|Khi muốn làm nhiệm vụ mới, bạn cứ ghé gặp mình nhé. Chúc bạn chơi vui!"};
 final PhoneCanvas c; final QuestScreen q; final GuideDialog g;
 int phase; boolean onlineHall,onlineRoom;
 int uiPhase=-1,uiStep,tx,ty,tw,th,action; boolean skipPrompt;
 static final int CREATE=1,CONFIRM=2,INVITE=3,INVITE_ROW=4,SLOT=5,START=6,BAG_FASHION=7,BAG_EQUIP=8,BAG_INFO=9,BAG_CLOSE=10,SHOP_INFO=11,SHOP_CLOSE=12,FORGE_ITEM=13,FORGE_STONE=14,FORGE_CLOSE=15,DUNGEON_CLOSE=16,RANK_CLOSE=17,CLAIM=18,QUEST_CLOSE=19,RESULT=20,FORGE_LUCK=21,FORGE_PROTECT=22,QUEST_OPEN=23;

 TutorialTour(PhoneCanvas c,QuestScreen q,GuideDialog g){this.c=c;this.q=q;this.g=g;}
 void say(int who,String text){g.id=-1;g.npc=who;g.replay=true;g.show(text);}
 void begin(){q.local.book.storySeen|=STARTED;q.local.save();phase=1;}
 boolean active(){return phase>0&&!c.onlineAccount();}
 boolean roomLesson(){return active()&&phase>=2&&phase<=8;}
 boolean soloLesson(){return active()&&phase==8;}
 void reset(){phase=0;uiPhase=-1;uiStep=0;skipPrompt=false;onlineHall=onlineRoom=false;}
 void afterBattle(boolean won){if(phase==9){phase=won?10:1;if(!won)say(TEXT_NPC[0],TEXT[0]);}}
 boolean home(){return c.mode==0&&!c.offlineLobby.opened&&!c.ranking.opened&&!c.net.chat.opened&&!c.presentation.settings&&!c.popup.opened&&!q.opened&&!c.net.social.opened;}
 boolean tick(){
  if(c.onlineAccount()){
   if(onlineHall&&c.mode==16&&c.net.logged&&c.net.roomId==0&&!c.net.dungeonBrowser&&!g.opened&&!c.net.create.opened){onlineHall=false;onlineRoom=true;say(TEXT_NPC[1],TEXT[1]);return true;}if(onlineRoom&&c.mode==16&&c.net.roomId>0&&c.net.phase==0&&!c.net.inBattle&&!c.net.soloSearching()&&!c.net.matchQueued&&!g.opened&&!c.net.create.opened&&!c.net.social.opened&&!c.net.dungeonBrowser){onlineRoom=false;say(TEXT_NPC[2],TEXT[2]);return true;}return false;
  }
  if(!active()&&(q.local.book.storySeen&STARTED)!=0&&(q.local.book.storySeen&DONE)==0&&home()&&c.presentation.boot==2)phase=q.local.book.tutorialStep>=6?17:1;
  if(!active())return false;
  if(skipPrompt)return true;
  if(g.opened||c.mode==9||c.presentation.settings||c.popup.opened||c.typing.active())return true;
  OfflineLobby l=c.offlineLobby;
  if(phase>=2&&phase<=8&&!l.opened&&home()){phase=1;}else if(phase>=3&&phase<=7&&l.browser()&&!c.net.create.opened){phase=2;}
  switch(phase){
   case 1: if(home()){c.lobbySelection=2;c.home.activate();}if(l.browser()&&l.tab!=2&&!c.net.create.opened){phase=2;say(TEXT_NPC[3],TEXT[3]);}break;
   case 2: if(l.waiting&&l.own&&l.kind==0){phase=3;say(TEXT_NPC[4],TEXT[4]);}else if(c.net.create.opened){/* player completes real creation form */}break;
   case 3: if(l.bots[2]>=0){phase=4;say(TEXT_NPC[5],TEXT[5]);}break;
   case 4: if(l.bots[2]<0){phase=5;say(TEXT_NPC[6],TEXT[6]);}break;
   case 5: if(l.localClosed){phase=6;say(TEXT_NPC[7],TEXT[7]);}break;
   case 6: if(!l.localClosed){phase=7;say(TEXT_NPC[8],TEXT[8]);}break;
   case 7: break;
   case 8: if(!l.searching&&!q.practice.active&&l.waiting)phase=7;break;
   case 9: if(!q.practice.active&&home())phase=1;break;
   case 10: if(home()){phase=17;say(TEXT_NPC[9],TEXT[9]);}break;
   case 17: if(home()){phase=19;c.lobbySelection=HomeScreen.QUEST;say(TEXT_NPC[11],TEXT[11]);}break;
   case 19: if(home())c.lobbySelection=HomeScreen.QUEST;break;
   case 18: if(!q.opened&&home()){phase=0;long old=q.local.book.storySeen;q.local.book.storySeen|=DONE|(1L<<9)|(1L<<10)|(1L<<11);if(!q.local.save()){q.local.book.storySeen=old;phase=18;break;}say(TEXT_NPC[12],TEXT[12]);}break;
  }return true;
 }
 void selectGraduation(){if(!q.opened||q.scope!=0)return;int pos=0;for(int rank=0;rank<3;rank++)for(int i=0;i<q.local.book.rows.length;i++){QuestBook.Row r=q.local.book.rows[i];if(r==null||r.category!=4||q.priority(r)!=rank)continue;if(r.id==41){q.category=4;q.page=pos/8;q.load();for(int k=0;k<q.count;k++)if(q.rows[k].id==41){q.selected=k;q.details();return;}return;}pos++;}}
 boolean requestTraining(){if(!active()||phase!=7)return false;phase=8;return true;}
 boolean launchTraining(){if(!soloLesson())return false;phase=9;c.offlineLobby.close();c.offlineLobby.match=false;q.local.book.tutorialStep=0;q.practice.start(true,false,c.equipped,0);if(!q.practice.active)phase=1;return true;}
 // The single target is used by drawing, keyboard, and touch. No per-frame allocation.
 void box(int a,int x,int y,int w,int h){action=a;tx=x;ty=y;tw=w;th=h;}
 // N8/E7 use the actual 320x180 UI rectangles, not the legacy 320x240 hit boxes.
 int target(){int a=legacyTarget();if(a!=0&&c.wideLayout!=null)nativeTarget(a);return a;}
 void questHouse(int a){int[] b=StudioLobbyConfig.BOX[c.home.studioArt.profile()][0];box(a,b[0]/c.s,b[1]/c.s,Math.max(1,b[2]/c.s),Math.max(1,b[3]/c.s));}
 void copyBox(int a,int[] r){box(a,r[0],r[1],r[2],r[3]);}
 void nativeTarget(int a){
  switch(a){
   case CREATE:box(a,OnlineRooms.WIDE_MENU_X[4],121,OnlineRooms.WIDE_MENU_W[4],26);break;
   case CONFIRM:copyBox(a,OnlineCreate.WIDE_BOXES[2]);break;
   case INVITE:box(a,220,134,44,44);break;
   case INVITE_ROW:box(a,208,49,34,15);break;
   case SLOT:box(a,190,33+ClassicRoom360.LEFT_OFFSET,16,14);break;
   case START:box(a,272,134,44,44);break;
   case BAG_FASHION:copyBox(a,c.bag.box360(26));break;
   case BAG_EQUIP:copyBox(a,c.bag.box360(25));break;
   case BAG_INFO:copyBox(a,c.bag.box360(0));break;
   case BAG_CLOSE:copyBox(a,c.bag.box360(38));break;
   case SHOP_INFO:copyBox(a,c.shop.displayBox(0,c.shop.box(0)));break;
   case SHOP_CLOSE:copyBox(a,c.shop.displayBox(15,c.shop.box(15)));break;
   case FORGE_ITEM:case FORGE_STONE:box(a,c.forge.gridX(0),c.forge.gridRowY(0),c.forge.gridCell(),c.forge.gridCell());break;
   case FORGE_LUCK:case FORGE_PROTECT:break; // workY() is already native.
   case FORGE_CLOSE:box(a,289,5,17,16);break;
   case DUNGEON_CLOSE:box(a,OnlineRooms.WIDE_TOOL_X[OnlineRooms.WIDE_TOOL_X.length-1]-18,148,36,32);break;
   case RANK_CLOSE:copyBox(a,PcBagLayout.closeBox(true,true));break;
   case QUEST_OPEN:if(c.home.studioArt.active())questHouse(a);else box(a,c.home.x(HomeScreen.QUEST)-15,Home360Art.TOOL_BOTTOM-33,30,30);break;
   case CLAIM:box(a,188,150,60,18);break;
   case QUEST_CLOSE:box(a,293,2,21,21);break;
   case RESULT:OnlineResult r=c.net.results;if(q.practice.lesson){if(r.stage==0)box(a,160,169,160,11);else if(r.claimed)box(a,165,4,150,23);else box(a,r.cardX360(r.selected),r.cardY360(r.selected),OnlineResult.CARD360_W,OnlineResult.CARD360_H);}else box(a,50,132,220,28);break;
  }
 }
 int legacyTarget(){action=0;if(!active()||g.opened||g.preview||c.popup.opened||c.typing.active()||skipPrompt||c.presentation.settings)return 0;
  if(uiPhase!=phase){uiPhase=phase;uiStep=0;}
  OfflineLobby l=c.offlineLobby;
  if(c.mode==0&&l.opened&&!l.searching&&!l.chat&&phase>=2&&phase<=7){
   if(phase==2&&l.browser()&&l.tab==0){if(c.net.create.opened){c.net.create.focus=2;int[] r=OnlineCreate.BOXES[2];box(CONFIRM,r[0],r[1],r[2],r[3]);}else{c.net.selection=0;box(CREATE,245,169,66,27);}}
   else if(l.waiting&&l.own&&l.kind==0){
    if(phase==3&&l.bots[2]<0){if(c.net.social.opened&&c.net.social.offlineInvite){if(c.net.social.count>0){c.net.social.nav=1;c.net.social.page=0;c.net.social.selected=0;box(INVITE_ROW,198,69,40,18);}}else if(!c.net.social.opened){c.roomSelection=2;box(INVITE,220,197,44,42);}}
    else if((phase==4&&l.bots[2]>=0)||(phase==5&&!l.localClosed)||(phase==6&&l.localClosed)){c.roomSelection=1;box(SLOT,188,49,23,18);}
    else if(phase==7){c.roomSelection=5;box(START,272,197,44,42);}
   }return action;
  }
  if(phase==9&&q.practice.active&&c.mode==5){OnlineResult r=c.net.results;if(q.practice.lesson){if(r.stage==1&&!r.claimed)box(RESULT,174+r.selected%3*45,43+r.selected/3*59,38,55);else box(RESULT,174,216,136,20);}else box(RESULT,50,177,220,28);return action;}
  if(phase==12&&c.mode==8){if(uiStep==0){c.bag.focus=26;int[] b=c.bag.box(26);box(BAG_FASHION,b[0],b[1],b[2],b[3]);}else if(uiStep==1){c.bag.focus=25;int[] b=c.bag.box(25);box(BAG_EQUIP,b[0],b[1],b[2],b[3]);}else if(uiStep==2&&c.bag.count>0){c.bag.choose(0);copyBox(BAG_INFO,c.bag.box(0));}else{copyBox(BAG_CLOSE,c.bag.box(38));}return action;}
  if(phase==13&&c.mode==6){if(uiStep==0&&c.shop.count()>0){c.shop.focus=0;box(SHOP_INFO,151,87,78,40);}else box(SHOP_CLOSE,289,12,21,19);return action;}
  if(phase==14&&c.mode==18){if(uiStep==0&&c.forge.step==0&&c.forge.count>0){if(c.forge.selection!=0)c.forge.select(0);box(FORGE_ITEM,154,78,25,25);}else if(uiStep==1&&c.forge.step==1&&c.forge.gradeCount>0){box(FORGE_STONE,154,78,25,25);}else if(uiStep==2&&c.forge.step==2){box(FORGE_LUCK,c.forge.contentX(39),c.forge.workY(157)-13,128,14);}else if(uiStep==3&&c.forge.step==2){box(FORGE_PROTECT,c.forge.contentX(39),c.forge.workY(173)-2,128,14);}else box(FORGE_CLOSE,289,10,21,23);return action;}
  if(phase==15&&l.browser()&&l.tab==2){c.dungeon.focus=47;box(DUNGEON_CLOSE,274,198,44,40);return action;}
  if(phase==16&&c.ranking.opened){copyBox(RANK_CLOSE,PcBagLayout.closeBox(c.wideLayout!=null,true));return action;}
  if(phase==19&&home()){c.lobbySelection=HomeScreen.QUEST;if(c.home.studioArt.active())questHouse(QUEST_OPEN);else box(QUEST_OPEN,c.home.x(HomeScreen.QUEST)-15,204,30,33);return action;}
  if(phase==18&&q.opened&&!q.loading){if(q.count==0||q.rows[q.selected]==null||q.rows[q.selected].id!=41){for(int i=0;i<q.local.book.rows.length;i++){QuestBook.Row r=q.local.book.rows[i];if(r!=null&&r.id==41&&r.ready()){selectGraduation();break;}}}if(q.count>0&&q.rows[q.selected]!=null&&q.rows[q.selected].id==41&&q.claimEnabled())box(CLAIM,QuestScreen.CLAIM_X,QuestScreen.CLAIM_Y,QuestScreen.CLAIM_W,QuestScreen.CLAIM_H);else box(QUEST_CLOSE,293,3,22,22);return action;}
  return 0;
 }
 void execute(){int a=target();OfflineLobby l=c.offlineLobby;switch(a){
  case CREATE: c.net.selection=0;l.key(13,0,true);break;
  case CONFIRM: c.net.create.focus=2;l.key(13,0,true);break;
  case INVITE: c.roomSelection=2;l.waitingAction();break;
  case INVITE_ROW: c.net.social.popupKey(13,0,true);break;
  case SLOT: l.toggleLocalSlot();break;
  case START: c.roomSelection=5;l.waitingAction();break;
  case BAG_FASHION: c.bag.key('l',0,false);uiStep=1;break;
  case BAG_EQUIP: c.bag.key('p',0,false);uiStep=2;break;
  case BAG_INFO: c.bag.showInfo();uiStep=3;break;
  case BAG_CLOSE: c.bag.leave();break;
  case SHOP_INFO: c.shop.showInfo();uiStep=1;break;
  case SHOP_CLOSE: c.shop.leave();break;
  case FORGE_ITEM: c.forge.key(13,0,true);if(c.forge.step==1)uiStep=1;break;
  case FORGE_STONE: c.forge.key(13,0,true);if(c.forge.step==2)uiStep=2;break;
  // Show the real controls but do not consume stones/buff or money in onboarding.
  case FORGE_LUCK: c.forge.focus=7;c.forge.info=true;uiStep=3;break;
  case FORGE_PROTECT: c.forge.focus=8;c.forge.info=true;uiStep=4;break;
  case FORGE_CLOSE: c.forge.leave();break;
  case DUNGEON_CLOSE: l.close();break;
  case RANK_CLOSE: c.ranking.close();break;
  case QUEST_OPEN: c.lobbySelection=HomeScreen.QUEST;c.home.activate();if(q.opened){phase=18;selectGraduation();say(2,"Đây là bảng nhiệm vụ của bạn.|Bên trái là danh sách, bên phải là mục tiêu, tiến độ và phần thưởng.|~Chọn Nhận thưởng để lấy quà hoàn thành luyện tập nhé!|Khi hoàn thành các nhiệm vụ khác, bạn cũng nhận thưởng tại đây.");}break;
  case CLAIM: q.claim();break;
  case QUEST_CLOSE: q.closeBoard();break;
  case RESULT: q.key(13,0,true);break;
 }}
 boolean locked(){return active()&&!g.opened&&!g.preview&&!c.popup.opened&&!c.typing.active()&&!c.presentation.settings&&!(q.practice.active&&(c.mode==1||c.mode==5&&q.practice.lesson));}
 boolean key(int key,boolean ok){if(!locked())return false;if(skipPrompt){if(ok)skip();else if(key=='0'||key==-7)skipPrompt=false;return true;}if(key=='0'||key==-7){if(phase!=8&&c.mode!=14)skipPrompt=true;return true;}if(ok||target()==QUEST_OPEN&&(key=='c'||key=='C')||action==BAG_FASHION&&(key=='l'||key=='L')||action==BAG_EQUIP&&(key=='p'||key=='P'))execute();return true;}
 boolean pointer(int x,int y){if(!locked())return false;if(skipPrompt){if(c.wideLayout!=null){if(y>=116&&y<143){if(x>=165&&x<275)skip();else if(x>=45&&x<155)skipPrompt=false;}}else if(y>=139&&y<169){if(x>=160&&x<280)skip();else if(x>=40&&x<160)skipPrompt=false;}return true;}if(target()!=0&&x>=tx&&x<tx+tw&&y>=ty&&y<ty+th)execute();return true;}
 boolean onboardingPending(){return !c.onlineAccount()&&!g.preview&&(q.local.book.storySeen&DONE)==0&&(active()||q.practice.active&&q.practice.lesson||g.opened&&!g.replay&&(g.id==0||g.id==1)||(q.local.book.storySeen&STARTED)!=0);}
 boolean persistSkip(){long old=q.local.book.storySeen;q.local.book.storySeen|=DONE|STARTED|3L;if(!q.local.save()){q.local.book.storySeen=old;return false;}reset();g.completed=-1;q.awaiting=false;q.autoChecked=false;return true;}
 void skipOnExit(){if(q.features.feature>=0)q.features.finish();if(onboardingPending())persistSkip();}
 void skip(){if(!persistSkip()){skipPrompt=false;c.message("Chưa lưu được. Hãy thử lại.");return;}g.close();q.closeBoard();c.net.social.opened=c.net.social.offlineInvite=false;if(q.practice.active)q.practice.leave();c.openLobby();c.message("Đã bỏ qua hướng dẫn. Có thể luyện tập lại với Mia.");}
 void marker(int x,int y,int w,int h){if(x<0||y<0||w<1||h<1||x+w>320||y+h>240)return;int col=0xffd54a; /* Native focus belongs to the screen; only draw the pointer here. */int ax=Battle.clamp(x+w/2,14,306);if(y>=42)g.arrow(ax,y);else{int ay=y+h+3;if(ay+12<240){c.g.setColor(col);c.g.fillTriangle(c.ox+ax*c.s,c.oy+ay*c.s,c.ox+(ax-7)*c.s,c.oy+(ay+10)*c.s,c.ox+(ax+7)*c.s,c.oy+(ay+10)*c.s);}}}
 // All native arrows are drawn without the generic 4:3 transform: only the
 // target is converted, never the 42px arrow sprite origin a second time.
 void marker360(int x,int y,int w,int h){
  if(x<0||y<0||w<1||h<1||x+w>320||y+h>180)return;
  boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
  try{
   int ax=Battle.clamp(x+w/2,14,306);
   if(y>=42)g.arrow(ax,y);
   else if(y+h+12<=180){int ay=y+h;c.g.setColor(0xffd54a);c.g.fillTriangle(c.ox+ax*c.s,c.oy+ay*c.s,c.ox+(ax-7)*c.s,c.oy+(ay+10)*c.s,c.ox+(ax+7)*c.s,c.oy+(ay+10)*c.s);}
   else if(y>=10){c.g.setColor(0xffd54a);c.g.fillTriangle(c.ox+ax*c.s,c.oy+y*c.s,c.ox+(ax-7)*c.s,c.oy+(y-10)*c.s,c.ox+(ax+7)*c.s,c.oy+(y-10)*c.s);}
  }finally{c.wideLayout.direct=old;}
 }
 void drawTarget(){
  if(!active()||g.opened||g.preview||c.popup.opened||c.typing.active()||c.presentation.settings)return;
  boolean wide=c.wideLayout!=null;
  if(skipPrompt){boolean old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;try{int dy=wide?-23:0;c.rect(40,85+dy,240,84,0x48351f);c.pcCenter("Bỏ qua hướng dẫn?",160,101+dy);c.pcCenter("0: ở lại • OK: bỏ qua",160,117+dy);c.ui.button("Ở lại",45,139+dy,110,27,false);c.ui.button("Bỏ qua",165,139+dy,110,27,true);}finally{if(wide)c.wideLayout.direct=old;}return;}
  if(target()==0)return;
  if(wide){boolean old=c.wideLayout.direct;c.wideLayout.direct=true;try{marker360(tx,ty,tw,th);int y=ty<75?168:1;String text=targetHint();c.rect(64,y,192,11,0x42321d);c.pcCenter(c.pcShort(text,188),160,y+1);}finally{c.wideLayout.direct=old;}return;}
  marker(tx,ty,tw,th);int y=ty<25?228:1;String text=targetHint();c.rect(64,y,192,11,0x42321d);c.pcCenter(c.pcShort(text,188),160,y+1);
 }
 String targetHint(){switch(action){case CREATE:return "Tạo phòng";case CONFIRM:return "Xác nhận tạo phòng";case INVITE:return "Mời đồng đội";case INVITE_ROW:return "Mời Bot";case SLOT:return phase==4?"Mời Bot ra":phase==5?"Đóng ô chờ":"Mở ô chờ";case START:return "Bắt đầu luyện tập";case BAG_FASHION:return "L: Thời trang";case BAG_EQUIP:return "P: Trang bị";case BAG_INFO:return "Xem thông tin vật phẩm";case SHOP_INFO:return "Xem thông tin món đồ";case FORGE_ITEM:return "Chọn trang bị";case FORGE_STONE:return "Chọn đá";case FORGE_LUCK:return "Xem bùa may mắn";case FORGE_PROTECT:return "Xem bùa bảo vệ";case QUEST_OPEN:return "C: Nhiệm vụ";case CLAIM:return "Nhận thưởng";case RESULT:if(q.practice.lesson){OnlineResult r=c.net.results;return r.stage==0?(r.eligible()?"Xem thẻ thưởng":"Tiếp tục"):r.claimed?"Về sảnh":"Chọn thẻ để lật";}return "Trở về / tiếp tục";default:return "Trở về / tiếp tục";}}
 static String bag(){return "Đây là túi đồ của bạn. Mình cùng xem qua nhé!|~P: Trang bị. L: Thời trang. #: Đổi tab (Đạo cụ).|Dùng phím điều hướng để chọn vật phẩm.|~Nhấn Enter/OK một lần để xem và nhấc trang bị.|Dùng phím điều hướng để chuyển tới ô trống; OK để đặt. Nhấn OK lại tại ô nguồn để mặc đồ.|~Phím mềm trái: xem thông tin. Phím mềm phải: trở về.|~Tab Đạo cụ: chọn thẻ EXP VIP và nhấn OK để cộng EXP VIP. Tích EXP để lên cấp VIP.|Cánh và trang phục giúp bạn đẹp hơn, hãy xem chỉ số trước khi mặc.|Bạn có thể thử các thao tác rồi trở về sảnh.";}
 static String shop(){return "Chào bạn! Cùng mình khám phá cửa hàng nhé.|Di chuyển để chọn món đồ. Nhân vật trong phòng thử giữ nguyên đồ đang thử.|~OK lần 1: mặc thử. OK lần 2 trên cùng món: thêm vào giỏ hoặc bỏ chọn.|Bạn có thể thử áo, nón, tóc, kính và các món khác để phối đồ trước khi mua.|~Đạo cụ: nhấn OK, nhập số lượng rồi xác nhận để thêm vào giỏ. Chưa trừ tiền.|~B hoặc Mua: mở giỏ hàng. Tích hoặc bỏ tích từng món rồi xác nhận thanh toán.|Mua xong, mở túi đồ để trang bị. Hãy trở về sảnh khi đã xem xong.";}
 static String forge(){return "Mình dẫn bạn đến tiệm rèn nhé! Đây là nơi tăng sức mạnh trang bị.|~Chọn trang bị, nhấn OK, chọn loại đá rồi OK.|Chỉnh số lượng đá và xem tỷ lệ thành công trước khi xác nhận.|~Chọn checkbox May 15%, May 25% hoặc Bảo vệ. Hai bùa may mắn có thể cộng dồn. P/L: đổi tab tiệm rèn.|Bùa may mắn hỗ trợ tỷ lệ; bùa bảo vệ giảm rủi ro theo luật cường hóa.|Không cần rèn ngay nếu chưa đủ đá. Hãy quay lại sảnh.";}
 static String dungeon(){return "Đây là sảnh Ải Viễn Chinh. Có nhiều cuộc phiêu lưu thú vị đang chờ bạn đấy!|~Lv15: mở Huyệt Ma Kiến. Lv30: mở Tà Thần.|Chọn độ khó vừa sức, tạo phòng hoặc tham gia phòng có sẵn.|Hãy chuẩn bị trang bị và đồng đội trước khi đánh Boss.|Vượt ải để lật thẻ nhận quà. Bạn chưa cần vào trận lúc này.|Nhấn trở về sảnh sau khi đã xem.";}
 static String quests(){return "Chào bạn! Mình là Tom, rất vui được gặp bạn.|~Bạn nhấn C để mở bảng nhiệm vụ từ sảnh nhé.|Bên trái là danh sách; bên phải là mục tiêu, tiến độ và quà.|Nhiệm vụ cố định, hằng ngày, hằng tuần, tuần hoàn và thành tựu giúp bạn luôn có mục tiêu.|~Lên/xuống: chọn nhiệm vụ. Trái/phải: đổi nhóm.|Hoàn thành mục tiêu rồi bạn quay lại chọn Nhận thưởng nhé.|Mở túi đồ để sử dụng hòm quà. Phần thưởng Offline và Online tách riêng.|Bạn thử đọc mục tiêu và hoàn thành nhiệm vụ đầu tiên nhé! Mình sẽ đợi bạn quay lại.";}
 String story(int id){switch(id){case 0:return "Chào mừng bạn đến thế giới Gunny!|Mình là Linda, rất vui được gặp bạn! Cùng khám phá thế giới Gunny nhé.";case 1:return "Mình dẫn bạn đến sảnh chiến đấu trước nhé!|~Bạn chọn Sảnh để xem danh sách phòng nhé.";case 5:return bag();case 6:return shop();case 7:return forge();case 9:return quests();case 13:return "Chúc mừng bạn! Đã đến lúc mình cùng viễn chinh rồi!|~Lv15: Huyệt Ma Kiến đã mở.|Bạn nhớ chuẩn bị trang bị và rủ đồng đội để đánh bại Nữ Vương Kiến nhé!";case 16:return "Bạn ơi, mình vừa nghe tin một sức mạnh bí ẩn đang trỗi dậy!|~Lv30: Tà Thần đã mở.|Hãy cùng đồng đội khám phá vùng đất của Bulan và Sulan!";default:return GuideData.STORY[id];}}
}
