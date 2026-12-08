import javax.microedition.lcdui.*;

/**
 * Shared island home; login changes its state rather than replacing it with the
 * room browser.
 */
final class HomeScreen {
    void releaseArt() {
        background = online = forge = dungeon = onlineGlow = forgeGlow = onlineZoom = forgeZoom = modeSwitch = offlineChatIcon = achievementIcon = homeAvatar = statusShade = statusFont = null;
        statusVipRing = statusWing = homeLevelIcon = null;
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
    Image statusVipRing, statusWing, homeLevelIcon;
    int homeLevelId = -1;
    int statusRingTier = -2, statusWingId = -2;
    int statusWingWidth = 44, statusWingHeight = 29;
    int avatarStamp = 0x80000000;
    static final int CONFIRM_OFFLINE = 7;
    final PhoneCanvas c;
    Image background, online, forge, dungeon, onlineGlow, forgeGlow, onlineZoom, forgeZoom, modeSwitch, offlineChatIcon;
    static final int FRIENDS = 8, QUEST = 9;
    final Image[] labels = new Image[10], friends = new Image[2];
    static final int[] X = { 64, 22, 163, 151, 300, 236, 94, 83, 151, 108 },
            Y = { 217, 217, 92, 217, 217, 162, 143, 79, 217, 217 };

    HomeScreen(PhoneCanvas canvas) {
        c = canvas;
    }

    void draw() {
        c.loadHomeBase();
        if (background == null) {
            background = c.combatRoomArt("lobby780");
            online = c.combatRoomArt("lobby780-online");
            forge = c.combatRoomArt("lobby780-forge");
            dungeon = NativeUi.fit(c.combatRoomArt("lobby-online"), 96 * c.s, 72 * c.s, 0);
        }
        c.all();
        c.img(background, 0, 0);
        for (int i = 0; i < 5; i++) {
            Image image = c.lobbyMenu[i * 2 + (i == c.lobbySelection ? 1 : 0)];
            c.img(image, x(i) - image.getWidth() / c.s / 2, c.lobbyIconY(i, image.getHeight() / c.s));
        }
        if (c.lobbySelection == 7) {
            if (forgeZoom == null) {
                forgeZoom = c.combatRoomArt("home791-forge-zoom");
                forgeGlow = c.combatRoomArt("home791-forge-glow");
            }
            c.img(forgeGlow, 42, 39);
            c.img(forgeZoom, 45, 42);
        } else
            c.img(forge, 51, 51);
        if (c.lobbySelection == 6) {
            if (onlineZoom == null) {
                onlineZoom = c.combatRoomArt("home791-online-zoom");
                onlineGlow = c.combatRoomArt("home791-online-glow");
            }
            c.img(onlineGlow, 62, 99);
            c.img(onlineZoom, 65, 102);
        } else
            c.img(online, 70, 113);
        if (c.lobbySelection == 5) {
            if (c.onlineHover == null)
                c.onlineHover = c.combatRoomArt("lobby-online-hover");
            c.img(c.onlineHover, 183, 109);
        } else
            c.img(dungeon, 188, 117);
        c.img(c.lobbyHallLabel, X[2] - c.lobbyHallLabel.getWidth() / (2 * c.s), 141);
        drawLabel(6, X[6], 168);
        drawLabel(7, X[7], 101);
        drawLabel(5, 226, 193);
        int selected = c.lobbySelection;
        if (c.mode == 0)
            c.quests.drawTool(x(QUEST), 237, selected == QUEST);
        if (c.onlineAccount()) {
            int state = selected == FRIENDS ? 1 : 0;
            if (friends[state] == null)
                friends[state] = c.combatRoomArt("room-tool2-" + state);
            Image icon = friends[state];
            c.img(icon, x(FRIENDS) - icon.getWidth() / (2 * c.s), c.lobbyIconY(FRIENDS, icon.getHeight() / c.s));
            c.net.chat.drawPreview();
        }
        if (c.mode == 0) {
            drawModeSwitch();
            if (c.offlineLobby.available()) {
                if (offlineChatIcon == null)
                    offlineChatIcon = c.combatRoomArt("chat-launch");
                c.img(offlineChatIcon, 291, 4);
                c.pcCenter("Enter", 300, 25);
            }
        }
        // Same font, width, border and background as the room toolbar.
        drawToolbarTooltip(selected);
    }

    // Native toolbar switch and text share the existing touch target, with no
    // panel.
    void drawStatusShade() {
        if (statusShade == null) {
            int w = 150 * c.s;
            int h = 60 * c.s;
            int[] pixels = new int[w * h];

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int alpha = 110;

                    if (x > 126 * c.s)
                        alpha = alpha * (w - x) / (24 * c.s);

                    if (y > 48 * c.s)
                        alpha = alpha * (h - y) / (12 * c.s);

                    pixels[y * w + x] = alpha << 24;
                }
            }

            statusShade = Image.createRGBImage(pixels, w, h, true);
        }

        c.img(statusShade, 0, 0);
    }

    void statusText(String value, int x, int y) {
        c.pcText(value, x, y);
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
                    statusVipRing = c.combatRoomArt("vip-ring-" + tier + "-44");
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
            c.part(statusVipRing, (int)(now / 75 % 16) * 44, 0,
                    44, 44, 0, 0, false);
        if (statusWing != null)
            c.part(statusWing, (int)(now / 65 % 20) * statusWingWidth, 0,
                    statusWingWidth, statusWingHeight,
                    22 - statusWingWidth / 2, 42 - statusWingHeight, false);
    }

    void drawModeSwitch() {
        drawStatusShade();

        if (modeSwitch == null)
            modeSwitch = NativeUi.fit(
                c.combatRoomArt("mode-switch"),
                16 * c.s, 16 * c.s, 0);

        int stamp = c.gender + c.skin * 31
            + (c.customLook ? 997 : 0)
            + c.wornMask * 7919;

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
        c.pcCenter(c.pcShort(c.playerName, 38), 20, 41);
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
        statusText("EXP " + c.expProgress(), expX, 5);

        // Thanh tich
        if (achievementIcon == null)
            achievementIcon = c.combatRoomArt("achievement-cap");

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
            (c.onlineAccount() ? "Online (O)" : "Offline (O)"),
            65, 38);
    }

    boolean modeSwitchHit(int x, int y) {
        return x >= 37 && x < 158 && y >= 37 && y < 54;
    }

    boolean achievementHit(int x, int y) {
        return x >= 37 && x < 153 && y >= 19 && y < 37;
    }

    int x(int index) {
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
            case QUEST:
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
        c.drawTooltip(label, x(selected), 168);
    }

    void drawLabel(int index, int center, int y) {
        if (labels[index] == null)
            labels[index] = c.combatRoomArt("home-label-" + index);
        Image label = labels[index];
        if (label != null)
            c.img(label, center - label.getWidth() / (2 * c.s), y);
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

    void move(int dir) {
        if (c.lobbySelection < 0 || c.lobbySelection == FRIENDS && !c.onlineAccount()) {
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
            if (i != c.lobbySelection && (i != FRIENDS || c.onlineAccount())) {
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
