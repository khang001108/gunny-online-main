import javax.microedition.lcdui.*;

/**
 * Solo waits for humans; teams expose six seats; custom rooms keep their own
 * layout.
 */
final class OnlineWaitingRoom {

    final OnlineClient net;
    final PhoneCanvas c;
    Image slotClose, slotEmote;
    Image soloFrame, slot, closed, redLabel, blueLabel, redSwitch, blueSwitch, button, exit, exitSelected, inviteArt,
            startArt, readyArt, actionGround, randomPreview, classic;
    // Cache mini-map when searching for an Online opponent; do not rescale every frame.
    Image previewScaled;
    int previewIndex = -1;
    final Image[] portraits = new Image[6];
    final Image[] teamWeaponIcons = new Image[WeaponCatalog.COUNT];
    final String[] portraitKeys = new String[6];
    final ClassicRoomEffects classicEffects = new ClassicRoomEffects();
    private final Image[] team360Cards = new Image[3], team360Labels = new Image[4];
    private Image team360Ready, team360Host, team360Font;
    private final Image[] team360Levels=new Image[6];
    private final int[] team360LevelIds=new int[6];
    private void releaseTeam360(){
        for(int i=0;i<team360Cards.length;i++)team360Cards[i]=null;
        for(int i=0;i<team360Labels.length;i++)team360Labels[i]=null;
        team360Ready=team360Host=team360Font=null;
        for(int i=0;i<6;i++)team360Levels[i]=null;
    }

    OnlineWaitingRoom(OnlineClient n) {
        net = n;
        c = n.c;
    }

    void reset() {
        classicEffects.clear();
        c.loadout.resetFocus();c.roomSelection = versus() ? RoomLoadout.AVAILABLE : 2;
        previewScaled = null;
        previewIndex = -1;
        soloHero = soloRandomMap = null; soloHeroKey = null;clearSearchParty();
        for(int i=0;i<teamWeaponIcons.length;i++)teamWeaponIcons[i]=null;
        for (int i = 0; i < 6; i++) {
            portraits[i] = null;
            portraitKeys[i] = null;
        }
    }

    void releaseArt() {
        releaseTeam360();
        classicEffects.clear();
        soloFrame = slot = closed = redLabel = blueLabel = redSwitch = blueSwitch = button = exit = exitSelected = inviteArt = startArt = readyArt = actionGround = randomPreview = classic = null;
        previewScaled = null;
        previewIndex = -1;
        soloHero = soloRandomMap = null; soloHeroKey = null;clearSearchParty();
        for(int i=0;i<teamWeaponIcons.length;i++)teamWeaponIcons[i]=null;
        for (int i = 0; i < 6; i++) {
            portraits[i] = null;
            portraitKeys[i] = null;
        }
    }

    int self() {
        return Math.max(0, Math.min(net.count - 1, net.myActor));
    }

    int peer() {
        return 1 - self() % 2;
    }

    boolean versus() {
        return net.roomKind == 1;
    }

    boolean enemyPresent() {
        for (int i = 0; i < net.count; i++)
            if (i % 2 != self() % 2 && net.present[i] && !net.bots[i])
                return true;
        return false;
    }

    void portrait(int actor, int x, int y) {
        if(localRoom()){localPortrait(actor,x,y,true);return;}
        int offset = !versus() && net.count != 6 && net.roomKind != 3 ? 28 : 0;
        c.net.chat.roomSpeech.head(actor, x + (net.count == 6 ? 14 : 25), y - offset + 13);
        try {
            if (portraits[actor] == null || !net.standingKeys[actor].equals(portraitKeys[actor])) {
                portraits[actor] = net.buildStanding(actor, net.count == 6 ? 29 : 52, net.count == 6 ? 43 : 64);
                portraitKeys[actor] = net.standingKeys[actor];
            }
            c.vip.back(net.actorVip[actor], net.actorWing[actor], x + (net.count == 6 ? 14 : 26),
                    y + (net.count == 6 ? 43 : 64), net.count == 6 ? 1 : 0, false);
            c.img(portraits[actor], x, y);
            c.drawLevel(net.actorExperience[actor], x + (net.count == 6 ? 14 : 35), y - 4);
        } catch (Exception ignored) {
        }
    }

    String rewardLabel(int actor) {
        return (net.rewardWaitingMask & (1 << actor)) != 0 ? "Nhận quà" : "Đã xong";
    }

    void hostBadge(int actor, int x, int y) {
        if (!localRoom()&&net.rewardWaitingMask != 0) {
            c.pcText(rewardLabel(actor), x, y);
            return;
        }
        if (seatHost(actor)) {
            c.loadRoomArt();
            c.img(c.roomHost, x, y);
        }
    }

    void load() {
        if (soloFrame != null)
            return;
        soloFrame = c.combatRoomArt("teams-room-frame");
        slot = c.combatRoomArt("teams-room-small-slot");
        closed = c.combatRoomArt("teams-room-open-slot");
        redLabel = c.combatRoomArt("teams-red-label");
        blueLabel = c.combatRoomArt("teams-blue-label");
        redSwitch = c.combatRoomArt("teams-red-switch");
        blueSwitch = c.combatRoomArt("teams-blue-switch");
        slotClose = c.combatRoomArt("room-slot-close");
        slotEmote = c.combatRoomArt("room-slot-emote");
        button = c.combatRoomArt("room-action-blank");
        startArt = c.combatRoomArt("room-action-start");
        readyArt = c.combatRoomArt("room-action-ready");
        actionGround = c.combatRoomArt("room-action-ground");
        exit = c.combatRoomArt("ui-close");
        exitSelected = c.combatRoomArt("ui-close-selected");
        inviteArt = c.combatRoomArt("teams-invite");
        randomPreview = c.combatRoomArt("map-room-random-preview");
    }

    void drawAction(int x, int y) {
        Image art = net.host ? startArt : readyArt;
        int state = c.roomSelection == 5 ? 1 : 0;
        c.part(art, state * 44, 0, 44, 44, x, y, false);
        if (net.inBattle || net.matchQueued || !net.host && (net.readyMask & (1 << self())) != 0)
            c.pcCenter(actionLabel(), x + 22, y + 44);
    }

    void drawExit() {
        c.img(c.roomSelection == 7 ? exitSelected : exit, 294, 3);
    }

