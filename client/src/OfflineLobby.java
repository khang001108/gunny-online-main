import javax.microedition.lcdui.Image;
/** Local simulated rooms. No OnlineClient requests or socket traffic. */
final class OfflineLobby {
 final PhoneCanvas c;
 final BotDialogue dialogue=new BotDialogue();
 boolean opened,waiting,chat,own,match,searching,guestReady,quickMatch,localClosed;
 int localSide;
 long searchUntil,nextJoin,nextRoomChat,readyAt; int inviteSeat=-1; String roomLine=""; long roomLineUntil; int roomTalk,roomSpeaker=-1;
 Image bg,card,teamCard; final Image[] previews=new Image[6];
 void releaseArt(){bg=card=teamCard=null;for(int i=0;i<6;i++)previews[i]=null;}
 int tab,selected,room,host,focus,rotation,chatAt,kind,battleCount=2,opponentRoom;
 int rosterSeed=(int)System.currentTimeMillis(),lastHost=-1,lastAutomatic=-1;
 int randomBot(){rosterSeed=rosterSeed*1103515245+12345;return (rosterSeed>>>1)%BotRoster.COUNT;}
 int newHost(int row){int b=bot(row);for(int n=0;n<BotRoster.COUNT;n++){rotation=randomBot();b=bot(row);if(b!=lastHost)break;}lastHost=b;return b;}
 final int[] bots={-1,-1,-1,-1,-1,-1};
 final String[] bubble={""};
 int speaker=-1,turn=-1,hits,shots;long until,nextChat;
 LobbyChat localChat; boolean chatReturnBrowser,friendsOverlay;
 LobbyChat chatUI(){if(localChat==null)localChat=new LobbyChat(c.net,true);return localChat;}
 OfflineLobby(PhoneCanvas canvas){c=canvas;rotation=(int)(System.currentTimeMillis()/60000%BotRoster.COUNT);}
 boolean available(){return c.entry.offline&&!c.onlineAccount()&&!c.offlineTest&&!c.quests.practice.active;}
 void open(int group){opened=true;waiting=chat=searching=false;guestReady=false;quickMatch=false;tab=group;selected=0;c.net.rooms.page=0;c.net.rooms.filter=0;c.net.selection=2;c.dungeon.page=0;c.dungeon.focus=2;c.net.rooms.roomCode=c.dungeon.roomCode="";}
 boolean browser(){return opened&&!waiting&&(!chat||chatReturnBrowser)&&available();}
 static final int PVP_ROOMS_PER_KIND=12;
 int roomMapOffset;
 int listCount(){return tab==2?6:PVP_ROOMS_PER_KIND*2;}
 int listGroup(int i){return tab==2?2:i%2;}
 int listRow(int i){return tab==2?i:i/2;}
 int listId(int i){return 101+listGroup(i)*20+listRow(i);}
 int listSeats(int i){return listGroup(i)==0?2:3;}
 int listPlayers(int i){return listGroup(i)==0?1:2;}
 int listKind(int i){return listGroup(i)==1?2:0;}
 int pvpRoomMap(int group,int row){return row==0?-1:MapCatalog.pvpId((roomMapOffset+(row-1)*2+group)%MapCatalog.PVP_COUNT);}
 int listMap(int i){return tab==2?-1:pvpRoomMap(listGroup(i),listRow(i));}
 boolean listTribal(int i){return tab==2&&i%2==1;}
 void refresh(){rotation=(rotation+1)%BotRoster.COUNT;if(tab!=2)roomMapOffset=(roomMapOffset+11)%MapCatalog.PVP_COUNT;c.message("Đã cập nhật phòng Offline");}
 void joinText(String value){try{joinCode(Integer.parseInt(value));}catch(NumberFormatException e){c.message("Nhập số phòng hợp lệ");}}
 void code(){final boolean expedition=tab==2;c.typing.field("Nhập số phòng",expedition?c.dungeon.roomCode:c.net.rooms.roomCode,6,true,false,expedition?14:152,expedition?35:14,expedition?89:76,new InlineText.Done(){public void accept(String value){if(expedition)c.dungeon.roomCode=value;else c.net.rooms.roomCode=value;joinText(value);}});}
 void joinCode(int number){int group=(number-101)/20,row=(number-101)%20;if(number<101||group>2||row>=(group==2?6:PVP_ROOMS_PER_KIND)){c.message("Không tìm thấy phòng Offline");return;}tab=group;join(row,false);}
 void tool(int id){if(id==PetToolbar.TOOL)PetToolbar.open(c);else if(id==QuestScreen.TOOL)c.quests.openBoard();else if(id==41)c.openShop();else if(id==42)c.openBag();else if(id==45)openFriends();else if(id==46)c.presentation.settings=true;else if(id==47)close();}
 void create(boolean expedition){createLocal(expedition,false);}
 void createLocal(boolean expedition,boolean team){if(c.requireWeapon())return;c.net.create.opened=false;c.net.create.locked=false;c.net.create.secret="";c.net.create.team=team;c.net.create.dungeon=expedition;c.net.create.name=expedition?"Ải viễn chinh":team?"Tổ đội vui vẻ":"Thi đấu vui vẻ";tab=expedition?2:team?1:0;c.net.rooms.teamMode=team?1:0;join(0,true); }
 void activateList(int f){if(f>=41){tool(f);return;}if(f==0){create(false);return;}if(f==1){code();return;}if(f>=2&&f<34){int i=f-2;if(i<listCount())joinCode(listId(i));return;}if(f==OnlineRooms.TEAM){tab=1;c.net.rooms.teamMode=1;quickTeam();}else if(f==OnlineRooms.SOLO){tab=0;c.net.rooms.teamMode=0;quickSolo();}else if(f==OnlineRooms.FILTER){c.net.rooms.filter=(c.net.rooms.filter+1)%3;c.net.rooms.page=0;}else if(f==OnlineRooms.REFRESH)refresh();else if(f==OnlineRooms.PREV)c.net.rooms.page=Math.max(0,c.net.rooms.page-1);else if(f==OnlineRooms.NEXT){c.net.rooms.list();c.net.rooms.page=Math.min(Math.max(0,(c.net.rooms.matches-1)/c.net.rooms.pageSize()),c.net.rooms.page+1);}}
 void activateDungeon(int f){if(f>=41){tool(f);return;}if(f==0){join(0,false);return;}if(f==1){create(true);return;}if(f==34||f==35){c.dungeon.page=0;return;}if(f==36){code();return;}if(f==37){joinText(c.dungeon.roomCode);return;}if(f==38){refresh();return;}if(f>=2&&f<2+listCount())joinCode(listId(f-2));}
 boolean tribalRoom;String title="Thi đấu vui vẻ";
 void returnRoom(){opened=waiting=true;match=chat=searching=guestReady=quickMatch=false;tab=kind;focus=0;inviteSeat=-1;searchUntil=readyAt=0;roomSpeaker=speaker=turn=-1;roomLine=bubble[0]="";roomLineUntil=until=0;clearOpponents();nextJoin=System.currentTimeMillis()+2000;nextRoomChat=nextJoin+3000;c.roomSelection=5;c.net.waiting.releaseArt();c.loadout.resetFocus();}
 void close(){chatTracker=null;friendsOverlay=false;if(localChat!=null&&localChat.opened)localChat.close();chatReturnBrowser=false;boolean wasOpen=opened;opened=waiting=chat=searching=false;guestReady=false;if(wasOpen){c.net.create.opened=false;c.net.rooms.roomCode=c.dungeon.roomCode="";c.net.rooms.releaseArt();c.net.waiting.releaseArt();c.loadout.resetFocus();}releaseArt();}
 int id(int row){return 101+tab*20+row;}
 int bot(int row){return (tab*5+row+rotation)%BotRoster.COUNT;}
 boolean addChat(int bot,int event,int link){String line=dialogue.pick(bot,null,false);boolean invite=line==null;if(invite)line=dialogue.variant(bot,event)+" #"+link;chatUI().localMessage(bot,line,invite?link:-1,0,-1);return invite;}
 void replyChat(int channel){
  if(channel>0&&channel<=BotRoster.COUNT){chatUI().localMessage(channel-1,dialogue.pickContext(channel-1,BotDialogue.PRIVATE,false),-1,channel,-1);return;}
  int group=chatAt%3,row=chatAt%(group==2?6:PVP_ROOMS_PER_KIND),bot=(group*5+row+rotation)%BotRoster.COUNT,number=101+group*20+row;
  chatUI().localMessage(bot,dialogue.variant(bot,BotDialogue.REPLY_PUBLIC)+" #"+number,number,0,-1);
 }
 void tick(){if(!available())return;long now=System.currentTimeMillis();if(c.mode==19)c.offlineDungeon.tickRoom(now);if(c.mode==0&&opened){
 if(searching&&now>=searchUntil){searching=false;if(c.quests.guide.tour.launchTraining())return;prepareOpponents();start();return;}
 if(waiting&&!searching){
  if(now>=nextJoin&&!c.quests.guide.tour.roomLesson()){int slot=nextAutoSeat();if(slot>=0&&(!guestReady||kind==1)&&!quickMatch&&!c.net.social.opened){int b=freeBot(host+slot+roomTalk);if(b>=0){bots[slot]=b;c.presentation.cue(158);roomSay(slot,dialogue.variant(b,BotDialogue.JOIN));if(kind==1&&guestReady&&fullRoom())readyAt=Math.max(readyAt,now+1200);}}nextJoin=now+1700+(now%2200);}
  if(!guestReady&&now>=nextRoomChat){int a=kind==1?1+roomTalk%5:2;roomTalk++;if(a<6&&bots[a]>=0){int event=BotDialogue.READY+roomTalk%5;roomSay(a,dialogue.pickContext(bots[a],event,true));}nextRoomChat=now+5000+now%4000;}
  if(guestReady&&readyParty()&&now>=readyAt&&!friendsOverlay&&!c.typing.active()&&!c.net.social.opened&&!c.presentation.settings&&!c.popup.opened&&!c.quests.opened&&!c.quests.guide.opened){beginSearch(now);return;}
 }
 }if(c.mode==0&&now>=nextChat){nextChat=now+14000;int group=chatAt%3,row=chatAt%(group==2?6:PVP_ROOMS_PER_KIND),b=(group*5+row+rotation)%BotRoster.COUNT;int number=101+group*20+row;int event=group==2?BotDialogue.INVITE_PB:chatAt%4==1?BotDialogue.INVITE_PLAY:BotDialogue.INVITE_PVP;boolean invite=addChat(b,event,number);chatAt++;if(invite&&chatAt%3==0&&!opened&&!c.quests.opened&&!c.quests.guide.opened&&!c.presentation.settings&&!c.ranking.opened)c.message(BotRoster.NAMES[b]+" mời vào phòng #"+number+" • Enter: Chat");}}
 void openChat(){if(chat)return;chatReturnBrowser=browser();chat=true;opened=true;waiting=false;chatUI().openLocal();}
 void openFriends(){if(friendsOverlay)return;friendsOverlay=true;chatUI().openContacts();}
 void friendsKey(int key,int dir,boolean ok){chatUI().key(key,dir,ok);if(!chatUI().opened)friendsOverlay=false;}
 void friendsPointer(int x,int y){chatUI().pointer(x,y);if(!chatUI().opened)friendsOverlay=false;}
 void leaveRoom(){waiting=false;guestReady=false;searching=false;inviteSeat=-1;c.loadout.resetFocus();c.net.selection=2;}
 void finishChat(){if(localChat!=null&&localChat.opened)localChat.close();chat=false;opened=chatReturnBrowser;chatReturnBrowser=false;}
 void joinChatRoom(int link){if(friendsOverlay){c.message("Rời danh sách bạn bè trước khi vào phòng khác.");return;}finishChat();opened=true;joinCode(link);}
 void chatKey(int key,int dir,boolean ok){chatUI().key(key,dir,ok);if(chat&&!chatUI().opened)finishChat();}
 void chatPointer(int x,int y){chatUI().pointer(x,y);if(chat&&!chatUI().opened)finishChat();}
 // The local human is always battle actor 0. Room allies occupy even actors;
 // odd actors are exclusively opponents, populated only after matchmaking.
 int localSeat(){return kind==1?(own?0:2)^localSide:own?0:1;}
 int hostSeat(){return kind==1?localSide:0;}
 int actorAtSeat(int seat){
  if(kind==0){if(seat<0||seat>1)return -1;return (own?seat:1-seat)*2;}
  if(seat<0||seat>=6)return -1;
  seat^=localSide;if(!own&&seat==0)return 2;if(!own&&seat==2)return 0;return seat;
 }
 int seatForActor(int actor){for(int seat=0;seat<seatCount();seat++)if(actorAtSeat(seat)==actor)return seat;return -1;}
 int botAtSeat(int seat){int actor=actorAtSeat(seat);return actor<=0?-1:bots[actor];}
 int seatCount(){return kind==1?6:2;}
 int emptySeat(){if(bots[2]<0&&!(kind==0&&localClosed))return 2;if(kind==1&&bots[4]<0)return 4;return -1;}
 int nextAutoSeat(){if(kind!=1)return emptySeat();int[] order={1,2,3,4,5};for(int i=0;i<order.length;i++)if(bots[order[i]]<0)return order[i];return -1;}
 void switchSide(int side){if(kind!=1||searching||!own||side==localSide)return;int a=bots[2];bots[2]=bots[3];bots[3]=a;a=bots[4];bots[4]=bots[5];bots[5]=a;localSide=side;roomSpeaker=-1;c.roomSelection=side==0?8:9;c.net.waiting.releaseArt();}
 int partySize(){return 1+(bots[2]>=0?1:0)+(kind==1&&bots[4]>=0?1:0);}
 boolean fullRoom(){return kind==1?bots[1]>=0&&bots[2]>=0&&bots[3]>=0&&bots[4]>=0&&bots[5]>=0:emptySeat()<0;}
 boolean readyParty(){return kind!=1||fullRoom();}
 void ensureRoster(){int slot;while((slot=emptySeat())>=0){int b=freeBot(host+slot+roomTalk);if(b<0)break;bots[slot]=b;}}
 void clearOpponents(){for(int i=1;i<6;i+=2)bots[i]=-1;}
 void prepareOpponents(){
  if(kind!=1)clearOpponents();battleCount=kind==1?6:quickMatch?2:partySize()*2;
  int seed=(int)(System.currentTimeMillis()%4);
  opponentRoom=201+kind*20+seed;
  if(kind==1)return; // Teams must be visibly full before matchmaking; never silently fill missing seats.
  if(bots[1]<0)bots[1]=freeBot(seed);
  for(int i=3;i<battleCount;i+=2)if(bots[i]<0)bots[i]=freeBot(bots[1]+i);
 }
 void beginSearch(long now){if(!readyParty())return;if(kind!=1)clearOpponents();searching=true;searchUntil=now+1000+now%4001;c.net.waiting.releaseArt();}

