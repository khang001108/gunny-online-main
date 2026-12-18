import javax.microedition.lcdui.*;

/**
 * Shared room browser. Online actions use TCP; local actions are delegated to
 * OfflineLobby.
 */
final class OnlineRooms implements CommandListener {
    final OnlineClient net;
    final PhoneCanvas c;
    boolean toolbarTouch;
    int toolbarHover=-1;
    final Image[] toolIcons = new Image[10];
    final Image[] cardMaps = new Image[7];
    Image challengeCard;
    Image toolbar;
    Image background, card, filterArt, searchArt, lock, font;
    List channelList;
    final Command chooseChannel = new Command("Chọn", Command.OK, 1);
    static final int PAGE_SIZE = 6;
    int pageSize(){return c.wideLayout==null?PAGE_SIZE:4;}
    static int browserCardX(int slot){return 12+slot%2*150;}
    static int browserCardY(int slot){return 33+slot/2*42;}
    static final int[] WIDE_TOOL_X=PetToolbar.BROWSER_X;
    static final int[] WIDE_MENU_X={7,80,126,187,247}, WIDE_MENU_W={40,40,57,56,61};
    final Image[] wideMenuArt=new Image[5];
    Image wideToolbar; final Image[] wideToolIcons=new Image[10];
    int page, filter, teamMode;
    String roomCode = "";
    final int[] visible = new int[32];
    int matches;
    final Command enter = new Command("Vào phòng", Command.OK, 1), back = new Command("Trở về", Command.BACK, 2);
    // Existing selection 0=create, 1=join, 2..33=room; browser controls start at
    // 34.
    static final int[] TOOL_IDS=PetToolbar.IDS,TOOL_X=PetToolbar.BROWSER_X;
    static final int FILTER = 34, PREV = 35, NEXT = 36, TEAM = 37, SOLO = 38, REFRESH = 39, CHANNEL = 40;

    // The browser consumes local room metadata without touching server state.
    boolean local() {
        return c.offlineLobby.browser();
    }

    int roomCount() {
        return local() ? c.offlineLobby.listCount() : net.roomCount;
    }

    int roomId(int i) {
        return local() ? c.offlineLobby.listId(i) : net.roomIds[i];
    }

    int players(int i) {
        return local() ? c.offlineLobby.listPlayers(i) : net.roomPlayers[i];
    }

    int seats(int i) {
        return local() ? c.offlineLobby.listSeats(i) : net.roomSeats[i];
    }

    int phase(int i) {
        return local() ? 0 : net.roomPhases[i];
    }

    boolean locked(int i) {
        return !local() && net.roomLocked[i];
    }

    boolean tribal(int i) {
        return local() ? c.offlineLobby.listTribal(i) : net.roomTribal[i];
    }

    String presence() {
        return local() ? "Offline: " + BotRoster.COUNT : "Online: " + (net.presenceCap ? "" + net.onlineCount : "—");
    }

    int kind(int i) {
        return local() ? c.offlineLobby.listKind(i) : net.roomKinds[i];
    }

    boolean full(int i) {
        return players(i) >= seats(i);
    }

    int mapId(int i) {
        return local() ? c.offlineLobby.listMap(i) : net.roomMaps[i];
    }

    // Only six extended thumbnails are cached, one per visible card.
    final Image[] extendedMaps = new Image[PAGE_SIZE];
    final int[] extendedIds = new int[PAGE_SIZE];

    Image map(int i, int slot) {
        int id = mapId(i);
        if (id >= 6 && MapCatalog.pvp(id)) {
            if (extendedMaps[slot] == null || extendedIds[slot] != id) {
                Image art = c.combatRoomArt("room-map" + id);
                extendedMaps[slot] = art == null ? null : NativeUi.fit(art, 83*c.s, 30*c.s, 0);
                extendedIds[slot] = id;
            }
            return extendedMaps[slot];
        }
        extendedMaps[slot] = null;
        int index = id >= 0 && id < 6 ? id + 1 : 0;
        if (cardMaps[index] == null)
            cardMaps[index] = c.combatRoomArt("roomlist-map" + index);
        return cardMaps[index];
    }

