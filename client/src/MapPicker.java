import javax.microedition.lcdui.*;

/** Draft selection is local; only Confirm changes the authoritative room. */
final class MapPicker {
    final PhoneCanvas c;
    boolean online, practicePicker;
    int practiceReturnMode;
    int choice, seconds = 12, focus, stage;
    static final int CONFIRM_X = 233, CONFIRM_Y = 207, CONFIRM_W = 56, CONFIRM_H = 22;
    private static final int DIFFICULTY_X = 213, DIFFICULTY_Y = 47, DIFFICULTY_W = 46, DIFFICULTY_H = 17;

    private static int difficultyX(int i) {
        return DIFFICULTY_X + (i % 2) * 50;
    }

    private static int difficultyY(int i) {
        return DIFFICULTY_Y + (i / 2) * 18;
    }

    int hitDifficulty(int x, int y) {
        for (int i = 0; i < 4; i++)
            if (x >= difficultyX(i) && x < difficultyX(i) + DIFFICULTY_W && y >= difficultyY(i)
                    && y < difficultyY(i) + DIFFICULTY_H)
                return i;
        return -1;
    }

    Image frame, blueButton, navPrevious, navNext; // blueButton retained for older OnlineClient cleanup
    final Image[] banners = new Image[MapCatalog.PVP_COUNT + 1];
    int page;
    static final int PAGE_SIZE = 8, TIME_FOCUS = MapCatalog.PVP_COUNT + 1, CONFIRM_FOCUS = TIME_FOCUS + 3;
    Image dungeonCover, tribalCover, compactFont;
    private static final String DUNGEON_DESCRIPTION = "Dũng sĩ tứ phương bước vào rừng yên ắng, cứ như không có chuyện gì xảy ra. "
            + "Họ đâu ngờ trong cánh rừng sâu thẳm kia có cặp mắt đang quan sát họ.";
    static final int[] TIMES = { 8, 12, 15 };
    static final String[] DESCRIPTION = { "Đu quay lấp lánh giữa những mái nhà rực nắng.",
            "Rễ cây đan xen giữa khu rừng xanh.",
            "Lớp học phép thuật với nhiều vật cản.",
            "Những ngôi nhà nhỏ giữa các đảo nổi.",
            "Cầu gỗ uốn cong dưới mái phố yên bình.",
            "Con tàu đắm dưới làn nước xanh.",
            "",
            "",
            "",
            "",
            "",
            "",
            "Đường băng lạnh lẽo giữa màn đêm.",
            "Đền thần ẩn mình trên đỉnh Olympus.",
            "Bí ẩn sau những mái vòm phương Đông.",
            "Cuộc hẹn dưới ánh trăng thanh vắng.",
            "Ánh đèn vàng soi lối phố đêm.",
            "Thị trấn tĩnh lặng trong màn sương.",
            "Bí ngô và bóng ma đón đêm hội.",
            "Lễ đường lung linh chờ đôi uyên ương.",
            "Hang động cổ xưa đầy bí ẩn.",
            "Sào huyệt của những tay cướp biển.",
            "Tường thành xưa chứng kiến bao trận đấu.",
            "Tàn tích cổ giữa miền đất hoang.",
            "Thành quỷ chìm trong bóng tối.",
            "Cầu bắc ngang dòng vận hà.",
            "Nhịp cầu nối những vì sao xa.",
            "Tiên cảnh giữa tầng mây trắng.",
            "Một góc phố nhỏ giữa sương đêm.",
            "Cối xay quay trong gió đồng quê.",
            "Khu vườn nhỏ ngập tràn yêu thương.",
            "Muôn sắc hoa khoe mình dưới nắng.",
            "Miền đất của những linh thú đáng yêu.",
            "Góc chợ nhộn nhịp giữa phố Sài Gòn.",
            "Mặt hồ yên ả bên tháp cổ.",
            "Phiêu lưu giữa những vì sao.",
            "Cầu gặp gỡ đôi tình nhân trên trời.",
            "Hang đá sâu lưu dấu ngàn năm.",
            "Hẻm núi hiểm trở của các đại hiệp.",
            "Boong tàu giữa biển khơi.",
            "Công trường với những khối thép vững chắc.",
            "Xương rồng vươn mình giữa miền cát.",
            "Bờ biển ngập nắng và sóng trắng.",
            "Đoàn tàu lăn bánh qua miền đất lạ.",
            "Đền cổ ẩn chứa bí mật thời gian." };
    boolean infoOpen;