    String waitText() {
        if(net.roomKind==0)return net.queueSeconds()+"s • "+(net.host?c.keyBindings.name('h')+": đấu bot":"Chờ chủ phòng");
        int votes = 0, people = 0;
        for (int i = 0; i < net.count; i += 2)
            if (net.present[i] && !net.bots[i]) {
                people++;
                if ((net.botVoteMask & (1 << i)) != 0)
                    votes++;
            }
        return net.queueSeconds() + "s • " + c.keyBindings.name('h') + ": đấu bot (" + votes + "/" + people + ")";
    }

    String actionLabel() {
        if (net.matchmakingCap && !net.inBattle && net.host)
            return net.matchQueued ? "Đang tìm" : "Bắt đầu";
        return net.inBattle ? "Về trận"
                : net.host ? (net.roomKind == 2 ? "Chờ đủ 6" : "Sẵn sàng")
                        : (net.readyMask & (1 << self())) != 0 ? "Đã sẵn" : "Sẵn sàng";
    }

    // Reuse the native loading screen exactly; only the local actor is drawn
    // until the server starts the matched battle.
    Image soloHero;
    String soloHeroKey;
    Image soloRandomMap;
    final Image[] searchParty=new Image[3];
    final boolean[] searchTried=new boolean[3];
    void clearSearchParty(){for(int i=0;i<3;i++){searchParty[i]=null;searchTried[i]=false;}}
    void drawLocalSearchParty(boolean dungeonSearch){
        OfflineLobby l=c.offlineLobby;
        int a=dungeonSearch?c.offlineDungeon.allies[0]:l.quickMatch?-1:l.bots[2];
        int b=dungeonSearch?c.offlineDungeon.allies[1]:l.quickMatch||l.kind!=1?-1:l.bots[4];
        int count=1+(a>=0?1:0)+(b>=0?1:0);
        int rank=0;boolean hostFirst=!dungeonSearch&&!l.own&&a>=0;
        for(int slot=0;slot<3;slot++){
            int bot=slot==0?-1:slot==1?a:b;if(slot>0&&bot<0)continue;
            int pos=hostFirst&&slot<2?1-slot:rank;
            int width=count==1?76:count==2?51:35,height=count==1?92:count==2?70:54;
            int center=(count==1?75:count==2?42+pos*65:26+pos*49)+(!dungeonSearch&&l.kind==1&&l.localSide==1?169:0);
            if(!searchTried[slot]){searchTried[slot]=true;try{searchParty[slot]=bot<0?c.equipmentPreview(c.gender,c.skin,c.customLook,c.look,c.wornMask,width,height):c.botStandingPreview(bot,width,height);}catch(Exception ignored){}catch(OutOfMemoryError ignored){}}
            if(bot<0){if(c.wideLayout!=null)c.vip.loadingBack360(c.vip.exp(),c.vip.wing(),center,145,count==1);else c.vip.backStatic(c.vip.exp(),c.vip.wing(),center,145,count==1?0:1);}
            if(searchParty[slot]!=null)c.img(searchParty[slot],center-width/2,145-height);
            int weapon=bot<0?c.equipped:BotRoster.WEAPON[bot];if(weapon>=0&&weapon<c.weapons.length)c.img(c.weapons[weapon],center+width/3-7,127);
            c.pcCenter(c.pcShort(bot<0?c.playerName:BotRoster.NAMES[bot],count==1?84:count==2?62:46),center,c.wideLayout!=null?151:165);
            rank++;
        }
    }
    void drawSoloSearch(){boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;try{drawSoloSearchBody(wide);}finally{if(wide)c.wideLayout.direct=old;}}
    void drawSoloSearchBody(boolean wide) {
        classicEffects.clear();
        c.all();
        if(c.versusBg==null)c.versusBg=c.combatRoomArt("room-loading-bg");
        if(c.versusLogo==null)c.versusLogo=c.combatRoomArt("room-loading-vs");
        if(c.versusMode==null)c.versusMode=c.combatRoomArt("room-loading-mode");
        if(c.versusTime==null)c.versusTime=c.combatRoomArt("room-loading-time");
        if(c.versusDigits==null)c.versusDigits=c.combatRoomArt("room-loading-digits");
        if(wide){if(c.loading360Art==null)c.loading360Art=new WideModalArt(c);c.loading360Art.img(c.versusBg,0,0,320,180);c.loading360Art.img(c.versusLogo,132,7,56,42);}else{c.img(c.versusBg,0,0);c.img(c.versusLogo,124,15);}
        c.img(c.versusMode,139,wide?44:73);
        c.img(c.versusTime,137,wide?57:110);
        boolean dungeonSearch=c.offlineDungeon.searching&&c.mode==19&&!c.onlineAccount();
        boolean localSearch=dungeonSearch||c.offlineLobby.searching&&c.offlineLobby.available();
        int seconds=Battle.clamp(localSearch?(int)Math.max(0,((dungeonSearch?c.offlineDungeon.searchUntil:c.offlineLobby.searchUntil)-System.currentTimeMillis()+999)/1000):net.queueSeconds(),0,60);
        c.presentation.ui.countdown(0,seconds);
        c.part(c.versusDigits,seconds/10*17,0,17,21,143,wide?67:120,false);
        c.part(c.versusDigits,seconds%10*17,0,17,21,160,wide?67:120,false);
        int actor=self();
        if(localSearch){
            if(wide)c.g.translate(0,-30*c.s);try{drawLocalSearchParty(dungeonSearch);}finally{if(wide)c.g.translate(0,30*c.s);}
        }else if(net.present[actor]) {
            String key=net.standingKeys[actor];
            try {
                if(soloHero==null||key==null||!key.equals(soloHeroKey)) {
                    soloHero=net.buildStanding(actor,76,92);
                    soloHeroKey=key;
                }
                if(wide)c.vip.loadingBack360(net.actorVip[actor],net.actorWing[actor],75,115,true);else c.vip.backStatic(net.actorVip[actor],net.actorWing[actor],75,145,0);
                c.img(soloHero,37,wide?23:53);
                int weapon=net.weapon[actor];
                if(weapon>=0&&weapon<c.weapons.length)c.img(c.weapons[weapon],92,wide?97:127);
                c.pcCenter(c.pcShort(net.names[actor],84),75,wide?121:165);
            }catch(java.io.IOException ignored){}
        }
        // The opposing side stays empty until matchmaking finishes.
        String match=dungeonSearch?"Ải Viễn Chinh":localSearch&&!c.offlineLobby.quickMatch?(c.offlineLobby.kind==1?"Tổ đội 3v3":c.offlineLobby.partySize()==2?"Phòng riêng • 2 đấu 2":"Phòng riêng • 1 đấu 1"):"Đấu đơn 1v1";
        String status=net.operation.equals("cancelquick")?"Đang trở về...":net.operation.equals("botvote")?"Đang ghép bot...":localSearch&&!dungeonSearch&&!c.offlineLobby.quickMatch?"Đang tìm phòng đối thủ":"Đang chờ người chơi vào";
        boolean canBot=!(localSearch&&!c.offlineLobby.quickMatch||dungeonSearch);
        String bot=canBot?(c.presentation.showKeyHints?"H: Đấu bot":"Đấu bot"):"Đang chuẩn bị đội hình";
        c.pcText(wide?c.pcShort(match,138):match,8,wide?133:179);
        c.pcText(wide?c.pcShort(status,138):status,8,wide?145:190);
        c.pcText(wide?c.pcShort(bot,138):bot,8,wide?157:201);
        if(soloRandomMap==null) {
            Image source=c.combatRoomArt("map-room-random-preview");
            if(source==null)source=c.maps.banner(0);
            if(source!=null)soloRandomMap=NativeUi.fit(source,94*c.s,39*c.s,0);
        }
        if(wide){
            if(soloRandomMap!=null)c.loading360Art.img(soloRandomMap,157,141,94,30);
            c.pcCenter(c.presentation.showKeyHints?"Về (-7)":"Trở về",285,157);
            c.wideLayout.control(5,200,144,12,5,155,144,16);
            c.wideLayout.control(5,212,144,17,253,151,65,23);
        }else{
            c.pcText(c.presentation.showKeyHints?"Mềm phải: Trở về":"Trở về",8,213);
            c.img(soloRandomMap,157,189);
        }
    }