    void drawExtendedMapName(int id, int x, int y) {
        if (id < 6 || !MapCatalog.pvp(id)) return;
        String name = MapCatalog.NAMES[id];
        int split = name.lastIndexOf(' ');
        if (c.pcWidth(name) <= 45 || split < 0) {
            c.pcCenter(c.pcShort(name, 45), x+121, y+18);
        } else {
            // Split at a space as close to the middle as possible.
            int best = split, distance = name.length();
            for (int j=1;j<name.length()-1;j++) if (name.charAt(j)==' ') {
                int d=Math.abs(j*2-name.length());
                if(d<distance){best=j;distance=d;}
            }
            c.pcCenter(c.pcShort(name.substring(0,best),45),x+121,y+12);
            c.pcCenter(c.pcShort(name.substring(best+1),45),x+121,y+22);
        }
    }

    void list() {
        matches = 0;
        for (int i = 0; i < roomCount(); i++)
            if (filter == 0 || filter == 1 && kind(i) != 2 || filter == 2 && kind(i) == 2)
                visible[matches++] = i;
        page = Math.max(0, Math.min(page, Math.max(0, (matches - 1) / pageSize())));
    }

    OnlineRooms(OnlineClient owner) {
        net = owner;
        c = owner.c;
    }

    void load() {
        if (background != null)
            return;
        loadToolbar();
        background = c.combatRoomArt("roomlist-background");
        card = c.combatRoomArt("roomlist-card-free");
        challengeCard = c.combatRoomArt("roomlist-card-challenge");
        filterArt = c.combatRoomArt("roomlist-filter");
        searchArt = c.combatRoomArt("roomlist-search");
        lock = c.combatRoomArt("roomlist-lock");
        font = c.army.image(ArmyFont.SMALL, ArmyFont.WHITE);
    }

    void releaseArt() {
        toolbarTouch = false;
        wideToolbar=null;for(int i=0;i<wideToolIcons.length;i++)wideToolIcons[i]=null;for(int i=0;i<wideMenuArt.length;i++)wideMenuArt[i]=null;
        for (int i = 0; i < 10; i++)
            toolIcons[i] = null;
        toolbar = background = card = challengeCard = filterArt = searchArt = lock = font = null;
        for (int i=0;i<extendedMaps.length;i++) extendedMaps[i]=null;
        for (int i = 0; i < 7; i++)
            cardMaps[i] = null;
    }

    void glow(int id, int x, int y, int w, int h) {
        if (net.selection == id)
            c.drawSelectionGlow(x, y, w, h);
    }

    void text(String value, int x, int y) {
        c.pcText(value, x, y);
    }

    void drawToolbar(int selected) {
        if(toolbarTouch)selected=toolbarHover;
        loadToolbar();
        c.img(toolbar, 0, 195);
        for (int i = 0; i < TOOL_IDS.length; i++) {
            if (TOOL_IDS[i] == QuestScreen.TOOL) {
                c.quests.drawTool(TOOL_X[i], 237, selected == TOOL_IDS[i]);
                continue;
            }
            int id=TOOL_IDS[i],state=selected==id?1:0;
            Image icon=id==PetToolbar.TOOL?c.home.petIcon(state,false):toolIcons[PetToolbar.art(id)*2+state];
            if(icon!=null)c.img(icon,TOOL_X[i]-icon.getWidth()/(2*c.s),237-icon.getHeight()/c.s-(id==PetToolbar.TOOL&&state==1?2:0));
        }
    }

    void loadToolbar() {
        if (toolbar != null)
            return;
        toolbar = c.combatRoomArt("room-toolbar");
        for (int i = 0; i < toolIcons.length; i++)
            toolIcons[i] = c.combatRoomArt("room-tool" + (i / 2) + "-" + (i % 2));
    }

