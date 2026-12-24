import javax.microedition.lcdui.*;

/**
 * Shared island home; login changes its state rather than replacing it with the
 * room browser.
 */
final class HomeScreen {
    void releaseArt() {
        if (wideArt != null) wideArt.release();
        studioArt.release();for(int p=0;p<petIcons.length;p++)petIcons[p]=null; compactDock=null; compactDockWidth=0;
        for(int i=0;i<compactDockIcons.length;i++)compactDockIcons[i]=null;
        background = online = forge = dungeon = onlineGlow = forgeGlow = onlineZoom = forgeZoom = modeSwitch = offlineChatIcon = achievementIcon = homeAvatar = statusShade = statusFont = null;
        statusVipRing = statusWing = homeLevelIcon = wideAchievement = wideMode = null;
        homeLevelId = -1;
        statusRingTier = statusWingId = -2;
        statusWingWidth = 44;
        statusWingHeight = 29;
        avatarStamp = 0x80000000;
        for (int i = 0; i < labels.length; i++)
            labels[i] = null;
        for (int i = 0; i < friends.length; i++)
            friends[i] = null;
    }

    Image achievementIcon, homeAvatar, statusShade, statusFont;
    Image compactDock; int compactDockWidth;
    final Image[] compactDockIcons=new Image[26];
    Image statusVipRing, statusWing, homeLevelIcon, wideAchievement, wideMode;
    int homeLevelId = -1;
    int statusRingTier = -2, statusWingId = -2;
    int statusWingWidth = 44, statusWingHeight = 29;
    int avatarStamp = 0x80000000;
    static final int CONFIRM_OFFLINE = 7;
    final PhoneCanvas c;
    Home360Art wideArt;
    final StudioLobbyArt studioArt;
    Image background, online, forge, dungeon, onlineGlow, forgeGlow, onlineZoom, forgeZoom, modeSwitch, offlineChatIcon;
    static final int FRIENDS = 8, QUEST = 9, ACHIEVEMENT = 10, SERVER = 11, PET=12,ARENA=13;
    final Image[] labels = new Image[10], friends = new Image[2];
    static final int[] X = { 64, 22, 163, 151, 300, 236, 94, 83, 151, 108, 60, 65, 257,68 },
            Y = { 217, 217, 92, 217, 217, 162, 143, 79, 217, 217, 25, 43, 217,110 };

    HomeScreen(PhoneCanvas canvas) {
        c = canvas;
        studioArt = new StudioLobbyArt(c);
    }