    void draw() {
        if(versus()&&net.phase==0){drawSoloSearch();return;}
        load();
        c.all();
        if (versus() && net.phase > 0)
            drawVersus();
        else if (net.count == 6)
            drawTeams();
        else
            drawClassic();
    }

    boolean localRoom(){return c.offlineLobby.waiting&&c.offlineLobby.opened&&c.offlineLobby.available();}
    int seatCount(){return localRoom()?c.offlineLobby.kind==1?6:2:net.count;}
    boolean seatPresent(int actor){return localRoom()?actor==c.offlineLobby.localSeat()||c.offlineLobby.botAtSeat(actor)>=0:net.present[actor];}
    String seatName(int actor){return localRoom()?actor==c.offlineLobby.localSeat()?c.playerName:BotRoster.NAMES[c.offlineLobby.botAtSeat(actor)]:net.names[actor];}
    int seatWeapon(int actor){return localRoom()?actor==c.offlineLobby.localSeat()?c.equipped:BotRoster.WEAPON[c.offlineLobby.botAtSeat(actor)]:net.weapon[actor];}
    boolean seatHost(int actor){return localRoom()?actor==c.offlineLobby.hostSeat():actor==net.hostActor;}
    void localPortrait(int actor,int x,int y,boolean team){
        // Same anchors as the online seat portraits. Actor is the display seat here.
        c.net.chat.roomSpeech.head(actor,team?x+14:x+25,team?y+13:y-19);
        boolean player=actor==c.offlineLobby.localSeat();
        int b=c.offlineLobby.botAtSeat(actor),w=team?29:52,h=team?43:64;
        String key=player?c.gender+":"+c.skin+":"+c.wornMask+":"+c.hiddenAccessories+":"+c.customLook+":"+c.look[0]+":"+c.look[1]+":"+c.look[2]+":"+c.look[3]+":"+c.look[4]:"bot:"+b;
        try{
            if(portraits[actor]==null||!key.equals(portraitKeys[actor])){
                portraits[actor]=player?c.equipmentPreview(c.gender,c.skin,c.customLook,c.look,c.wornMask,w,h):c.botStandingPreview(b,w,h);
                portraitKeys[actor]=key;
            }
            if(player){
                if(team)c.vip.back(c.vip.exp(),c.vip.wing(),x+14,y+h,1,false);
                else if(c.wideLayout!=null)c.vip.roomBackLarge(c.vip.exp(),c.vip.wing(),x+26,y+h-3);
                else classicEffects.draw(c,c.vip.exp(),c.vip.wing(),x+26,y+h);
            }
            c.img(portraits[actor],x,y);
            c.drawLevel(player?c.experience:Progression.matchedBotExperience(b,c.experience),x+(team?14:35),y-4+(!team&&c.wideLayout!=null?1:0));
        }catch(Exception ignored){}
    }
    void drawLocal(){load();c.all();if(c.offlineLobby.kind==1)drawTeams();else drawClassic();}
    void drawTeamWeapon(int actor,int x,int y){
        if(localRoom()?actor==c.offlineLobby.localSeat()&&(c.wornMask&1)==0:(net.wornMasks[actor]&1)==0)return;
        int weapon=seatWeapon(actor);
        if(!PhoneCanvas.enabledWeapon(weapon))return;
        Image source=c.weapons[weapon];
        if(source==null)return;
        // Reuse the real inventory sprite; keep the card footer and name clear.
        Image icon=teamWeaponIcons[weapon];
        if(icon==null){
            try{icon=NativeUi.fit(source,18*c.s,18*c.s,0);teamWeaponIcons[weapon]=icon;}
            catch(OutOfMemoryError low){return;}
        }
        c.img(icon,x+29,y+44);
    }