    void drawToolTip(int selected) {
        if(toolbarTouch)selected=toolbarHover;
        for (int i = 0; i < TOOL_IDS.length; i++)
            if (selected == TOOL_IDS[i])
                c.drawTooltip(PetToolbar.title(TOOL_IDS[i],false),Battle.clamp(TOOL_X[i],40,280),168);
    }

    void draw() {
        load();
        list();
        c.all();
        if(c.wideLayout!=null){draw360();return;}
        c.img(background, 0, 0);
        c.part(background, 0, 205, 320, 35, 0, 165, false);
        c.part(background, 0, 140, 320, 45, 0, 195, false);
        drawToolbar(net.selection);
        c.img(filterArt, 43, 14);
        c.img(filterArt, 94, 14);
        c.rect(44, 15, 104, 12, 0x68431f);
        c.pcCenter(presence(), 96, 16);
        if (false) {
            c.img(filterArt, 94, 14);
            c.pcCenter(filter == 1 ? "Tự do" : "Khiêu chiến", 119, 16);
        }
        if (roomCode.length() > 0) {
            c.img(searchArt, 151, 15);
            text(roomCode, 163, 17);
        }
        glow(1, 151, 15, 78, 14);
        glow(REFRESH, 270, 15, 42, 13);
        for (int slot = 0; slot < pageSize() && page * pageSize() + slot < matches; slot++) {
            int i = visible[page * pageSize() + slot], x = 12 + slot % 2 * 150, y = 43 + slot / 2 * 40;
            c.img(map(i, slot), x + 60, y + 5);
            c.img(kind(i) == 2 ? challengeCard : card, x, y);
            drawExtendedMapName(mapId(i), x, y);
            text(players(i) + "/" + seats(i), x + 69, y + 7);
            text("Số phòng: " + roomId(i), x + 5, y + 25);
            if (locked(i))
                c.img(lock, x + 56, y + 8);
            glow(i + 2, x, y, 146, 38);
        }
        if (matches == 0) {
            c.pcCenter(filter == 0 ? "Chưa có phòng online" : "Không có phòng phù hợp", 160, 84);
            c.pcCenter("Chọn Tạo phòng để mời bạn bè", 160, 102);
        }
        // Keep status and page labels out of the third row of cards.
        if (!local() && !net.status.equals("Có " + net.roomCount + " phòng") && !net.status.equals("Đã đăng nhập")
                && !net.status.equals("Đăng ký thành công"))
            c.pcCenter(c.pcShort(net.status, 286), 160, 33);
        else if (matches > pageSize())
            c.pcCenter("Trang " + (page + 1) + "/" + Math.max(1, (matches + pageSize() - 1) / pageSize()), 160, 33);
        glow(PREV, 6, 177, 46, 12);
        glow(NEXT, 56, 177, 47, 12);
        glow(TEAM, 105, 169, 61, 27);
        glow(SOLO, 175, 169, 61, 27);
        glow(0, 245, 169, 66, 27);
        drawToolTip(net.selection);
    }

