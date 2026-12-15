import javax.microedition.lcdui.Image;

/** Source result artwork, followed by one server-confirmed card per match. */
final class OnlineResult {
    final OnlineClient net;final PhoneCanvas c;final RewardCards780 expandedCards;int stage,selected,chosen=-1,coins;boolean claimed,ready,resumedEligible;long revealStarted;final ResultTimingHF15 timing=new ResultTimingHF15();boolean skipSummary;Image flip;Image background,title,teamTitle,table,score,combat,gold,total,light,back,front,hero;
    OnlineResult(OnlineClient n){net=n;c=n.c;expandedCards=new RewardCards780(this);}
    boolean lesson(){return !online()&&c.quests.practice.active&&c.quests.practice.lesson;}
    boolean expanded(){if(lesson())return false;return online()?net.expansionCap&&(net.roomKind==2||net.roomKind==3):c.offlineDungeon.active?true:pvpKind()==2;}
    void reset(){result360Art=null;flip360Source=null;for(int i=0;i<flip360.length;i++)flip360[i]=null;timing.reset();skipSummary=false;for(int i=0;i<9;i++)previewCoins[i]=0;net.rewardOperation="";net.deckRevealed=false;net.deckPoll=0;expandedCards.reset();stage=selected=coins=0;chosen=-1;claimed=ready=resumedEligible=false;revealStarted=0;background=title=teamTitle=table=score=combat=gold=total=light=back=front=hero=flip=null;}
    void load(){if(background!=null)return;flip=c.combatRoomArt("card-flip");background=c.combatRoomArt("result-background");title=c.combatRoomArt("result-title");teamTitle=c.combatRoomArt("result-team-title");table=c.combatRoomArt("result-table");score=c.combatRoomArt("result-score");combat=c.combatRoomArt("result-combat");gold=c.combatRoomArt("result-gold");total=c.combatRoomArt("result-total");light=c.combatRoomArt("result-light");back=c.combatRoomArt("card-back");front=c.combatRoomArt("card-front");}
    boolean online(){return net.inBattle;}int actor(){return online()?net.myActor:0;}int count(){return online()?net.count:c.game.unitCount;}String name(int i){return online()?net.names[i]:c.actorName(i);}int damage(int i){return online()?net.damage[i]:c.game.damage[i];}int kills(int i){return online()?net.kills[i]:c.game.kills[i];}
    boolean won(){return c.game.winner<2&&c.game.winner==actor()%2;}
    boolean antStage(){return won()&&(online()?net.roomKind==3&&net.dungeonStage==1&&net.campaignCap:c.offlineDungeon.active&&c.offlineDungeon.stage==1);}
    boolean cardsReady(){return !online()||net.settled&&(!net.socialCap||net.cardsOpen);}
    void syncStage(){if(stage==0&&c.mode==5&&c.game.over&&eligible()&&cardsReady()&&(skipSummary||timing.summaryDone(System.currentTimeMillis())))stage=1;}
    long cardDeadline(){return timing.cardDeadline(net.rewardDeadline);}
    int cardSeconds(){long deadline=cardDeadline();return deadline==Long.MAX_VALUE?10:(int)Math.max(0,(deadline-System.currentTimeMillis()+999)/1000);}
    