    void drawTeams() {
        if(team360()){drawTeams360();return;}
        classicEffects.clear();
        c.loadout.load();
        c.img(c.loadout.background, 0, 0);
        c.img(c.loadout.left, 0, 0);
        c.img(redLabel, 7, 21);
        c.img(blueLabel, 7, 109);
        c.img(redSwitch, 6, 77);
        c.img(blueSwitch, 6, 165);
        for (int team = 0; team < 2; team++)
            for (int n = 0; n < 3; n++) {
                int actor = team + n * 2, x = 46 + n * 54, y = 16 + team * 88;
                c.img(seatPresent(actor) ? c.loadout.teamCard
                        : c.loadout.teamWaiting, x, y);
                if (c.roomSelection == 60 + actor)
                    c.drawSelectionGlow(x - 1, y - 1, 52, 78);
                if (seatPresent(actor)) {
                    c.pcText(c.pcShort(seatName(actor), 43), x + 3, y + 3);
                    portrait(actor, x + 10, y + 16);
                    if (localRoom()?(!seatHost(actor)&&actor!=c.offlineLobby.localSeat())||actor==c.offlineLobby.localSeat()&&c.offlineLobby.guestReady:!(net.host && actor == self()) && (net.readyMask & (1 << actor)) != 0) {
                        c.loadRoomArt();
                        c.img(c.roomReady, x + 2, y + 28);
                    }
                    drawTeamWeapon(actor,x,y);
                    if (!localRoom() && net.rewardWaitingMask != 0 && !net.bots[actor])
                        c.pcCenter(rewardLabel(actor), x + 25, y + 63);
                    else if (seatHost(actor))
                        hostBadge(actor, x + 2, y + 63);
                    else
                        c.pcCenter(localRoom()?(actor==c.offlineLobby.localSeat()?"Bạn":"AI"):net.controls[actor] ? "Bạn" : net.bots[actor] ? "AI" : "Chờ", x + 25, y + 63);
                }
            }
        int seat = c.roomSelection - 60;
        String hint = localRoom()?"Đội mình • Tìm đội đối thủ khi sẵn sàng":"Tổ đội 3 đấu 3 • Chờ sẵn sàng";
        if (!localRoom() && net.host && net.phase == 0 && seat >= 0 && seat < net.count && seat != self()) {
            if (net.present[seat]) hint = net.bots[seat] ? "OK: Đuổi AI" : "OK: Đuổi người chơi";
            else hint = "Ô trống • Cần đủ 6 vị trí";
        }
        c.pcText(hint, 9, 188);
        c.loadout.draw(!localRoom());
        focus();
    }

    // Cache the effects of both visible seats, not just the most recently drawn actor.
    void prepareClassicEffects() {
        int ringMask = 0, wingMask = 0;
        for (int i = 0; i < 2; i++) {
            int actor = seatCount() > 2 ? i * 2 : i;
            if (!seatPresent(actor) || localRoom() && actor != c.offlineLobby.localSeat()) continue;
            int xp = localRoom() ? c.vip.exp() : net.actorVip[actor];
            int wing = localRoom() ? c.vip.wing() : net.actorWing[actor];
            int lv = VipRules.level(xp);
            if (lv > 0) ringMask |= 1 << ((lv - 1) / 3);
            if (wing >= 0 && wing < 6) wingMask |= 1 << wing;
        }
        if (!classicEffects.active) {
            // Do this once on entering the room, never between portraits.
            c.vip.releaseBattleWings();
            c.vip.releaseLargeEffects();
        }
        classicEffects.retain(ringMask, wingMask);
    }