    // New 640x360 browser. The original six-card renderer remains untouched for E72/E6.
    void browserControl360(int ox,int oy,int ow,int oh,int x,int y,int w,int h){
        if(!c.popup.opened&&!c.typing.active()&&!net.create.opened&&!net.social.opened&&!net.chat.opened&&!c.offlineLobby.chat&&!c.offlineLobby.friendsOverlay&&!c.presentation.settings&&!c.quests.opened)
            c.wideLayout.control(ox,oy,ow,oh,x,y,w,h);
    }
    // Crop the original 320x240 artwork at native scale; do not paint over
    // its textured list or wooden menu with a flat rectangle. The dock starts
    // at 148 in both browsers, and each menu has its own original skin.
    void browserBase360(Image bg,boolean dungeon){
        if(bg!=null){
            if(dungeon){
                // Preserve the ornate title and the original dark search band.
                c.part(bg,0,0,320,49,0,0,false);
                c.part(bg,7,153,306,14,7,35,false);
                c.part(bg,8,23,42,15,8,23,false);
                // Original stone-row list, not the generic PvP list texture.
                c.part(bg,0,35,320,71,0,49,false);
                // Keep the stone outer rim at both sides; paint only the inside of the menu.
                c.part(bg,0,106,320,28,0,120,false);
                c.part(bg,6,153,308,14,6,120,false);
                c.part(bg,6,153,308,14,6,134,false);
            }else{
                c.part(bg,0,0,320,120,0,0,false);
                c.part(bg,0,201,320,4,0,116,false);
                // First cover every row including both original side rims, then tile wood only inside.
                c.part(bg,0,140,320,28,0,120,false);
                for(int x=6;x<314;x+=8)c.part(bg,167,208,Math.min(8,314-x),28,x,120,false);
            }
            // Base behind the dock (the dock may contain transparent pixels).
            c.part(bg,0,140,320,32,0,148,false);
        }else{
            // Only a missing resource uses a plain fallback, never a loaded skin.
            c.rect(0,0,320,180,0x694b30);
        }
        // Empty space must not fall through to a legacy invisible card or button.
        browserControl360(0,0,1,1,0,0,320,180);
    }
    void browserToolbar360(int selected){
        if(toolbarTouch)selected=toolbarHover;
        loadToolbar();
        if(wideToolbar==null&&toolbar!=null)wideToolbar=NativeUi.fit(toolbar,320*c.s,32*c.s,4*c.s);
        c.img(wideToolbar,0,148);
        for(int i=0;i<TOOL_IDS.length;i++){
            if(TOOL_IDS[i]==QuestScreen.TOOL)c.quests.drawTool(WIDE_TOOL_X[i],179,selected==TOOL_IDS[i]);
            else if(TOOL_IDS[i]==PetToolbar.TOOL){
                Image icon=c.home.petIcon(selected==TOOL_IDS[i]?1:0,true);
                if(icon!=null)c.img(icon,WIDE_TOOL_X[i]-icon.getWidth()/(2*c.s),178-icon.getHeight()/c.s-(selected==TOOL_IDS[i]?2:0));
            }else{
                int j=PetToolbar.art(TOOL_IDS[i])*2+(selected==TOOL_IDS[i]?1:0);
                Image src=toolIcons[j];
                if(wideToolIcons[j]==null&&src!=null){int w=src.getWidth(),h=src.getHeight(),limit=28*c.s;wideToolIcons[j]=NativeUi.fit(src,Math.max(1,w*limit/Math.max(w,h)),Math.max(1,h*limit/Math.max(w,h)),0);}
                Image im=wideToolIcons[j];if(im!=null)c.img(im,WIDE_TOOL_X[i]-im.getWidth()/(2*c.s),178-im.getHeight()/c.s);
            }
        }
        for(int i=0;i<TOOL_IDS.length;i++){int x=PetToolbar.cellLeft(i,false),w=PetToolbar.cellWidth(i,false);browserControl360(x,195,w,45,x,148,w,32);}
    }
    void browserPage360(int page,int count,int size,int y){
        net.waiting.teamText("Trang",64,y,30);
        net.waiting.teamText((page+1)+"/"+Math.max(1,(count+size-1)/size),64,y+10,30);
    }
    void draw360(){
        boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{
            browserBase360(background,false);
            c.img(filterArt,43,14);c.img(filterArt,94,14);c.rect(44,15,104,12,0x68431f);c.pcCenter(presence(),96,16);
            if(roomCode.length()>0){c.img(searchArt,151,15);text(roomCode,163,17);}
            glow(1,151,15,78,14);glow(REFRESH,270,15,42,13);
            browserControl360(151,15,78,14,151,15,78,14);
            browserControl360(232,15,34,14,232,15,34,14);
            browserControl360(270,15,42,14,270,15,42,14);
            browserPage360(page,matches,pageSize(),124);
            if(matches==0&&!local()&&!net.status.equals("Có "+net.roomCount+" phòng")&&!net.status.equals("Đã đăng nhập")&&!net.status.equals("Đăng ký thành công"))
                net.waiting.teamText(net.status,160,99,270);
            for(int slot=0;slot<pageSize()&&page*pageSize()+slot<matches;slot++){
                int i=visible[page*pageSize()+slot],x=browserCardX(slot),y=browserCardY(slot);
                c.img(map(i,slot),x+60,y+5);c.img(kind(i)==2?challengeCard:card,x,y);
                drawExtendedMapName(mapId(i),x,y);text(players(i)+"/"+seats(i),x+69,y+7);text("Số phòng: "+roomId(i),x+5,y+25);
                if(locked(i))c.img(lock,x+56,y+8);glow(i+2,x,y,146,38);
                browserControl360(12+slot%2*150,43+slot/2*40,146,38,x,y,146,38);
            }
            if(matches==0){c.pcCenter(local()?"Chưa có phòng Offline":"Chưa có phòng online",160,62);c.pcCenter("Chọn Tạo phòng để bắt đầu",160,80);}
            // Original button artwork, resized slightly to reserve a central page counter.
            int[] ids={PREV,NEXT,TEAM,SOLO,0}, sx={6,55,105,175,246}, sy={217,217,209,209,209}, sw={48,48,61,61,66};
            int[] ox={6,56,105,175,246}, oy={177,177,169,169,169}, ow={46,43,61,61,66};
            for(int i=0;i<5;i++){
                int x=WIDE_MENU_X[i],w=WIDE_MENU_W[i],y=i<2?129:121,h=i<2?12:26;
                if(wideMenuArt[i]==null){Image src=Image.createImage(background,sx[i]*c.s,sy[i]*c.s,sw[i]*c.s,h*c.s,0);wideMenuArt[i]=NativeUi.fit(src,w*c.s,h*c.s,2*c.s);}
                c.img(wideMenuArt[i],x,y);glow(ids[i],x,y,w,h);
                browserControl360(ox[i],oy[i],ow[i],h,x,i<2?125:y,w,i<2?20:h);
            }
            browserToolbar360(net.selection);
            for(int i=0;i<TOOL_IDS.length;i++)if((toolbarTouch?toolbarHover:net.selection)==TOOL_IDS[i])c.drawTooltip(PetToolbar.title(TOOL_IDS[i],false),Battle.clamp(WIDE_TOOL_X[i],45,275),134);
        }finally{c.wideLayout.direct=old;}
    }
    void channels() {
        channelList = new List("Máy chủ", List.IMPLICIT);
        channelList.append("1", null);
        channelList.addCommand(chooseChannel);
        channelList.addCommand(back);
        channelList.setCommandListener(this);
        Display.getDisplay(c.app).setCurrent(channelList);
    }

