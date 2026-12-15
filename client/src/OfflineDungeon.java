/** Local Ant Cave campaign; never logs in or sends account/network requests. */
final class OfflineDungeon {
 final PhoneCanvas c;boolean active,settled,picker,skipped;int stage,difficulty,kills,spawned,alive;
 final int[] allies = {-1,-1};
 boolean localGuest,guestReady,searching;long readyAt,searchUntil,nextJoin,nextRoomChat,roomLineUntil;String roomLine="";int chatIndex,roomSpeaker=-1;
 int closedSlots,localRoomId;String localTitle="Phó bản vui vẻ";
 OfflineDungeon(PhoneCanvas canvas){c=canvas;}
 void open(){active=false;localGuest=guestReady=searching=false;roomLine="";roomSpeaker=-1;roomLineUntil=0;nextJoin=System.currentTimeMillis()+2000;nextRoomChat=nextJoin+3000;localRoomId=199;localTitle="Phó bản vui vẻ";stage=0;allies[0]=allies[1]=-1;closedSlots=0;picker=false;c.roomSelection=29;c.mode=19;}
 int roomActor(int seat){return localGuest&&seat<2?2-seat*2:seat*2;}
 void tickRoom(long now){if(active||localRoomId<=0||picker||c.dungeon.rewardsOpen||c.net.social.opened||c.popup.opened||c.offlineLobby.friendsOverlay||c.typing.active())return;
  if(searching){if(now>=searchUntil){searching=guestReady=false;begin();}return;}
  if(guestReady&&now>=readyAt){fillGuestAllies();searching=true;searchUntil=now+1000+now%4001;c.net.waiting.releaseArt();return;}
  if(!guestReady&&now>=nextJoin){nextJoin=now+2300+now%1800;for(int i=0;i<2;i++)if(allies[i]<0&&(closedSlots&(1<<(2+i*2)))==0){int b=(localRoomId+i+(int)(now%BotRoster.COUNT))%BotRoster.COUNT;if(b==allies[1-i])b=(b+1)%BotRoster.COUNT;allies[i]=b;c.presentation.cue(158);roomSpeaker=2+i*2;roomLine=c.offlineLobby.dialogue.variant(b,BotDialogue.READY);roomLineUntil=now+3400;c.presentation.cue(150);break;}}
  if(!guestReady&&now>=nextRoomChat){nextRoomChat=now+6500;int i=chatIndex++%2,b=allies[i];if(b>=0){roomSpeaker=2+i*2;roomLine=c.offlineLobby.dialogue.pickContext(b,BotDialogue.GO,true);roomLineUntil=now+3400;c.presentation.cue(150);}}
 }
 void fillGuestAllies(){if(!localGuest)return;for(int i=0;i<2;i++)if(allies[i]<0&&(closedSlots&(1<<(2+2*i)))==0){int b=(localRoomId+i)%BotRoster.COUNT;if(b==allies[1-i])b=(b+1)%BotRoster.COUNT;allies[i]=b;}}
 void readyGuest(){if(searching)return;guestReady=!guestReady;if(guestReady){fillGuestAllies();long now=System.currentTimeMillis();readyAt=now+3400;roomSpeaker=2;roomLine=c.offlineLobby.dialogue.variant(allies[0],BotDialogue.READY_GO);roomLineUntil=readyAt;c.presentation.cue(150);nextRoomChat=readyAt+1000;}}
 void draw(){
  if(searching){c.net.waiting.drawSoloSearch();return;}
  c.dungeon.drawRoom(false);
  if(!picker&&!c.dungeon.rewardsOpen&&System.currentTimeMillis()<roomLineUntil)c.net.chat.roomSpeech.drawLocalSpeech(roomSpeaker,roomLine,false);
  if(picker)c.dungeon.drawPicker();
  else if(c.dungeon.rewardsOpen)c.dungeon.drawRewardPopup();
  if(c.net.social.offlineInvite && c.net.social.opened)c.net.social.drawInvitePopup();
  if(c.toastTicks>0)c.drawBattleNotice();
 }
 void key(int key,int dir,boolean ok){
  if(c.dungeon.rewardsOpen){c.dungeon.keyRewards(key,dir,ok);return;}
  if(searching){if(key=='0'||key==-7||key=='n'||key=='N'){searching=guestReady=false;}return;}
  if((key=='0'||key=='n'||key=='N')&&!picker&&!c.net.social.opened){c.dungeon.leaveWaiting();return;}
  if(c.net.social.offlineInvite && c.net.social.opened)c.net.social.popupKey(key,dir,ok);

  else c.dungeon.keyRoom(false,key,dir,ok);
 }
 void pointer(int x,int y){
  if(c.dungeon.rewardsOpen){c.dungeon.pointerRewards(x,y);return;}
  if(searching){if(y>=212&&x<149)searching=guestReady=false;return;}
  if(c.net.social.offlineInvite && c.net.social.opened)c.net.social.popupPointer(x,y);
  else c.dungeon.pointerRoom(false,x,y);
 }
 void begin(){
  fillGuestAllies();active=true;settled=skipped=false;if(stage<1)stage=1;kills=spawned=alive=0;prepare();
 }
 void returnForBoss(){c.returnOfflineEncounter(true);}
 void returnRoom(int nextStage){active=settled=skipped=picker=guestReady=searching=false;stage=nextStage;kills=spawned=alive=0;readyAt=searchUntil=0;roomSpeaker=-1;roomLine="";roomLineUntil=0;nextJoin=System.currentTimeMillis()+2000;nextRoomChat=nextJoin+3000;c.dungeon.closeRewards();c.loadout.resetFocus();c.net.waiting.releaseArt();c.roomSelection=5;c.mode=19;}
 void prepare(){
  try{
   Battle b=c.game;
   if(c.onlineAccount()||c.requireWeapon()){active=false;return;}
   c.training=false;c.twoPlayers=false;
   int allyMode=c.allyMode;
   c.allyMode=0;
   try{c.beginMatch(stage>=3?stage+5:stage==1?6:7);}
   finally{c.allyMode=allyMode;}
   b.configureOnlineTeam();b.explicitHumans=true;b.deferNext=true;
   b.turnLimit=b.countdown=450;b.dungeonDifficulty=difficulty;b.dungeonStage=stage;
   for(int i=0;i<6;i++){
    b.units[i].human=i==0;
    b.units[i].hp=0;
    b.units[i].dead=false;
    if(stage==2&&i%2==1)b.units[i].npc=2;
   }
   Battle.Unit u=b.units[0];
   AntCaveRules.placeAlly(b,0);u.weapon=c.equipped;u.experience=c.experience;
   u.wingHp=c.vip.hp();ForgeRules.apply(u,c.economy.bonuses(),c.economy.ranks());ItemRules.apply(u,c.wornMask);
   u.hp=u.maxHp;u.energy=u.maxEnergy;b.refreshAim(u);c.applyOfflineGod();
   for(int slot=2;slot<=4;slot+=2)if(allyAt(slot)>=0)prepareAlly(b,slot);
   if(stage>=3){TribalRules.setup(b,stage-2,difficulty,false);c.observeOffline();c.loadTicks=0;c.mode=14;return;}
   alive=0;b.active=1;
   if(stage==1){
    alive=AntCaveRules.initialAntWave(b);
    spawned=AntCaveRules.count(alive);
    b.active=AntCaveRules.firstAnt(b,1);
   b.botPhase=AntCaveRules.ANT_INTRO;
   }else{
    AntCaveRules.spawn(b,1,3,difficulty);
    AntCaveRules.place(b,1,2,0);
    AntCaveRules.startQueenIntro(b);
   }
   c.observeOffline();c.loadTicks=0;c.mode=14;
  }catch(Exception e){c.returnOfflineEncounter(false);c.popup.notice(DungeonScreen.TITLE,"Không tải được ải viễn chinh");}catch(OutOfMemoryError low){c.returnOfflineEncounter(false);c.popup.notice(DungeonScreen.TITLE,"Không đủ bộ nhớ để tải ải viễn chinh");}
 }
 int allyAt(int actor) { return actor==2||actor==4 ? allies[actor/2-1] : -1; }
 private void prepareAlly(Battle battle, int slot) throws java.io.IOException {
  int ally = allyAt(slot);
  Battle.Unit bot = battle.units[slot];
  c.actorSex[slot] = c.botSex(ally);
  c.actorSkin[slot] = c.botSkin(ally);
  String appearance = c.actorSex[slot] + "_0_" + c.actorSkin[slot];
  c.localBotIds[slot]=ally;
  c.actors[slot] = c.load("bot-look-"+ally);
  c.actorStand[slot] = c.load("bot-stand-"+ally);
  c.versusPortrait[slot] = null;
  bot.botStyle = BotRoster.style(ally);Battle.botKit(bot,ally);
  AntCaveRules.placeAlly(battle,slot);
  bot.dead = false;
  bot.hp = bot.maxHp;
  bot.weapon = c.botWeapon(ally);
  bot.experience = Progression.matchedBotExperience(ally,c.experience);
  int[] ranks=new int[ForgeRules.SLOTS];int rank=Progression.botForgeRank(bot.experience);for(int i=0;i<ranks.length;i++)ranks[i]=rank;
  ForgeRules.apply(bot,ForgeRules.equipped(ranks,c.actorSex[slot],BotRoster.mask(ally),bot.weapon,c.actorSkin[slot],BotRoster.look(ally)),ranks);ItemRules.apply(bot,BotRoster.mask(ally));bot.hp=bot.maxHp;bot.energy=bot.maxEnergy;
  battle.refreshAim(bot);
 }
 void progress(){
  if(!active)return;
  Battle b=c.game;
  if(stage>=3){if(!b.over&&b.pendingNext&&!b.busy())b.completeTurn();return;}
  if(stage==1){
   int remaining=AntCaveRules.survivingAnts(b,alive);
   kills+=AntCaveRules.count(alive^remaining);alive=remaining;
   if(b.over&&b.winner==0)b.ballCount=b.bursts=b.settle=0;
   if((b.pendingNext||b.over)&&!b.busy()&&(!b.over||b.winner==0)){
    if(kills>=AntCaveRules.ANT_GOAL){b.over=true;b.winner=0;b.pendingNext=false;return;}
    int next=AntCaveRules.spawnAntWave(b,spawned,alive);
    spawned+=AntCaveRules.count(next^alive);alive=next;
    if(b.over&&b.winner==0){b.over=false;b.winner=-1;b.pendingNext=true;}
   }
  }
  if(!b.over&&!AntCaveRules.dying(b)&&b.turn>300){b.over=true;b.winner=1;}
  if(!b.over&&b.pendingNext&&!b.busy())b.completeTurn();
 }
 void skipStage(){
  Battle b=c.game;
  if(!active||b.over||AntCaveRules.dying(b))return;
  skipped=true;
  b.ballCount=b.bursts=b.settle=0;
  if(stage>=3){TribalRules.win(b,0);return;}
  if(stage==1){
   for(int i=0;i<AntCaveRules.ANTS.length;i++)b.units[AntCaveRules.ANTS[i]].hp=0;
   spawned=kills=AntCaveRules.ANT_GOAL;
   alive=0;
  }else b.units[1].hp=0;
  b.check();
  progress();
 }
 void finish(){if(settled)return;settled=true;if(!skipped&&c.offlineCombat!=null)c.quests.local.finish(c.game,c.offlineCombat,stage>=3?stage+5:stage==1?6:7,false);if(c.game.winner==0){c.wins++;if(stage==2||stage==6){c.gifts.awardOffline(difficulty);if(stage==2&&difficulty==1)c.economy.offlineClear=true;}}c.experience=(int)Math.min(2147483647L,c.experience+(c.game.winner==0?300L:100L));c.economy.save();c.saveExperience();c.saveSettings();}
}
