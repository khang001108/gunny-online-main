import javax.microedition.lcdui.Image;import javax.microedition.rms.RecordStore;
/** Shared settings, startup reveal, soundtrack and queue presentation. */
final class GamePresentation {
 final PhoneCanvas c;boolean music=true,effects=true,showFps,settings,vibration=true,sfx=true,explosionEffects=true,masterAudio=true,showKeyHints=true;int option;int boot=2;long intro,offlineSearch;Image settingsPanel,settingsClose;Image soloFrame,soloText,soloDigits;Image searchDigits,searchFrame,searchText;Image logo,gear,cancel;final MapSound sound=new MapSound();String playing="";
 final UiSound ui;final SettingsPanel controls;int musicVolume=100,sfxVolume=65,effectsLevel=100,vibrationLevel=100,masterVolume=100;
 void setEffectsLevel(int value){effectsLevel=Battle.clamp(value,0,100);effects=effectsLevel>0;}
 boolean explosionVisible(){return explosionEffects;}
 boolean trailVisible(int index){return effects&&(effectsLevel>=75||index%(effectsLevel>=40?2:4)==0);}
 int effectiveMusic(){return masterAudio&&music?masterVolume*musicVolume/100:0;}
 int effectiveSfx(){return masterAudio&&sfx?masterVolume*sfxVolume/100:0;}
 void applyLevels(){sound.levels(effectiveMusic(),effectiveSfx());if(effectiveSfx()==0)sound.clearEffect();if(effectiveMusic()==0)stopMusic();}
 boolean skipSoloDungeonHint;
 static final String SOUND_TITLE="Âm thanh",SOUND_MESSAGE="Bật âm thanh khi chơi game?";
 static final String[] SOUND_CHOICES={"Bật","Tắt"};
 // A fresh launch asks once; resume keeps the existing canvas and selection.
 void askSound(boolean lite){boot=0;if(lite)masterAudio=false;if(lite){effects=effectsLevel>0;showFps=true;}}
 void confirmSound(){applyLevels();save();intro=System.currentTimeMillis();boot=1;}
 GamePresentation(PhoneCanvas canvas){c=canvas;ui=new UiSound(canvas);controls=new SettingsPanel(canvas,this);try{RecordStore r=RecordStore.openRecordStore("gunny-options",true);if(r.getNumRecords()>0){byte[] b=r.getRecord(1);music=b[0]!=0;effects=b[1]!=0;skipSoloDungeonHint=b.length>2&&b[2]!=0;showFps=b.length>3&&b[3]!=0;vibration=b.length<5||b[4]!=0;sfx=b.length>5&&b[5]!=0;musicVolume=b.length>6?Battle.clamp(b[6]&255,0,100):100;sfxVolume=b.length>7?Battle.clamp(b[7]&255,0,100):65;setEffectsLevel(b.length>8?(b[8]&255):(effects?100:0));explosionEffects=b.length>9?b[9]!=0:effects;vibrationLevel=b.length>10?Battle.clamp(b[10]&255,0,100):100;masterAudio=b.length<12||b[11]!=0;masterVolume=b.length>12?Battle.clamp(b[12]&255,0,100):100;showKeyHints=b.length<14||b[13]!=0;}r.closeRecordStore();}catch(Exception ignored){}applyLevels();}
 int gearX(){return c.mode==10||c.mode==16&&c.net.roomId>0&&c.net.roomKind!=1?147:253;}
 void save(){try{RecordStore r=RecordStore.openRecordStore("gunny-options",true);byte[] b={(byte)(music?1:0),(byte)(effects?1:0),(byte)(skipSoloDungeonHint?1:0),(byte)(showFps?1:0),(byte)(vibration?1:0),(byte)(sfx?1:0),(byte)musicVolume,(byte)sfxVolume,(byte)effectsLevel,(byte)(explosionEffects?1:0),(byte)vibrationLevel,(byte)(masterAudio?1:0),(byte)masterVolume,(byte)(showKeyHints?1:0)};if(r.getNumRecords()==0)r.addRecord(b,0,b.length);else r.setRecord(1,b,0,b.length);r.closeRecordStore();}catch(Exception ignored){}}
 void stopMusic(){if(playing.length()!=0){sound.request("");playing="";}}
 void silence(){sound.clearEffect();stopMusic();}
 void vibrate(int duration){if(vibration&&vibrationLevel>0&&c.running)try{Vibration.pulse(c.app,duration,vibrationLevel);}catch(Throwable ignored){}}
 void cancelVibration(){try{Vibration.pulse(c.app,0,0);}catch(Throwable ignored){}}
 // Treat loading, combat and playback as one sound scene. A menu tap can
 // cross a scene boundary, but old combat/social/reward cues must not.
 int audioScene=-1;
 void syncAudioScene(){int mode=c.mode;int scene=mode==1||mode==2||mode==3||mode==14?1:mode;if(scene!=audioScene){if(audioScene!=-1)sound.sceneChanged();audioScene=scene;}}
 void feedback(int event){syncAudioScene();if(event==2){cue(150);return;}if(c.mode==1||c.mode==3)vibrate(event==1?260:event==4?450:140);if(effectiveSfx()>0&&c.running)sound.effect(event==1?16:event);}
 void cue(int event){syncAudioScene();if(effectiveSfx()>0&&c.running)sound.effect(event);}
 void shutdown(){cancelVibration();playing="";sound.shutdown();}
 void prepareMap(int map){if(effectiveMusic()>0&&boot==2)play(MapAudio.map(map));}
 void play(String track){if(!track.equals(playing)){playing=track;sound.request(track);}}
 boolean battleAudioReady(){if(effectiveMusic()==0||boot!=2)return true;String track=MapAudio.map(c.map);return sound.ready(track);}
 // Mode 0 is also the host of the offline room browser; distinguish its overlay.
 boolean roomMusic(int mode){return mode==10||mode==12||mode==13||mode==15||mode==17||mode==19||mode==16&&(c.net.logged||c.offlineLobby.available())||mode==0&&c.offlineLobby.opened&&!c.onlineAccount();}
 String musicTrack(){
  if(boot==1)return MapAudio.MENU;
  if(c.mode==5)return c.game.winner==(c.onlineBattle()?c.net.myActor%2:0)?MapAudio.WIN:MapAudio.LOSE;
  if(c.mode==1||c.mode==2||c.mode==3||c.mode==14)return MapAudio.map(c.map);
  if(roomMusic(c.mode))return MapAudio.HALL065;
  if(c.mode==6&&roomMusic(c.shopReturnMode)||c.mode==8&&roomMusic(c.bagReturnMode))return MapAudio.HALL065;
  return MapAudio.MENU;
 }
 int sfxMode=-1;long resultIntroUntil,resultBadgeUntil;boolean resultCueDone;
 boolean resultPrelude(){return c.mode==5&&(sfxMode!=5||System.currentTimeMillis()<resultBadgeUntil); }
 boolean resultBadge(){long now=System.currentTimeMillis();return c.mode==5&&sfxMode==5&&now>=resultIntroUntil&&now<resultBadgeUntil;}
 void drawBattleResult(){if(!resultBadge()||c.quests.practice.active)return;int winner=c.game.winner;if(c.onlineBattle()&&winner<2)winner=winner==c.net.myActor%2?0:1;Image badge=winner==0?c.hudResultWin:winner==1?c.hudResultLose:c.hudResultTie;if(badge==null)return;boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;try{c.all();int width=badge.getWidth()/c.s,height=badge.getHeight()/c.s;c.img(badge,(320-width)/2,((wide?180:240)-height)/2);}finally{if(wide)c.wideLayout.direct=old;}}
 void tick(){sound.compactProfile(c.s==1);syncAudioScene();ui.tick();if(c.mode!=sfxMode){int prev=sfxMode;sfxMode=c.mode;if(prev==1)sound.endCharge();if(c.mode==5){resultCueDone=false;resultIntroUntil=System.currentTimeMillis()+(sound.originalEffects()&&effectiveSfx()>0?2500:0);resultBadgeUntil=resultIntroUntil+2400;cue(40);}}if(boot==2&&!c.net.startupTried)c.net.startupLogin();if(offlineSearch>0&&System.currentTimeMillis()-offlineSearch>1800){bot();}if(c.mode==5&&System.currentTimeMillis()<resultIntroUntil)return;if(effectiveMusic()==0||boot==0){stopMusic();if(c.mode==5&&!resultCueDone){resultCueDone=true;cue(c.game.winner==(c.onlineBattle()?c.net.myActor%2:0)?63:64);}return;}if(c.mode==5)resultCueDone=true;play(musicTrack());}
 boolean searching(){return c.onlineAccount()?c.net.roomId>0&&c.net.phase==0&&(c.net.matchQueued||c.net.roomKind==1&&c.net.waitingSeconds>0):offlineSearch>0;}
 void toggleSearch(){if(!searching()&&c.requireWeapon())return;if(c.onlineAccount()){if(c.net.roomKind==1){c.net.request("leave");return;}if(c.net.host)c.net.request("start");return;}if(offlineSearch>0)offlineSearch=0;else offlineSearch=System.currentTimeMillis();}
 void bot(){if(c.onlineAccount()){if(c.net.roomKind==0&&!c.net.host){c.message("Chờ chủ phòng chọn đấu bot");return;}if(c.net.queueSeconds()>0)c.net.request("botvote");}else{offlineSearch=0;c.chosenAllyBot=c.game.rand(BotRoster.COUNT);c.training=false;c.loadingRequested=true;c.resetPending=true;}}
 // The versus background has a dedicated left status frame (5,175)-(149,229).
 // Keep the countdown inside it, below the room ID and away from the portraits.
 static final int SOLO_QUEUE_X=5,SOLO_QUEUE_Y=193,SOLO_QUEUE_W=144,SOLO_QUEUE_H=35;
 void queue(){
  if(!searching()||c.loadout.activeFocus()||c.net.soloSearching())return;
  int elapsed=c.onlineAccount()?0:(int)((System.currentTimeMillis()-offlineSearch)/1000);
  if(!c.onlineAccount()&&elapsed>=60){offlineSearch=0;c.message("Hết 60 giây tìm trận");return;}
  boolean solo=c.onlineAccount()&&c.net.roomKind==1;
  int sec=c.onlineAccount()?c.net.queueSeconds():Math.max(0,60-elapsed);
  sec=Battle.clamp(sec,0,99);ui.countdown(0,sec);
  if(solo){
   if(soloText==null)soloText=c.combatRoomArt("match744-solo-text");
   if(soloDigits==null)soloDigits=c.combatRoomArt("match744-solo-digits");
   c.all();
   c.part(soloDigits,sec/10*13,0,13,16,11,195,false);
   c.part(soloDigits,sec%10*13,0,13,16,24,195,false);
   c.img(soloText,43,197);
   c.pcCenter(c.pcShort((showKeyHints?c.keyBindings.name('h')+": ":"")+"đấu bot",66),40,215);
   c.pcCenter(c.pcShort((showKeyHints?c.keyBindings.name(-7)+": ":"")+"hủy",68),112,215);
   return;
  }
  if(searchFrame==null){searchFrame=c.combatRoomArt("match742-search-frame");searchText=c.combatRoomArt("match742-search-text");}
  if(searchDigits==null)searchDigits=c.combatRoomArt("room-loading-digits");
  int qx=5,qy=159;
  c.img(searchFrame,qx,qy);
  c.part(searchDigits,sec/10*17,0,17,21,qx+13,qy+7,false);
  c.part(searchDigits,sec%10*17,0,17,21,qx+30,qy+7,false);
  c.img(searchText,qx+65,qy+3);
  c.pcCenter(c.onlineAccount()&&c.net.roomKind==0&&!c.net.host?"Chờ chủ phòng chọn bot":(showKeyHints?c.keyBindings.name('h')+": đấu bot • "+c.keyBindings.name(32)+": hủy":"Đấu bot • Hủy"),qx+128,qy+21);
 }