    void refresh() {
        if (local()) {
            c.offlineLobby.refresh();
            return;
        }
        if (net.busy || net.pending.length() > 0)
            return;
        net.request("rooms");
    }

    void code() {
        if (local()) {
            c.offlineLobby.code();
            return;
        }
        if (net.pending.length() > 0 || net.operation.startsWith("create") || net.operation.equals("join"))
            return;
        final boolean expedition = expeditionList();
        int y = expedition ? 33 : 14;
        c.typing.field("Nhập số phòng", expedition ? c.dungeon.roomCode : roomCode, 6, true, false,
                expedition ? 14 : 152, y, expedition ? 89 : 76, new InlineText.Done() {
                    public void accept(String value) {
                        if (expedition)
                            c.dungeon.roomCode = value;
                        else {
                            roomCode = value;
                            joinCode();
                        }
                    }
                });
    }

    public void commandAction(Command command, Displayable screen) {
        if (screen == channelList) {
            Display.getDisplay(c.app).setCurrent(c);
            channelList = null;
        }
    }

    void joinCode() {
        try {
            int id = Integer.parseInt(roomCode);
            if (id <= 0)
                throw new NumberFormatException();
            join(id);
        } catch (NumberFormatException e) {
            c.message("Nhập mã phòng hợp lệ.");
            net.status = "Nhập mã phòng hợp lệ.";
        }
    }