    void draw() {
        c.loadHomeBase();
        c.all();
        boolean newIsland = studioArt.draw(c.lobbySelection);
        if (!newIsland && background == null) {
            background = c.combatRoomArt("lobby780");
            online = c.combatRoomArt("lobby780-online");
            forge = c.combatRoomArt("lobby780-forge");
            dungeon = NativeUi.fit(c.combatRoomArt("lobby-online"), 96 * c.s, 72 * c.s, 0);
        }
        if (c.wideLayout != null && wideArt == null) wideArt = new Home360Art(c);
        if (!newIsland) {
        if (c.wideLayout != null) {
            if (wideArt == null) wideArt = new Home360Art(c);
            wideArt.drawBackground(background);
        } else c.img(background, 0, 0);
        for (int i = 0; i < 5; i++) {
            Image image = c.lobbyMenu[i * 2 + (i == c.lobbySelection ? 1 : 0)];
            if (c.wideLayout == null || i == 2)
                islandImage(image, x(i) - image.getWidth() / c.s / 2, c.lobbyIconY(i, image.getHeight() / c.s));
        }
        if (c.lobbySelection == 7) {
            if (forgeZoom == null) {
                forgeZoom = c.combatRoomArt("home791-forge-zoom");
                forgeGlow = c.combatRoomArt("home791-forge-glow");
            }
            islandImage(forgeGlow, 42, 39);
            islandImage(forgeZoom, 45, 42);
        } else
            islandImage(forge, 51, 51);
        if (c.lobbySelection == 6) {
            if (onlineZoom == null) {
                onlineZoom = c.combatRoomArt("home791-online-zoom");
                onlineGlow = c.combatRoomArt("home791-online-glow");
            }
            islandImage(onlineGlow, 62, 99);
            islandImage(onlineZoom, 65, 102);
        } else
            islandImage(online, 70, 113);
        if (c.lobbySelection == 5) {
            if (c.onlineHover == null)
                c.onlineHover = c.combatRoomArt("lobby-online-hover");
            islandImage(c.onlineHover, 183, 109);
        } else
            islandImage(dungeon, 188, 117);
        islandImage(c.lobbyHallLabel, X[2] - c.lobbyHallLabel.getWidth() / (2 * c.s), 141);
        drawLabel(6, X[6], 168);
        drawLabel(7, X[7], 101);
        drawLabel(5, 226, c.wideLayout != null ? 181 : 193);
        }
        // Draw fixed-size tools above the fitted scenery, never behind it.
        if (newIsland) drawCompactDock();
        else if (c.wideLayout != null) for (int i = 0; i < 5; i++) if (i != 2)
            wideArt.tool(c.lobbyMenu[i * 2 + (i == c.lobbySelection ? 1 : 0)], x(i));
        if(!newIsland)drawLegacyPet();
        int selected = c.lobbySelection;
        if (c.mode == 0 && !newIsland) {
            if (c.wideLayout == null) c.quests.drawTool(x(QUEST), 237, selected == QUEST);
            else {
                boolean previous = c.wideLayout.direct;
                c.wideLayout.direct = true;
                try { c.quests.drawTool(x(QUEST), Home360Art.TOOL_BOTTOM, selected == QUEST); }
                finally { c.wideLayout.direct = previous; }
                c.wideLayout.control(x(QUEST)-20,204,40,36,x(QUEST)-20,Home360Art.TOOL_TOP,40,36);
            }
        }
        if (c.onlineAccount()) {
            int state = selected == FRIENDS ? 1 : 0;
            if (friends[state] == null)
                friends[state] = c.combatRoomArt("room-tool2-" + state);
            Image icon = friends[state];
            if (newIsland) { /* already drawn in compact dock */ }
            else if (c.wideLayout != null) wideArt.tool(icon, x(FRIENDS));
            else c.img(icon, x(FRIENDS) - icon.getWidth() / (2 * c.s), c.lobbyIconY(FRIENDS, icon.getHeight() / c.s));
            c.net.chat.drawPreview();
        }
        if (c.mode == 0) {
            drawModeSwitch();
            if (c.offlineLobby.available()) {
                if (offlineChatIcon == null)
                    offlineChatIcon = c.combatRoomArt("chat-launch");
                c.img(offlineChatIcon, 291, 4);
                if(c.presentation.showKeyHints)c.pcCenter("Enter", 300, 25);
            }
        }
        // Same font, width, border and background as the room toolbar.
        drawToolbarTooltip(selected);
    }

    private static final int[] DOCK_ON={1,0,PET,FRIENDS,3,4}, DOCK_OFF={1,0,PET,3,4};
    private int[] dockIds(){return c.onlineAccount()?DOCK_ON:DOCK_OFF;}
    private int dockStep(){return c.wideLayout==null?38:32;}
    private int dockLeft(){return 317-dockIds().length*dockStep();}
    private int dockCenter(int id){int[] ids=dockIds();for(int i=0;i<ids.length;i++)if(ids[i]==id)return dockLeft()+dockStep()/2+i*dockStep();return -1;}
    private int dockBottom(){return c.wideLayout==null?237:177;}
    private int dockHit(int x,int y){if(y<dockBottom()-(c.wideLayout==null?36:31)||y>=dockBottom()+3)return -1;int[] ids=dockIds();for(int i=0;i<ids.length;i++){int center=dockCenter(ids[i]),half=dockStep()/2;if(c.wideLayout==null?Math.abs(x-center)<half:x>=center-half&&x<center+half)return ids[i];}return -1;}
    private Image compactDockIcon(Image icon,int id,int state){
        if(icon==null||c.wideLayout==null)return icon;
        int index=id*2+state;
        if(compactDockIcons[index]==null)try{compactDockIcons[index]=NativeUi.fit(icon,Math.max(1,(icon.getWidth()*85+50)/100),Math.max(1,(icon.getHeight()*85+50)/100),0);}catch(OutOfMemoryError low){return icon;}
        return compactDockIcons[index];
    }
    private void drawCompactDock(){
        int left=dockLeft(), width=320-left-3, bottom=dockBottom();
        int height=c.wideLayout==null?32:27, top=c.wideLayout==null?30:25;
        if(compactDock==null||compactDockWidth!=width){Image source=c.combatRoomArt("room-toolbar");if(source!=null){compactDock=NativeUi.fit(source,width*c.s,height*c.s,5*c.s);compactDockWidth=width;}}
        boolean old=c.wideLayout!=null&&c.wideLayout.direct;if(c.wideLayout!=null)c.wideLayout.direct=true;
        try{c.img(compactDock,left,bottom-top);int[] ids=dockIds();for(int i=0;i<ids.length;i++){int id=ids[i],state=id==c.lobbySelection?1:0;Image icon;if(id==PET){icon=petIcon(state,false);}else if(id==FRIENDS){if(friends[state]==null)friends[state]=c.combatRoomArt("room-tool2-"+state);icon=friends[state];}else icon=c.lobbyMenu[id*2+state];icon=compactDockIcon(icon,id,state);if(icon!=null)c.img(icon,dockCenter(id)-icon.getWidth()/c.s/2,bottom-icon.getHeight()/c.s);}}
        finally{if(c.wideLayout!=null)c.wideLayout.direct=old;}
    }