 void draw(){if(boot<2){c.all();c.rect(0,0,320,240,0);if(boot==0){c.popup.render(SOUND_TITLE,SOUND_MESSAGE,SOUND_CHOICES,masterAudio?0:1);return;}if(logo==null)logo=c.combatRoomArt("intro-logo");c.img(logo,40,55);int t=(int)(System.currentTimeMillis()-intro);if(t>900){int[] shade=new int[320*c.s];for(int y=0;y<240*c.s;y++){int alpha=Battle.clamp((t-900)*255/700-(240-y/c.s)*2,0,255);for(int x=0;x<shade.length;x++)shade[x]=alpha<<24;c.g.drawRGB(shade,0,shade.length,c.ox,c.oy+y,shade.length,1,true);}}if(t>2100){boot=2;logo=null;}return;}if(gear==null)gear=c.combatRoomArt("settings-icon");if(c.keyBindings.opened)return;if(settings){if(settingsPanel==null){settingsPanel=c.combatRoomArt("settings743-popup");settingsClose=c.combatRoomArt("bag715-close");}
 controls.draw();
 return;}if(c.mode==10||c.mode==16&&c.net.roomId>0&&!c.net.social.opened&&!c.net.create.opened&&!c.net.chat.opened)queue();}
 Image logoutFrame;Image logoutPanel(){if(logoutFrame==null)logoutFrame=NativeUi.fit(settingsPanel,256*c.s,166*c.s,5*c.s);return logoutFrame;}
 boolean canResetOffline(){return !c.onlineAccount()&&c.entry.offline&&c.mode==0&&!c.offlineTest&&!c.quests.practice.active&&!c.net.inBattle&&!c.net.busy&&c.net.pending.length()==0&&c.net.operation.length()==0&&!c.net.wake.waiting&&c.net.roomId==0;}
 void lastOption(){if(c.onlineAccount())logout();else if(canResetOffline())c.popup.open("Khôi phục Offline","Xóa toàn bộ nhân vật, vật phẩm, nhiệm vụ và tiến độ Offline? Không thể hoàn tác. Game sẽ thoát, hãy mở lại. Online giữ nguyên.",new String[]{"Hủy","Khôi phục"},OfflineReset.CONFIRM);}
 void logout(){c.popup.open("Đăng xuất","Đăng xuất tài khoản hiện tại?",new String[]{"Hủy","Đăng xuất"},32);}
 static final String[] LABELS={"Nhạc nền","Hiệu ứng đạn","Hiển thị FPS","Rung","Âm hiệu ứng"};
 boolean enabled(int i){return i==0?music:i==1?effects:i==2?showFps:i==3?vibration:sfx;}
 void selectOption(int i){option=i;if(i==0){music=!music;if(!music)stopMusic();}else if(i==1)setEffectsLevel(effects?0:100);else if(i==2)showFps=!showFps;else if(i==3){vibration=!vibration;if(vibration)vibrate(140);else cancelVibration();}else if(i==4){sfx=!sfx;if(!sfx)sound.clearEffect();}else if(i==5)c.keyBindings.open();else lastOption();applyLevels();save();}
 boolean key(int key,int dir,boolean ok){if(boot==0){if(dir==1)masterAudio=true;if(dir==2)masterAudio=false;if(dir==4||dir==8)masterAudio=!masterAudio;if(ok||key==-6)confirmSound();return true;}if(boot==1)return true;if(settings){controls.key(key,dir,ok);return true;}if(c.onlineAccount()&&key=='*'&&(c.mode==0||c.mode==10||c.mode==16)){settings=true;return true;}if(searching()&&(c.mode==10||c.mode==16&&!c.net.social.opened&&!c.net.create.opened)&&(key=='h'||key=='H')){bot();return true;}if(searching()&&(c.mode==10||c.mode==16&&!c.net.social.opened&&!c.net.create.opened)&&ok&&!c.loadout.group(c.roomSelection)){toggleSearch();return true;}return false;}
 boolean pointer(int x,int y){if(boot<2){if(boot==0){c.popup.layout(SOUND_TITLE,SOUND_MESSAGE,SOUND_CHOICES);int hit=c.popup.choiceAt(SOUND_CHOICES,x,y);if(hit>=0){masterAudio=hit==0;confirmSound();}}return true;}if(settings){return controls.point(x,y);}if(searching()&&(c.mode==10||c.mode==16&&!c.net.social.opened&&!c.net.create.opened)){
  boolean solo=c.onlineAccount()&&c.net.roomKind==1;
  if(solo){
   if(x>=SOLO_QUEUE_X&&x<SOLO_QUEUE_X+SOLO_QUEUE_W&&y>=SOLO_QUEUE_Y+20&&y<SOLO_QUEUE_Y+SOLO_QUEUE_H){if(x<77)bot();else toggleSearch();return true;}
  }else if(x>=5&&x<207&&y>=159&&y<194){if(y>=179)bot();else toggleSearch();return true;}
 }return false;}
}
