
import java.io.*;
import javax.microedition.lcdui.Image;

/**
 * Read-only totals for the active scope, with a shared scrollable friend view.
 */
final class BattleAchievements {
    final PhoneCanvas c;
    boolean opened, loading, known;
    String error = "";
    final int[] online = new int[6], onlineResults = new int[3];
    boolean resultsKnown;
    final Image[] icons = new Image[6];
    Image frame, track, thumb, up, down, statsArt;

    static final int LEFT = 50, WIDTH = 220,
            CLOSE_X = 246, BAR_X = 246,
            TOP = 60, ROW = 65,
            STATS_Y = 43, TRACK_Y = 74, DOWN_Y = 172,
            PAGE_ROWS = 2, PAGE_COUNT = 3;

    int scroll, dragY = -1; boolean dragBar;

    BattleAchievements(PhoneCanvas canvas) {
        c = canvas;
    }

    void open() {
        if (c.mode != 0 || c.net.inBattle
                || c.net.homeAfterLogin
                || c.net.choosingCharacter
                || c.offlineLobby.opened
                || c.net.social.opened
                || c.ranking.opened
                || c.quests.opened
                || c.quests.guide.opened
                || c.presentation.settings
                || c.net.chat.opened
                || c.presentation.boot != 2)
            return;

        c.typing.cancel();
        c.held = c.fireKey = 0;
        c.pressTouch = -1;
        opened = true;
        known = resultsKnown = false;
        error = "";
        scroll = 0;
        dragY = -1;
        refresh();
    }

    void ensureArt() {
        for (int i = 0; i < 6; i++)
            if (icons[i] == null)
                icons[i] = c.combatRoomArt("combat-title-" + (i + 1));

        if (track == null) {
            Image art = c.combatRoomArt("invite-track");
            if (art != null)
                track = NativeUi.fit(art, art.getWidth(), (DOWN_Y - TRACK_Y) * c.s, 3 * c.s);
        }

        if (thumb == null)
            thumb = c.combatRoomArt("invite-thumb");

        if (up == null)
            up = c.combatRoomArt("invite-up");

        if (down == null)
            down = c.combatRoomArt("invite-down");
    }

    WideModalArt wideArt; Image wideFrame;
    WideModalArt art360(){if(wideArt==null)wideArt=new WideModalArt(c);return wideArt;}
    void chrome360(String title){
        c.bag.load();ensureArt();WideModalArt a=art360();
        if(wideFrame==null)wideFrame=NativeUi.popupFrame(c.combatRoomArt("friend763-frame"),220,174,c.s);
        c.img(wideFrame,50,3);if(title.equals("Thành tích"))HeaderArt.panel(c,HeaderArt.PANEL_ACHIEVEMENTS,61,14);else c.pcText(title,61,11);a.img(c.bag.close,246,6,19,19);
        a.blank();a.map(246,6,19,19,CLOSE_X,12,22,21);
    }
    void chrome(String title) {
        if(c.wideLayout!=null){chrome360(title);return;}
        c.bag.load();
        ensureArt();

        if (frame == null) {
            Image art = c.combatRoomArt("friend763-frame");
            if (art != null)
                frame = NativeUi.popupFrame(
                        art, WIDTH, art.getHeight() / c.s, c.s);
        }

        c.img(frame, LEFT, 8);
        if(title.equals("Thành tích"))HeaderArt.panel(c,HeaderArt.PANEL_ACHIEVEMENTS,LEFT+11,21);else c.pcText(title,LEFT+11,17);
        c.img(c.bag.close, CLOSE_X, 12);
    }

    static boolean closeHit(int x, int y) {
        return x >= CLOSE_X && x < 268
                && y >= 12 && y < 33;
    }

    static boolean listHit(int x, int y) {
        return x >= 60 && x < 258
                && y >= TOP && y < 191;
    }

    static int clampScroll(int value) {
        return Math.max(0, Math.min(
                (PAGE_COUNT - 1) * PAGE_ROWS * ROW, value));
    }

    static int page(int offset) {
        return clampScroll(offset) / (PAGE_ROWS * ROW);
    }

    static int step(int offset, int dir) {
        return clampScroll(
                (page(offset) + (dir < 0 ? -1 : 1))
                        * PAGE_ROWS * ROW);
    }

    static int touchScroll(int offset, int y) {
        if (y < TRACK_Y)
            return step(offset, -1);

        if (y >= DOWN_Y)
            return step(offset, 1);

        return barScroll(y);
    }

    static int barScroll(int y) {
        int p = Math.max(0, Math.min(
                PAGE_COUNT - 1,
                (y - TRACK_Y) * PAGE_COUNT / (DOWN_Y - TRACK_Y)));

        return p * PAGE_ROWS * ROW;
    }

    static int moveScroll(int value, int dir) {
        return dir == 4 || dir == 1
                ? step(value, -1)
                : dir == 8 || dir == 2
                ? step(value, 1)
                : value;
    }