    boolean team360(){
        if(c.wideLayout==null)return false;
        if(localRoom())return c.mode==0 && c.offlineLobby.kind==1 && !c.offlineLobby.searching && !c.offlineLobby.chat;
        return c.mode==16 && net.logged && net.roomId>0 && net.phase==0 && !net.inBattle && net.count==6 && net.roomKind!=3 && !versus();
    }
    boolean classic360(){
        if(c.dungeon!=null&&c.dungeon.room360Input())return true;
        if(team360())return true; // share the V5 panel, popup, speech and input routing.
        if(c.wideLayout==null)return false;
        if(localRoom())return c.mode==0 && c.offlineLobby.kind==0 && !c.offlineLobby.searching && !c.offlineLobby.chat;
        return c.mode==16 && net.logged && net.roomId>0 && net.phase==0 && !net.inBattle && net.count!=6 && net.roomKind!=3 && !versus();
    }
    static int teamX(int actor){return 46+(actor/2)*54;}
    static int teamY(int actor){return 9+ClassicRoom360.LEFT_OFFSET+(actor%2)*60;}
    static final int TEAM_W=50,TEAM_H=58;
    static final int TEAM_SWITCH_Y=39;
    private Image teamFit(Image source,int w,int h,int edge){return source==null?null:NativeUi.fit(source,w*c.s,h*c.s,edge*c.s);}
    private Image teamCard360(int state){
        if(team360Cards[state]==null)team360Cards[state]=teamFit(state==0?c.loadout.teamCard:state==2&&c.loadout.teamClosed!=null?c.loadout.teamClosed:c.loadout.teamWaiting,TEAM_W,TEAM_H,3);
        return team360Cards[state];
    }
    private void teamPortrait360(int actor,int x,int y){
        boolean local=localRoom(), player=local&&actor==c.offlineLobby.localSeat();
        int b=local?c.offlineLobby.botAtSeat(actor):-1;
        String key=local?(player?c.gender+":"+c.skin+":"+c.wornMask+":"+c.hiddenAccessories+":"+c.customLook+":"+c.look[0]+":"+c.look[1]+":"+c.look[2]+":"+c.look[3]+":"+c.look[4]:"bot:"+b):net.standingKeys[actor];
        if(key==null)return;
        key+="/team360-v38";
        try{
            if(portraits[actor]==null||!key.equals(portraitKeys[actor])){
                portraits[actor]=local?(player?c.equipmentPreview(c.gender,c.skin,c.customLook,c.look,c.wornMask,29,36):c.botStandingPreview(b,29,36)):net.buildStanding(actor,29,36);
                portraitKeys[actor]=key;
            }
            int xp=local?(player?c.experience:Progression.matchedBotExperience(b,c.experience)):net.actorExperience[actor];
            if(!local||player)c.vip.roomBack(local?c.vip.exp():net.actorVip[actor],local?c.vip.wing():net.actorWing[actor],x+25,y+46);
            c.img(portraits[actor],x+10,y+12);
            int lv=Progression.level(xp);
            if(team360Levels[actor]==null||team360LevelIds[actor]!=lv){
                team360Levels[actor]=teamFit(c.levelIcon(xp),13,13,0);team360LevelIds[actor]=lv;
            }
            c.img(team360Levels[actor],x+34,y+14);
        }catch(Exception ignored){}
        c.net.chat.roomSpeech.head(actor,x+25,y+17);
    }
    private int teamAdvance(char ch){return Math.max(1,(c.army.advance(ch,ArmyFont.SMALL)*3+2)/4);}
    void teamText(String value,int center,int y,int maxWidth){
        if(value==null)return;
        if(team360Font==null){Image src=c.army.image(ArmyFont.SMALL,ArmyFont.WHITE);if(src!=null)team360Font=NativeUi.fit(src,160*c.s,(src.getHeight()/(11*c.s))*8*c.s,0);}
        if(team360Font==null)return;
        int width=0,n=0;
        while(n<value.length()){int a=teamAdvance(value.charAt(n));if(width+a>maxWidth-2)break;width+=a;n++;}
        int x=center-width/2;
        for(int i=0;i<n;i++){int glyph=c.glyph(value.charAt(i));c.part(team360Font,glyph%16*10,glyph/16*8,10,8,x,y,false);x+=teamAdvance(value.charAt(i));}
    }
    private void drawTeams360(){
        classicEffects.clear();c.loadRoomArt();c.loadout.load();
        ClassicRoom360 w=c.loadout.classicWide();boolean prev=c.wideLayout.direct;c.wideLayout.direct=true;
        try{
            w.background();
            for(int team=0;team<2;team++){
                int y=teamY(team);
                if(team360Labels[team]==null)team360Labels[team]=teamFit(team==0?redLabel:blueLabel,39,36,0);
                if(team360Labels[2+team]==null)team360Labels[2+team]=teamFit(team==0?redSwitch:blueSwitch,39,16,2);
                c.img(team360Labels[team],5,y+1);c.img(team360Labels[2+team],5,y+TEAM_SWITCH_Y);
                c.wideLayout.control(6,77+team*88,39,15,5,y+TEAM_SWITCH_Y,39,16);
            }
            for(int actor=0;actor<6;actor++){
                int x=teamX(actor),y=teamY(actor);boolean present=seatPresent(actor), shut=!localRoom()&&(net.closedSlots&(1<<actor))!=0;
                c.img(teamCard360(present?0:shut?2:1),x,y);
                if(present){
                    c.clip(x+2,y+2,TEAM_W-4,TEAM_H-4);
                    try{
                        teamPortrait360(actor,x,y);
                        teamText(seatName(actor),x+25,y+3,44);
                        boolean ready=localRoom()?(!seatHost(actor)&&actor!=c.offlineLobby.localSeat())||actor==c.offlineLobby.localSeat()&&c.offlineLobby.guestReady:!(net.host&&actor==self())&&(net.readyMask&(1<<actor))!=0;
                        if(ready){if(team360Ready==null)team360Ready=teamFit(c.roomReady,28,22,0);c.img(team360Ready,x+3,y+23);}
                        if(!(localRoom()?actor==c.offlineLobby.localSeat()&&(c.wornMask&1)==0:(net.wornMasks[actor]&1)==0)){
                            int weapon=seatWeapon(actor);if(PhoneCanvas.enabledWeapon(weapon)&&c.weapons[weapon]!=null){
                                if(teamWeaponIcons[weapon]==null)teamWeaponIcons[weapon]=teamFit(c.weapons[weapon],18,18,0);
                                c.img(teamWeaponIcons[weapon],x+25,y+29);
                                c.petBattle.badge(actor,x+48,y+29,true);
                            }
                        }
                        if(!localRoom()&&net.rewardWaitingMask!=0&&!net.bots[actor])teamText(rewardLabel(actor),x+25,y+48,44);
                        else if(seatHost(actor)){if(team360Host==null)team360Host=teamFit(c.roomHost,28,8,0);c.img(team360Host,x+2,y+48);}
                        else teamText(localRoom()?(actor==c.offlineLobby.localSeat()?"Bạn":"AI"):net.controls[actor]?"Bạn":net.bots[actor]?"AI":"Chờ",x+25,y+48,44);
                    }finally{c.all();}
                }
                if(c.roomSelection==60+actor)c.drawSelectionGlow(x,y,TEAM_W,TEAM_H);
                c.wideLayout.control(46+actor/2*54,16+actor%2*88,50,74,x,y,TEAM_W,TEAM_H);
            }
            if(c.roomSelection==8||c.roomSelection==9)c.drawSelectionGlow(5,teamY(c.roomSelection-8)+TEAM_SWITCH_Y,39,16);
            w.draw(!localRoom());
        }finally{c.wideLayout.direct=prev;}
    }
    void drawClassic() {
        if(classic360()){drawClassic360();return;}
        c.loadRoomArt();
        c.loadout.load();
        c.img(c.loadout.background, 0, 0);
        c.img(c.loadout.left, 0, 0);
        c.pcText(localRoom()?"Phòng Offline":"Phòng Online", 12, 10);
        c.wallet(8, 24);
        prepareClassicEffects();
        c.g.translate(0, -28 * c.s);
        for (int i = 0; i < 2; i++) {
            int actor = seatCount() > 2 ? i * 2 : i, x = i == 0 ? 5 : 108;
            c.img(seatPresent(actor) ? c.loadout.card
                    : (localRoom()?c.offlineLobby.localClosed&&actor==1:(net.closedSlots & (1 << actor)) != 0) ? c.loadout.closed : c.loadout.waiting, x, 76);
            if (seatPresent(actor)) {
                c.pcText(c.pcShort(seatName(actor), 73), x + 5, 79);
                drawClassicPortrait(actor, x);
                if (localRoom()?actor!=c.offlineLobby.localSeat()||(c.wornMask&1)!=0:(net.wornMasks[actor] & 1) != 0)
                    c.img(c.weapons[seatWeapon(actor)], x + 8, 143);
                c.petBattle.badge(actor,x+73,143,true);
                if (localRoom()?(!seatHost(actor)&&actor!=c.offlineLobby.localSeat())||actor==c.offlineLobby.localSeat()&&c.offlineLobby.guestReady:!(net.host && actor == self()) && (net.readyMask & (1 << actor)) != 0)
                    c.img(c.roomReady, x + 12, 127);
                if (!localRoom() && net.rewardWaitingMask != 0 && !net.bots[actor])
                    c.pcCenter(rewardLabel(actor), x + 50, 169);
                else if (seatHost(actor))
                    hostBadge(actor, x + 4, 169);
                // Như phó bản: không vẽ nhãn AI đồng minh / Đồng minh.
            }
            if (localRoom()?i==c.offlineLobby.localSeat():i==0) {
                c.img(slotEmote, x + 82, 79);
                if (!localRoom()&&net.emotes[actor] > 0)
                    c.img(slotEmote, x + 44, 92);
            } else if (localRoom()?c.offlineLobby.own:net.host && !versus())
                c.img(slotClose, x + 82, 79);
        }
        c.g.translate(0, 28 * c.s);
        c.loadout.draw(!localRoom());
        focus();
    }