 int freeBot(int seed){int first=randomBot();for(int n=0;n<BotRoster.COUNT;n++){int b=(first+n)%BotRoster.COUNT;boolean used=b==lastAutomatic;for(int i=1;i<6;i++)if(bots[i]==b)used=true;if(!used){lastAutomatic=b;return b;}}return -1;}
 void roomSay(int actor,String line){roomSpeaker=seatForActor(actor);roomLine=line;roomLineUntil=System.currentTimeMillis()+3400;c.presentation.cue(150);}
 void drawRoomSpeech(){if(roomSpeaker>=0&&System.currentTimeMillis()<roomLineUntil)c.net.chat.roomSpeech.drawLocalSpeech(roomSpeaker,roomLine,false);}
 void cancelSearch(){searching=false;guestReady=false;if(quickMatch){waiting=false;c.net.selection=2;}else{waiting=true;c.roomSelection=5;}}
 void quickSolo(){if(c.requireWeapon())return;join(0,true);if(!waiting)return;searching=quickMatch=true;c.randomMap=true;searchUntil=System.currentTimeMillis()+1000+(System.currentTimeMillis()%4001);c.net.waiting.releaseArt();}
 void quickTeam(){createLocal(false,true);}
 void join(int row,boolean create){if(c.requireWeapon())return;tribalRoom=tab==2&&!create&&row%2==1;if(tab==2&&!c.dungeon.levelAllowed(tribalRoom?1:0))return;releaseArt();c.net.waiting.releaseArt();c.loadout.resetFocus();c.roomSelection=5;chat=false;searching=false;guestReady=false;quickMatch=false;room=create?199:id(row);host=newHost(row);title=create?c.net.create.name:BotRoster.NAMES[host]+(tab==2?" • Viễn chinh":" • Thi đấu");if(!create&&tab!=2){int m=pvpRoomMap(tab,row);c.randomMap=m<0;if(m>=0)c.selectedMap=m;}own=create;localSide=0;localClosed=false;waiting=true;kind=tab;focus=0;roomTalk=0;roomSpeaker=-1;roomLine="";roomLineUntil=0;nextJoin=System.currentTimeMillis()+2000;nextRoomChat=nextJoin+3000;for(int i=0;i<6;i++)bots[i]=-1;if(!create&&kind!=2){bots[2]=host;if(kind==1)ensureRoster();}if(kind==2){bots[2]=create?-1:host;bots[4]=-1;bots[1]=bots[3]=bots[5]=-1;start();}}
 void start(){if(c.requireWeapon())return;if(kind!=2){if(!readyParty()){c.message("Chờ đủ 6 người!");return;}for(int i=1;i<battleCount;i++)if(bots[i]<0){c.message("Chưa đủ đội hình!");return;}}close();c.training=false;c.twoPlayers=false;c.allyMode=0;c.chosenAllyBot=-1;if(kind==2){match=false;c.offlineDungeon.open();c.offlineDungeon.localRoomId=room;c.offlineDungeon.localTitle=title;c.offlineDungeon.localGuest=!own;c.offlineDungeon.nextJoin=System.currentTimeMillis()+2000;c.offlineDungeon.nextRoomChat=System.currentTimeMillis()+5000;c.offlineDungeon.allies[0]=bots[2];c.offlineDungeon.allies[1]=bots[4];c.offlineDungeon.stage=tribalRoom?3:1;return;}match=true;turn=-1;speaker=-1;until=0;c.loadingRequested=true;c.resetPending=true;}
 void draw(){
  if(chat){if(chatReturnBrowser){if(tab==2)c.dungeon.drawList();else c.net.rooms.draw();}chatUI().draw();return;}
  if(waiting){if(searching)c.net.waiting.drawSoloSearch();else{c.net.waiting.drawLocal();drawRoomSpeech();if(c.net.social.offlineInvite&&c.net.social.opened)c.net.social.drawInvitePopup();}return;}
  if(browser()){if(tab==2)c.dungeon.drawList();else c.net.rooms.draw();if(c.net.create.opened)c.net.create.draw();}
 }
 void invite(){if(kind==0&&localClosed){c.message("Mở ô chờ trước khi mời.");return;}int f=c.roomSelection;int seat=f>=60&&f<66?actorAtSeat(f-60):f==1?actorAtSeat(1):-1;inviteSeat=seat>0&&bots[seat]<0?seat:kind==1?nextAutoSeat():emptySeat();if(inviteSeat<0){c.message("Phòng đã đủ người");return;}c.net.social.openOffline();}
 void inviteBot(int b){if(kind==0&&localClosed)return;if(b<0||b>=BotRoster.COUNT)return;for(int i=1;i<6;i++)if(bots[i]==b){c.message("Bot đã ở trong phòng");return;}int seat=inviteSeat>0&&bots[inviteSeat]<0?inviteSeat:kind==1?nextAutoSeat():emptySeat();if(seat<0){c.message("Phòng đã đủ người");return;}bots[seat]=b;c.presentation.cue(158);roomSay(seat,dialogue.variant(b,BotDialogue.READY));c.net.social.opened=c.net.social.offlineInvite=false;inviteSeat=-1;}
 void toggleLocalSlot(){if(!own||kind!=0||searching)return;if(bots[2]>=0){bots[2]=-1;roomSpeaker=-1;c.message("Đã mời Bot ra khỏi phòng");}else{localClosed=!localClosed;c.message(localClosed?"Đã đóng ô chờ":"Đã mở ô chờ");}nextJoin=System.currentTimeMillis()+4000;}
 void waitingAction(){int f=c.roomSelection;if(f==5){if(own){if(c.quests.guide.tour.roomLesson()){if(!c.quests.guide.tour.requestTraining()){c.message("Hãy hoàn thành hướng dẫn phòng trước.");return;}bots[2]=-1;localClosed=false;beginSearch(System.currentTimeMillis());return;}if(!readyParty()){c.message("Chờ đủ 6 người!");return;}beginSearch(System.currentTimeMillis());}else{guestReady=!guestReady;readyAt=System.currentTimeMillis()+3400;nextRoomChat=readyAt+1000;roomSay(guestReady?2:0,guestReady?dialogue.variant(bots[2],kind==1&&!fullRoom()?BotDialogue.WAIT:BotDialogue.READY_GO):"Chưa sẵn sàng");}return;}if(f==1&&kind==0&&own&&(bots[2]>=0||localClosed)){toggleLocalSlot();return;}if(f>=60&&f<66){int a=actorAtSeat(f-60);if(a==0)return;if(a>0&&bots[a]>=0){if(own){bots[a]=-1;roomSpeaker=-1;nextJoin=System.currentTimeMillis()+4000;}return;}invite();return;}if(f==2||f==1){invite();return;}if(f==7||f==47){waiting=false;guestReady=false;c.net.selection=2;return;}if(f==45){openFriends();return;}if(f==8||f==9){switchSide(f==8?0:1);return;}if((f==29||f==4)&&!own){c.message("Chỉ chủ phòng được chọn bản đồ");return;}c.loadout.activate(false);}
 void roomChat(){c.typing.field("Chat phòng","",60,false,false,12,208,290,new InlineText.Done(){public void accept(String value){if(value.trim().length()>0){roomSay(0,value);nextRoomChat=System.currentTimeMillis()+1800;}if(c.typing.keyboardSubmit&&(c.mode==10||c.mode==19))roomChat();}});}
 boolean key(int key,int dir,boolean ok){if(!opened||c.presentation.settings||c.ranking.opened)return false;if(chat){chatKey(key,dir,ok);return true;}if(c.net.create.opened){if(key=='0')c.net.create.opened=false;else c.net.create.key(key,dir,ok);return true;}if(browser()){if(key=='0'||key==-7){close();return true;}if(key=='j'||key=='J'){openChat();return true;}if(tab==2)c.dungeon.keyList(key,dir,ok);else c.net.rooms.key(key,dir,ok);return true;}
 if(waiting){if(searching){if(key=='n'||key=='N'){cancelSearch();leaveRoom();}else if(key=='0'||key==-7){cancelSearch();}else if(quickMatch&&(key=='h'||key=='H'))searchUntil=0;return true;}if(c.net.social.offlineInvite&&c.net.social.opened){if(key=='0'||key==-7){c.net.social.opened=c.net.social.offlineInvite=false;}else c.net.social.popupKey(key,dir,ok);return true;}if(c.loadout.groupKey(key,dir,ok,false))return true;if(key==-6){invite();return true;}if(key==-7){c.roomSelection=5;waitingAction();return true;}if(key=='j'||key=='J'||key==13||key==10){roomChat();return true;}if(key=='0'||key=='n'||key=='N'){leaveRoom();return true;}if(dir!=0)c.loadout.move(dir,false);else if(ok||key==-6)waitingAction();return true;}
 return true;}
 boolean pointer(int x,int y){if(!opened||c.presentation.settings||c.ranking.opened)return false;if(chat){chatPointer(x,y);return true;}if(c.net.create.opened){c.net.create.pointer(x,y);return true;}if(browser()){if(tab==2)c.dungeon.pointerList(x,y);else c.net.rooms.pointer(x,y);return true;}
 if(waiting){if(!searching&&kind==0&&own&&x>=188&&x<211&&y>=49&&y<67){toggleLocalSlot();return true;}if(searching){if(y>=212&&x<149){cancelSearch();}else if(quickMatch&&y>=200&&y<212&&x<149)searchUntil=0;return true;}if(c.net.social.offlineInvite&&c.net.social.opened){c.net.social.popupPointer(x,y);return true;}if(kind==1&&x>=6&&x<45&&((y>=77&&y<92)||(y>=165&&y<180))){switchSide(y<100?0:1);return true;}if(c.loadout.groupPointer(x,y,false))return true;if(c.loadout.pressToolbar(x,y))return true;int f=c.loadout.hit(x,y);if(f<0&&kind==1&&x>=46&&x<208&&y>=16&&y<180)f=60+(x-46)/54*2+(y>=104?1:0);else if(f<0&&kind==0&&x>=108&&x<210&&y>=48&&y<154)f=1;if(f>=0){c.roomSelection=f;waitingAction();}return true;}
 return true;}
 void say(int actor,String text){speaker=actor;bubble[0]=text;until=System.currentTimeMillis()+3400;c.presentation.cue(150);}
 // Visual chat only: observe existing state, never consume game RNG or change combat.
 final int[] chatHp=new int[Battle.MAX_UNITS],chatHits=new int[Battle.MAX_UNITS],chatCrit=new int[Battle.MAX_UNITS],chatFires=new int[Battle.MAX_UNITS];
 int chatActor,chatProps,chatSpokenTurn=-1;boolean chatPow,chatTriple;long lastBattleChat;
 CombatTracker chatTracker;
 boolean chatBot(int a){return a>0&&a<c.game.unitCount&&a<c.localBotIds.length&&c.localBotIds[a]>=0;}
 int chatOther(int actor,boolean ally){for(int i=1;i<c.game.unitCount;i++)if(i!=actor&&chatBot(i)&&c.game.units[i].hp>0&&c.game.ally(actor,i)==ally)return i;return -1;}
 int chatSide(int actor){return c.game.teams?c.game.units[actor].team:actor;}
 void chatSnapshot(CombatTracker t){Battle g=c.game;for(int i=0;i<g.unitCount;i++){chatHp[i]=g.units[i].hp;chatHits[i]=t.hits[i];chatCrit[i]=t.critHits[i];chatFires[i]=t.fires[i];}chatActor=g.active;chatProps=g.usedPropCount;chatPow=g.pow;chatTriple=g.triple;}
 void battleTick(){
  if(!match||c.onlineBattle()||c.offlineDungeon.active||c.training)return;
  CombatTracker t=c.offlineCombat;if(t==null)return;Battle g=c.game;long now=System.currentTimeMillis();
  if(chatTracker!=t||turn==-1){chatTracker=t;turn=g.turn;chatSpokenTurn=-1;lastBattleChat=0;hits=t.hits[0];shots=t.fires[0];chatSnapshot(t);int a=chatOther(0,false);if(a<0)a=chatOther(0,true);if(chatBot(a)){say(a,dialogue.variant(c.localBotIds[a],BotDialogue.START));lastBattleChat=now;chatSpokenTurn=g.turn;}return;}
  if(turn==-2)return;
  if(g.over){int a=-1;for(int i=1;i<g.unitCount;i++)if(chatBot(i)&&(a<0||g.units[i].hp>0&&g.units[a].hp<=0))a=i;
   if(chatBot(a)){boolean win=g.winner==chatSide(a);int e=g.winner==2?BotDialogue.DRAW:win?(g.teams?BotDialogue.TEAM_WIN:BotDialogue.WIN):BotDialogue.LOSE;String line=dialogue.variant(c.localBotIds[a],e);say(a,line);c.message(c.actorName(a)+": "+line);}turn=-2;return;}
  int a=-1,e=-1,priority=0,actor=g.turn==turn?g.active:chatActor;boolean changed=g.turn!=turn;
  // HP reactions, with fall distinguished from damage and ally/self damage distinguished by turn owner.
  for(int i=1;i<g.unitCount;i++)if(chatBot(i)){
   Battle.Unit u=g.units[i];int p=0,k=-1;
   if(chatHp[i]>0&&u.hp<=0&&u.y>Battle.H+20){p=100;k=BotDialogue.FALL;}
   else if(u.hp<chatHp[i]&&chatHp[i]>0){int delta=chatHp[i]-u.hp;
    if(actor==i){p=95;k=BotDialogue.SELF_HIT;}
    else if(g.ally(actor,i)){p=94;k=BotDialogue.FRIENDLY_FIRE;}
    else if(t.critHits[actor]>chatCrit[actor]){p=90;k=BotDialogue.HURT_CRIT;}
    else if(u.hp>0&&(long)u.hp*100<=20L*u.maxHp&&(long)chatHp[i]*100>20L*u.maxHp){p=88;k=BotDialogue.LOW_HP;}
    else if(u.hp>0&&(u.x<70||u.x>Battle.W-70)){p=84;k=BotDialogue.CORNER;}
    else if((long)delta*100>=30L*u.maxHp){p=82;k=BotDialogue.BIG_HURT;}
    else{p=48;k=BotDialogue.HURT;}
   }else if(u.hp>chatHp[i]){p=76;k=actor!=i&&g.ally(actor,i)?BotDialogue.RESCUED:BotDialogue.HEAL;}
   if(p>priority){a=i;e=k;priority=p;}
  }
  if(priority<78&&!changed&&g.pow&&!chatPow){a=chatBot(g.active)?g.active:chatOther(g.active,false);e=chatBot(g.active)?BotDialogue.OWN_POW:BotDialogue.ENEMY_POW;priority=78;}
  else if(priority<70&&!changed&&g.triple&&!chatTriple){int other=chatOther(g.active,false);if(chatBot(other)){a=other;e=BotDialogue.ENEMY_TRIPLE;priority=70;}}
  else if(priority<45&&!changed&&g.usedPropCount>chatProps){int other=chatOther(g.active,false);if(chatBot(other)){a=other;e=BotDialogue.ENEMY_BUFF;priority=45;}}
  for(int i=0;i<g.unitCount;i++){
   if(t.hits[i]>chatHits[i]){int p=t.critHits[i]>chatCrit[i]?85:60;if(p>priority){if(chatBot(i)){a=i;e=p==85?BotDialogue.CRIT:BotDialogue.HIT;}else{a=chatOther(i,true);if(chatBot(a))e=BotDialogue.ALLY_HIT;else{a=chatOther(i,false);e=p==85||t.actions[i].angle>60?BotDialogue.PLAYER_PRECISE:BotDialogue.HURT;}}if(chatBot(a))priority=p;}}
   if(chatBot(i)&&t.fires[i]>chatFires[i]&&priority<65){if(g.units[i].weapon==3){a=i;e=BotDialogue.BRICK;priority=65;}else{for(int j=0;j<g.unitCount;j++)if(!g.ally(i,j)&&g.units[j].hp>0&&(long)g.units[j].hp*100<=20L*g.units[j].maxHp){a=i;e=BotDialogue.FINISH;priority=65;break;}}}
  }
  if(changed){if(priority<40&&shots<t.fires[0]&&hits==t.hits[0]){a=chatOther(0,false);e=turn%2==0?BotDialogue.MISS_INSULT:BotDialogue.MISS_SARCASTIC;priority=40;}
   turn=g.turn;hits=t.hits[0];shots=t.fires[0];if(priority==0&&chatBot(g.active)&&turn%5==0){a=g.active;e=BotDialogue.BATTLE_BOAST;}}
  if(chatBot(a)&&e>=0&&chatSpokenTurn!=g.turn&&now>=until&&now-lastBattleChat>=6000){say(a,dialogue.variant(c.localBotIds[a],e));chatSpokenTurn=g.turn;lastBattleChat=now;}
  chatSnapshot(t);
 }
 void rewardChat(){if(!match||c.onlineAccount()||c.training||c.offlineDungeon.active)return;int a=chatOther(0,true);if(a<0)a=chatOther(0,false);if(a<0)for(int i=1;i<c.game.unitCount;i++)if(chatBot(i)){a=i;break;}if(chatBot(a))c.message(c.actorName(a)+": "+dialogue.variant(c.localBotIds[a],BotDialogue.REWARD));}
 void drawSpeech(){if(!match||c.onlineBattle()||c.offlineDungeon.active||speaker<0||speaker>=c.game.unitCount||System.currentTimeMillis()>until)return;Battle.Unit u=c.game.units[speaker];// Online speech also anchors to the small turn portrait, so it stays visible off camera.
 if(c.net.chat.roomSpeech.drawLocalSpeech(speaker,bubble[0],true))return;
 int x=u.x-c.cameraX,y=u.y-c.cameraY-40;if(x>=10&&x<310&&y>=35&&y<240)c.drawSpeechBubble(x,y,bubble);}
}