    void refresh() {
        error = "";

        if (!c.onlineAccount()) {
            loading = false;
            return;
        }

        if (!c.net.request("battleachievements")) {
            loading = false;
            error = "Chưa tải được.";
            return;
        }

        loading = true;
    }

    void read(DataInputStream in) throws IOException {
        if (in.readUnsignedByte() != 1)
            throw new IOException("Sai thành tích chiến đấu");

        int[] values = new int[6];

        for (int i = 0; i < 6; i++) {
            values[i] = in.readInt();

            if (values[i] < 0 || values[i] > 1000000000)
                throw new IOException("Sai số lần đạt danh hiệu");
        }

        System.arraycopy(values, 0, online, 0, 6);
        resultsKnown = in.available() >= 12;
        if (resultsKnown) readResults(in, onlineResults);

        known = true;
        loading = false;
        error = "";
    }

    static void readResults(DataInputStream in, int[] results) throws IOException {
        for (int i = 0; i < 3; i++) {
            int n = in.readInt();
            if (n < 0 || n > 1000000000) throw new IOException("Sai thống kê PvP");
            results[i] = n;
        }
    }

    static final String[] RESULT_LABELS = {"THẮNG", "THUA", "HÒA"};
    static final String STAT_GLYPHS = "THẮNGUAÒ 0123456789-KMB.";
    final String[] statText = new String[3];
    final int[] statWidths = new int[3];
    final int[] statValues = {-1, -1, -1};
    boolean statLayoutReady;
    static String compactStat(int value) {
        if (value >= 1000000000) return "1B";
        if (value >= 1000000) return "" + (value / 1000000) + "M";
        if (value >= 1000) return "" + (value / 1000) + "K";
        return "" + value;
    }
    void statGlyphs(String text, int x, int y, int color) {
        if (statsArt == null) { c.pcText(text, x, y); return; }
        int previous = 10000;
        if (c.wideLayout != null && c.wideLayout.ui()) {
            previous = c.wideLayout.textMappedY;
            c.wideLayout.textMappedY = c.wideLayout.textY(text, x, y, ArmyFont.BOLD);
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int glyph = STAT_GLYPHS.indexOf(ch);
            if (glyph >= 0 && ch != ' ')
                c.part(statsArt, glyph * 13, color * 11, 13, 11, x, y, false);
            x += c.army.advance(ch, ArmyFont.BOLD);
        }
        if (c.wideLayout != null) c.wideLayout.textMappedY = previous;
    }
    void drawMatchStats(int[] results, boolean available) {
        if(c.wideLayout!=null){
            if(statsArt==null)statsArt=c.combatRoomArt("achievement-result-font");
            for(int i=0;i<3;i++){String t=RESULT_LABELS[i]+" "+(available?compactStat(results[i]):"--");int w=c.army.width(t,ArmyFont.BOLD);if(w>64){t=(i==0?"T":i==1?"B":"H")+" "+(available?compactStat(results[i]):"--");w=c.army.width(t,ArmyFont.BOLD);}statGlyphs(t,61+i*66+(66-w)/2,35,i);}
            c.line(61,47,259,47,0xbda77e);return;
        }
        if (statsArt == null) statsArt = c.combatRoomArt("achievement-result-font");
        boolean changed = !statLayoutReady;
        for (int i = 0; i < 3; i++) {
            int value = available ? results[i] : -1;
            if (value != statValues[i]) changed = true;
            statValues[i] = value;
        }
        if (changed) {
            int width = 0;
            for (int i = 0; i < 3; i++) {
                statText[i] = RESULT_LABELS[i] + " " + (statValues[i] < 0 ? "--" : "" + statValues[i]);
                statWidths[i] = c.army.width(statText[i], ArmyFont.BOLD);
                width += statWidths[i];
            }
            if (width > 188) for (int i = 0; i < 3; i++) {
                statText[i] = RESULT_LABELS[i] + " " + (statValues[i] < 0 ? "--" : compactStat(statValues[i]));
                statWidths[i] = c.army.width(statText[i], ArmyFont.BOLD);
            }
            statLayoutReady = true;
        }
        int spare = 198 - statWidths[0] - statWidths[1] - statWidths[2];
        int gap = Math.max(2, spare / 2), x = 61;
        for (int i = 0; i < 3; i++) {
            statGlyphs(statText[i], x, STATS_Y, i);
            x += statWidths[i] + gap;
        }
        c.rect(62, 56, 194, 1, 0xbda77e);
    }

    void failed(String message) {
        loading = false;
        error = "Chưa tải được.";
    }

    void sessionEnded() {
        close();
        loading = known = resultsKnown = false;
        error = "";

        for (int i = 0; i < 6; i++)
            online[i] = 0;
    }

    void close() {
        opened = false;
        frame = track = thumb = up = down = wideFrame = null;wideArt=null;
        dragY = -1;
        releaseIcons();
    }

    void releaseIcons() {
        for (int i = 0; i < icons.length; i++)
            icons[i] = null;
        statsArt = null;
    }