    void drawClassic360(){
        c.loadRoomArt(); c.loadout.load(); classicEffects.clear();
        ClassicRoom360 w=c.loadout.classicWide();
        boolean prev=c.wideLayout.direct; c.wideLayout.direct=true;
        try{
            w.background();
            final int dy=ClassicRoom360.LEFT_OFFSET;
            c.pcText(localRoom()?"Phòng Offline":"Phòng Online",12,1+dy);
            c.wallet(8,15+dy);
            for(int i=0;i<2;i++){
                int actor=seatCount()>2?i*2:i,x=5+i*103;
                boolean present=seatPresent(actor), shut=localRoom()?c.offlineLobby.localClosed&&actor==1:(net.closedSlots&(1<<actor))!=0;
                c.img(w.seat(present?0:shut?2:1),x,30+dy);
                if(present){
                    c.g.translate(0,(dy-53)*c.s);
                    try{drawClassicPortrait(actor,x);}finally{c.g.translate(0,(53-dy)*c.s);}
                    c.pcText(c.pcShort(seatName(actor),73),x+5,33+dy);
                    c.net.chat.roomSpeech.head(actor,x+49,56+dy);
                    if(localRoom()?actor!=c.offlineLobby.localSeat()||(c.wornMask&1)!=0:(net.wornMasks[actor]&1)!=0)c.img(c.weapons[seatWeapon(actor)],x+8,90+dy);
                    c.petBattle.badge(actor,x+73,90+dy,true);
                    if(localRoom()?(!seatHost(actor)&&actor!=c.offlineLobby.localSeat())||actor==c.offlineLobby.localSeat()&&c.offlineLobby.guestReady:!(net.host&&actor==self())&&(net.readyMask&(1<<actor))!=0)c.img(c.roomReady,x+12,75+dy);
                    if(!localRoom()&&net.rewardWaitingMask!=0&&!net.bots[actor])c.pcCenter(rewardLabel(actor),x+50,106+dy);
                    else if(seatHost(actor))hostBadge(actor,x+4,106+dy);
                }
                c.wideLayout.control(x,48,98,106,x,30+dy,98,88);
                if(localRoom()?i==c.offlineLobby.localSeat():i==0){
                    c.img(slotEmote,x+82,33+dy);c.wideLayout.control(x+82,49,16,18,x+82,33+dy,16,14);
                    if(!localRoom()&&net.emotes[actor]>0)c.img(slotEmote,x+44,46+dy);
                }else if(localRoom()?c.offlineLobby.own:net.host&&!versus()){
                    c.img(slotClose,x+82,33+dy);c.wideLayout.control(x+82,49,21,18,x+82,33+dy,16,14);
                }
                if(c.roomSelection==i)c.drawSelectionGlow(x,30+dy,98,88);
            }
            w.draw(!localRoom());
        }finally{c.wideLayout.direct=prev;}
    }

    void drawClassicPortrait(int actor, int slotX) {
        final int portraitX = slotX + 24;
        final int portraitY = 101;
        final int ringX = slotX + 52;
        final int feetY = 166;
        final int levelX = slotX + 70;
        final int levelY = c.wideLayout!=null?98:90;
        if(localRoom()){localPortrait(actor,portraitX,portraitY,false);return;}

        c.net.chat.roomSpeech.head(actor, slotX + 49, 82);
        try {
            if (portraits[actor] == null || !net.standingKeys[actor].equals(portraitKeys[actor])) {
                portraits[actor] = net.buildStanding(actor, 52, 64);
                portraitKeys[actor] = net.standingKeys[actor];
            }
            if(c.wideLayout!=null)c.vip.roomBackLarge(net.actorVip[actor],net.actorWing[actor],portraitX+26,portraitY+61);
            else classicEffects.draw(c, net.actorVip[actor], net.actorWing[actor], ringX, feetY);
            c.img(portraits[actor], portraitX, portraitY);
            c.drawLevel(net.actorExperience[actor], levelX, levelY);
        } catch (Exception ignored) {
        }
    }

    void mapPreview(int x, int y) {
        int index = !enemyPresent() || net.roomMap < 0 ? 0 : net.roomMap + 1;

        // Scale once per map instead of allocating a new Image every paint frame.
        if (previewScaled == null || previewIndex != index) {
            Image source = index == 0 ? randomPreview : c.maps.banner(index);
            if (source != null) {
                // Fill the entire arena map preview, including the old caption area.
                previewScaled = NativeUi.fit(source, 94 * c.s, 40 * c.s, 0);
                previewIndex = index;
            }
        }

        if (previewScaled != null) c.img(previewScaled, x, y);
        // No separate caption: the map image fills the lower part of the frame.
    }

    void drawVersus() {
        classicEffects.clear();
        if (c.versusBg == null) {
            c.versusBg = c.combatRoomArt("room-loading-bg");
            c.versusLogo = c.combatRoomArt("room-loading-vs");
            c.versusMode = c.combatRoomArt("room-loading-mode");
        }
        c.img(c.versusBg, 0, 0);
        boolean edit=net.phase==0;
        c.img(c.versusLogo, edit?70:124, 15);
        c.img(c.versusMode, edit?85:139, 73);
        for (int i = 0; i < 2; i++)
            if (net.present[i]) {
                int x = i == 0 ? (enemyPresent() ? 40 : 25) : edit?140:230;
                portrait(i, x, 91);
                c.img(c.weapons[net.weapon[i]], x + 27, 130);
                c.pcCenter(c.pcShort(net.names[i], 90), x + 20, 153);
                if (net.rewardWaitingMask != 0 && !net.bots[i])
                    c.pcCenter(rewardLabel(i), x + 20, 166);
                else if (i == net.hostActor)
                    hostBadge(i, x + 1, 166);
                else
                    c.pcCenter("Sẵn sàng", x + 20, 166);
            }
        c.pcText("Phòng #" + net.roomId + " • Đấu đơn", 8, 181);
        if (enemyPresent() && !c.presentation.searching())
            c.pcText("Đã tìm thấy người chơi", 8, 194);
        mapPreview(157, 189);
        if(edit){c.loadout.load();c.clip(214,0,106,145);c.img(c.loadout.panel,214,0);c.pcCenter("Đấu đơn",267,18);c.loadout.drawGroups(true);c.all();c.loadout.drawGroupInfo(true);}
    }