    private final Image[] petIcons=new Image[4];
    Image petIcon(int state,boolean room){
        int k=(room?2:0)+state;
        if(petIcons[k]!=null)return petIcons[k];
        Image raw=c.combatRoomArt("pet-toolbar"+(room?"-room":"")+"-"+state);if(raw==null)return null;Image reference=c.lobbyMenu[0];int base=reference!=null?reference.getHeight():38*c.s;int height=room?(state==1?31:28)*c.s:base*(state==1?115:100)/100;return petIcons[k]=NativeUi.fit(raw,Math.max(1,raw.getWidth()*height/raw.getHeight()),height,0);
    }
    private void drawLegacyPet(){Image im=petIcon(c.lobbySelection==PET?1:0,false);if(im==null)return;if(c.wideLayout!=null)wideArt.tool(im,x(PET));else c.img(im,x(PET)-im.getWidth()/c.s/2,237-im.getHeight()/c.s);}
    private void islandImage(Image image, int x, int y) {
        if (c.wideLayout != null) wideArt.draw(image, x, y);
        else c.img(image, x, y);
    }

    // Only the unobstructed home uses this inverse transform. Popup/room
    // controls keep Native360Layout's own hit mapping and coordinate system.
    boolean wideHomeInput() {
        return c.mode == 0 && c.presentation.boot == 2 && !c.presentation.settings
                && !c.offlineLobby.opened && !c.offlineLobby.friendsOverlay
                && !c.ranking.opened && !c.net.social.opened && !c.net.chat.opened
                && !c.quests.opened && !c.quests.guide.opened && !c.popup.opened
                && !c.typing.active() && !c.battleAchievements.opened
                && !c.net.chat.roomSpeech.modal() && !c.net.soloSearching();
    }

    int widePointer(int px, int py, boolean horizontal) {
        int xx = px / c.s, yy = py / c.s;
        if (!studioArt.active() && xx < 170 && yy < 54) {
            if (xx >= 39 && yy >= 21 && yy < 37) return horizontal ? 60*c.s : (xx < 106 ? 25 : 43)*c.s;
            return horizontal ? 0 : 100*c.s;
        }
        if (yy < 29 && xx >= 288)
            return horizontal ? px : Home360Art.sourceY(yy)*c.s;
        if(studioArt.active()){
            int tool=dockHit(xx,yy);if(tool>=0)return (horizontal?dockCenter(tool):217)*c.s;
            int b=studioArt.hit(xx,yy);if(b>=0)return (horizontal?X[b]:Y[b])*c.s;
            return horizontal?0:100*c.s;
        }
        if(yy>=145&&Math.abs(xx-x(PET))<16)return (horizontal?x(PET):217)*c.s;
        if (yy >= 120 && yy < 180) {
            int[] order = c.onlineAccount() ? new int[] {0,1,QUEST,FRIENDS,3,4}
                    : new int[] {0,1,QUEST,3,4};
            for (int i=0;i<order.length;i++) {
                int id = order[i], state = id == c.lobbySelection ? 1 : 0;
                Image icon = id == QUEST ? null : id == FRIENDS ? friends[state] : c.lobbyMenu[id*2+state];
                int top = Math.min(Home360Art.TOOL_TOP, Home360Art.TOOL_BOTTOM - (icon == null ? 30 : icon.getHeight()/c.s));
                if (yy >= top && Math.abs(xx-x(id))<20)
                    return horizontal ? x(id)*c.s : 217*c.s;
            }
        }
        int building = studioArt.active() ? studioArt.hit(xx, yy) : Home360Art.building(xx, yy);
        // All four canonical centres are inside their original hit rectangles.
        if (building >= 0) return (horizontal ? X[building] : Y[building])*c.s;
        // Sky and empty plots must never activate the old hidden hit rectangles.
        return horizontal ? 0 : 100*c.s;
    }

