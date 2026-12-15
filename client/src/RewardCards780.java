import javax.microedition.lcdui.Image;

/** Shared card art and server-confirmed picks for team and dungeon results. */
final class RewardCards780 {
 final OnlineResult result;
 final PhoneCanvas c;
 final OnlineClient n;
 int selected,offlinePicks,revealing=-1;
 long revealAt;
 final boolean[] taken=new boolean[18];
 final int[] amount=new int[18],type=new int[18];
 Image stone,wing,expCard;final Image[] gradeIcons=new Image[4];
 RewardCards780(OnlineResult result){this.result=result;c=result.c;n=result.net;}
 void reset(){
  expCard=null;offlineDeck=false;selected=offlinePicks=0;revealing=-1;revealAt=0;
  for(int i=0;i<taken.length;i++){taken[i]=false;amount[i]=type[i]=0;}
 }
 int picks(){return result.online()?n.rewardPicks:offlinePicks;}
 int limit(){return result.online()?DungeonRewards.picks(n.roomKind,n.dungeonStage):c.offlineDungeon.active?DungeonRewards.picks(3,c.offlineDungeon.stage):2;}
 int columns(){return result.smallDeck()?3:6;}
 void reveal(int card){c.presentation.cue(48);revealing=card;revealAt=System.currentTimeMillis();}
 boolean flipping(){return System.currentTimeMillis()-revealAt<700;}
 boolean open(int card){return result.online()?n.deckRevealed||n.cardNames[card]!=null&&n.cardNames[card].length()>0:offlinePicks>=limit()||taken[card];}
 int left(){return result.smallDeck()?166:13;}
 boolean offlineDeck;
 void draw(){
  if(!result.online()&&offlinePicks>=limit()&&!offlineDeck){offlineDeck=true;for(int i=0;i<columns()*3;i++)if(!taken[i]){if(c.offlineDungeon.active){rollExpedition(i);}else{rollPvp(i);}}}

  if(stone==null)stone=c.stoneShop.icon(0);
  c.all();c.img(result.background,0,0);
  c.pcCenter((result.smallDeck()?"ẢI "+((result.online()?n.dungeonStage:c.offlineDungeon.stage)>=3?DungeonRewards.tribalNumber(result.online()?n.dungeonStage:c.offlineDungeon.stage):1)+" • ":"")+"BẢNG THẺ • "+picks()+"/"+limit()+" đã chọn",160,13);
  if(result.smallDeck()){
   c.img(result.light,5,39);
   c.vip.back(c.vip.actorExp(result.actor()),c.vip.actorWing(result.actor()),66,169,0,false,18);
   c.img(result.hero,18,49);
   c.pcCenter(c.pcShort(result.name(result.actor()),128),78,175);
  }
  if(result.online()&&n.clock793)c.pcText(""+result.cardSeconds()+"s",286,13);
  int cols=columns();
  for(int i=0;i<cols*3;i++){
   int x=left()+i%cols*51,y=45+i/cols*59;
   if(i==revealing&&flipping()){
    int frame=(int)Math.min(6,(System.currentTimeMillis()-revealAt)/100);
    c.part(result.flip,frame*38,0,38,55,x,y,false);
   }else{
    boolean opened=open(i);
    c.img(opened?result.front:result.back,x,y);
    if(opened){
     int reward=result.online()?n.cardCoins[i]:amount[i],kind=result.online()?n.cardTypes[i]:type[i];
     if(kind==PvpCardRules.EXP_CARD){if(expCard==null)expCard=c.combatRoomArt("quest-gifts");c.part(expCard,0,0,22,22,x+8,y+7,false);c.pcCenter("EXP",x+19,y+25);}else if(kind==PvpCardRules.VIP1){c.img(c.vip.cardIcon(0),x+8,y+7);c.pcCenter("VIP1",x+19,y+25);}else if(kind>=4&&kind<=7){int grade=kind-4;if(gradeIcons[grade]==null)gradeIcons[grade]=c.combatRoomArt("craft-material-"+(grade+1));c.img(gradeIcons[grade],x+8,y+7);c.pcCenter("Lv"+(grade+2),x+19,y+25);}else if(kind<2){c.img(kind==1?stone:result.gold,x+8,y+9);if(kind==1)c.pcCenter("Lv1",x+19,y+25);}else if(kind==2){c.img(c.stoneShop.icon(5),x+8,y+7);}else if(kind==ExpeditionCards.PROTECT){c.img(c.stoneShop.icon(6),x+8,y+7);}else c.img(c.weapons[8],x+8,y+7);
     c.pcCenter("+"+reward,x+19,y+35);
     if(result.online())c.pcCenter(c.pcShort(n.cardNames[i]==null?"":n.cardNames[i],36),x+19,y+46);
    }
   }
   if(selected==i)c.drawSelectionGlow(x-2,y-2,42,59);
  }
  c.pcCenter(picks()>=limit()?(result.online()?"OK: về phòng chờ":result.smallDeck()?"OK: tiếp tục ải sau":c.offlineDungeon.active?"OK: về phòng chờ":"OK: về sảnh"):n.receivingReward()?"Đang nhận thưởng...":"Chọn thẻ • OK: lật",160,228);
 }
 void draw360(){
  if(!result.online()&&offlinePicks>=limit()&&!offlineDeck){offlineDeck=true;for(int i=0;i<columns()*3;i++)if(!taken[i]){if(c.offlineDungeon.active)rollExpedition(i);else rollPvp(i);}}
  WideModalArt art=result.art360();c.all();art.img(result.background,0,0,320,180);
  c.wideLayout.control(0,0,1,1,0,0,320,180);
  if(result.smallDeck())result.hero360();
  if(picks()>=limit()){
   result.resultText360(result.online()?"OK: về phòng chờ":result.smallDeck()?"OK: tiếp tục ải sau":c.offlineDungeon.active?"OK: về phòng chờ":"OK: về sảnh",result.smallDeck()?237:160,9,result.smallDeck()?140:260);
   c.wideLayout.control(0,225,320,15,result.smallDeck()?165:0,4,result.smallDeck()?150:320,23);
  }else{
   result.resultText360(n.receivingReward()?"Đang nhận thưởng...":"BẢNG THẺ • "+picks()+"/"+limit()+" đã chọn",result.smallDeck()?229:160,9,result.smallDeck()?112:260);
   if(result.online()&&n.clock793)c.pcText(""+result.cardSeconds()+"s",286,7);
  }
  int cols=columns();
  for(int i=0;i<cols*3;i++){
   int x=(cols==3?177:23)+i%cols*(cols==3?45:48),y=OnlineResult.CARD360_TOP+i/cols*OnlineResult.CARD360_STEP_Y;
   boolean opened=open(i),flippingCard=i==revealing&&flipping();
   result.card360(x,y,opened,flippingCard?(int)Math.min(6,(System.currentTimeMillis()-revealAt)/100):-1);
   if(opened&&!flippingCard){
    int reward=result.online()?n.cardCoins[i]:amount[i],kind=result.online()?n.cardTypes[i]:type[i];Image icon=null;String caption="";
    if(kind==PvpCardRules.EXP_CARD){if(expCard==null)expCard=c.combatRoomArt("quest-gifts");if(expCard!=null){c.part(expCard,0,0,22,22,x+5,y+2,false);}caption="EXP";}
    else if(kind==PvpCardRules.VIP1){icon=c.vip.cardIcon(0);caption="VIP1";}
    else if(kind>=4&&kind<=7){int grade=kind-4;if(gradeIcons[grade]==null)gradeIcons[grade]=c.combatRoomArt("craft-material-"+(grade+1));icon=gradeIcons[grade];caption="Lv"+(grade+2);}
    else if(kind<2){if(stone==null)stone=c.stoneShop.icon(0);icon=kind==1?stone:result.gold;if(kind==1)caption="Lv1";}
    else if(kind==2)icon=c.stoneShop.icon(5);else if(kind==ExpeditionCards.PROTECT)icon=c.stoneShop.icon(6);else icon=c.weapons[8];
    art.img(icon,x+7,y+2,19,19);if(caption.length()>0)result.resultText360(caption,x+16,y+20,31);
    result.resultText360("+"+reward,x+16,y+28,31);if(result.online())result.resultText360(n.cardNames[i]==null?"":n.cardNames[i],x+16,y+36,31);
   }
   if(selected==i)c.drawSelectionGlow(x-1,y-1,OnlineResult.CARD360_W+2,OnlineResult.CARD360_H+2);
   c.wideLayout.control(left()+i%cols*51,45+i/cols*59,38,55,x,y,OnlineResult.CARD360_W,OnlineResult.CARD360_H);
  }
  // No instruction footer on N8. Header becomes the return control after picks.
 }
 void activate(){
  if(result.online()&&n.receivingReward())return;
  if(picks()>=limit()){if(flipping())return;result.leave();return;}
  if(open(selected)){if(result.online())c.message("Thẻ đã có người chọn");return;}
  if(result.online()){
   n.rewardRequest("claim780",selected);
  }else{
   if(!c.offlineDungeon.active){if(amount[selected]==0)rollPvp(selected);if(!grantPvp(selected))return;taken[selected]=true;offlinePicks++;reveal(selected);c.offlineLobby.rewardChat();return;}
   taken[selected]=true;
   rollExpedition(selected);int t=type[selected],a=amount[selected];
   if(t==1)c.economy.offlineStones=Math.min(999999,c.economy.offlineStones+a);
   else {int index=t==2?4:t==ExpeditionCards.PROTECT?5:t-4;c.economy.offlineMaterials[index]=Math.min(999999,c.economy.offlineMaterials[index]+a);}
   c.economy.save();
   offlinePicks++;reveal(selected);
  }
 }
 void rollExpedition(int i){int[] r=ExpeditionCards.roll(c.offlineDungeon.stage>=3,c.offlineDungeon.difficulty,c.game.rand(100),c.game.rand(100000));type[i]=r[0];amount[i]=r[1];}
 void rollPvp(int i){type[i]=PvpCardRules.type(2,c.game.rand(100));amount[i]=PvpCardRules.amount(2,type[i],c.game.rand(100000));}
 boolean grantPvp(int i){int t=type[i],a=amount[i];if(t==PvpCardRules.EXP_CARD){OfflineQuests q=c.quests.local;QuestBook old=q.book.copy();try{q.book.addParcel(1,1,a,a);}catch(IllegalArgumentException full){q.book=old;type[i]=0;amount[i]=PvpCardRules.amount(2,0,c.game.rand(401));return grantPvp(i);}try{if(!q.save())throw new IllegalStateException("Chưa lưu được thẻ EXP");}catch(RuntimeException e){q.book=old;c.message("Túi quà đầy hoặc chưa lưu được. Thử lại.");return false;}}else if(t==PvpCardRules.VIP1){int old=c.offlineVip.cards[0];c.offlineVip.cards[0]=Math.min(999999,old+1);if(!c.offlineVip.save()){c.offlineVip.cards[0]=old;c.message("Chưa lưu được thẻ VIP");return false;}}else if(t==0){c.coins=Math.min(999999,c.coins+a);c.saveSettings();}else{if(t==1)c.economy.offlineStones=Math.min(999999,c.economy.offlineStones+a);else c.economy.offlineMaterials[t-4]=Math.min(999999,c.economy.offlineMaterials[t-4]+a);c.economy.save();}return true;}
 void key(int key,int dir,boolean ok){
  if(key==-7){if(picks()>=limit())result.leave();else c.message("Bạn còn "+(limit()-picks())+" lượt chọn thẻ");return;}
  int cols=columns(),cards=cols*3;
  if(dir!=0)selected=(selected+cards+(dir==1?-1:dir==2?1:dir==4?-cols:cols))%cards;
  else if(ok||key==-6)activate();
 }
 void pointer(int x,int y){
  if(y>=225){if(!flipping()&&picks()>=limit())result.leave();return;}
  int xx=x-left(),yy=y-45;
  if(xx>=0&&xx<columns()*51&&xx%51<38&&yy>=0&&yy<177&&yy%59<55){
   selected=yy/59*columns()+xx/51;activate();
  }
 }
}