    void focus() {
        int f = c.roomSelection;
        if (f == 7 || f >= 20 || f == 2 || f == 5)
            return;
        if (f == 4)
            return;
        else if (f == 11)
            c.drawSelectionGlow(87, 50, 15, 13);
        else if (f == 10)
            c.drawSelectionGlow(188, 50, 15, 13);
        else if (f == 1)
            c.drawSelectionGlow(107, 47, 102, 107);
        else if (f == 8 || f == 9)
            c.drawSelectionGlow(5, f == 8 ? 76 : 164, 43, 18);
    }

    void notice(String title, String text) {
        c.popup.notice(title, text);
    }

    void invite() {
        net.inviteSeat = c.roomSelection >= 60 && c.roomSelection < 66 ? c.roomSelection - 60 : -1;
        if (net.socialCap) {
            net.social.open(true);
            return;
        }
        notice("MỜI VÀO PHÒNG", "Mã phòng: " + net.roomId + "\n\nBạn bè nhập mã phòng này để vào.");
    }

    void activate() {
        if (c.loadout.activate(true))
            return;
        int f = c.roomSelection;
        if (f >= 60 && f < 66) {
            int seat = f - 60;
            if (!net.host) {
                c.popup.notice("Ô chờ", "Chỉ chủ phòng được đóng hoặc mở ô");
                return;
            }
            if (seat >= net.count || seat == self() || net.phase != 0 || net.inBattle)
                return;
            if (net.roomKind == 2 && !net.present[seat]) {
                c.popup.notice("Ô chờ", "Tổ đội 3v3 không được đóng ô.");
                return;
            }
            if (net.roomKind != 2 && net.present[seat] && !net.bots[seat]) {
                c.popup.notice("Ô chờ", "Ô đã có người chơi");
                return;
            }
            net.slotDraft = seat;
            net.request("slot");
            return;
        }
        if (versus() && f == 2)
            return;
        if (f == 7) {
            net.request("leave");
            return;
        }
        if (f == 5) {
            if (net.inBattle) {
                c.mode = c.game.over ? 5 : 1;
                return;
            }
            if (versus())
                return;
            if (c.requireWeapon())
                return;
            if (net.host) {
                if (!net.canStartRoom && !net.matchmakingCap) {
                    notice("Phòng", "Chờ người chơi thật vào phòng và sẵn sàng.");
                    return;
                }
                net.request("start");
            } else {
                net.readyDraft = (net.readyMask & (1 << self())) == 0;
                net.request("ready");
            }
            return;
        }
        if (f == 10) {
            net.slotDraft = self() < 2 ? self() % 2 + 2 : self() % 2;
            net.request("slot");
            return;
        }
        if (f == 11) {
            net.emoteDraft = net.emotes[self()] == 0 ? 1 : 0;
            net.request("emote");
            return;
        }
        if (f == 1) {
            if (net.host && !net.present[2]) {
                net.slotDraft = 2;
                net.request("slot");
            }
            return;
        }
        if (f == 2) {
            invite();
            return;
        }
        if (f == 4) {
            if (net.inBattle || !net.host) {
                notice("Bản đồ", net.inBattle ? PhoneCanvas.MAPS[net.roomMap] : "Chỉ chủ phòng được chọn bản đồ.");
                return;
            }
            c.maps.open(true);
            return;
        }
        if (f == 8 || f == 9) {
            net.teamDraft = f - 8;
            net.request("switchteam");
            return;
        }
        notice("ĐẠO CỤ", c.keyBindings.help());
    }

    int focusX(int id) {
        return id == 7 ? 305
                : id == 11 ? 106 : id == 10 ? 215 : id == 1 ? 178 : id == 4 ? 198 : id == 8 || id == 9 ? 34 : 285;
    }

    int focusY(int id) {
        return id == 7 ? 12
                : id == 11 || id == 10 ? 37
                        : id == 1 ? 80 : id == 2 ? 50 : id == 3 ? 100 : id == 8 ? 76 : id == 9 ? 164 : 173;
    }

    void key(int key, int dir, boolean ok) {
        if(versus()&&net.phase==0){if(dir!=0){c.roomSelection=dir==4?RoomLoadout.EQUIPPED:dir==8?RoomLoadout.AVAILABLE:c.roomSelection;return;}if(ok&&c.loadout.group(c.roomSelection)){c.loadout.enterGroup(c.roomSelection,true);return;}}
        if (!versus() && dir != 0) {
            c.loadout.move(dir, true);
            return;
        }
        if ((key == 'h' || key == 'H') && net.waitBotCap && net.queueSeconds() > 0 && !net.inBattle) {
            if(net.roomKind==0&&!net.host)c.message("Chờ chủ phòng chọn đấu bot");
            else net.request("botvote");
            return;
        }
        if (dir != 0) {
            int[] order = versus() ? new int[] { 4 }
                    : net.count == 6 ? new int[] { 8, 9, 2, 3, 4, 5 }
                            : net.host ? new int[] { 11, 1, 10, 2, 3, 4, 5 } : new int[] { 11, 2, 3, 4, 5 };
            int fx = focusX(c.roomSelection), fy = focusY(c.roomSelection), best = c.roomSelection, score = 99999;
            for (int i = 0; i < order.length; i++) {
                int dx = focusX(order[i]) - fx, dy = focusY(order[i]) - fy,
                        along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                        cross = dir == 1 || dir == 2 ? Math.abs(dy) : Math.abs(dx);
                if (along > 0 && along + cross * 3 < score) {
                    score = along + cross * 3;
                    best = order[i];
                }
            }
            c.roomSelection = best;
        } else if (ok || key == -6)
            activate();
    }