    void restoreOwnClaim(){if(expanded()||net.rewardPicks<1)return;for(int i=0;i<9;i++)if(name(actor())!=null&&name(actor()).equals(net.cardNames[i])){chosen=selected=i;coins=net.cardCoins[i];claimed=true;return;}}
    void tick(){syncStage();if(!online()||!net.clock793||!net.settled)return;
        if(stage==0&&!eligible()){if(timing.summaryDone(System.currentTimeMillis())&&!net.busy&&net.pending.length()==0&&!net.receivingReward())leave();return;}
        if(stage==1&&System.currentTimeMillis()>=cardDeadline()&&!net.busy&&net.pending.length()==0&&!net.receivingReward())net.request("autocards");}
    boolean eligible(){if(lesson())return claimed||c.quests.practice.lessonCardAvailable();if(resumedEligible)return true;if(c.offlineDungeon.active||online()&&net.roomKind==3)return won();return won()||c.game.winner<2&&damage(actor())>0;}
    boolean smallDeck(){return online()?DungeonRewards.crossing(net.roomKind,net.dungeonStage):c.offlineDungeon.active&&DungeonRewards.crossing(3,c.offlineDungeon.stage); }
    boolean tribal(){return online()&&net.roomKind==3&&net.dungeonStage>=3;}
    int experienceReward(){if(lesson())return 0;return tribal()?(won()?150*(DungeonBalance.rewardTier(net.dungeonDifficulty)+1):50):won()?300:100;}
    int pvpKind(){return online()?net.roomKind:c.offlineLobby.match?(c.offlineLobby.kind==1?2:c.offlineLobby.quickMatch?1:0):c.game.unitCount>=6?2:c.game.unitCount>2?0:1;}
    boolean team(){return online()?net.roomKind==2:c.game.teams;}
    void returnOfflineRoom(){if(lesson()){if(claimed&&System.currentTimeMillis()-revealStarted<350)return;c.quests.practice.leaveLessonResult();return;}c.returnOfflineEncounter(true);}
    boolean solo(){return net.roomKind==1;}
    String returnOperation(){return solo()?"leave":"returnroom";}
    void leave(){if(online())net.request(returnOperation());else returnOfflineRoom();}
    void draw(){load();if(c.wideLayout!=null){draw360();return;}if(stage==1)timing.cardsPainted(System.currentTimeMillis());if(stage==1&&expanded()){expandedCards.draw();return;}c.all();c.img(background,0,0);c.img(light,12,22);try{if(hero==null)hero=online()?net.buildStanding(net.myActor,96,120):c.standingPreview(c.gender,c.skin,true,96,120);}catch(Exception ignored){}c.vip.back(c.vip.actorExp(actor()),c.vip.actorWing(actor()),77,150,0,false,18);c.img(hero,29,30);c.pcCenter(c.pcShort(name(actor()),130),78,153);c.img(teamTitle,9,168);c.img(table,9,184);
        int row=0;for(int i=actor()%2;i<count()&&row<3;i+=2)if((!online()||net.present[i])&&(!c.offlineDungeon.active||i==0)){c.pcText(c.pcShort(name(i),78),15,197+row*12);c.pcText("+"+experienceReward()+" EXP",99,197+row*12);row++;}
        if(stage==0){c.img(title,161,13);int w=c.game.winner;boolean won=w<2&&w==actor()%2;c.pcCenter(w==2?"HÒA":won?(lesson()?(c.quests.practice.lessonWon()?"HOÀN THÀNH":"THỬ LẠI"):antStage()?"THẮNG ẢI 1":"CHIẾN THẮNG"):"THẤT BẠI",237,40);c.img(combat,202,60);c.pcText("Sát thương",165,89);c.pcText(""+damage(actor()),271,89);c.pcText("Hạ đối thủ",165,109);c.pcText(""+kills(actor()),271,109);c.pcText("Tổng EXP",165,129);c.pcText("+"+experienceReward(),271,129);c.img(gold,165,153);c.pcText(lesson()?(eligible()?"Quà: lật 1 thẻ":"Quà: không thêm") : (tribal()?"Thưởng trận: "+(won?200*(DungeonBalance.rewardTier(net.dungeonDifficulty)+1):0)+" xu":c.offlineDungeon.active||online()&&net.roomKind==3?"Thưởng trận: 0 xu":eligible()?"Quà: lật "+(pvpKind()==2?2:1)+" thẻ":"Quà: không có"),190,157);c.drawLevel(c.experience,170,190);c.pcText("EXP "+c.expProgress(),198,196);c.pcCenter((!online()||net.settled)?"Đã lưu kết quả":"Đang lưu kết quả...",237,183);if(lesson())c.pcCenter(eligible()?"OK: lật thẻ thưởng":"OK: trở về",235,219);timing.summaryPainted(System.currentTimeMillis());}
        else{c.img(score,184,11);if(net.clock793&&!lesson())c.pcText(""+cardSeconds()+"s",290,20);for(int i=0;i<9;i++){int x=174+i%3*45,y=43+i/3*59;boolean opening=claimed&&i==chosen&&System.currentTimeMillis()-revealStarted<350;if(opening)c.part(flip,(int)Math.min(6,(System.currentTimeMillis()-revealStarted)/50)*38,0,38,55,x,y,false);else c.img((claimed&&!online()||claimed&&i==chosen||online()&&(net.deckRevealed||net.socialCap&&net.cardNames[i]!=null&&net.cardNames[i].length()>0))?front:back,x,y);if(online()&&(net.deckRevealed||net.socialCap&&net.cardNames[i]!=null&&net.cardNames[i].length()>0)&&i!=chosen){c.img(gold,x+9,y+9);c.pcCenter(c.pcShort(net.cardNames[i]==null?"":net.cardNames[i],36),x+19,y+46);c.pcCenter("+"+net.cardCoins[i],x+19,y+36);}if(!online()&&claimed&&i!=chosen){c.img(gold,x+9,y+9);c.pcCenter("+"+offlinePreview(i),x+19,y+36);}if(claimed&&i==chosen&&!opening){c.img(gold,x+9,y+9);c.pcCenter("+"+coins,x+19,y+36);}if(i==selected)c.drawSelectionGlow(x-2,y-2,42,59);}c.pcCenter(claimed?(online()?(solo()?"OK: về DS phòng":"OK: về phòng chờ"):(lesson()?"OK: về sảnh":"OK: về sảnh")):net.receivingReward()?"Đang nhận thưởng...":"Chọn 1 thẻ • OK: lật",235,226);}
    }
    WideModalArt result360Art;
    Image flip360Source;final Image[] flip360=new Image[7];
    WideModalArt art360(){if(result360Art==null)result360Art=new WideModalArt(c);return result360Art;}
    static final int CARD360_W=33,CARD360_H=47,CARD360_TOP=29,CARD360_STEP_Y=49;
    void card360(int x,int y,boolean opened,int phase){
        if(phase>=0&&flip!=null){if(flip360Source!=flip){flip360Source=flip;for(int i=0;i<7;i++)flip360[i]=null;}if(flip360[phase]==null)flip360[phase]=Image.createImage(flip,phase*38*c.s,0,38*c.s,55*c.s,0);art360().img(flip360[phase],x,y,CARD360_W,CARD360_H);}
        else art360().img(opened?front:back,x,y,CARD360_W,CARD360_H);
    }
    void resultText360(String value,int x,int y,int width){c.net.waiting.teamText(value,x,y,width);}
    void hero360(){
        WideModalArt a=art360();a.img(light,10,8,133,102);
        try{if(hero==null)hero=online()?net.buildStanding(net.myActor,96,120):c.standingPreview(c.gender,c.skin,true,96,120);}catch(Exception ignored){}
        c.vip.back(c.vip.actorExp(actor()),c.vip.actorWing(actor()),78,107,1,false,18);
        a.img(hero,39,12,78,97);c.pcCenter(c.pcShort(name(actor()),130),78,110);
        a.img(teamTitle,10,123,136,12);a.img(table,10,137,138,37);
        int row=0;for(int i=actor()%2;i<count()&&row<3;i+=2)if((!online()||net.present[i])&&(!c.offlineDungeon.active||i==0)){
            resultText360(name(i),33,146+row*9,40);resultText360("+"+experienceReward()+" EXP",123,146+row*9,44);row++;}
    }
    int cardX360(int i){return 177+i%3*45;}
    int cardY360(int i){return CARD360_TOP+i/3*CARD360_STEP_Y;}
    void draw360(){
        boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{if(stage==1)timing.cardsPainted(System.currentTimeMillis());if(stage==1&&expanded()){expandedCards.draw360();return;}
            c.all();WideModalArt a=art360();if(stage==1)c.wideLayout.control(0,0,1,1,0,0,320,180);a.img(background,0,0,320,180);hero360();
            if(stage==0){
                a.img(title,164,6,146,24);int w=c.game.winner;boolean won=w<2&&w==actor()%2;
                c.pcCenter(w==2?"HÒA":won?(lesson()?(c.quests.practice.lessonWon()?"HOÀN THÀNH":"THỬ LẠI"):antStage()?"THẮNG ẢI 1":"CHIẾN THẮNG"):"THẤT BẠI",237,32);
                a.img(combat,203,48,66,15);
                c.pcText("Sát thương",165,69);c.pcText(""+damage(actor()),271,69);
                c.pcText("Hạ đối thủ",165,85);c.pcText(""+kills(actor()),271,85);
                c.pcText("Tổng EXP",165,101);c.pcText("+"+experienceReward(),271,101);
                a.img(gold,165,119,17,17);
                c.pcText(c.pcShort(lesson()?(eligible()?"Quà: lật 1 thẻ":"Quà: không thêm"):(tribal()?"Thưởng trận: "+(won?200*(DungeonBalance.rewardTier(net.dungeonDifficulty)+1):0)+" xu":c.offlineDungeon.active||online()&&net.roomKind==3?"Thưởng trận: 0 xu":eligible()?"Quà: lật "+(pvpKind()==2?2:1)+" thẻ":"Quà: không có"),125),185,122);
                c.pcCenter((!online()||net.settled)?"Đã lưu kết quả":"Đang lưu kết quả...",237,140);
                a.img(c.levelIcon(c.experience),165,153,19,19);c.pcText("EXP "+c.expProgress(),188,156);
                if(lesson()){resultText360(eligible()?"OK: lật thẻ thưởng":"OK: trở về",237,173,150);c.wideLayout.control(174,216,136,20,160,169,160,11);}
                timing.summaryPainted(System.currentTimeMillis());
            }else{
                if(claimed){resultText360(online()?(solo()?"OK: về DS phòng":"OK: về phòng chờ"):"OK: về sảnh",237,12,140);c.wideLayout.control(174,225,136,11,165,4,150,23);}
                else if(net.receivingReward())resultText360("Đang nhận thưởng...",237,12,140);
                else{a.img(score,183,5,105,22);if(net.clock793&&!lesson())c.pcText(""+cardSeconds()+"s",289,10);}
                for(int i=0;i<9;i++){int x=cardX360(i),y=cardY360(i);boolean opening=claimed&&i==chosen&&System.currentTimeMillis()-revealStarted<350;
                    boolean other=online()&&(net.deckRevealed||net.socialCap&&net.cardNames[i]!=null&&net.cardNames[i].length()>0)&&i!=chosen;
                    card360(x,y,claimed&&!online()||claimed&&i==chosen||other,opening?(int)Math.min(6,(System.currentTimeMillis()-revealStarted)/50):-1);
                    if(other||!online()&&claimed&&i!=chosen||claimed&&i==chosen&&!opening){a.img(gold,x+7,y+5,19,19);resultText360("+"+(other?net.cardCoins[i]:i==chosen?coins:offlinePreview(i)),x+CARD360_W/2,y+27,31);if(other)resultText360(net.cardNames[i]==null?"":net.cardNames[i],x+CARD360_W/2,y+36,31);}
                    if(i==selected)c.drawSelectionGlow(x-1,y-1,CARD360_W+2,CARD360_H+2);
                    c.wideLayout.control(174+i%3*45,43+i/3*59,38,55,x,y,CARD360_W,CARD360_H);
                }
                // No instruction footer: all three rows use the extra space.
                // Return remains available via the header after the reward is claimed.
            }
        }finally{c.wideLayout.direct=old;}
    }
    final int[] previewCoins=new int[9];int offlinePreview(int i){if(previewCoins[i]==0)previewCoins[i]=lesson()?100+c.game.rand(201):PvpCardRules.amount(pvpKind(),0,c.game.rand(100000));return previewCoins[i];}
    boolean allClaimed(){if(!online()||!net.socialCap)return true;int taken=0,humans=0;for(int i=0;i<9;i++)if(net.cardNames[i]!=null&&net.cardNames[i].length()>0)taken++;for(int i=0;i<net.count;i++)if(net.present[i]&&!net.bots[i]&&(i%2==c.game.winner||damage(i)>0))humans++;return taken>=humans;}
    void activate(){if(stage==1&&expanded()){expandedCards.activate();return;}if(stage==0){if(!eligible()){if(online()&&!net.settled){c.message("Chờ lưu kết quả.");return;}leave();return;}skipSummary=true;syncStage();return;}if(claimed){if(online())net.request(returnOperation());else returnOfflineRoom();return;}if(lesson()){int amount=Math.min(offlinePreview(selected),Math.max(0,999999-c.coins));if(!c.quests.practice.claimLessonCard(amount))return;chosen=selected;coins=amount;claimed=true;revealStarted=System.currentTimeMillis();c.presentation.cue(48);return;}if(!online()){chosen=selected;coins=offlinePreview(selected);c.coins=Math.min(999999,c.coins+coins);claimed=true;revealStarted=System.currentTimeMillis();c.presentation.cue(48);c.saveSettings();c.offlineLobby.rewardChat();return;}if(!net.settled){c.message("Đang lưu kết quả, chờ một chút.");return;}if(net.socialCap&&net.cardNames[selected]!=null&&net.cardNames[selected].length()>0){c.message("Thẻ này đã được mở. Chọn thẻ khác.");return;}net.rewardRequest("claim",selected);}
    void key(int key,int dir,boolean ok){if(lesson()){if(stage==1&&!claimed&&dir!=0)selected=(selected+(dir==1?8:dir==2?1:dir==4?6:3))%9;else if(ok||key==-6)activate();return;}if(stage==1&&expanded()){expandedCards.key(key,dir,ok);return;}if(key==-7||key=='0'){if(!eligible()){activate();return;}if(claimed){if(online())net.request(returnOperation());else returnOfflineRoom();}else c.message("Chọn thẻ nhận xu trước khi rời phòng.");return;}if(stage==1&&dir!=0)selected=(selected+(dir==1?8:dir==2?1:dir==4?6:3))%9;else if(ok||key==-6)activate();}
    void pointer(int x,int y){if(lesson()){if(stage==0||claimed){if(x>=174&&x<310&&y>=216&&y<236)activate();return;}for(int i=0;i<9;i++){int left=174+i%3*45,top=43+i/3*59;if(x>=left&&x<left+38&&y>=top&&y<top+55){selected=i;activate();return;}}return;}if(stage==1&&expanded()){expandedCards.pointer(x,y);return;}if(stage==0){activate();return;}if(claimed&&y>=223){activate();return;}if(x<171||x>=310||y<41||y>=220)return;int col=(x-174)/45,row=(y-43)/59;if(col<0||col>2||row<0||row>2)return;selected=row*3+col;activate();}
}