    void join(int id) {
        if (local()) {
            c.offlineLobby.joinCode(id);
            return;
        }
        if (c.requireWeapon())
            return;
        if (net.pending.length() > 0 || net.operation.equals("join") || net.operation.startsWith("create"))
            return;
        net.joinId = id;
        net.joinTeam = net.modernRooms ? 2 : 1;
        for (int i = 0; i < net.roomCount; i++)
            if (net.roomIds[i] == id && (net.roomCapacities[i] > 2 || net.asyncTurns)) {
                net.joinForm();
                return;
            }
        net.request("join");
    }

    void activateTool(int selected) {
        if(selected==PetToolbar.TOOL){PetToolbar.open(c);return;}
        if (selected == QuestScreen.TOOL) {
            c.quests.openBoard();
            return;
        }
        if (local()) {
            c.offlineLobby.tool(selected);
            return;
        }
        if (selected == 41)
            c.openShop();
        else if (selected == 42)
            c.openBag();
        else if (selected == 45)
            net.social.open(false);
        else if (selected == 46)
            c.presentation.settings = true;
        else if (selected == 47)
            net.returnHome();
    }

    void activate() {
        int selected = net.selection;
        if (local()) {
            c.offlineLobby.activateList(selected);
            return;
        }
        if (selected >= 41) {
            activateTool(selected);
            return;
        }
        if (selected == 0) {
            net.create.team = false;
            net.create.open();
            return;
        }
        if (selected == 1) {
            code();
            return;
        }
        if (selected >= 2 && selected < 34) {
            int i = selected - 2;
            if (i < net.roomCount) {
                if (net.roomPhases[i] != 0 || full(i)) {
                    net.status = "Phòng đã bắt đầu hoặc đủ người.";
                    return;
                }
                join(net.roomIds[i]);
            }
            return;
        }
        if (selected == CHANNEL) {
            channels();
            return;
        }
        if (selected == FILTER) {
            filter = (filter + 1) % 3;
            page = 0;
        } else if (selected == PREV)
            page = Math.max(0, page - 1);
        else if (selected == NEXT) {
            list();
            page = Math.min(Math.max(0, (matches - 1) / pageSize()), page + 1);
        } else if (selected == TEAM) {
            teamMode = 1;
            net.quick(2);
        } else if (selected == SOLO) {
            teamMode = 0;
            net.quick(1);
        } else if (selected == REFRESH)
            refresh();
    }

    int focusX(int id) {
        if(c.wideLayout!=null){
            for(int i=0;i<TOOL_IDS.length;i++)if(id==TOOL_IDS[i])return WIDE_TOOL_X[i];
            int[] ids={PREV,NEXT,TEAM,SOLO,0};for(int i=0;i<ids.length;i++)if(id==ids[i])return WIDE_MENU_X[i]+WIDE_MENU_W[i]/2;
        }
        if (id >= 2 && id < 34) {
            for (int i = 0; i < pageSize() && page * pageSize() + i < matches; i++)
                if (visible[page * pageSize() + i] + 2 == id)
                    return 85 + i % 2 * 150;
        }
        if (id == CHANNEL)
            return 67;
        if (id == FILTER)
            return 121;
        if (id == 1)
            return 190;
        if (id == REFRESH)
            return 291;
        if (id == PREV)
            return 29;
        if (id == NEXT)
            return 79;
        if (id == TEAM)
            return 135;
        if (id == SOLO)
            return 205;
        if (id == 0)
            return 278;
        for (int i = 0; i < TOOL_IDS.length; i++)
            if (TOOL_IDS[i] == id)
                return TOOL_X[i];
        return 160;
    }

