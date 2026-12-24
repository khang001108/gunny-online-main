import javax.microedition.lcdui.*;
import javax.microedition.rms.RecordStore;

/** Shared native room panel and reusable, energy-costed Z/X/C loadout. */
final class RoomLoadout {
    final PhoneCanvas c;
    ClassicRoom360 classicWide;
    ClassicRoom360 classicWide(){if(classicWide==null)classicWide=new ClassicRoom360(c,this);return classicWide;}
    boolean classicWideActive(){return c.wideLayout!=null && c.net.waiting.classic360();}
    final int[] kit = { 0, 1, 2 }, onlineKit = { 0, 1, 2 };
    int editSlot, availablePage;
    static final int EQUIPPED = 31, AVAILABLE = 32;
    static final int EQUIP_GLOW_X = 217, EQUIP_GLOW_Y = 39, EQUIP_GLOW_W = 100, EQUIP_GLOW_H = 39;
    static final int AVAIL_GLOW_X = 217, AVAIL_GLOW_Y = 84, AVAIL_GLOW_W = 100, AVAIL_GLOW_H = 58;
    int inside, chosenItem = -1;
    boolean info;
    int focusRoom = -1;
    Image squareCancel;
    Image squareInvite, squareStart, squareReady;
    Image background, panel, left, cell, selected, invite, server, start, ready, card, waiting, closed, teamCard,
            teamWaiting, teamClosed, chat, tooltip, randomMap;
    final Image[] icons = new Image[Battle.ITEM_COST.length], grayIcons = new Image[Battle.ITEM_COST.length];
    Image mapPreview;
    int mapPreviewKey = Integer.MIN_VALUE;

    void releaseMenuArt() {
        if (classicWide != null) classicWide.release();
        dungeonMapCover = dungeonMapGreen = dungeonMapYellow = null;
        dungeonCoverStage = -1;
        mapPreview = null;
        mapPreviewKey = Integer.MIN_VALUE;
        squareCancel = squareInvite = squareStart = squareReady = background = panel = left = cell = selected = invite = server = start = ready = card = waiting = closed = teamCard = teamWaiting = teamClosed = chat = tooltip = randomMap = toolBar = null;
        for (int i = 0; i < tools.length; i++)
            tools[i] = null;
    }