    void key(int key) {
        if (key == 'a' || key == 'A'
                || key == '0' || key == -7
                || key == 27 || key == -6
                || key == 13 || key == 10)
            close();
        else
            scroll = moveScroll(
                    scroll, c.direction(c.keyBindings.map(key)));
    }

    void pointer(int x, int y) {
        if (closeHit(x, y)) {
            close();
            return;
        }

        if (listHit(x, y)) {
            if (x >= BAR_X)
                scroll = touchScroll(scroll, y);
            else
                dragY = y;
        }
    }

    void pointer360(int x,int y){
        dragY=-1;dragBar=false;
        if(x>=246&&x<268&&y>=6&&y<25){close();return;}
        if(x>=245&&x<259&&y>=49&&y<153){if(y<63)scroll=step(scroll,-1);else if(y>=139)scroll=step(scroll,1);else{dragBar=true;scroll=wideBarScroll(y);}return;}
        if(x>=60&&x<245&&y>=49&&y<157)dragY=y;
    }
    int wideBarScroll(int y){return barScroll(TRACK_Y+(y-63)*(DOWN_Y-TRACK_Y)/76);}
    void drag360(int y){if(dragBar){scroll=wideBarScroll(y);return;}if(dragY>=0&&Math.abs(dragY-y)>=17){scroll=step(scroll,dragY>y?1:-1);dragY=y;}}
    void releaseDrag(){dragY=-1;dragBar=false;}
    void drag(int y) {
        if (dragY >= 0 && Math.abs(dragY - y) >= 24) {
            scroll = step(scroll, dragY > y ? 1 : -1);
            dragY = y;
        }
    }

    void drawList(int[] counts, boolean available, int offset) {
        if(c.wideLayout!=null){
            WideModalArt a=art360();int p=page(offset);
            for(int slot=0;slot<PAGE_ROWS;slot++){int i=p*PAGE_ROWS+slot,y=49+slot*54;
                a.img(icons[i],64,y,164,32);c.pcText("Số lần "+(available?""+counts[i]:"--"),67,y+35);
                if(slot==0)c.line(62,y+50,233,y+50,0xbda77e);
            }
            a.img(track,246,63,10,76);a.img(up,246,49,10,14);a.img(down,246,139,10,14);a.img(thumb,247,64+p*26,8,20);
            c.pcCenter((p+1)+"/"+PAGE_COUNT,160,159);
            a.map(60,49,180,108,60,TOP,178,PAGE_ROWS*ROW);
            a.map(245,49,13,14,BAR_X,TOP,12,TRACK_Y-TOP);
            a.map(245,63,13,76,BAR_X,TRACK_Y,12,DOWN_Y-TRACK_Y);
            a.map(245,139,13,14,BAR_X,DOWN_Y,12,19);return;
        }
        int p = page(offset);

        c.clip(60, TOP, 178, PAGE_ROWS * ROW);

        for (int slot = 0; slot < PAGE_ROWS; slot++) {
            int i = p * PAGE_ROWS + slot;
            int y = TOP + slot * ROW;

            if (i >= icons.length)
                break;

            if (slot > 0)
                c.rect(62, y - 1, 170, 1, 0xbda77e);

            Image icon = icons[i];

            if (icon != null)
                c.img(icon,
                        63 + (170 - icon.getWidth() / c.s) / 2,
                        y + 4);

            // Căn trái số lần đạt danh hiệu
            c.pcText(
                    "Số lần " + (available ? "" + counts[i] : "--"),
                    66, y + 51);
        }

        c.all();

        c.img(track, BAR_X, TRACK_Y);
        c.img(up, BAR_X, TOP);
        c.img(down, BAR_X, DOWN_Y);

        int thumbHeight = thumb == null ? 20 : thumb.getHeight() / c.s;
        c.img(thumb, BAR_X + 1,
                TRACK_Y + 1 + (PAGE_COUNT <= 1 ? 0 :
                        p * Math.max(0, DOWN_Y - TRACK_Y - thumbHeight - 2) / (PAGE_COUNT - 1)));

        c.pcCenter((p + 1) + "/" + PAGE_COUNT, 160, 206);
    }

    void draw() {
        if (!opened)
            return;

        c.all();
        c.drawMenuBackground();
        boolean wide=c.wideLayout!=null,old=wide&&c.wideLayout.direct;
        if(wide)c.wideLayout.direct=true;
        try{chrome("Thành tích");
        ensureArt();

        boolean on = c.onlineAccount();

        drawList(
                on ? online : c.quests.local.book.combatTitles,
                !on || known,
                scroll);
        drawMatchStats(on ? onlineResults : c.quests.local.book.pvpResults, !on || resultsKnown);

        if (error.length() > 0 || loading)
            c.pcText(
                    c.pcShort(
                            error.length() > 0 ? error : "Đang tải...", 70),
                    LEFT + 11, wide?159:206);
        }finally{if(wide)c.wideLayout.direct=old;}
    }
}