    int focusY(int id) {
        if (id >= 2 && id < 34) {
            for (int i = 0; i < pageSize() && page * pageSize() + i < matches; i++)
                if (visible[page * pageSize() + i] + 2 == id)
                    return c.wideLayout==null?62+i/2*40:browserCardY(i)+19;
        }
        if (id == CHANNEL || id == FILTER || id == 1 || id == REFRESH)
            return 21;
        return c.wideLayout==null?(id>=41?218:182):(id>=41?164:134);
    }

    void key(int key, int dir, boolean ok) {
        if (key == 'r' || key == 'R') {
            refresh();
            return;
        }
        if (dir != 0) {
            list();
            int[] order = new int[24];
            int n = 0;
            order[n++] = 1;
            order[n++] = REFRESH;
            for (int slot = 0; slot < pageSize() && page * pageSize() + slot < matches; slot++)
                order[n++] = visible[page * pageSize() + slot] + 2;
            order[n++] = PREV;
            order[n++] = NEXT;
            order[n++] = TEAM;
            order[n++] = SOLO;
            order[n++] = 0;
            for (int i = 0; i < TOOL_IDS.length; i++)
                order[n++] = TOOL_IDS[i];
            int x = focusX(net.selection), y = focusY(net.selection), best = -1, score = Integer.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                if (order[i] == net.selection)
                    continue;
                int dx = focusX(order[i]) - x, dy = focusY(order[i]) - y,
                        along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                        cross = dir == 1 || dir == 2 ? Math.abs(dy) : Math.abs(dx);
                if (along <= 0)
                    continue;
                // Vertical movement must visit the next visible row before
                // considering horizontal alignment (otherwise the dock wins).
                int cost = dir == 4 || dir == 8 ? along * 1000 + cross : along + cross * 3;
                if (cost < score) {
                    score = cost;
                    best = order[i];
                }
            }
            if (best >= 0)
                net.selection = best;
        } else if (ok || key == -6)
            activate();
    }

    int toolHit(int x, int y) {
        if (y < 195 || y >= 240)
            return -1;
        return PetToolbar.hit(x,false);
    }

    private boolean expeditionList() {
        return local() ? c.offlineLobby.tab == 2 : net.dungeonBrowser && net.roomId == 0;
    }

    boolean pressToolbar(int x, int y) {
        int hit = toolHit(x, y);
        if (hit < 0)
            return false;
        toolbarTouch = true; toolbarHover=hit;
        if (expeditionList())
            c.dungeon.focus = hit;
        else
            net.selection = hit;
        return true;
    }

    void cancelToolbarHover(){toolbarHover=-1;}
    void drag(int x, int y) {
        if (toolbarTouch && !pressToolbar(x,y)) cancelToolbarHover();
    }

    void release(int x, int y) {
        int hit=toolHit(x,y);
        boolean activate=toolbarTouch&&hit>=0&&hit==toolbarHover;
        toolbarTouch=false; toolbarHover=-1;
        if(activate)activateTool(hit);
    }

    void pointer(int x, int y) {
        if (y >= 14 && y < 30) {
            if (x >= 151 && x < 229)
                net.selection = 1;
            else if (x >= 232 && x < 266) {
                if (roomCode.length() == 0)
                    code();
                else
                    joinCode();
                return;
            } else if (x >= 270 && x < 312)
                net.selection = REFRESH;
            else
                return;
            activate();
            return;
        }
        list();
        for (int slot = 0; slot < pageSize() && page * pageSize() + slot < matches; slot++) {
            int rx = 12 + slot % 2 * 150, ry = 43 + slot / 2 * 40;
            if (x >= rx && x < rx + 146 && y >= ry && y < ry + 38) {
                net.selection = visible[page * pageSize() + slot] + 2;
                activate();
                return;
            }
        }
        if (y >= 195) {
            pressToolbar(x, y);
            return;
        }
        if (y >= 167 && y < 195) {
            if (x < 53)
                net.selection = PREV;
            else if (x < 99)
                net.selection = NEXT;
            else if (x < 169)
                net.selection = TEAM;
            else if (x < 239)
                net.selection = SOLO;
            else
                net.selection = 0;
            activate();
        }
    }
}