    String description() {
        return choice == 0 ? "Chọn ngẫu nhiên trong " + MapCatalog.PVP_COUNT + " bản đồ."
                : DESCRIPTION[MapCatalog.fromChoice(choice)];
    }

    MapPicker(PhoneCanvas canvas) {
        c = canvas;
    }

    void open(boolean network) {
        practicePicker = false;
        infoOpen = false;
        online = network;
        choice = network ? MapCatalog.choice(c.net.roomChoice) : c.randomMap ? 0 : MapCatalog.choice(c.pvpMap());
        seconds = network ? c.net.roomSeconds : c.turnSeconds;
        if (seconds != 8 && seconds != 12 && seconds != 15)
            seconds = 12;
        stage = 0;
        focus = choice;
        showPage(choice / PAGE_SIZE);
        c.mode = 17;
    }

    void openPractice() {
        online = false;
        practicePicker = true;
        infoOpen = false;
        choice = MapCatalog.choice(c.quests.lab.map);
        seconds = c.quests.lab.seconds;
        stage = 0;
        focus = choice;
        showPage(choice / PAGE_SIZE);
        practiceReturnMode = c.mode;
        c.quests.opened = false;
        c.mode = 17;
    }

    private void returnPractice() {
        practicePicker = false;
        infoOpen = false;
        frame = blueButton = navPrevious = navNext = map360Frame = map360Paper = null;map360Art=null;
        c.mode = practiceReturnMode;
        c.quests.opened = true;
        c.quests.view = 3;
        c.roomSelection = 29;
    }

    boolean randomPreviewNative;

    Image banner(int index) {
        if (index < 0 || index >= banners.length)
            return null;
        if (banners[index] == null) {
            if (index == 0) {
                Image source = c.combatRoomArt("map-room-random-preview");
                if (source == null)
                    source = c.combatRoomArt("room-map-random");
                randomPreviewNative = source != null;
                if (source == null)
                    source = c.combatRoomArt("map-banner-0");
                if (source != null)
                    banners[index] = source.getWidth() == 88 * c.s && source.getHeight() == 32 * c.s ? source
                            : NativeUi.fit(source, 88 * c.s, 32 * c.s, 0);
            } else
                banners[index] = c.combatRoomArt("map-banner-" + (MapCatalog.fromChoice(index) + 1));
        }
        return banners[index];
    }

    String name() {
        return choice == 0 ? "Ngẫu nhiên" : PhoneCanvas.MAPS[MapCatalog.fromChoice(choice)];
    }

    void showPage(int next) {
        page = Math.max(0, Math.min((banners.length - 1) / PAGE_SIZE, next));
        for (int i = 0; i < banners.length; i++)
            if (i / PAGE_SIZE != page && i != choice)
                banners[i] = null;
    }

    void drawFrame(String title) {
        c.all();
        if (frame == null)
            frame = c.combatRoomArt("map-picker-frame");
        c.img(frame, 0, 0);
        c.pcText(title, 8, 8);
    }

