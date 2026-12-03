
import java.io.*;
import javax.microedition.lcdui.Image;

/**
 * Read-only totals for the active scope, with a shared scrollable friend view.
 */
final class BattleAchievements {
    final PhoneCanvas c;
    boolean opened, loading, known;
    String error = "";
    final int[] online = new int[6];
    final Image[] icons = new Image[6];
    Image frame, track, thumb, up, down;

    static final int LEFT = 50, WIDTH = 220,
            CLOSE_X = 246, BAR_X = 246,
            TOP = 40, ROW = 75,
            PAGE_ROWS = 2, PAGE_COUNT = 3;

    int scroll, dragY = -1;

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
        known = false;
        error = "";
        scroll = 0;
        dragY = -1;
        refresh();
    }

    void ensureArt() {
        for (int i = 0; i < 6; i++)
            if (icons[i] == null)
                icons[i] = c.combatRoomArt("combat-title-" + (i + 1));

        if (track == null)
            track = c.combatRoomArt("invite-track");

        if (thumb == null)
            thumb = c.combatRoomArt("invite-thumb");

        if (up == null)
            up = c.combatRoomArt("invite-up");

        if (down == null)
            down = c.combatRoomArt("invite-down");
    }

    void chrome(String title) {
        c.bag.load();
        ensureArt();

        if (frame == null) {
            Image art = c.combatRoomArt("friend763-frame");
            if (art != null)
                frame = NativeUi.popupFrame(
                        art, WIDTH, art.getHeight() / c.s, c.s);
        }

        c.img(frame, LEFT, 8);
        c.pcText(title, LEFT + 11, 17);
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
        if (y < 65)
            return step(offset, -1);

        if (y >= 176)
            return step(offset, 1);

        return barScroll(y);
    }

    static int barScroll(int y) {
        int p = Math.max(0, Math.min(
                PAGE_COUNT - 1,
                (y - 65) * PAGE_COUNT / 111));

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

        known = true;
        loading = false;
        error = "";
    }

    void failed(String message) {
        loading = false;
        error = "Chưa tải được.";
    }

    void sessionEnded() {
        close();
        loading = known = false;
        error = "";

        for (int i = 0; i < 6; i++)
            online[i] = 0;
    }

    void close() {
        opened = false;
        frame = track = thumb = up = down = null;
        dragY = -1;
        releaseIcons();
    }

    void releaseIcons() {
        for (int i = 0; i < icons.length; i++)
            icons[i] = null;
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

    void drag(int y) {
        if (dragY >= 0 && Math.abs(dragY - y) >= 24) {
            scroll = step(scroll, dragY > y ? 1 : -1);
            dragY = y;
        }
    }

    void drawList(int[] counts, boolean available, int offset) {
        int p = page(offset);

        c.clip(60, TOP, 178, 150);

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
                    66, y + 52);
        }

        c.all();

        // Thanh cuộn đưa lên thêm 5 pixel
        c.img(track, BAR_X, 61);
        c.img(up, BAR_X, 47);
        c.img(down, BAR_X, 172);

        c.img(thumb, BAR_X + 1,
                62 + (PAGE_COUNT <= 1
                        ? 0 : p * 88 / (PAGE_COUNT - 1)));

        c.pcCenter((p + 1) + "/" + PAGE_COUNT, 160, 206);
    }

    void draw() {
        if (!opened)
            return;

        c.all();
        c.img(c.lobbyBackground, 0, 0);
        chrome("Thành tích");
        ensureArt();

        boolean on = c.onlineAccount();

        drawList(
                on ? online : c.quests.local.book.combatTitles,
                !on || known,
                scroll);

        if (error.length() > 0 || loading)
            c.pcText(
                    c.pcShort(
                            error.length() > 0 ? error : "Đang tải...", 70),
                    LEFT + 11, 206);
    }
}