    void pointer(int x, int y) {
        if(versus()&&net.phase==0){int f=c.loadout.hit(x,y);if(c.loadout.group(f)){c.loadout.enterGroup(f,true);return;}}
        if (net.count == 6 && x >= 46 && x < 208 && y >= 16 && y < 180) {
            int col = (x - 46) / 54, row = (y - 16) / 88;
            c.roomSelection = 60 + col * 2 + row;
            activate();
            return;
        }
        if (!versus() && net.count != 6 && x < 210 && y >= 48 && y < 154)
            y += 28;
        if (!versus() && c.loadout.pointer(x, y, true))
            return;
        if (!versus()) {
            if (net.count == 6) {
                if (x < 46 && y >= 67 && y < 97) {
                    c.roomSelection = 8;
                    activate();
                    return;
                }
                if (x < 46 && y >= 155 && y < 185) {
                    c.roomSelection = 9;
                    activate();
                    return;
                }
                if (x >= 46 && x < 208 && y >= 16 && y < 180) {
                    invite();
                    return;
                }
            } else {
                if (y >= 76 && y < 94 && x >= 87 && x < 104) {
                    c.roomSelection = 11;
                    activate();
                    return;
                }
                if (y >= 76 && y < 94 && x >= 188 && x < 207 && net.host) {
                    c.roomSelection = 10;
                    activate();
                    return;
                }
                if (x >= 108 && x < 209 && y >= 76 && y < 182) {
                    c.roomSelection = 1;
                    activate();
                    return;
                }
            }
            return;
        }
        if (!versus() && net.count != 6 && y >= 76 && y < 94) {
            if (x >= 99 && x < 120) {
                c.roomSelection = 11;
                activate();
                return;
            }
            if (x >= 208 && x < 232 && net.host) {
                c.roomSelection = 10;
                activate();
                return;
            }
        }
        if (!versus() && net.waitBotCap && net.queueSeconds() > 0 && !net.inBattle && y >= 203 && x < 145) {
            if(net.roomKind==0&&!net.host)c.message("Chờ chủ phòng chọn đấu bot");
            else net.request("botvote");
            return;
        }
        if (versus()) {
            if (x >= 155 && x < 253 && y >= 187 && y < 230)
                c.roomSelection = 4;
            else
                return;
        } else if (net.count == 6) {
            if (x >= 270 && y >= 60 && y < 104)
                c.roomSelection = 2;
            else if (x >= 270 && y >= 106 && y < 148)
                c.roomSelection = 3;
            else if (x >= 270 && y >= 150 && y < 192)
                c.roomSelection = 5;
            else if (x >= 165 && x < 259 && y >= 189)
                c.roomSelection = 4;
            else if (x >= 14 && x < 58 && y >= 67 && y < 85)
                c.roomSelection = 8;
            else if (x >= 14 && x < 58 && y >= 155 && y < 173)
                c.roomSelection = 9;
            else if (x >= 70 && x < 256 && y >= 16 && y < 178) {
                invite();
                return;
            } else
                return;
        } else {
            if (x >= 262 && y >= 143 && y < 190)
                c.roomSelection = 5;
            else if (x >= 141 && x < 258 && y >= 143 && y < 201)
                c.roomSelection = 4;
            else if (x >= 262 && y >= 30 && y < 76)
                c.roomSelection = 2;
            else if (x >= 262 && y >= 80 && y < 130)
                c.roomSelection = 3;
            else if (x >= 125 && x < 232 && y >= 29 && y < 134) {
                c.roomSelection = 1;
                activate();
                return;
            } else
                return;
        }
        activate();
    }
}


/** Screen-local animated atlases. At most the two visible seats' effects remain cached. */
final class ClassicRoomEffects {
    final Image[] rings = new Image[3], wings = new Image[6];
    final int[] ringContext = new int[3], wingContext = new int[6];
    final boolean[] ringTried = new boolean[3], wingTried = new boolean[6];
    boolean active;

    void retain(int ringMask, int wingMask) {
        active = true;
        retain(rings, ringTried, ringMask);
        retain(wings, wingTried, wingMask);
    }

    private void retain(Image[] images, boolean[] tried, int mask) {
        for (int i = 0; i < images.length; i++) {
            if ((mask & (1 << i)) == 0) {
                images[i] = null;
                tried[i] = false;
            }
        }
    }

    void clear() {
        if (!active) return;
        retain(0, 0);
        active = false;
    }

    private Image load(PhoneCanvas c, String name, int size, int height, int frames) {
        try {
            Image image = c.combatRoomArt(name);
            if (image != null && image.getWidth() >= frames * size * c.s && image.getHeight() >= height * c.s)
                return image;
        } catch (OutOfMemoryError low) {
            // Fall back to the smaller animated atlas used by team rooms.
        } catch (IllegalArgumentException unsupported) {
            // Some older runtimes cannot decode the large atlas.
        }
        return null;
    }

    private void ensureRing(PhoneCanvas c, int kind) {
        if (ringTried[kind]) return;
        ringTried[kind] = true;
        for (int context = 0; context <= 1; context++) {
            int size = VipSystem.SIZE[context];
            Image image = load(c, "vip-ring-" + kind + "-" + size, size, size, 16);
            if (image != null) {
                rings[kind] = image;
                ringContext[kind] = context;
                return;
            }
        }
    }

    private void ensureWing(PhoneCanvas c, int wing) {
        if (wingTried[wing]) return;
        wingTried[wing] = true;
        for (int context = 0; context <= 1; context++) {
            int size = VipSystem.WING_SIZE[context], h = VipSystem.WING_HEIGHT[context];
            Image image = load(c, "wing796-show-" + wing + "-" + size, size, h, 20);
            if (image != null) {
                wings[wing] = image;
                wingContext[wing] = context;
                return;
            }
        }
    }

    void draw(PhoneCanvas c, int xp, int wing, int x, int feet) {
        long now = System.currentTimeMillis();
        int lv = VipRules.level(xp);
        if (lv > 0) {
            int kind = (lv - 1) / 3;
            ensureRing(c, kind);
            int size = VipSystem.SIZE[ringContext[kind]];
            c.part(rings[kind], (int)(now / 75 % 16) * size, 0, size, size,
                    x - size / 2, feet - size, false);
        }
        if (wing >= 0 && wing < 6) {
            ensureWing(c, wing);
            int context = wingContext[wing];
            int size = VipSystem.WING_SIZE[context], h = VipSystem.WING_HEIGHT[context];
            c.part(wings[wing], (int)(now / 65 % 20) * size, 0, size, h,
                    x - size / 2, feet - h * 3 / 4, false);
        }
    }
}