    WideModalArt map360Art;Image map360Frame,map360Paper;
    WideModalArt mapArt360(){if(map360Art==null)map360Art=new WideModalArt(c);return map360Art;}
    void cleanFrame360(String title){WideModalArt a=mapArt360();if(map360Frame==null)map360Frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),316,176,c.s);
        if(map360Paper==null)map360Paper=NativeUi.fit(c.combatRoomArt("settingspc-paper"),198*c.s,143*c.s,3*c.s);
        c.all();c.img(map360Frame,2,2);c.pcText(title,11,10);a.img("bag715-close",294,5,20,20);c.img(map360Paper,7,29);
        a.blank();a.map(293,4,22,22,297,0,23,25);
    }
    void drawPvp360(){WideModalArt a=mapArt360();boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{cleanFrame360("Chọn bản đồ");for(int slot=0;slot<PAGE_SIZE;slot++){int i=page*PAGE_SIZE+slot;if(i>=banners.length)break;int x=12+slot%2*95,y=33+slot/2*30;
            a.img(banner(i),x,y,88,27);if(i!=0||!randomPreviewNative)c.pcCenter(c.pcShort(i==0?"Ngẫu nhiên":PhoneCanvas.MAPS[MapCatalog.fromChoice(i)],82),x+44,y+8);
            if(i==choice||i==focus)c.drawSelectionGlow(x-1,y-1,90,29);a.map(x,y,88,27,12+slot%2*95,28+slot/2*42,88,32);}
            if(navPrevious==null)navPrevious=c.combatRoomArt("shop716-previous");if(navNext==null)navNext=c.combatRoomArt("shop716-next");
            a.img(navPrevious,18,155,20,14);a.img(navNext,170,155,20,14);c.pcCenter((page+1)+"/"+((banners.length+PAGE_SIZE-1)/PAGE_SIZE),103,157);
            a.map(18,155,20,14,12,207,40,24);a.map(170,155,20,14,155,207,40,24);
            c.pcCenter("Thời gian",259,31);for(int i=0;i<TIMES.length;i++){int x=210+i*34;c.button(""+TIMES[i],x,45,32,17,seconds==TIMES[i]);a.map(x,45,32,17,213+i*33,52,30,19);}
            a.img(banner(choice),214,72,92,38);c.pcCenter(c.pcShort(name(),99),260,113);c.pcCenter("Trái: thông tin",260,128);a.map(210,69,103,74,210,89,102,116);
            c.button("Chọn",230,151,64,20,focus==CONFIRM_FOCUS);a.map(230,151,64,20,CONFIRM_X,CONFIRM_Y,CONFIRM_W,CONFIRM_H);
            if(infoOpen){c.wideLayout.direct=false;c.tooltip.goods(name(),"Bản đồ",description(),new int[]{12,55,88,32});c.wideLayout.direct=true;}
        }finally{c.wideLayout.direct=old;}}
    void drawDungeon360(int difficulty,boolean confirmFocused){WideModalArt a=mapArt360();boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{cleanFrame360("Chọn ải viễn chinh");for(int i=0;i<2;i++){int x=15+i*94;Image card=c.dungeon.portraitCard(i);
            a.img(card,x,34,82,99);c.pcCenter(i==0?"Huyệt Ma Kiến":"Bộ Lạc Tà Thần",x+41,135);c.pcCenter(i==0?"Lv15+ • Ải 1-2":"Lv30+ • Ải 1-3",x+41,150);
            if(c.dungeon.draftDungeon==i)c.drawSelectionGlow(x-2,32,86,134);a.map(x,32,86,134,16+i*94,29,82,176);}
            c.pcCenter("Mức độ",260,31);for(int i=0;i<4;i++){int x=211+i%2*51,y=44+i/2*20;c.button(c.dungeon.difficultyName(i),x,y,48,18,difficulty==i);a.map(x,y,48,18,difficultyX(i),difficultyY(i),DIFFICULTY_W,DIFFICULTY_H);}
            a.img(c.dungeon.draftDungeon==1?c.tribalArt.smallCover():c.dungeon.smallCover(),214,87,92,45);
            c.pcCenter(c.dungeon.draftDungeon==1?"Lv30+ • 1-3 người":"Lv15+ • 1-3 người",260,135);
            c.button("Chọn",230,151,64,20,confirmFocused);a.map(230,151,64,20,CONFIRM_X,CONFIRM_Y,CONFIRM_W,CONFIRM_H);
        }finally{c.wideLayout.direct=old;}}
    void drawDungeon(int difficulty, boolean confirmFocused) {
        if(c.wideLayout!=null){drawDungeon360(difficulty,confirmFocused);return;}
        drawFrame("Chọn ải viễn chinh");
        for (int i = 0; i < 2; i++) {
            int x = 16 + i * 94;
            if (i == 0 && dungeonCover == null)
                dungeonCover = c.combatRoomArt("dungeon-picker-cover");
            if (i == 1 && tribalCover == null)
                tribalCover = c.combatRoomArt("tribal-picker-cover");
            if (c.dungeon.portraitFrame == null) {
                c.loadout.load();
                c.dungeon.portraitFrame = NativeUi.fit(c.loadout.card, 82 * c.s, 172 * c.s, 5 * c.s);
            }
            c.img(c.dungeon.portraitFrame, x, 31);
            c.img(c.dungeon.portraitCard(i), x + 2, 33);
            c.pcCenter(i == 0 ? "Huyệt Ma" : "Bộ Lạc", x + 41, 143);
            c.pcCenter(i == 0 ? "Kiến" : "Tà Thần", x + 41, 157);
            c.pcCenter(i == 0 ? "Lv15+" : "Lv30+", x + 41, 170);
            c.pcCenter(i == 0 ? "Ải: 1-2" : "Ải: 1-3", x + 41, 182);
            if (c.dungeon.draftDungeon == i)
                c.drawSelectionGlow(x - 2, 29, 86, 176);
        }
        boolean tribal = c.dungeon.draftDungeon == 1;
        c.part(frame, 223, 17, 78, 14, 223, 31, false);
        c.pcCenter("Mức độ", 262, 34);
        // Remove the PvP frame's baked-in 8/12/15-second buttons.
        c.part(frame, 210, 146, 103, 36, 210, 46, false);
        // Original gold-framed button, cached at the current screen scale.
        Image button = c.ui.button(DIFFICULTY_W, DIFFICULTY_H);
        for (int i = 0; i < 4; i++) {
            int x = difficultyX(i), y = difficultyY(i);
            c.img(button, x, y);
            c.pcCenter(c.dungeon.difficultyName(i), x + DIFFICULTY_W / 2, y + (DIFFICULTY_H - 10) / 2);
            if (difficulty == i)
                c.drawSelectionGlowPhase(x, y, DIFFICULTY_W, DIFFICULTY_H, 0);
        }
        c.img(tribal ? c.tribalArt.smallCover() : c.dungeon.smallCover(), 216, 89);
        c.pcText(tribal ? "Bộ Lạc Tà Thần" : "Huyệt Ma Kiến", 211, 130);
        drawDungeonDescription();
        if (confirmFocused)
            c.drawSelectionGlow(CONFIRM_X, CONFIRM_Y, CONFIRM_W, CONFIRM_H);
    }

    private void drawDungeonDescription() {
        String description = c.dungeon.draftDungeon == 1
                ? "Hạ 20 lính bộ lạc, đánh bại anh em Bulan và Sulan hai dạng. Tổ đội 1-3 người."
                : DUNGEON_DESCRIPTION;
        String[] lines = c.quests.wrap(description, 90);
        for (int row = 0; row < lines.length && row < 5; row++)
            c.pcText(c.pcShort(lines[row] + (row == 4 && lines.length > 5 ? "..." : ""), 90), 216, 143 + row * 11);
    }

    void smallText(String text, int center, int y) {
        c.pcCenter(text, center, y);
    }

    boolean hitConfirm(int x, int y) {
        return x >= CONFIRM_X && x < CONFIRM_X + CONFIRM_W && y >= CONFIRM_Y && y < CONFIRM_Y + CONFIRM_H;
    }

    void draw() {
        if (c.wideLayout != null) { drawPvp360(); return; }
        drawFrame("Chọn bản đồ");
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            int i = page * PAGE_SIZE + slot;
            if (i >= banners.length)
                break;
            int x = 12 + slot % 2 * 95, y = 28 + slot / 2 * 42;
            c.img(banner(i), x, y);
            if (i != 0 || !randomPreviewNative)
                c.pcCenter(c.pcShort(i == 0 ? "Ngẫu nhiên" : PhoneCanvas.MAPS[MapCatalog.fromChoice(i)], 83), x + 44,
                        y + 12);
            if (choice == i)
                c.drawSelectionGlow(x - 2, y - 2, 92, 36);
            if (focus == i) {
                c.line(x - 2, y - 2, x + 89, y - 2, 0xffee7b);
                c.line(x - 2, y + 34, x + 89, y + 34, 0xffee7b);
                c.line(x - 2, y - 2, x - 2, y + 34, 0xffee7b);
                c.line(x + 89, y - 2, x + 89, y + 34, 0xffee7b);
            }
        }
        if (navPrevious == null)
            navPrevious = c.combatRoomArt("shop716-previous");
        if (navNext == null)
            navNext = c.combatRoomArt("shop716-next");
        c.img(navPrevious, 22, 211);
        c.img(navNext, 165, 211);
        c.pcCenter((page + 1) + "/" + ((banners.length + PAGE_SIZE - 1) / PAGE_SIZE), 103, 213);
        drawTimeButtons();
        c.img(banner(choice), 216, 89);
        c.pcText(c.pcShort(name(), 87), 216, 130);
        drawDescription(description(), 150, 12, 178);
        c.pcCenter("Trái: thông tin", 260, 188);
        if (focus == CONFIRM_FOCUS)
            c.drawSelectionGlow(CONFIRM_X, CONFIRM_Y, CONFIRM_W, CONFIRM_H);
        if (infoOpen) {
            String terrain = choice == 0 ? "Tùy bản đồ" : MapCatalog.destruction(MapCatalog.fromChoice(choice));
            c.tooltip.goods(name(), "Bản đồ", description() + "\nĐịa hình: " + terrain + "\nKích thước: " + Battle.W
                    + " x " + Battle.H + "\nTrái / phải: đóng", new int[] { 12, 55, 88, 32 });
        }
    }

    // The original frame has a permanent gold highlight on the middle button.
    // Copy the neutral border from the right button, then restore the original
    // middle label and blue face. All coordinates are logical 320x240 pixels.
    private void drawTimeButtons() {
        c.part(frame, 279, 51, 31, 22, 246, 51, false);
        c.part(frame, 250, 56, 23, 12, 250, 56, false);

        for (int i = 0; i < TIMES.length; i++) {
            if (seconds == TIMES[i]) {
                int x = 213 + i * 33;
                c.drawSelectionGlow(x, 52, 31, 21);
                break;
            }
        }
    }

    void drawDescription(String text, int y, int lineHeight, int bottom) {
        while (text.length() > 0 && y < bottom) {
            int end = text.length();
            while (end > 1 && c.pcWidth(text.substring(0, end)) > 86)
                end--;
            if (end < text.length()) {
                int space = text.lastIndexOf(' ', end - 1);
                if (space > 0)
                    end = space;
            }
            c.pcText(text.substring(0, end), 216, y);
            text = text.substring(end).trim();
            y += lineHeight;
        }
    }

    void cancel() {
        if (practicePicker) { returnPractice(); return; }
        frame = blueButton = navPrevious = navNext = map360Frame = map360Paper = null;map360Art=null;
        c.mode = online ? 16 : c.offlineLobby.opened && c.offlineLobby.waiting ? 0 : 10;
    }

    void confirm() {
        if (practicePicker) {
            c.quests.lab.map = MapCatalog.fromChoice(choice);
            c.quests.lab.seconds = seconds;
            returnPractice();
            return;
        }
        if (online) {
            if (!c.net.host) {
                notice("Chỉ chủ phòng được chọn bản đồ.");
                return;
            }
            if (!c.net.modernRooms) {
                notice("Cập nhật máy chủ để chọn bản đồ online.");
                return;
            }
            if (c.net.pending.length() > 0 || c.net.operation.equals("roomsettings"))
                return;
            c.net.mapDraft = MapCatalog.fromChoice(choice);
            c.net.timeDraft = seconds;
            c.net.request("roomsettings");
            frame = blueButton = navPrevious = navNext = map360Frame = map360Paper = null;map360Art=null;
            c.mode = 16;
        } else {
            c.randomMap = choice == 0;
            if (choice > 0)
                c.selectedMap = MapCatalog.fromChoice(choice);
            c.turnSeconds = seconds;
            frame = blueButton = navPrevious = navNext = map360Frame = map360Paper = null;map360Art=null;
            c.mode = c.offlineLobby.opened && c.offlineLobby.waiting ? 0 : 10;
        }
    }

    void notice(String text) {
        Alert a = new Alert("Bản đồ", text, null, AlertType.INFO);
        a.setTimeout(Alert.FOREVER);
        Display.getDisplay(c.app).setCurrent(a, c);
    }

    int timeFocus() {
        for (int i = 0; i < TIMES.length; i++)
            if (seconds == TIMES[i])
                return TIME_FOCUS + i;
        return TIME_FOCUS + 1;
    }

    void back() {
        if (stage == 2) {
            stage = 1;
            focus = timeFocus();
        } else if (stage == 1) {
            stage = 0;
            focus = choice;
            showPage(choice / PAGE_SIZE);
        } else
            cancel();
    }

    void activate() {
        if (stage == 0) {
            choice = focus;
            stage = 1;
            focus = timeFocus();
        } else if (stage == 1) {
            seconds = TIMES[focus - TIME_FOCUS];
            stage = 2;
            focus = CONFIRM_FOCUS;
        } else
            confirm();
    }

    void key(int key, int direction, boolean ok) {
        if (infoOpen) {
            if (key == -7 || key == -6 || ok)
                infoOpen = false;
            return;
        }
        if (key == -6) {
            infoOpen = true;
            return;
        }
        if (key == -7) {
            back();
            return;
        }
        if (direction != 0) {
            if (stage == 0) {
                if (direction == 1 && focus % 2 == 1)
                    focus--;
                else if (direction == 2 && focus % 2 == 0 && focus + 1 < banners.length)
                    focus++;
                else if (direction == 4 && focus >= 2)
                    focus -= 2;
                else if (direction == 8 && focus + 2 < banners.length)
                    focus += 2;
                choice = focus;
                showPage(focus / PAGE_SIZE);
            } else if (stage == 1) {
                if (direction == 1 || direction == 4)
                    focus = Math.max(TIME_FOCUS, focus - 1);
                else if (direction == 2 || direction == 8)
                    focus = Math.min(TIME_FOCUS + 2, focus + 1);
                seconds = TIMES[focus - TIME_FOCUS];
            }
        } else if (ok || key == -6)
            activate();
    }

    void pointer(int x, int y) {
        if (infoOpen) {
            infoOpen = false;
            return;
        }
        if (x >= 210 && x < 312 && y >= 89 && y < 205) {
            infoOpen = true;
            return;
        }
        if (x >= 297 && y < 25) {
            cancel();
            return;
        }
        if (x >= 213 && x < 312 && y >= 52 && y < 71) {
            int i = (x - 213) / 33;
            if (i < TIMES.length && x < 213 + i * 33 + 30) {
                stage = 1;
                focus = TIME_FOCUS + i;
                seconds = TIMES[i];
            }
            return;
        }
        if (x >= CONFIRM_X && x < CONFIRM_X + CONFIRM_W && y >= CONFIRM_Y && y < CONFIRM_Y + CONFIRM_H) {
            if (practicePicker||c.wideLayout!=null) confirm(); else activate();
            return;
        }
        if ((stage == 0||c.wideLayout!=null) && y >= 207 && y < 231 && (x >= 12 && x < 52 || x >= 155 && x < 195)) {
            int next = page + (x < 52 ? -1 : 1);
            if (next >= 0 && next <= (banners.length - 1) / PAGE_SIZE) {
                stage=0;choice = focus = next * PAGE_SIZE;
                showPage(next);
            }
            return;
        }
        if (stage == 0||c.wideLayout!=null)
            for (int slot = 0; slot < PAGE_SIZE; slot++) {
                int i = page * PAGE_SIZE + slot;
                if (i >= banners.length)
                    break;
                int bx = 12 + slot % 2 * 95, by = 28 + slot / 2 * 42;
                if (x >= bx && x < bx + 88 && y >= by && y < by + 32) {
                    stage=0;focus = choice = i;
                    return;
                }
            }
    }
}
