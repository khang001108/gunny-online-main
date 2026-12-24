import java.io.IOException;
import javax.microedition.lcdui.Image;

/** Local two-sided test room. Never consumes saved items or records match rewards. */
final class PracticeLab {
 final PhoneCanvas c;boolean active,itemsOpen,swapPending;int map,focus,itemFocus,reviveTarget=-1;
 int seconds=12,roomSide; Image playerPreview,dummyPreview;
 static final int[] ROOM_FOCUS={0,1,RoomLoadout.EQUIPPED,RoomLoadout.AVAILABLE,29,2,5,47};final int[] weapons={0,3},kit={13,11,15};
 PracticeLab(PhoneCanvas owner){c=owner;}
 boolean roomOpen(){return c.quests.opened&&c.quests.view==3&&!active;}
 void open(){if(c.net.inBattle||c.net.roomId!=0||c.offlineLobby.waiting||c.offlineDungeon.active){c.message("Về sảnh và chờ tải xong để mở phòng tập.");return;}c.quests.view=3;focus=0;roomSide=0;c.roomSelection=5;c.loadout.resetFocus();releaseRoomArt();}
 void releaseRoomArt(){playerPreview=dummyPreview=null;}
 // Kept for the old training configuration API; it never changes saved equipment.
 void change(int delta){if(focus==0)map=(map+MapCatalog.COUNT+delta)%MapCatalog.COUNT;else if(focus<3)changeWeapon(focus-1,delta);else if(focus<6){int i=BattleProps.availableIndex(kit[focus-3]);kit[focus-3]=BattleProps.availableId((i+BattleProps.availableCount()+delta)%BattleProps.availableCount());}}
 void changeWeapon(int side,int delta){int w=weapons[side];do{w=(w+WeaponCatalog.COUNT+delta)%WeaponCatalog.COUNT;}while(!WeaponCatalog.valid(w));weapons[side]=w;}
 void closeRoom(){releaseRoomArt();c.loadout.resetFocus();c.quests.view=0;c.quests.action=6;}
 void activateRoom(){int f=c.roomSelection;if(f==0||f==1){roomSide=f;changeWeapon(f,1);}else if(f==2){changeWeapon(roomSide,1);}else if(f==5)start();else if(f==47)closeRoom();else if(f==29){c.loadout.resetFocus();c.maps.openPractice();}else if(c.loadout.group(f))c.loadout.enterGroup(f,false);}
 int roomX(int id){return id==0?56:id==1?159:id==47?183:c.loadout.x(id);}
 int roomY(int id){return id==0||id==1?104:id==47?217:c.loadout.y(id);}
 void moveRoom(int dir){int from=c.roomSelection,best=from,score=999999;for(int i=0;i<ROOM_FOCUS.length;i++){int id=ROOM_FOCUS[i],dx=roomX(id)-roomX(from),dy=roomY(id)-roomY(from),along=dir==1?-dx:dir==2?dx:dir==4?-dy:dy,cross=dir==1||dir==2?dy:dx;if(along<=0)continue;int v=along*along+cross*cross*4;if(v<score){score=v;best=id;}}c.roomSelection=best;if(best==0||best==1)roomSide=best;}
 void roomKey(int key,int dir,boolean ok){if(key=='0'||key=='n'||key=='N'||key==27){closeRoom();return;}if(c.loadout.groupKey(key,dir,ok,false))return;if(key==-7){closeRoom();return;}if(key=='f'||key=='F'){changeWeapon(roomSide,1);return;}if(key==-6){c.roomSelection=29;activateRoom();return;}if(dir!=0)moveRoom(dir);else if(ok)activateRoom();}
 void roomPointer(int x,int y){if(c.loadout.groupPointer(x,y,false))return;int f=c.loadout.hit(x,y);if(x>=5&&x<210&&y>=48&&y<154)f=x<108?0:1;else if(x>=166&&x<207&&y>=195&&y<240)f=47;if(f<0)return;boolean again=c.roomSelection==f;c.roomSelection=f;if(f==0||f==1){roomSide=f;if(again)activateRoom();}else activateRoom();}
 void drawRoom(){
  c.all();c.loadRoomArt();c.loadout.load();RoomLoadout l=c.loadout;
  c.img(l.background,0,0);c.img(l.left,0,0);
  c.pcText("Luyện tập tự do",12,10);c.pcText("Hai bên • "+seconds+" giây",12,24);
  try{if(playerPreview==null)playerPreview=c.equipmentPreview(c.gender,c.skin,c.customLook,c.look,c.wornMask,52,64);if(dummyPreview==null)dummyPreview=c.standingPreview(1,0,false,52,64);}catch(Exception ignored){}catch(OutOfMemoryError low){}
  for(int i=0;i<2;i++){int x=i==0?5:108;c.img(l.card,x,48);c.pcText(c.pcShort(i==0?c.playerName:"Bên 2",73),x+5,51);
   if(i==0)c.vip.back(c.vip.exp(),c.vip.wing(),x+52,138,0,false);c.img(i==0?playerPreview:dummyPreview,x+24,73);c.drawLevel(c.experience,x+70,62);
   if(WeaponCatalog.valid(weapons[i]))c.img(c.weapons[weapons[i]],x+8,115);
   if(i==0)c.img(c.roomHost,x+4,141);else c.img(c.roomReady,x+12,99);
   if(c.roomSelection==i)c.drawSelectionGlow(x-1,47,102,107);
  }
  c.pcCenter(c.pcShort(PhoneCanvas.WEAPON_NAMES[weapons[0]],98),56,157);c.pcCenter(c.pcShort(PhoneCanvas.WEAPON_NAMES[weapons[1]],98),159,157);
  c.pcText("OK/F: Đổi VK bên "+(roomSide+1),9,174);c.pcText("H: Đổi bên trong trận",9,186);
  l.drawPracticeRoom(this);
 }
 void start(){releaseRoomArt();c.loadout.resetFocus();active=true;itemsOpen=swapPending=false;int selected=map<0?c.randomPvpMap():map;c.quests.practice.start(false,false,weapons[0],selected);if(!c.quests.practice.active){active=false;c.game.laboratory=false;c.game.deferNext=false;}}
 void prepare()throws IOException{
  reviveTarget=-1;
  Battle b=c.game;b.laboratory=true;b.lessonRules=false;b.dungeonStage=0;b.unitCount=2;b.teams=b.hotseat=b.explicitHumans=b.deferNext=true;b.combatObserver=null;b.angelSpending=null;
  for(int i=0;i<2;i++){
   Battle.Unit u=b.units[i];u.human=true;u.npc=0;u.team=i;u.god=false;u.weapon=weapons[i];u.experience=c.experience;u.wingHp=0;
   int[] ranks=c.economy.ranks();ForgeRules.apply(u,ForgeRules.equipped(ranks,c.gender,c.wornMask,u.weapon,c.skin,c.look),ranks);ItemRules.apply(u,c.wornMask);
   u.heals=999;u.itemUsed=u.invisible=u.freezeTurns=u.frozen=u.flyCooldown=0;u.maxEnergy=u.energy=Math.max(1000,u.maxEnergy);for(int k=0;k<3;k++)u.kit[k]=kit[k];for(int k=0;k<AngelRules.COUNT;k++)u.angelCounts[k]=999999;
  }
  c.actorSex[1]=1;c.actorSkin[1]=0;c.localBotIds[1]=-1;c.actors[1]=c.load("look1_0_0");c.actorStand[1]=c.load("stand1_0_0");b.units[0].face=1;b.units[1].face=-1;b.beginTurn(0);b.turnLimit=b.countdown=seconds*30;c.freeCamera=false;c.held=c.fireKey=0;
  if(!c.onlineAccount()&&c.bag.pet.local.load())PetCombat.bind(b,0,c.bag.pet.local);
  c.combatWeapons.prepare((1<<weapons[0])|(1<<weapons[1]));refill();
 }
 void refill(){Battle b=c.game;for(int i=0;i<2;i++){Battle.Unit u=b.units[i];u.energy=u.maxEnergy;u.rage=100;u.heals=999;u.flyCooldown=0;u.itemUsed=0;for(int k=0;k<AngelRules.COUNT;k++)u.angelCounts[k]=999999;}b.countdown=b.turnLimit;}
 void revive(int actor){Battle b=c.game;Battle.Unit u=b.units[actor];int y=b.ground.surface(u.x,Math.max(0,u.y-18));if(MapSpawns.safe(b.ground,u.x,y)){u.y=y;}else b.spawn(actor,actor,2);u.vy=0;u.dead=false;u.hp=u.maxHp;u.invisible=u.freezeTurns=u.frozen=u.angelShield=u.angelHoly=u.angelSlay=u.armorBuff=u.armorTurns=u.aegisHits=u.guardTicks=0;u.angelSlayActive=false;b.refreshAim(u);}
 void tick(){if(!active||c.mode!=1)return;Battle b=c.game;for(int i=0;i<2;i++)if((b.units[i].hp<=0||b.units[i].dead)&&!(i==reviveTarget&&b.angelShot==AngelRules.REVIVE))revive(i);refill();if(!b.busy()&&!b.charging&&!PetCombat.waiting(b)&&!c.powShotPending&&c.powCutinTicks==0&&(b.pendingNext||swapPending))cycle(swapPending?1-b.active:b.active);}
 void cycle(int actor){Battle b=c.game;if(reviveTarget>=0){if(b.units[reviveTarget].hp<=0)revive(reviveTarget);reviveTarget=-1;}b.units[0].team=0;b.units[1].team=1;Battle.Unit old=b.units[b.active];if(old.invisible>0)old.invisible--;old.freezeTurns=old.frozen=0;
  // H only changes the controlled side in free practice. An unused Slay
  // buff must wait for that side's next real turn instead of being consumed.
  if(swapPending&&!b.pendingNext&&old.pendingPower<0)old.angelSlayActive=false;
  b.finishPower();b.pendingNext=false;b.beginTurn(actor);b.units[actor].frozen=b.units[actor].freezeTurns=0;swapPending=false;refill();c.held=c.fireKey=0;c.freeCamera=false;c.cameraActor=actor;c.cameraOnPlayer=true;c.followCamera();}
 void swap(){swapPending=true;itemsOpen=false;c.held=c.fireKey=0;if(c.game.charging){c.game.charging=false;}tick();c.message(swapPending?"Đổi bên khi đạn và pet đánh xong.":"Bên "+(c.game.active+1)+" bắn • bên "+(2-c.game.active)+" phòng thủ.");}
 boolean key(int key,int dir,boolean ok){if(c.mode==17&&c.maps.practicePicker){c.maps.key(key,dir,ok);return true;}if(!active||c.mode!=1)return false;if(itemsOpen){if(key=='0'||key==-7||key=='d'||key=='D'){itemsOpen=false;return true;}if(dir!=0)itemFocus=Battle.clamp(itemFocus+(dir==1?-1:dir==2?1:dir==4?-5:5),0,BattleProps.availableCount()-1);else if(ok||key==-6)selectItem();return true;}if(key=='h'||key=='H'){swap();return true;}if(key=='d'||key=='D'){if(!c.game.input()){c.message("Chờ đạn kết thúc để chọn đạo cụ.");return true;}itemsOpen=true;c.toastTicks=0;c.held=c.fireKey=0;return true;}if(key=='f'||key=='F'){if(BattleProps.exclusiveUsed(c.game)){c.message(BattleProps.ANGEL_ONLY);return true;}if(c.game.input()){int w=c.game.units[c.game.active].weapon;do{w=(w+1)%WeaponCatalog.COUNT;}while(!WeaponCatalog.valid(w));try{c.combatWeapons.prepare(1<<w);}catch(IOException failure){c.message("Không tải được vũ khí.");return true;}c.game.changeWeapon(w);c.message(PhoneCanvas.WEAPON_NAMES[w]);}return true;}if(key=='0'||key==-7){leave();return true;}return false;}
 void beforeItem(int id){Battle.Unit user=c.game.units[c.game.active];if(id==5)user.rage=0;if(id==2)user.hp=Math.max(1,Math.min(user.hp,user.maxHp/2));if(id==AngelRules.REVIVE&&c.game.input()&&!c.game.charging){Battle b=c.game;reviveTarget=1-b.active;Battle.Unit target=b.units[reviveTarget];target.team=b.units[b.active].team;target.deathX=target.x;target.deathY=target.y;target.hp=0;target.dead=true;}}
 void selectItem(){int id=BattleProps.availableId(itemFocus);Battle.Unit u=c.game.units[c.game.active];u.kit[0]=id;u.itemUsed&=~1;itemsOpen=false;c.loadout.use(0);}
 boolean pointer(int x,int y){if(c.mode==17&&c.maps.practicePicker){c.maps.pointer(x,y);return true;}if(!active||c.mode!=1)return false;if(itemsOpen){if(x>=55&&x<305&&y>=58&&y<157){int col=(x-55)/50,row=(y-58)/33,index=row*5+col;if(index<BattleProps.availableCount()){if(itemFocus==index)selectItem();else itemFocus=index;}return true;}if(y>=177&&y<200){if(x<160)itemsOpen=false;else selectItem();}return true;}if(y>=30&&y<45){if(x<160)swap();else key('d',0,false);return true;}return false;}
 void draw(){if(!active||c.mode!=1)return;c.pcText("H: đổi bên "+(c.game.active+1)+" bắn",55,32);c.pcText("D: tất cả đạo cụ",179,32);if(!itemsOpen)return;c.rect(48,46,263,159,0x302317);c.pcCenter("CHỌN ĐẠO CỤ ĐỂ THỬ",180,48);for(int i=0;i<BattleProps.availableCount();i++){int x=55+i%5*50,y=66+i/5*33;c.img(c.loadout.icon(BattleProps.availableId(i)),x+12,y);if(i==itemFocus)c.drawSelectionGlowPhase(x+9,y-2,30,29,0);}c.pcCenter(c.pcShort(Battle.ITEM_NAMES[BattleProps.availableId(itemFocus)],245),180,164);c.ui.button("Đóng",57,183,116,18,false);c.ui.button("Dùng thử",181,183,120,18,true);}
 void leave(){reviveTarget=-1;active=itemsOpen=swapPending=false;c.quests.practice.active=false;c.game.laboratory=false;c.game.lessonRules=false;c.game.combatObserver=null;c.game.angelSpending=null;c.game.cheatAim=c.quests.practice.savedAim;c.game.deferNext=false;c.training=false;c.held=c.fireKey=0;c.popup.opened=c.popup.pausedOffline=false;c.releaseBattleArt();c.net.results.reset();c.mode=0;c.quests.openNpc(1);c.quests.view=3;c.roomSelection=5;c.loadout.resetFocus();releaseRoomArt();}
}