    // Native toolbar switch and text share the existing touch target, with no
    // panel.
    void drawStatusShade() {
        if (statusShade == null) {
            int w = (studioArt.active()?116:(c.wideLayout==null?150:170)) * c.s;
            int h = (studioArt.active()?46:(c.wideLayout==null?60:54)) * c.s;
            int[] pixels = new int[w * h];

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int alpha = 110;

                    int fadeX=(c.wideLayout==null?24:10)*c.s;
                    if (x > w-fadeX)
                        alpha = alpha * (w - x) / fadeX;

                    if (y > h-12*c.s)
                        alpha = alpha * (h - y) / (12 * c.s);

                    pixels[y * w + x] = alpha << 24;
                }
            }

            statusShade = Image.createRGBImage(pixels, w, h, true);
        }

        c.img(statusShade, 0, 0);
    }

    void statusText(String value, int x, int y) {
        c.pcText(c.shortcutLabel(value), x, y);
    }

    // Reuse the original animated VIP and wing atlases, behind the home avatar.
    // Keep only the equipped tier/wing in memory; never resize during animation.
    void drawStatusEffects() {
        int level = VipRules.level(c.vip.exp());
        int tier = level > 0 ? (level - 1) / 3 : -1;
        int wing = c.vip.wing();

        if (tier != statusRingTier) {
            statusVipRing = null;
            statusRingTier = tier;
            if (tier >= 0 && tier < 3) {
                try {
                    Image ring = c.combatRoomArt("vip-ring-" + tier + "-44");
                    if(ring!=null)statusVipRing=NativeUi.fit(ring,16*34*c.s,34*c.s,0);
                } catch (OutOfMemoryError low) {
                    statusVipRing = null;
                }
            }
        }

        if (wing != statusWingId) {
            statusWing = null;
            statusWingId = wing;
            statusWingWidth = 44;
            statusWingHeight = 29;
            if (wing >= 0 && wing < 6) {
                try {
                    Image source = c.combatRoomArt("wing796-show-" + wing + "-64");
                    if (source != null)
                        statusWing = NativeUi.fit(source, 20 * 44 * c.s, 29 * c.s, 0);
                } catch (OutOfMemoryError low) {
                    statusWing = null;
                }
                // Small original atlas is a low-memory fallback.
                if (statusWing == null) {
                    statusWingWidth = 32;
                    statusWingHeight = 22;
                    try {
                        statusWing = c.combatRoomArt("wing796-show-" + wing + "-32");
                    } catch (OutOfMemoryError low) {
                        statusWing = null;
                    }
                }
            }
        }

        long now = System.currentTimeMillis();
        if (statusVipRing != null)
            c.part(statusVipRing, (int)(now / 75 % 16) * 34, 0,
                    34, 34, 5, 5, false);
        if (statusWing != null)
            c.part(statusWing, (int)(now / 65 % 20) * statusWingWidth, 0,
                    statusWingWidth, statusWingHeight,
                    22 - statusWingWidth / 2, 42 - statusWingHeight, false);
    }

    void drawModeSwitch() {
        if(c.wideLayout==null){drawModeSwitchContent();return;}
        boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{drawModeSwitchContent();}finally{c.wideLayout.direct=old;}
    }
    void drawModeSwitchContent() {
        if (!studioArt.active()) drawStatusShade();

        if (modeSwitch == null)
            modeSwitch = NativeUi.fit(
                c.combatRoomArt("mode-switch"),
                16 * c.s, 16 * c.s, 0);

        int stamp = c.gender + c.skin * 31
            + (c.customLook ? 997 : 0)
            + c.wornMask * 7919 + c.hiddenAccessories * 1237;

        for (int i = 0; i < c.look.length; i++)
            stamp = stamp * 31 + c.look[i];

        if (stamp != avatarStamp) {
            try {
                homeAvatar = c.equipmentPreview(
                    c.gender, c.skin, c.customLook,
                    c.look, c.wornMask, 32, 36);
                avatarStamp = stamp;
            } catch (Exception ignored) {
            }
        }

        // Avatar va ten nhan vat
        drawStatusEffects();
        c.img(homeAvatar, 6, 3);
        c.pcCenter(c.pcShort(c.playerName, 42), 22, 42);
        int level = Progression.level(c.experience);
        if (homeLevelIcon == null || homeLevelId != level) {
            Image source = c.levelIcon(c.experience);
            if (source != null) {
                int height = Math.min(source.getHeight(), 20 * c.s);
                int width = Math.max(1, source.getWidth() * height / source.getHeight());
                homeLevelIcon = height == source.getHeight() ? source : NativeUi.fit(source, width, height, 0);
                homeLevelId = level;
            }
        }
        c.img(homeLevelIcon, 40, 0);
        int expX = homeLevelIcon == null ? 61 : 43 + homeLevelIcon.getWidth() / c.s;
        String exp="EXP "+c.expProgress();
        if(studioArt.active()) {
            // Level and EXP share the top row, connection state directly below.
            if (c.pcWidth(exp) <= 155-expX) c.pcText(exp, expX, 5);
            else c.net.waiting.teamText(exp, (expX+155)/2, 5, 155-expX);
            boolean busy=c.net.homeAfterLogin || c.net.pending.equals("logout") || c.net.operation.equals("logout");
            c.oval(42, 25, 5, 5, 0x35271c);
            c.oval(43, 26, 3, 3, busy ? 0xffbf45 : c.onlineAccount() ? 0x39e274 : 0xff4545);
            c.pcText(busy ? "Đang xử lý" : c.onlineAccount() ? "Online" : "Offline", 50, 22);
            return;
        }
        if(c.wideLayout!=null&&c.pcWidth(exp)>160-expX)c.net.waiting.teamText(exp,(expX+160)/2,5,160-expX);
        else statusText(exp,expX,5);

        // Thanh tich
        if (achievementIcon == null)
            achievementIcon = c.combatRoomArt("achievement-cap");

        if(c.wideLayout!=null){
            if(wideAchievement==null&&achievementIcon!=null)wideAchievement=NativeUi.fit(achievementIcon,13*c.s,13*c.s,0);
            if(wideMode==null&&modeSwitch!=null)wideMode=NativeUi.fit(modeSwitch,12*c.s,12*c.s,0);
            c.img(wideAchievement,39,22);c.net.waiting.teamText(c.shortcutLabel("Thành tích (A)"),80,25,53);
            c.img(wideMode,106,22);c.oval(119,26,3,3,c.onlineAccount()?0x39e274:0xff4545);
            boolean busy=c.net.homeAfterLogin||c.net.pending.equals("logout")||c.net.operation.equals("logout");
            c.net.waiting.teamText(c.shortcutLabel(busy?"Đang xử lý":c.onlineAccount()?"Online":"Offline"),145,25,44);
            return;
        }
        c.img(achievementIcon, 39, 20);
        statusText("Thành tích (A)", 61, 22);

        // Online / Offline
        c.img(modeSwitch, 39, 37);
        c.oval(57, 42, 4, 4,
            c.onlineAccount() ? 0x39e274 : 0xff4545);

        boolean loading = c.net.homeAfterLogin
            || c.net.pending.equals("logout")
            || c.net.operation.equals("logout");

        statusText(loading ? "Đang xử lý" :
            (c.onlineAccount() ? "Online" : "Offline"),
            65, 38);
    }

    boolean modeSwitchHit(int x, int y) {
        return !studioArt.active() && x >= 37 && x < 158 && y >= 37 && y < 54;
    }

    boolean achievementHit(int x, int y) {
        return !studioArt.active() && x >= 37 && x < 153 && y >= 19 && y < 37;
    }

    int x(int index) {
        if(studioArt.active()&&dockCenter(index)>=0)return dockCenter(index);
        return index == 3 ? (c.onlineAccount() ? 194 : c.mode == 0 ? 151 : 108) : X[index];
    }

    void drawToolbarTooltip(int selected) {
        String label;
        switch (selected) {
            case 0:
                label = "Túi (X)";
                break;
            case 1:
                label = "Shop (Z)";
                break;
            case 3:
                label = "Thiết lập (B)";
                break;
            case 4:
                label = "Thoát (N)";
                break;
            case PET: label="Thú cưng";break;
            case ARENA: label="Lôi đài (U)";break;
            case QUEST:
                if(studioArt.active())return;
                label = "Nhiệm vụ (C)";
                break;
            case FRIENDS:
                if (!c.onlineAccount())
                    return;
                label = "Bạn bè (V)";
                break;
            default:
                return;
        }
        if (c.wideLayout == null) c.drawTooltip(label, x(selected), 168);
        else {
            boolean previous = c.wideLayout.direct;
            c.wideLayout.direct = true;
            try { c.drawTooltip(label, x(selected), 124); }
            finally { c.wideLayout.direct = previous; }
        }
    }

    void drawLabel(int index, int center, int y) {
        if (labels[index] == null)
            labels[index] = c.combatRoomArt("home-label-" + index);
        Image label = labels[index];
        if (label != null)
            islandImage(label, center - label.getWidth() / (2 * c.s), y);
    }

    // Cached gold contours follow the enlarged building, with its feet anchored to
    // the same plot.
    Image outline(Image image) {
        int pad = 3 * c.s, w = image.getWidth(), h = image.getHeight(), stride = w + pad * 2;
        int[] source = new int[w * h], pixels = new int[stride * (h + pad * 2)];
        image.getRGB(source, 0, w, 0, 0, w, h);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                if ((source[y * w + x] >>> 24) > 96 && (x == 0 || y == 0 || x == w - 1 || y == h - 1
                        || (source[y * w + x - 1] >>> 24) <= 96 || (source[y * w + x + 1] >>> 24) <= 96
                        || (source[(y - 1) * w + x] >>> 24) <= 96 || (source[(y + 1) * w + x] >>> 24) <= 96)) {
                    int step = Math.max(1, c.s);
                    for (int dy = -pad; dy <= pad; dy += step)
                        for (int dx = -pad; dx <= pad; dx += step)
                            if (dx * dx + dy * dy <= pad * pad)
                                pixels[(y + dy + pad) * stride + x + dx + pad] = 0xffffce00;
                }
        return Image.createRGBImage(pixels, stride, h + pad * 2, true);
    }

    int hit(int x, int y) {
        if(studioArt.active()){
            if(c.wideLayout==null){int t=dockHit(x,y);return t>=0?t:studioArt.hit(x,y);}
            // N8 widePointer returns a canonical coordinate for buildings and tools.
            for(int i=0;i<X.length;i++)if(studioArt.center(i,true)>=0&&x==X[i]&&y==Y[i])return i;
            if(y==217){int[] ids=dockIds();for(int i=0;i<ids.length;i++)if(x==dockCenter(ids[i]))return ids[i];}
            return -1;
        }
        if(y>=204&&y<240&&Math.abs(x-x(PET))<16)return PET;
        if (y >= 204 && y < 240) {
            int[] order = c.onlineAccount() ? new int[] { 0, 1, QUEST, FRIENDS, 3, 4 }
                    : new int[] { 0, 1, QUEST, 3, 4 };
            for (int i = 0; i < order.length; i++)
                if (Math.abs(x - x(order[i])) < 20)
                    return order[i];
        }
        if (x >= 48 && x < 118 && y >= 48 && y < 113)
            return 7;
        if (x >= 67 && x < 122 && y >= 110 && y < 180)
            return 6;
        if (x >= 180 && x < 291 && y >= 114 && y < 230)
            return 5;
        if (x >= 119 && x < 208 && y >= 50 && y < 162)
            return 2;
        if (y >= 184 && y < 240) {
            int[] order = c.onlineAccount() ? new int[] { 0, 1, QUEST, FRIENDS, 3, 4 }
                    : new int[] { 0, 1, QUEST, 3, 4 };
            for (int i = 0; i < order.length; i++)
                if (Math.abs(x - x(order[i])) < (c.onlineAccount() ? 21 : 24))
                    return order[i];
        }
        return -1;
    }

    private int studioCenter(int choice,boolean horizontal) {
        int v=studioArt.center(choice,horizontal);if(v>=0)return v;
        if(choice==2||choice==5||choice==6||choice==7||choice==ACHIEVEMENT||choice==SERVER||choice==QUEST)return -1;
        if(choice==FRIENDS&&!c.onlineAccount())return -1;
        return horizontal?x(choice)*c.s:(c.wideLayout==null?217:160)*c.s;
    }
    private void studioMove(int dir) {
        int at=c.lobbySelection;
        if(at<0||studioCenter(at,true)<0){
            c.lobbySelection=studioCenter(2,true)>=0?2:0;return;
        }
        int best=at,score=99999,x0=studioCenter(at,true),y0=studioCenter(at,false);
        for(int i=0;i<X.length;i++){
            if(i==at)continue;int cx=studioCenter(i,true),cy=studioCenter(i,false);if(cx<0||cy<0)continue;
            int dx=cx-x0,dy=cy-y0,along=dir==1?-dx:dir==2?dx:dir==4?-dy:dy,cross=dir==1||dir==2?Math.abs(dy):Math.abs(dx);
            if(along>0&&along+cross*2<score){score=along+cross*2;best=i;}
        }
        c.lobbySelection=best;
    }
    void move(int dir) {
        if(studioArt.active()){studioMove(dir);return;}
        if (c.lobbySelection < 0 || c.lobbySelection >= ACHIEVEMENT && c.lobbySelection!=PET || c.lobbySelection == FRIENDS && !c.onlineAccount()) {
            c.lobbySelection = 2;
            return;
        }
        // Building neighbours follow the island paths, rather than drifting into the
        // bottom toolbar.
        int at = c.lobbySelection;
        if (at == 6) {
            c.lobbySelection = dir == 1 ? 1 : dir == 2 ? 5 : dir == 4 ? 7 : 0;
            return;
        }
        if (at == 7 && (dir == 2 || dir == 8)) {
            c.lobbySelection = dir == 2 ? 2 : 6;
            return;
        }
        if (at == 5 && (dir == 1 || dir == 4)) {
            c.lobbySelection = dir == 1 ? 6 : 2;
            return;
        }
        if (at == 2 && (dir == 1 || dir == 2 || dir == 8)) {
            c.lobbySelection = dir == 1 ? 7 : dir == 2 ? 5 : 6;
            return;
        }
        int best = c.lobbySelection, score = 99999;
        for (int i = 0; i < X.length; i++)
            if ((i < ACHIEVEMENT||i==PET) && i != c.lobbySelection && (i != FRIENDS || c.onlineAccount())) {
                int dx = x(i) - x(c.lobbySelection), dy = Y[i] - Y[c.lobbySelection],
                        along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                        cross = dir == 1 || dir == 2 ? Math.abs(dy) : Math.abs(dx);
                if (along > 0 && along + cross * 2 < score) {
                    score = along + cross * 2;
                    best = i;
                }
            }
        c.lobbySelection = best;
    }

    void activate() {
        int choice = c.lobbySelection;
        // PhoneCanvas already plays Sound008 for the confirming key/touch.
        if(choice==ARENA){c.arena.open();return;}
        if(choice==PET){PetToolbar.open(c);return;}
        if(choice==0){c.openBag();c.bag.switchTab(0);return;}
        if (choice == ACHIEVEMENT) {
            c.battleAchievements.open();
            return;
        }
        if (choice == SERVER) {
            c.entry.toggle();
            return;
        }
        if (choice == QUEST) {
            c.quests.openBoard();
            return;
        }
        if (choice == 4) {
            c.popup.confirmQuit();
            return;
        }
        if (c.net.pending.equals("logout") || c.net.operation.equals("logout")) {
            c.message("Đang đăng xuất.");
            return;
        }
        if (choice == 6) {
            if (c.onlineAccount())
                c.ranking.open();
            else
                c.ranking.open();
            return;
        }
        if (!c.onlineAccount() && (choice == 2 || choice == 5)) {
            c.offlineLobby.open(choice == 5 ? 2 : 0);
            return;
        }
        if (choice == 5 && c.onlineAccount()) {
            c.net.openDungeon();
            return;
        }
        if (c.onlineAccount() && c.net.homeAfterLogin) {
            c.popup.notice("Tài khoản", "Đang tải dữ liệu tài khoản. Vui lòng chờ.");
            return;
        }
        if (choice == 2 && c.onlineAccount()) {
            c.net.open();
            return;
        }
        if (choice == FRIENDS && c.onlineAccount()) {
            c.net.social.open(false);
            return;
        }
        if (choice == 7)
            c.forge.open();
        else if (choice == 5)
            c.offlineDungeon.open();
        else
            c.activateLegacyLobby();
    }
}
