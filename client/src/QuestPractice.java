import java.io.*;
/** Isolated practice encounter. Lesson cards use the offline payout outbox only. */
final class QuestPractice {
 final PhoneCanvas c;final OfflineQuests local;boolean active,survival,lesson,finished,savedAim;int weapon,map,startX,startAngle,lastShot,step,lastTurn=-1,healBefore,buffs,hintPower=-1,hintError,hintAngle,hintWind,hintX,hintY,hintEnemyX,hintEnemyY;boolean missed;int powFireBefore,powHitsBefore,hintAim,hintSearch,hintFace,hintSlope;long nextHint;CombatTracker tracker;
 QuestPractice(PhoneCanvas canvas,OfflineQuests q){c=canvas;local=q;}
 void start(boolean teach,boolean two,int w,int m){if(c.onlineAccount()&&!c.quests.lab.active){c.message("Về Offline để luyện tập và làm nhiệm vụ Offline.");return;}if(c.net.inBattle||c.net.roomId!=0||c.net.busy||c.net.pending.length()>0){c.message("Về sảnh và chờ tải xong để luyện tập.");return;}c.quests.preload();if(!active)savedAim=c.game.cheatAim;active=true;finished=false;survival=two;lesson=teach;weapon=w;map=m;c.game.cheatAim=false;c.training=false;c.offlineDungeon.active=false;c.twoPlayers=false;c.allyMode=0;c.chosenAllyBot=-1;c.quests.opened=false;c.quests.guide.close();c.popup.opened=false;c.presentation.settings=false;try{c.beginMatch(map);if(c.mode!=1){active=false;c.game.cheatAim=savedAim;return;}c.mode=14;c.loadTicks=0;c.loadingRequested=false;c.net.results.reset();}catch(IOException e){active=false;c.game.cheatAim=savedAim;c.mode=0;c.message("Không tải được sân tập: "+e.getMessage());}}
 void prepare()throws IOException{if(c.quests.lab.active){c.quests.lab.prepare();return;}Battle b=c.game;if(survival){b.configureTeam(1);b.units[2].hp=0;b.units[2].dead=true;}int exp=local.book.wallet[1];for(int i=0;i<b.unitCount;i++){Battle.Unit u=b.units[i];u.human=i==0;u.npc=0;u.team=i==0?0:1;u.experience=exp;u.god=false;u.wingHp=0;u.forgeAttack=u.forgeDefense=u.forgeLuck=u.forgeWeaponBonus=0;for(int k=0;k<u.weaponForge.length;k++)u.weaponForge[k]=0;u.weapon=i==0?weapon:PhoneCanvas.ACTIVE_WEAPONS[(i+2)%PhoneCanvas.ACTIVE_WEAPONS.length];if(i!=2||!survival)ItemRules.apply(u,3);if(i>0){c.actorSex[i]=i%2;c.actorSkin[i]=i;c.actors[i]=c.load("look"+c.actorSex[i]+"_0_"+c.actorSkin[i]);c.actorStand[i]=c.load("stand"+c.actorSex[i]+"_0_"+c.actorSkin[i]);}}if(survival){b.units[2].hp=0;b.units[2].dead=true;}b.hotseat=false;b.explicitHumans=true;b.windLimit=Progression.windLimit(exp);int weaponMask=0;for(int i=0;i<b.unitCount;i++)if(b.units[i].hp>0)weaponMask|=1<<b.units[i].weapon;c.combatWeapons.prepare(weaponMask);tracker=new CombatTracker(b){protected void onTitle(int actor,int title,int turn){super.onTitle(actor,title,turn);CombatTitles f=c.combatTitles;if(f.size==CombatTitles.CAPACITY){f.names[f.head]=null;f.head=(f.head+1)%CombatTitles.CAPACITY;f.size--;f.started=0;}int slot=(f.head+f.size)%CombatTitles.CAPACITY;f.queue[slot]=(byte)title;f.names[slot]=c.actorName(actor);f.size++;}};b.combatObserver=tracker;startX=b.units[0].x;startAngle=b.units[0].angle;lastShot=tracker.fires[0];step=0;lastTurn=-1;missed=false;hintPower=-1;nextHint=0;buffs=0;powFireBefore=powHitsBefore=hintSearch=0;if(lesson){b.lessonRules=true;b.lessonStep=0;placeLesson(b);startX=b.units[0].x;startAngle=b.units[0].angle;b.units[1].maxHp=b.units[1].hp=1200;b.units[0].maxEnergy=Math.max(600,b.units[0].maxEnergy);b.units[0].energy=b.units[0].maxEnergy;b.windLimit=Math.max(10,b.windLimit);b.turnLimit=1800;b.countdown=b.turnLimit;b.beginTurn(0);if(b.wind==0)b.wind=10;healBefore=b.units[0].heals;}}
 void tick(){if(!active||!lesson||c.mode!=1||c.game.over||c.game.ending()||c.popup.pausedOffline)return;Battle b=c.game;Battle.Unit u=b.units[0];
  if(b.active==0&&b.input()&&!b.charging){if(step==0&&Math.abs(u.x-startX)>=6){step=1;c.held=0;startAngle=u.angle;}if(step==1&&Math.abs(u.angle-startAngle)>=5){step=2;c.held=0;lastShot=tracker.fires[0];}if(step==4&&tracker.hits[1]>0&&u.heals<healBefore){step=5;}if(step==5){buffs|=b.usedProps&7;if((buffs&7)==7){step=6;hintPower=-1;nextHint=0;}}
   // Final exercise: require a real POW activation, then a real shot. A missed
   // or nonlethal shot earns another full rage bar only in this isolated lesson.
   if(step==7&&!b.pow){missed=tracker.bpowFires[0]>powFireBefore&&tracker.hits[0]==powHitsBefore;step=6;hintPower=-1;nextHint=0;}
   if(step==6){if(b.pow){step=7;powFireBefore=tracker.bpowFires[0];powHitsBefore=tracker.hits[0];hintPower=-1;nextHint=0;}else u.rage=100;}
   if(step==7&&c.held==0&&System.currentTimeMillis()>=nextHint)updatePowHint(b,u);
   if((step==2||step==3)&&c.held==0&&System.currentTimeMillis()>=nextHint){nextHint=System.currentTimeMillis()+350;if(hintPower<0||u.angle!=hintAngle||u.x!=hintX||u.y!=hintY||b.wind!=hintWind||b.units[1].x!=hintEnemyX||b.units[1].y!=hintEnemyY){hintPower=bestPower(b,u.angle);hintAngle=u.angle;hintWind=b.wind;hintX=u.x;hintY=u.y;hintEnemyX=b.units[1].x;hintEnemyY=b.units[1].y;}}
  }
  if(step==2&&tracker.fires[0]>lastShot)step=3;
  if(step==3&&tracker.hits[0]>0){step=4;healBefore=u.heals;missed=false;}
  b.lessonStep=step;
  if(b.active==1&&!b.busy()&&lastTurn!=b.turn){lastTurn=b.turn;if(step<4){missed=tracker.fires[0]>lastShot;b.next();return;}if(step==4&&(tracker.hits[1]==0||u.hp==u.maxHp&&u.heals==healBefore)){b.botActing=true;try{b.aim();b.fire();}finally{b.botActing=false;}return;}b.next();return;}
  if(step==4&&u.hp==u.maxHp&&b.active==0&&b.input()&&!b.charging&&lastTurn>=0){/* Bot may miss; player can pass to retry. */}
 }
 void placeLesson(Battle b){int best=99999,bx=-1,by=0,ey=0;for(int x=55;x<Battle.W-210;x+=8){int y=b.ground.surface(x,10),z=b.ground.surface(x+170,10);if(y<30||z<30||y>=Battle.H-15||z>=Battle.H-15||b.ground.solid(x,y-15)||b.ground.solid(x+170,z-15)||Math.abs(b.ground.surface(x+8,10)-y)>5||Math.abs(b.ground.surface(x-8,10)-y)>5)continue;int score=Math.abs(y-z)*4+Math.abs(x-(Battle.W/2-85));if(score<best){best=score;bx=x;by=y;ey=z;}}if(bx>=0){b.units[0].x=bx;b.units[0].y=by;b.units[1].x=bx+170;b.units[1].y=ey;b.units[0].face=1;b.units[1].face=-1;b.refreshAim(b.units[0]);b.refreshAim(b.units[1]);}}
 // Use the actual fixed-point flight steps for the final POW hint, rather than
 // the AI's coarse distance estimate. No world changes, no per-render search.
 int powError(Battle b,int angle,int power){
  Battle.Ball shot=b.make(angle,power);Battle.Unit u=b.units[0],e=b.units[1];
  for(int age=1;age<=1600;age++){
   b.advanceBallistic(shot);
   int x=shot.x/256,y=shot.y/256;
   if(b.ground.solid(x,y)||Battle.hitsUnit(e,x,y)||age>24&&Battle.hitsUnit(u,x,y)){
    int dx=x-e.x,dy=y-Battle.targetY(e),dist=dx*dx+dy*dy;
    int r=shot.radius+23;return dist<r*r?dist:999999;
   }
   if(x< -25||x>Battle.W+25||y>Battle.H+35)break;
  }return 999999;
 }
 void searchPow(Battle b,int angle){int best=999999,power=50;
  for(int p=5;p<=100;p+=5){int err=powError(b,angle,p);if(err<best){best=err;power=p;}}
  int base=power;for(int p=Math.max(1,base-4);p<=Math.min(100,base+4);p++){int err=powError(b,angle,p);if(err<best){best=err;power=p;}}
  if(hintPower<0||best<hintError){hintError=best;hintPower=power;hintAim=angle;}
 }
 void updatePowHint(Battle b,Battle.Unit u){
  nextHint=System.currentTimeMillis()+350;Battle.Unit e=b.units[1];
  if(hintPower<0||u.angle!=hintAngle||u.x!=hintX||u.y!=hintY||b.wind!=hintWind||e.x!=hintEnemyX||e.y!=hintEnemyY||u.face!=hintFace||u.slope!=hintSlope){
   hintPower=-1;hintSearch=0;hintAngle=u.angle;hintX=u.x;hintY=u.y;hintWind=b.wind;hintEnemyX=e.x;hintEnemyY=e.y;hintFace=u.face;hintSlope=u.slope;searchPow(b,u.angle);return;
  }
  // Only one additional angle per 350ms if the current angle cannot hit.
  if(hintError==999999&&hintSearch<6){int offset=(hintSearch/2+1)*10;if((hintSearch++&1)!=0)offset=-offset;int a=Battle.clamp(u.angle+offset,Battle.minLocalAngle(u),Battle.maxLocalAngle(u));if(a!=u.angle)searchPow(b,a);}
 }
 int bestPower(Battle b,int angle){int best=999999,power=50;for(int p=5;p<=100;p+=5){int err=powError(b,angle,p);if(err<best){best=err;power=p;}}int base=power;for(int p=Math.max(1,base-4);p<=Math.min(100,base+4);p++){int err=powError(b,angle,p);if(err<best){best=err;power=p;}}hintError=best;return power;}
 String hint(){if(step==0)return "Bạn thử di chuyển bằng trái / phải nhé. Mỗi bước tốn thể lực.";if(step==1)return "Bạn dùng lên / xuống chỉnh góc nhé. Nhớ nhìn hướng và lực gió.";if(step==2||step==3){Battle b=c.game;int dx=Math.abs(b.units[1].x-b.units[0].x);return (missed?"Không sao, thử lại nhé! ":"")+"Địch X:"+b.units[1].x+" Y:"+b.units[1].y+", cách "+dx+". "+(hintPower<0?"Giữ "+c.keyBindings.name(32)+" để căn lực.":hintError>900?"Thử đổi góc/hướng bắn.":"Giữ "+c.keyBindings.name(32)+", thả ở lực "+hintPower+".");}if(step==4)return tracker.hits[1]==0||c.game.units[0].hp==c.game.units[0].maxHp&&c.game.units[0].heals==healBefore?"Bot chưa bắn trúng bạn rồi. "+c.keyBindings.name('v')+": bỏ lượt để Bot thử lại.":""+c.keyBindings.name('r')+": hồi 10% máu, tốn 150 thể lực.";if(step==5){if((buffs&1)==0)return ""+c.keyBindings.name('q')+": liên kích, tốn 110 thể lực.";if((buffs&2)==0)return ""+c.keyBindings.name('w')+": tam liên kích, tốn 110 thể lực.";return ""+c.keyBindings.name('e')+": tăng công 50%, tốn 90 thể lực.";}if(step==6)return (missed?"Không sao, thử lại nhé! ":"Tốt lắm! ")+"Mình đã nạp đầy 100 nộ cho bạn rồi! "+c.keyBindings.name('b')+": bật BPOW.";if(step==7){Battle b=c.game;Battle.Unit u=b.units[0];if(hintPower<0)return "BPOW đã bật rồi! Mình đang tính lực bắn giúp bạn.";if(hintError==999999)return (b.units[1].x-u.x)*u.face<0?"Bạn quay mặt về phía Bot rồi chỉnh góc nhé.":"Bạn thử đổi góc lên/xuống để tìm đường bắn nhé.";if(u.angle!=hintAim)return "BPOW đã bật! Chỉnh góc "+Battle.aimAngle(u,hintAim)+"°, lực gợi ý "+hintPower+".";return "BPOW đã bật! Góc "+Battle.aimAngle(u)+"°. Giữ "+c.keyBindings.name(32)+", thả ở lực "+hintPower+".";}return null;}
 // Only the requested input is passed to the normal battle handler.
 boolean lockBattle(){return active&&lesson&&c.mode==1;}
 boolean retryBot(){Battle b=c.game;Battle.Unit u=b.units[0];return tracker==null||tracker.hits[1]==0||u.hp==u.maxHp&&u.heals==healBefore;}
 int requiredProp(){if(step==4&&!retryBot()&&c.game.units[0].heals==healBefore)return 3;if(step==5){int done=buffs|(c.game.usedProps&7);return (done&1)==0?0:(done&2)==0?1:(done&4)==0?2:-1;}return -1;}
 boolean acceptTargetOK(boolean ok){if(!ok||!lockBattle()||!c.battleControlsVisible())return false;if(step==6){c.useProp(5);return true;}if(step!=4&&step!=5)return false;if(step==4&&retryBot()){c.game.pass();return true;}int prop=requiredProp();if(prop>=0)c.useProp(prop);return true;}
 boolean allowedKey(int key,int dir,boolean ok){if(!lockBattle())return true;if(key=='0')return true;if(!c.battleControlsVisible())return false;switch(step){case 0:return dir==1||dir==2;case 1:return dir==4||dir==8;case 2:case 3:return dir!=0||ok;case 4:return retryBot()?(key=='v'||key=='V'):requiredProp()==3&&c.buffKey(key)==3;case 5:return requiredProp()>=0&&c.buffKey(key)==requiredProp();case 6:return c.buffKey(key)==5;case 7:return c.game.pow&&(dir!=0||ok);default:return dir!=0||ok||c.buffKey(key)>=0||key=='v'||key=='V';}}
 boolean allowedTouch(int x,int y){if(!lockBattle())return true;if(!c.battleControlsVisible())return false;boolean dial=c.dialHudHit(x,y);int dx=x-20,dy=y-(PhoneCanvas.HUD_DIAL_Y+19);boolean horizontal=Math.abs(dx)>Math.abs(dy);switch(step){case 0:return dial&&horizontal;case 1:return dial&&!horizontal;case 2:case 3:return dial||x>=40&&x<208&&y>=211;case 4:if(retryBot())return c.passHit(x,y);case 5:int prop=requiredProp();return prop>=0&&x>=296&&x<320&&y>=50+27*prop&&y<77+27*prop;case 6:return x>=270&&x<314&&y>=188&&y<232;case 7:return c.game.pow&&(dial||x>=40&&x<208&&y>=211);default:return dial||x>=40&&x<208&&y>=211||x>=296&&y>=50&&y<185||x>=270&&x<314&&y>=188&&y<232||c.passHit(x,y);}}
 void drawTarget(){if(!lockBattle()||!c.battleControlsVisible()||c.freeCamera)return;TutorialTour t=c.quests.guide.tour;
  if(c.wideLayout!=null){
   // Battle HUD draws with world=true. Bottom HUD is shifted by 60; the
   // five props instead move to a horizontal row. Do not use UI y()*3/4.
   if(step==0||step==1)t.marker360(1,PhoneCanvas.HUD_DIAL_Y-60,39,39);
   else if(step==2||step==3)t.marker360(40,211-60,168,27);
   else if(step==4&&retryBot())t.marker360(c.battleTimerX()-16,62,32,14);
   else if(step==4||step==5){int prop=requiredProp();if(prop>=0)t.marker360(50+26*prop,125,24,24);}
   else if(step==6)t.marker360(270,188-60,44,44);
   else if(step==7){if(hintPower>=0&&hintError!=999999&&c.game.units[0].angle==hintAim)t.marker360(40,211-60,168,27);else t.marker360(1,PhoneCanvas.HUD_DIAL_Y-60,39,39);}
   return;
  }
  if(step==0||step==1)t.marker(1,PhoneCanvas.HUD_DIAL_Y,39,39);else if(step==2||step==3)t.marker(40,211,168,27);else if(step==4&&retryBot())t.marker(c.battleTimerX()-16,62,32,14);else if(step==4||step==5){int prop=requiredProp();if(prop>=0)t.marker(296,50+27*prop,24,24);}else if(step==6)t.marker(270,188,44,44);else if(step==7){if(hintPower>=0&&hintError!=999999&&c.game.units[0].angle==hintAim)t.marker(40,211,168,27);else t.marker(1,PhoneCanvas.HUD_DIAL_Y,39,39);} }
 void advance(){c.message("Bạn thử làm theo hướng dẫn trước nhé!");}
 void finish(){if(c.quests.lab.active)return;if(finished)return;finished=true;if(lesson){if(c.game.winner==0&&step>=7&&tracker.bpowFires[0]>0&&local.book.tutorialStep<6){local.book.tutorialStep=6;int[] d=new int[QuestData.COUNT];d[QuestData.TUTORIAL]=1;local.book.apply(d);local.book.storyAvailable|=1L<<12;local.save();}return;}local.finish(c.game,tracker,map,survival);}
 void leave(){if(c.quests.lab.active){c.quests.lab.leave();return;}boolean tour=c.quests.guide.tour.active();boolean won=c.game.over&&c.game.winner==0&&step>=7&&tracker!=null&&tracker.bpowFires[0]>0;if(lesson&&!won&&c.quests.guide.tour.onboardingPending()){if(!c.quests.guide.tour.persistSkip()){c.message("Chưa lưu được. Hãy thử lại.");return;}tour=false;}active=false;c.game.lessonRules=false;c.game.lessonStep=0;c.game.combatObserver=null;c.game.cheatAim=savedAim;c.training=false;c.held=c.fireKey=0;c.releaseBattleArt();c.net.results.reset();c.mode=0;if(tour){c.openLobby();c.quests.guide.tour.afterBattle(won);}else c.quests.openNpc(1);}
 static final long LESSON_CARD=1L<<27;
 boolean lessonWon(){return active&&lesson&&c.game.over&&c.game.winner==0&&step>=7&&tracker!=null&&tracker.bpowFires[0]>0;}
 boolean lessonCardAvailable(){return lessonWon()&&(local.book.storySeen&LESSON_CARD)==0;}
 boolean claimLessonCard(int amount){
  if(!lessonCardAvailable()||c.onlineAccount())return false;
  QuestLocalPayout payout=c.quests.gifts.payout;
  if(local.failed&&!local.save()||!payout.recover()){c.message("Chưa lưu được quà. Hãy thử lại.");return false;}
  QuestBook backup=local.book.copy();
  try{int[] reward=new int[QuestBook.REWARDS];reward[0]=amount;payout.prepare(reward);local.grantLocal(reward);local.book.storySeen|=LESSON_CARD;
   if(!local.save()){local.book=backup;c.message("Chưa lưu được quà. Hãy thử lại.");return false;}
  }catch(Exception e){local.book=backup;c.message("Chưa nhận được quà. Hãy thử lại.");return false;}
  if(!payout.recover())c.message("Đang lưu quà. Nhấn OK để thử lại.");return true;
 }
 boolean leaveLessonResult(){if(local.failed&&!local.save()||!c.quests.gifts.payout.recover()){c.message("Chưa lưu được quà. Hãy thử lại.");return false;}leave();return true;}
 void result(){if(lesson){c.net.results.draw();return;}c.all();c.rect(0,0,320,240,0x302317);c.pcCenter(c.game.winner==0?"HOÀN THÀNH LUYỆN TẬP":"THỬ LẠI NHÉ, CHIẾN BINH",160,28);c.pcCenter("Ví Offline: "+local.book.wallet[0]+" xu",160,66);c.pcCenter("EXP Offline: "+local.book.wallet[1],160,84);c.pcCenter("Trúng: "+tracker.hits[0]+"  •  Chí mạng: "+tracker.critHits[0],160,110);c.pcCenter(local.failed?"Chưa lưu được. Thử lưu lại trước khi thoát.":"Đã lưu riêng tiến độ luyện tập",160,138);c.ui.button("OK: về sảnh",50,177,220,28,true);}
}