    RoomLoadout(PhoneCanvas canvas) {
        c = canvas;
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-loadout-v2", true);
            if (rs.getNumRecords() > 0) {
                byte[] b = rs.getRecord(1);
                int[] a = { b[0], b[1], b[2] };
                if (Battle.validKit(a))
                    for (int i = 0; i < 3; i++)
                        kit[i] = a[i];
            }
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    void load() {
        if (panel != null)
            return;
        squareInvite = c.combatRoomArt("room-invite-square");
        squareStart = c.combatRoomArt("match742-start");
        squareCancel = c.combatRoomArt("match742-cancel");
        squareReady = c.combatRoomArt("room-ready-square");
        background = art("background");
        panel = art("panel");
        left = art("left");
        cell = art("cell");
        selected = art("selected");
        invite = art("invite");
        server = art("server");
        start = art("start");
        ready = art("ready");
        card = art("card");
        waiting = art("waiting");
        closed = art("closed");
        teamCard = art("team-card");
        teamWaiting = art("team-waiting");
        teamClosed = art("team-closed");
        chat = art("chat");
        tooltip = art("tooltip");
        randomMap = art("map-random");
    }

    Image art(String name) {
        return c.combatRoomArt("kit-" + name);
    }

    Image icon(int id) {
        if (!BattleProps.valid(id))
            return null;
        if (icons[id] == null)
            icons[id] = art("item" + id);
        return icons[id];
    }

    boolean validItem(int id) {
        return BattleProps.valid(id) && id < icons.length;
    }

    Image grayIcon(int id) {
        if (!validItem(id))
            return null;
        if (grayIcons[id] == null)
            grayIcons[id] = c.combatRoomArt("kit-item" + id + "-gray");
        return grayIcons[id];
    }

    void save() {
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-loadout-v2", true);
            byte[] b = { (byte) kit[0], (byte) kit[1], (byte) kit[2] };
            if (rs.getNumRecords() == 0)
                rs.addRecord(b, 0, 3);
            else
                rs.setRecord(1, b, 0, 3);
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    boolean practiceRoom(boolean online) { return !online && c.quests.lab.roomOpen(); }

    int[] currentKit(boolean online) {
        return practiceRoom(online) ? c.quests.lab.kit : online ? onlineKit : kit;
    }

    void resetFocus() {
        inside = 0;
        availablePage = 0;
        chosenItem = -1;
        info = false;
        editSlot = 0;
        focusRoom = -1;
    }

    boolean group(int f) {
        return f == EQUIPPED || f == AVAILABLE;
    }

    boolean activeFocus() {
        if (inside != 0 && (focusRoom != (c.mode == 10 || c.mode == 19 ? 0 : c.net.roomId)
                || c.roomSelection != (inside == 2 ? AVAILABLE : EQUIPPED)))
            resetFocus();
        return inside != 0;
    }

    void enterGroup(int group, boolean online) {
        if(classicWideActive())group=EQUIPPED;
        c.roomSelection = group;
        focusRoom = online ? c.net.roomId : 0;
        inside = group == AVAILABLE ? 2 : 1;
        editSlot = practiceRoom(online) && inside == 2 ? BattleProps.availableId(availablePage*6) : 0;
        chosenItem = -1;
        info = false;
    }

    boolean change(int slot, int id, boolean online) {
        if(slot<0||slot>=3||id!=Battle.EMPTY_ITEM&&!validItem(id))return false;
        if (online && (!c.net.itemsCap || !c.net.emptyKitCap || c.net.inBattle || c.net.phase != 0)) {
            c.message("Cập nhật server HF13; đổi đạo cụ trước trận.");
            return false;
        }
        if (online && (c.net.busy || c.net.pending.length() > 0)) {
            c.message("Đang đồng bộ, chờ một chút.");
            return false;
        }
        if(!practiceRoom(online)&&AngelRules.stock(id)&&c.angels.count(AngelRules.index(id))<1){c.angels.missing();return false;}
        int[] a = currentKit(online);
        if (a[slot] == id)
            return true;
        if (id != Battle.EMPTY_ITEM)
            for (int i = 0; i < 3; i++)
                if (i != slot && a[i] == id) {
                    c.message("Đạo cụ đã có trong trận.");
                    return false;
                }
        int old = a[slot];
        a[slot] = id;
        if (online && !c.net.request("loadout")) {
            a[slot] = old;
            return false;
        }
        if (!online && !practiceRoom(online))
            save();
        return true;
    }

    void selectItem(boolean online) {
        int[] a = currentKit(online);
        int id = editSlot;
        if(!practiceRoom(online)&&AngelRules.stock(id)&&c.angels.count(AngelRules.index(id))<1){c.angels.missing();return;}
        for (int i = 0; i < 3; i++)
            if (a[i] == id) {
                c.message("Đạo cụ đã có trong trận.");
                return;
            }
        for (int i = 0; i < 3; i++)
            if (a[i] == Battle.EMPTY_ITEM) {
                change(i, id, online);
                return;
            }
        chosenItem = id;
        inside = 3;
        editSlot = 0;
        c.roomSelection = EQUIPPED;
        info = false;
    }

    void confirmItem(boolean online) {
        if (inside == 2)
            selectItem(online);
        else if (inside == 1)
            change(editSlot, Battle.EMPTY_ITEM, online);
        else if (inside == 3 && change(editSlot, chosenItem, online)) {
            editSlot = chosenItem;
            chosenItem = -1;
            inside = 2;
            c.roomSelection = AVAILABLE;
        }
        info = false;
    }

    void backGroup() {
        if (info) {
            info = false;
            return;
        }
        if (inside == 3) {
            inside = 2;
            editSlot = chosenItem;
            chosenItem = -1;
            c.roomSelection = AVAILABLE;
        } else
            resetFocus();
    }

    boolean groupKey(int key, int dir, boolean ok, boolean online) {
        if(classicWideActive()&&activeFocus())return classicWide().key(key,dir,ok,online);
        if (!activeFocus())
            return false;
        if (key == -7) {
            backGroup();
            return true;
        }
        if (key == -6) {
            int id = inside == 2 ? editSlot : currentKit(online)[editSlot];
            if (validItem(id))
                info = !info;
            else
                info = false;
            return true;
        }
        if (dir != 0) {
            info = false;
            if(inside==2){
                int index=BattleProps.availableIndex(editSlot);
                index=Battle.clamp(index+(dir==1?-1:dir==2?1:dir==4?(classicWideActive()?-6:-3):(classicWideActive()?6:3)),0,BattleProps.availableCount()-1);
                editSlot=BattleProps.availableId(index);availablePage=index/6;return true;
            }
            int col = editSlot % 3, row = editSlot / 3;
            if (dir == 1 && col > 0)
                editSlot--;
            if (dir == 2 && col < 2)
                editSlot++;
            if (inside == 2) {
                if (dir == 4 && row > 0)
                    editSlot -= 3;
                if (dir == 8 && row == 0)
                    editSlot += 3;
            }
            return true;
        }
        if (ok) {
            if (info)
                info = false;
            else
                confirmItem(online);
            return true;
        }
        return true;
    }

    boolean groupPointer(int x, int y, boolean online) {
        if (!activeFocus())
            return false;
        if (info) {
            info = false;
            return true;
        }
        if(inside==2&&!classicWideActive()&&x>=220&&x<313&&y>=136&&y<146){
            int pages=(BattleProps.availableCount()+5)/6;
            availablePage=(availablePage+(x<266?pages-1:1))%pages;
            editSlot=BattleProps.availableId(availablePage*6);return true;
        }
        int f = hit(x, y);
        if (f != (inside == 2 ? AVAILABLE : EQUIPPED)) {
            backGroup();
            return true;
        }
        if (inside == 2 && wideRoomLayout()) {
            if (x < 10 || x >= 106 || y < 158 || y >= 209)
                return true;
            int col = Battle.clamp((x - 10) / 32, 0, 2);
            int row = Battle.clamp((y - 158) / 27, 0, 1);
            int slot = row * 3 + col;
            int index = availablePage * 6 + slot;
            if (index >= BattleProps.availableCount())
                return true;
            slot = BattleProps.availableId(index);
            if (slot == editSlot)
                confirmItem(online);
            else
                editSlot = slot;
            return true;
        }
        if (x < 222 || x >= 309 || y < (inside == 2 ? 88 : 46) || y >= (inside == 2 ? 136 : 74))
            return true;
        int col = Battle.clamp((x - 222) / 29, 0, 2), slot = col + (inside == 2 && y >= 112 ? 3 : 0);
        if(inside==2){int index=availablePage*6+slot;if(index>=BattleProps.availableCount())return true;slot=BattleProps.availableId(index);}
        if (slot == editSlot)
            confirmItem(online);
        else
            editSlot = slot;
        return true;
    }

    static final String[] DETAILS = BattleProps.DETAILS;


    private boolean wideRoomLayout() {
        return c.wideLayout != null;
    }

    private int wideAvailX(int slot) {
        return 10 + (slot % 3) * 32;
    }

    private int wideAvailY(int slot) {
        return 158 + (slot / 3) * 27;
    }

    void drawGroups(boolean online) {
        int[] a = currentKit(online);
        int f = c.roomSelection;
        boolean focused = activeFocus();
        c.pcText("Trong trận", 222, 32);
        for (int i = 0; i < 3; i++) {
            int x = 222 + i * 29;
            c.img(selected, x, 46);
            c.img(AngelRules.stock(a[i])&&!practiceRoom(online)&&c.angels.count(AngelRules.index(a[i]))==0?grayIcon(a[i]):icon(a[i]), x, 47);
            if(AngelRules.stock(a[i]))c.pcText(practiceRoom(online)?"99+":""+c.angels.count(AngelRules.index(a[i])),x+1,60);
            if(c.presentation.showKeyHints)c.pcText(c.keyBindings.name(i == 0 ? 'z' : i == 1 ? 'x' : 'c'), x, 42);
        }

        if (wideRoomLayout()) {
            c.pcText("Đạo cụ " + (availablePage + 1) + "/" + ((BattleProps.availableCount() + 5) / 6), 8, 145);
            for (int i = 0; i < 6; i++) {
                int x = wideAvailX(i), y = wideAvailY(i);
                c.img(selected, x, y);
                int index = availablePage * 6 + i;
                if (index < BattleProps.availableCount()) {
                    int id = BattleProps.availableId(index);
                    c.img(AngelRules.stock(id)&&!practiceRoom(online)&&c.angels.count(AngelRules.index(id))==0?grayIcon(id):icon(id), x, y + 1);
                    if (AngelRules.stock(id))
                        c.pcText(practiceRoom(online)?"99+":""+c.angels.count(AngelRules.index(id)), x+1, y+14);
                }
            }
            if (!focused) {
                if (f == EQUIPPED)
                    c.drawSelectionGlow(EQUIP_GLOW_X, EQUIP_GLOW_Y, EQUIP_GLOW_W, EQUIP_GLOW_H);
                else if (f == AVAILABLE)
                    c.drawSelectionGlow(7, 156, 101, 56);
            } else if (inside == 2) {
                int index = BattleProps.availableIndex(editSlot) % 6;
                c.drawSelectionGlow(wideAvailX(index)-1, wideAvailY(index)-1, 27, 27);
            } else {
                c.drawSelectionGlow(221 + editSlot * 29, 45, 27, 27);
            }
            return;
        }

        c.pcText("Đạo cụ "+(availablePage+1)+"/"+((BattleProps.availableCount()+5)/6), 222, 77);
        for (int i = 0; i < 6; i++) {
            int x = 222 + i % 3 * 29, y = 88 + i / 3 * 24;
            c.part(cell, 0, 0, 24, 24, x, y, false);
            int index=availablePage*6+i;
            if(index<BattleProps.availableCount()){int id=BattleProps.availableId(index);c.img(AngelRules.stock(id)&&!practiceRoom(online)&&c.angels.count(AngelRules.index(id))==0?grayIcon(id):icon(id),x,y);if(AngelRules.stock(id))c.pcText(practiceRoom(online)?"99+":""+c.angels.count(AngelRules.index(id)),x+1,y+13);}
        }

        if (!focused) {
            if (f == EQUIPPED)
                c.drawSelectionGlow(EQUIP_GLOW_X, EQUIP_GLOW_Y, EQUIP_GLOW_W, EQUIP_GLOW_H);
            else if (f == AVAILABLE)
                c.drawSelectionGlow(AVAIL_GLOW_X, AVAIL_GLOW_Y, AVAIL_GLOW_W, AVAIL_GLOW_H);
        } else if (inside == 2)
            c.drawSelectionGlow(221 + BattleProps.availableIndex(editSlot) % 3 * 29, 87 + (BattleProps.availableIndex(editSlot)%6) / 3 * 24, 27, 26);
        else
            c.drawSelectionGlow(221 + editSlot * 29, 45, 27, 27);
    }

    void drawGroupInfo(boolean online) {
        if (!activeFocus())
            return;
        if (inside == 3 && !info)
            c.drawTooltip("Chọn ô thay thế", 160, 142);
        if (info) {
            int id = inside == 2 ? editSlot : currentKit(online)[editSlot];
            if (validItem(id)) {
                int tipX, tipY;
                if (wideRoomLayout() && inside == 2) {
                    int wideIndex = BattleProps.availableIndex(editSlot) % 6;
                    tipX = wideAvailX(wideIndex);
                    tipY = wideAvailY(wideIndex);
                } else {
                    tipX = 222 + (inside==2?BattleProps.availableIndex(editSlot)%3:editSlot) * 29;
                    tipY = inside == 2 ? 88 + (BattleProps.availableIndex(editSlot)%6) / 3 * 24 : 46;
                }
                c.tooltip.goods(Battle.ITEM_NAMES[id], "Đạo cụ",
                        "Thể lực: " + Battle.ITEM_COST[id] + " TL\n" + (AngelRules.stock(id)?AngelRules.description(AngelRules.index(id))+"\nCó: "+(practiceRoom(online)?"Vô hạn":""+c.angels.count(AngelRules.index(id))):DETAILS[id]) + (practiceRoom(online)?"\nDùng thử không giới hạn.":"\nDùng 1 lần mỗi trận."),
                        new int[] { tipX, tipY, 24, 24 });
            }
        }
    }

    void apply() {
        int[] selectedKit = c.onlineAccount() ? onlineKit : kit;
        for (int i = 0; i < c.game.unitCount; i++)
            if (i == 0 || c.game.units[i].human)
                for (int k = 0; k < 3; k++)
                    c.game.units[i].kit[k] = selectedKit[k];
    }

    boolean toolbarTouch;
    int toolbarHover = -1;
    Image toolBar;
    final Image[] tools = new Image[10];
    static final int[] TOOL_IDS=PetToolbar.IDS, TOOL_X=PetToolbar.ROOM_X;

    boolean localPvpRoom(){return c.offlineLobby.opened&&c.offlineLobby.waiting&&c.offlineLobby.available();}
    void drawToolbar(boolean online) {
        if (toolBar == null) {
            toolBar = art("toolbar");
            for (int i = 0; i < 10; i++) {
                Image source=art("tool" + (i / 2) + "-" + (i % 2));
                tools[i]=source==null?null:NativeUi.fit(source,(i%2==0?24:27)*c.s,(i%2==0?28:32)*c.s,0);
            }
        }
        int focus = toolbarTouch ? toolbarHover : c.roomSelection;
        c.img(toolBar, 0, 195);
        for (int i = 0; i < TOOL_IDS.length; i++) {
            int tx = toolX(i, online);
            if(TOOL_IDS[i]==QuestScreen.TOOL){c.quests.drawTool(tx,238,focus==TOOL_IDS[i]);if(focus==TOOL_IDS[i])c.drawTooltip("Nhiệm vụ (C)",Math.min(tx,208-(c.textWidth("Nhiệm vụ (C)")+12)/2),168);continue;}
            int id=TOOL_IDS[i],state=focus==id?1:0;
            Image image=id==PetToolbar.TOOL?c.home.petIcon(state,true):tools[PetToolbar.art(id)*2+state];
            if(image!=null)c.img(image,tx-image.getWidth()/(2*c.s),238-image.getHeight()/c.s);
            if (focus == TOOL_IDS[i]) {
                String title = PetToolbar.title(TOOL_IDS[i],true);
                c.drawTooltip(title, Math.min(tx, 208 - (c.textWidth(title) + 12) / 2), 168);
            }
        }
    }

    int toolX(int i, boolean online) {
        return TOOL_X[i];
    }

    int toolbarHit(int x, int y) {
        if(y<195||y>=240)return -1;
        return PetToolbar.hit(x,true);
    }

    boolean pressToolbar(int x, int y) {
        int id = toolbarHit(x, y);
        if (id < 0)
            return false;
        toolbarTouch = true;
        toolbarHover = c.roomSelection = id;
        return true;
    }

    void dragToolbar(int x, int y) {
        toolbarHover = toolbarHit(x, y);
        if (toolbarHover >= 0)
            c.roomSelection = toolbarHover;
    }

    void releaseToolbar(int x, int y) {
        int id = toolbarHit(x, y);
        boolean activate = toolbarTouch && id >= 0 && id == toolbarHover;
        toolbarTouch = false;
        toolbarHover = -1;
        if (activate) {
            c.roomSelection = id;
            if(c.mode==0&&c.offlineLobby.waiting)c.offlineLobby.waitingAction();else activate(c.onlineAccount());
        }
    }

    void draw(boolean online) {
        draw(online, false);
    }

    void drawMapPreviewImage(int map) {
        if (map <= 0)
            return;
        if (mapPreview == null || mapPreviewKey != map) {
            Image source = c.maps.banner(map);
            mapPreview = source == null ? null : NativeUi.fit(source, 90 * c.s, 40 * c.s, 0);
            mapPreviewKey = map;
        }
        if (mapPreview != null)
            c.img(mapPreview, 222, 150);
    }

    void draw(boolean online, boolean dungeon) {
        load();
        int f = c.roomSelection;
        String title = online ? c.net.roomTitle : !dungeon&&c.offlineLobby.opened&&c.offlineLobby.waiting?c.offlineLobby.title:dungeon ? c.offlineDungeon.localTitle : "Thi đấu vui vẻ";
        c.img(panel, 214, 0);
        c.pcText("Phòng " + (online ? "" + c.net.roomId : !dungeon&&c.offlineLobby.opened&&c.offlineLobby.waiting?""+c.offlineLobby.room:dungeon&&c.offlineDungeon.localRoomId>0?""+c.offlineDungeon.localRoomId:"Offline"), 221, 4);
        c.pcCenter(c.pcShort(title, 88), 267, 18);
        drawGroups(online);
        if (dungeon) {
            drawDungeonMap(online);
        } else {
            int choice = online ? c.net.roomChoice : c.randomMap ? -1 : c.pvpMap();
            int map = MapCatalog.choice(choice);
            if (map == 0) {
                c.img(randomMap, 220, 147);
                c.pcCenter((online ? c.net.roomSeconds : c.turnSeconds) + " giây", 266, 181);
            } else {
                c.img(randomMap, 220, 147);
                drawMapPreviewImage(map);
                c.pcCenter(c.pcShort(PhoneCanvas.MAPS[MapCatalog.fromChoice(map)], 88), 267, 181);
            }
        }
        drawToolbar(online);
        c.img(squareInvite, 220, 197);
        Image a = c.presentation.searching() ? squareCancel : (online && !c.net.host || localPvpRoom()&&!c.offlineLobby.own || !online&&dungeon&&c.offlineDungeon.localGuest) ? squareReady : squareStart;
        c.img(a, 272, 197);
        if (f == 2)
            c.drawSelectionGlow(219, 196, 46, 44);
        else if (f == 5)
            c.drawSelectionGlow(271, 196, 46, 44);
        else if (f == 29 || f == 4)
            c.drawSelectionGlow(219, 146, 96, 46);
        drawGroupInfo(online);
    }

    // Same native 2-seat room panel, but no real-room or inventory actions.
    void drawPracticeRoom(PracticeLab lab) {
        load();
        int f=c.roomSelection;
        c.img(panel,214,0);
        c.pcText("Phòng tập",221,4);
        c.pcCenter("Tự do",267,18);
        drawGroups(false);
        int choice=MapCatalog.choice(lab.map);
        c.img(randomMap,220,147);
        if(choice>0)drawMapPreviewImage(choice);
        c.pcCenter(choice>0?c.pcShort(MapCatalog.NAMES[lab.map],88):lab.seconds+" giây",267,181);
        c.ui.button("Đổi VK",220,197,44,40,f==2);
        c.img(squareStart,272,197);
        if(f==5)c.drawSelectionGlow(271,196,46,44);
        if(f==29)c.drawSelectionGlow(219,146,96,46);
        if(toolBar==null){toolBar=art("toolbar");for(int i=0;i<10;i++){Image source=art("tool"+(i/2)+"-"+(i%2));tools[i]=source==null?null:NativeUi.fit(source,(i%2==0?24:27)*c.s,(i%2==0?28:32)*c.s,0);}}
        // Reuse the existing exit asset without exposing real-room tool actions.
        c.img(toolBar,0,195);
        int state=f==47?1:0;
        Image door=tools[8+state];
        if(door==null){Image source=art("tool4-"+state);if(source!=null)door=tools[8+state]=NativeUi.fit(source,(state==0?28:32)*c.s,(state==0?31:34)*c.s,0);}
        if(door!=null)c.img(door,183-door.getWidth()/(2*c.s),238-door.getHeight()/c.s);
        c.pcText("Vô hạn • Hồi sinh",10,215);
        drawGroupInfo(false);
    }

    Image dungeonMapCover, dungeonMapGreen, dungeonMapYellow;
    int dungeonCoverStage = -1;

    private void drawDungeonMap(boolean online) {
        int selectedStage = online ? (c.net.dungeonStage >= 3 ? 3 : 1) : (c.offlineDungeon.stage >= 3 ? 3 : 1);
        if (dungeonMapCover == null || dungeonCoverStage != selectedStage) {
            dungeonCoverStage = selectedStage;
            dungeonMapCover = NativeUi.fit(c.dungeon.mapCover(selectedStage >= 3 ? 1 : 0), 82 * c.s, 37 * c.s, 0);
            dungeonMapGreen = c.army.image(ArmyFont.SMALL,ArmyFont.GREEN);
            dungeonMapYellow = c.army.image(ArmyFont.SMALL,ArmyFont.YELLOW);
        }
        c.img(randomMap, 220, 147);
        c.img(dungeonMapCover, 230, 151);
        // Keep the original settings corner above the cover.
        for (int row = 0; row < 17; row++) {
            int width = row + 1;
            c.part(randomMap, 93 - width, 24 + row, width, 1, 313 - width, 171 + row, false);
        }
        dungeonMapRow("Độ khó: ",
                c.dungeon.difficultyName(online ? c.net.dungeonDifficulty : c.offlineDungeon.difficulty), 153,
                dungeonMapYellow);
        dungeonMapRow("Cấp: ", selectedStage >= 3 ? "30+" : "15+", 165, dungeonMapGreen);
        dungeonMapRow("Ải: ", c.net.dungeonStage >= 3 ? DungeonRewards.tribalNumber(c.net.dungeonStage) + "-3"
                : Math.max(1, c.net.dungeonStage) + "-2", 177, dungeonMapGreen);
    }

    private void dungeonMapRow(String label, String value, int y, Image font) {
        c.tooltip.colored(label, 231, y, font);
        c.pcText(value, 233 + c.pcWidth(label), y);
    }

    boolean activate(boolean online) {
        int f = c.roomSelection;
        if (f >= 60 && f < 66)
            return false;
        if (f >= 41) {
            if(f==PetToolbar.TOOL){PetToolbar.open(c);return true;}
            if(f==QuestScreen.TOOL){c.quests.openBoard();return true;}
            if (f == 46) {
                c.presentation.settings = true;
                return true;
            }
            if (f == 47) {
                if (online && c.net.roomKind == 3)
                    c.dungeon.leaveWaiting();
                else if (online)
                    c.net.request("leave");
                else if(c.mode==19)
                    c.dungeon.leaveWaiting();
                else
                    c.openLobby();
            } else if (online)
                c.net.rooms.activateTool(f);
            else if (f == 41)
                c.openShop();
            else if (f == 42)
                c.openBag();
            else if (f == 45)
                c.offlineLobby.openFriends();
            else if (f == 46)
                c.net.waiting.notice("HƯỚNG DẪN", c.keyBindings.help());
            return true;
        }
        if (group(f)) {
            enterGroup(f, online);
            return true;
        }
        if (f == 29 || f == 4) {
            if (online) {
                if (!c.net.host || c.net.inBattle) {
                    c.message("Chỉ chủ phòng được chọn bản đồ trước trận.");
                    return true;
                }
            }
            c.maps.open(online);
            return true;
        }
        return false;
    }

    int x(int f) {
        if(c.net.waiting.team360()&&f>=60&&f<66)return OnlineWaitingRoom.teamX(f-60)+25;
        if (group(f))
            return f==AVAILABLE&&classicWideActive()?106:wideRoomLayout() && f == AVAILABLE ? 57 : 267;
        if (f >= 60 && f < 66)
            return 71 + (f - 60) / 2 * 54;
        for (int i = 0; i < TOOL_IDS.length; i++)
            if (f == TOOL_IDS[i])
                return toolX(i, c.onlineAccount());
        if (f >= 20 && f <= 22)
            return 234 + (f - 20) * 29;
        if (f >= 23 && f <= 28)
            return 235 + (f - 23) % 3 * 29;
        return f == 10 ? 196
                : f == 11 ? 94
                        : f == 30 ? 265
                                : f == 29 || f == 4 ? 267
                                        : f == 2 ? 242
                                                : f == 5 ? 294
                                                        : f == 7 ? 305 : f == 1 ? 156 : f == 8 || f == 9 ? 25 : 56;
    }

    int y(int f) {
        if(c.net.waiting.team360()){
            if(f>=60&&f<66)return OnlineWaitingRoom.teamY(f-60)+OnlineWaitingRoom.TEAM_H/2;
            if(f==8||f==9)return OnlineWaitingRoom.teamY(f-8)+OnlineWaitingRoom.TEAM_SWITCH_Y+8;
            if(f==EQUIPPED||f==AVAILABLE)return 59;
            if(f==29||f==4)return 100;
            if(f==2||f==5||f>=41)return 156;
        }
        if (group(f))
            return f == EQUIPPED ? 57 : (classicWideActive()?180:wideRoomLayout() ? 183 : 112);
        if (f >= 60 && f < 66)
            return 54 + (f - 60) % 2 * 88;
        if (f >= 41)
            return 220;
        if (f >= 20 && f <= 22)
            return 62;
        if (f >= 23 && f <= 28)
            return 104 + (f - 23) / 3 * 24;
        return f == 30 || f == 2 || f == 5 ? 218
                : f == 29 || f == 4 ? 173
                        : f == 7 ? 12
                                : f == 1 ? 128
                                        : f == 0 ? 128 : f == 10 || f == 11 ? 84 : f == 8 ? 77 : f == 9 ? 165 : 37;
    }

    int focusX(int f, boolean dungeon) {
        if(dungeon&&c.wideLayout!=null&&f>=60&&f<=66)return DungeonScreen.wideX((f-60)/2)+DungeonScreen.wideW((f-60)/2)/2;
        return dungeon && f >= 60 && f <= DungeonRewardPreview.FOCUS ? 59 + ((f - 60) / 2 % 2) * 102 : x(f);
    }

    int focusY(int f, boolean dungeon) {
        if(dungeon&&c.wideLayout!=null){
            if(f>=60&&f<=66)return DungeonScreen.wideY((f-60)/2)+DungeonScreen.wideH((f-60)/2)/2;
            if(f==EQUIPPED||f==AVAILABLE)return 59;
            if(f==29||f==4)return 100;
            if(f==2||f==5||f>=41)return 156;
        }
        return dungeon && f >= 60 && f <= DungeonRewardPreview.FOCUS ? 68 + ((f - 60) / 4) * 83 : y(f);
    }

    void move(int dir, boolean online) {
        move(dir, online, false);
    }

    void move(int dir, boolean online, boolean dungeon) {
        int[] order = dungeon
                ? new int[] { 60, 62, 64, DungeonRewardPreview.FOCUS, 2, 5, EQUIPPED, AVAILABLE, 29, 41, 42, PetToolbar.TOOL, 48, 45, 46,
                        47 }
                : (online && c.net.count == 6 || !online&&c.offlineLobby.opened&&c.offlineLobby.waiting&&c.offlineLobby.kind==1)
                        ? new int[] { 60, 61, 62, 63, 64, 65, 8, 9, 2, 5, 7, EQUIPPED, AVAILABLE, 29, 41, 42, PetToolbar.TOOL, 48, 45, 46,
                                47 }
                        : new int[] { 0, 1, 2, 5, 7, 11, 10, EQUIPPED, AVAILABLE, 29, 41, 42, PetToolbar.TOOL, 48, 45, 46, 47 };
        int from = c.roomSelection, best = from, score = 999999;
        // The reward tray spans all three seats; down from any of them selects it.
        if(dungeon&&c.wideLayout!=null&&dir==8&&(from==60||from==62||from==64)){
            c.roomSelection=DungeonRewardPreview.FOCUS;return;
        }
        for (int i = 0; i < order.length; i++) {
            int f = order[i];
            if(classicWideActive()&&f==AVAILABLE)continue;
            if(c.net.waiting.team360()&&f==7)continue;
            if (!online && (f == 11 || f == 10))
                continue;
            if (online && (f == 0 || !c.net.host && (f == 10 || f == 1)))
                continue;
            int dx = focusX(f, dungeon) - focusX(from, dungeon), dy = focusY(f, dungeon) - focusY(from, dungeon),
                    along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                    cross = dir == 1 || dir == 2 ? dy : dx;
            if (along <= 0)
                continue;
            int v = along * along + cross * cross * 4;
            if (v < score) {
                score = v;
                best = f;
            }
        }
        c.roomSelection = best;
    }

    int hit(int x, int y) {
        if(classicWideActive()&&x<214)return -1;
        if (wideRoomLayout() && y >= 156 && y < 212 && x >= 7 && x < 109)
            return AVAILABLE;
        if (x < 214)
            return -1;
        if (y >= EQUIP_GLOW_Y && y < EQUIP_GLOW_Y + EQUIP_GLOW_H && x >= EQUIP_GLOW_X
                && x < EQUIP_GLOW_X + EQUIP_GLOW_W)
            return EQUIPPED;
        if (!wideRoomLayout() && y >= AVAIL_GLOW_Y && y < AVAIL_GLOW_Y + AVAIL_GLOW_H && x >= AVAIL_GLOW_X
                && x < AVAIL_GLOW_X + AVAIL_GLOW_W)
            return AVAILABLE;
        if (y >= 146 && y < 197)
            return 29;
        if (y >= 197)
            return x < 267 ? 2 : 5;
        return -1;
    }

    boolean pointer(int x, int y, boolean online) {
        if (pressToolbar(x, y))
            return true;
        int f = hit(x, y);
        if (f < 0)
            return false;
        c.roomSelection = f;
        if (!activate(online)) {
            if (online)
                c.net.waiting.activate();
            else
                c.roomActivate();
        }
        return true;
    }

    int[] auxiliaryBox(){return new int[]{155,c.wideLayout==null?170:110,24,24};}
    void auxiliaryHud(){int actor=c.playerActor();if(actor<0||actor>=c.game.unitCount||!c.battleControlsVisible())return;Battle.Unit u=c.game.units[actor];if(!AngelRules.stock(u.auxiliary))return;int[] b=auxiliaryBox();boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;if(wide)c.wideLayout.direct=true;c.img(c.hudPropSlot,b[0],b[1]);if((u.itemUsed&8)==0)c.img(icon(u.auxiliary),b[0]+1,b[1]+1);if(c.presentation.showKeyHints)c.text("G",b[0],b[1]-9);if(wide)c.wideLayout.direct=old;}
    boolean auxiliaryPointer(int x,int y){if(BagScreen.contains(auxiliaryBox(),x,y)&&c.playerActor()>=0&&c.game.units[c.playerActor()].auxiliary>=0){use(3);return true;}return false;}
    void use(int slot) {
        if(c.quests.lab.active)c.quests.lab.refill();
        if (slot < 0 || slot >= 4)
            return;
        if (!c.isLocalTurn() || c.freeCamera) {
            c.message("Đến lượt bạn và trở về nhân vật để dùng.");
            return;
        }
        int actor = c.game.active;
        if (actor < 0 || actor >= c.game.unitCount)
            return;
        Battle.Unit u = c.game.units[actor];
        int id = slot==3?u.auxiliary:u.kit[slot];
        if (!validItem(id)) {
            c.message(id == Battle.EMPTY_ITEM ? "Ô đạo cụ trống." : "Đạo cụ đang đồng bộ, chờ một chút.");
            return;
        }
        if(AngelRules.stock(id)&&u.angelCounts[AngelRules.index(id)]<1){c.angels.missing();return;}
        if ((u.itemUsed & (1 << slot)) != 0) {
            c.message("Đạo cụ này đã dùng trong trận");
            return;
        }
        if (u.energy < Battle.ITEM_COST[id]) {
            c.message("Không đủ thể lực để sử dụng");
            return;
        }
        String reason=BattleProps.blocked(c.game,actor,id);
        if(reason!=null){c.message(reason);return;}
        if (c.onlineBattle())
            c.net.command(8, slot);
        else {
            boolean angel=AngelRules.stock(id);int index=AngelRules.index(id);
            if(angel&&(!c.game.input()||c.game.charging)){c.message("Chờ đến lúc có thể dùng đạo cụ.");return;}
            if(c.quests.lab.active)c.quests.lab.beforeItem(id);
            if(!c.game.item(slot)){c.message("Đạo cụ chưa thể sử dụng lúc này");}
            else if(AngelRules.is(id))c.message("Chỉnh góc, giữ và thả phím bắn để ném Thiên sứ.");
        }
    }

    Image frost, ice, freezeImpact, hiding;

    Image effect(String name) {
        return c.combatRoomArt("kit-" + name);
    }

    Image ice() {
        if (ice == null)
            ice = effect("ice-projectile");
        return ice;
    }

    void frost(int x, int y) {
        if (frost == null)
            frost = effect("frost");
        c.part(frost, c.frame / 6 % 4 * 64, 0, 64, 64, x - 32, y - 56, false);
    }

    void impact(int age, int x, int y) {
        if (freezeImpact == null)
            freezeImpact = effect("freeze-impact");
        c.part(freezeImpact, Math.min(4, age / 5) * 64, 0, 64, 64, x - 32, y - 48, false);
    }

    void hud() {
        int actor = c.playerActor();
        if (actor < 0 || actor >= c.game.unitCount)
            return;
        Battle.Unit u = c.game.units[actor];
        for (int k = 0; c.battleControlsVisible() && k < 3; k++) {
            int x = 184 + k * 29, y = 170, id = u.kit[k];
            c.img(c.hudPropSlot, x, y);
            if ((u.itemUsed & (1 << k)) == 0) {
                if (validItem(id))
                    c.img(u.energy < Battle.ITEM_COST[id] || BattleProps.blocked(c.game,actor,id)!=null ? grayIcon(id) : icon(id), x, y);
                if(c.presentation.showKeyHints)c.text(c.keyBindings.name(k == 0 ? 'z' : k == 1 ? 'x' : 'c'), x, y - 2);
            }
        }
        int active = c.game.active;
        if (active >= 0 && active < c.game.unitCount && c.game.units[active].frozen == 2)
            c.pcCenter("Đóng băng", 160, 80);
    }

    boolean hidden(int index) {
        Battle.Unit u = c.game.units[index], self = c.game.units[c.playerActor()];
        return u.invisible > 0 && index != c.playerActor() && (!c.game.teams || u.team != self.team);
    }

    void preview() {
    } // Dẫn đường bends real projectiles near a target; it is not an aiming preview.
}
