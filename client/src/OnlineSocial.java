import java.io.*;
import javax.microedition.lcdui.*;

/**
 * Native artwork with six portrait cards, friend requests and allied
 * invitations.
 */
final class OnlineSocial implements CommandListener {
    final OnlineClient net;
    final PhoneCanvas c;
    boolean friendsPopup;
    String searchQuery = "";
    boolean opened, inviting, answer, offlineInvite;
    int nav, footer;
    int tab, page, selected, myId, target, action, bot, inviteSeen;
    long poll;
    int count;
    final int[] ids = new int[128], sex = new int[128], skin = new int[128], experience = new int[128],
            masks = new int[128];
    final int[][] looks = new int[128][6];
    final boolean[] custom = new boolean[128], online = new boolean[128];
    final String[] names = new String[128];
    Image close;

    final Command accept = new Command("Vào đội", Command.OK, 1);

    OnlineSocial(OnlineClient n) {
        net = n;
        c = n.c;
    }

    Image infoFrame;
    int infoFocus;
    boolean itemInfo;
    boolean viewing;
    boolean returnToRanking; // true only when the player profile came from Ranking793
    String infoName;
    int infoVip, infoWing = -1;
    int infoSex, infoSkin, infoMask, infoWeapon, infoExp, infoWins, infoRank;
    final int[] infoForge = new int[3], infoRanks = new int[ForgeRules.SLOTS];
    final int[] infoLook = new int[6];
    final int[] profileSkin = new int[2], profileMask = new int[2];
    final int[][] profileLook = new int[2][6];
    final boolean[] profileAvailable = new boolean[2];
    final int[][] profileForge = new int[2][3];

    Image infoHero;
    final Image[] infoIcons = new Image[8];
    static final int FACE_SLOT = 10;
    final int[] infoTitles = new int[6], infoResults = new int[3];
    boolean infoResultsKnown;
    Image infoToggleIcon;
    boolean infoTitlesKnown, infoAchievementView;
    int infoScroll, infoDragY = -1;

    void readInfo(DataInputStream in) throws IOException {
        infoName = in.readUTF();
        infoSex = in.readUnsignedByte();
        infoSkin = in.readUnsignedByte();
        infoMask = in.readUnsignedByte();
        for (int k = 0; k < 6; k++)
            infoLook[k] = in.readUnsignedByte();
        infoWeapon = in.readUnsignedByte();
        infoExp = in.readInt();
        infoWins = in.readInt();
        infoRank = in.readInt();
        if (net.expansionCap)
            for (int i = 0; i < 3; i++)
                infoForge[i] = in.readUnsignedShort();
        for (int i = 0; i < infoRanks.length; i++)
            infoRanks[i] = 0;
        if (in.available() >= 130)
            for (int i = 0, n = in.available() >= ForgeRules.SLOTS ? ForgeRules.SLOTS : 130; i < n; i++)
                infoRanks[i] = in.readUnsignedByte();
        if (net.vipCap) {
            infoVip = in.readInt();
            infoWing = in.readByte();
        }
        profileAvailable[0] = profileAvailable[1] = false;
        for (int i = 0; i < 6; i++)
            infoTitles[i] = 0;
        infoTitlesKnown = infoResultsKnown = false;
        savePreview(infoSex, infoSkin, infoMask, infoLook);
        System.arraycopy(infoForge, 0, profileForge[infoSex], 0, 3);
        while (in.available() > 0) {
            int marker = in.readUnsignedByte();
            if (marker == 0x12 && in.available() >= 9) {
                int other = in.readUnsignedByte(), skin = in.readUnsignedByte(), mask = in.readUnsignedByte();
                int[] look = new int[6];
                for (int k = 0; k < 6; k++)
                    look[k] = in.readUnsignedByte();
                boolean valid = other >= 0 && other < 2 && other != infoSex && GarmentCatalog.valid(other, 1, skin)
                        && ItemRules.validMask(mask);
                for (int k = 0; k < 6; k++)
                    if (!GarmentCatalog.valid(other, k + 2, look[k]))
                        valid = false;
                if (valid) {
                    savePreview(other, skin, mask, look);
                    int[] forge = ForgeRules.equipped(infoRanks, other, mask, infoWeapon, skin, look);
                    System.arraycopy(forge, 0, profileForge[other], 0, 3);
                }
            } else if (marker == 0x34 && in.available() >= 24) {
                for (int i = 0; i < 6; i++) {
                    infoTitles[i] = in.readInt();
                    if (infoTitles[i] < 0 || infoTitles[i] > 1000000000)
                        throw new IOException("Sai thành tích chiến đấu");
                }
                infoTitlesKnown = true;
            } else if (marker == 0x35 && in.available() >= 12) {
                BattleAchievements.readResults(in, infoResults);
                infoResultsKnown = true;
            } else
                break;
        }
        previewGender(infoSex);
        profileLoading = false;
        profileError = "";
        itemInfo = false;
        infoAchievementView = false;
        infoScroll = 0;
        infoDragY = -1;
        infoFocus = infoSex == 1 ? 8 : 9;
        for (int n = 0; n < 7; n++)
            if (infoIcons[BagScreen.WORN[n]] != null) {
                infoFocus = n;
                break;
            }
    }

    void savePreview(int sex, int skin, int mask, int[] look) {
        profileSkin[sex] = skin;
        profileMask[sex] = mask;
        System.arraycopy(look, 0, profileLook[sex], 0, 6);
        profileAvailable[sex] = true;
    }

    void previewGender(int sex) throws IOException {
        int skin = profileSkin[sex], mask = profileMask[sex];
        int[] look = profileLook[sex];
        Image hero = c.equipmentPreview(sex, skin, (mask & 2) == 0, look, mask, 64, 80);
        Image[] icons = new Image[8];
        for (int k = 0; k < 7; k++)
            if ((mask & (1 << k)) != 0)
                icons[k] = k == 0 ? c.weapons[infoWeapon]
                        : c.load("item" + sex + "_" + (k - 1) + "_" + (k == 1 ? skin : look[k - 2]));
        // The eighth equipment bit is the face decoration (look[5]).
        if ((mask & 128) != 0 && look[5] > 0 && GarmentCatalog.valid(sex, 7, look[5])) {
            try {
                icons[7] = c.load("item" + sex + "_6_" + look[5]);
            } catch (IOException ignored) {
                // A missing optional icon must not prevent viewing the profile.
            }
        }
        infoSex = sex;
        infoSkin = skin;
        infoMask = mask;
        infoHero = hero;
        System.arraycopy(look, 0, infoLook, 0, 6);
        System.arraycopy(icons, 0, infoIcons, 0, infoIcons.length);
        System.arraycopy(profileForge[sex], 0, infoForge, 0, 3);
        if (infoFocus == FACE_SLOT && infoIcons[7] == null)
            infoFocus = sex == 1 ? 8 : 9;
        itemInfo = false;
    }

    void selectInfoGender(int sex) {
        itemInfo = false;
        if (!profileAvailable[sex]) {
            c.message("Cập nhật máy chủ để xem giới tính còn lại");
            return;
        }
        if (sex != infoSex)
            try {
                previewGender(sex);
            } catch (IOException e) {
                c.message("Không tải được trang bị");
            }
    }

    void flipInfoView() {
        if (profileLoading || profileError.length() > 0)
            return;
        infoAchievementView = !infoAchievementView;
        itemInfo = false;
        infoScroll = 0;
        infoDragY = -1;
    }

    boolean infoToggleHit(int x,int y){
        int at=infoAchievementView?110:147;
        return x>=at&&x<at+41&&y>=12&&y<32;
    }

   void drawInfoToggle(){
        if(infoToggleIcon==null){
            Image icon=c.combatRoomArt("achievement-cap");
            if(icon!=null)
                infoToggleIcon=NativeUi.fit(icon,16*c.s,16*c.s,0);
        }

        int at=infoAchievementView?110:147;
        c.img(infoToggleIcon,at,13);
        c.pcText("(A)",at+17,17);
    }

    void drawInfoChrome(String title) {
        c.img(infoFrame, 87, 8);
        c.pcText(title, 98, 17);
        c.img(c.bag.close, 209, 12);
        drawInfoToggle();
    }

    void drawFriendAchievements() {
        c.battleAchievements.chrome("Thông tin");
        drawInfoToggle();
        c.battleAchievements.drawList(infoTitles, infoTitlesKnown, infoScroll);
        c.battleAchievements.drawMatchStats(infoResults, infoResultsKnown);
        if (!infoTitlesKnown)
            c.pcText("Cập nhật server", 61, 206);
    }

    void dragInfo(int y) {
        if (infoDragY >= 0 && Math.abs(infoDragY - y) >= 24) {
            infoScroll = BattleAchievements.step(infoScroll, infoDragY > y ? 1 : -1);
            infoDragY = y;
        }
    }

    int[] infoBox(int n) {
        if (n == FACE_SLOT)
            return new int[] { 197, 124, 25, 27 };
        if (n >= 0 && n < 8) {
            int x = n < 4 || n == 7 ? 100 : 197;
            int y = n == 7 ? 151 : 43 + (n < 4 ? n : n - 4) * 27;
            return new int[] { x, y, 25, 27 };
        }
        int[] b = c.bag.box(n == 8 ? 39 : 40);
        return new int[] { b[0] + 84, b[1], b[2], b[3] };
    }

    void infoMove(int dir) {
        int[] a = infoBox(infoFocus);
        int best = infoFocus, score = 999999;
        for (int n = 0; n <= FACE_SLOT; n++)
            if (n != infoFocus && infoHas(n)) {
                int[] b = infoBox(n);
                int dx = b[0] * 2 + b[2] - a[0] * 2 - a[2], dy = b[1] * 2 + b[3] - a[1] * 2 - a[3],
                        along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                        cross = dir == 1 || dir == 2 ? dy : dx;
                if (along > 0) {
                    int value = along + Math.abs(cross) * 4;
                    if (value < score) {
                        score = value;
                        best = n;
                    }
                }
            }
        infoFocus = best;
        itemInfo = false;
    }

    boolean infoHas(int n) {
        return n == 8 || n == 9 || (n == FACE_SLOT ? infoIcons[7] != null
                : n == 7 ? infoWing >= 0 : n >= 0 && n < 7 && infoIcons[BagScreen.WORN[n]] != null);
    }

    void infoToggle() {
        if (infoFocus == 8 || infoFocus == 9) {
            selectInfoGender(infoFocus == 8 ? 1 : 0);
            return;
        }
        if (infoHas(infoFocus))
            itemInfo = !itemInfo;
    }

    Image infoStats;

    void drawInfo() {
        c.bag.load();
        if (infoFrame == null)
            infoFrame = c.combatRoomArt("friend763-frame");
        c.all();
        c.img(c.lobbyBackground, 0, 0);
        if (infoAchievementView) {
            drawFriendAchievements();
        } else {
            drawInfoChrome("Thông tin");
            if (profileLoading || profileError.length() > 0) {
                c.pcCenter(profileLoading ? "Đang tải..." : profileError, 161, 110);
                c.all();
                return;
            }
            c.pcCenter(c.pcShort(infoName, 117), 161, 46);
            c.vip.back(infoVip, infoWing, 160, 138, 0, false);
            c.img(infoHero, 128, 58);
            for (int n = 0; n < 7; n++) {
                int k = BagScreen.WORN[n];
                int[] b = infoBox(n);
                c.img(c.bag.slot, b[0], b[1]);
                if (infoIcons[k] != null)
                    c.img(infoIcons[k], b[0] + 1, b[1] + 1);
                else
                    c.pcCenter(
                            k == 0 ? "Vũ khí"
                                    : k == 1 ? "Bộ"
                                            : k == 2 ? "Áo" : k == 3 ? "Nón" : k == 4 ? "Tóc" : k == 5 ? "Mắt" : "Kính",
                            b[0] + 12, b[1] + 10);
            }
            int[] faceSlot = infoBox(FACE_SLOT);
            c.img(c.bag.slot, faceSlot[0], faceSlot[1]);
            if (infoIcons[7] != null)
                c.img(infoIcons[7], faceSlot[0] + 1, faceSlot[1] + 1);
            else
                c.pcCenter("Mặt", faceSlot[0] + 12, faceSlot[1] + 9);
            int[] wingSlot = infoBox(7);
            c.img(c.bag.slot, wingSlot[0], wingSlot[1]);
            if (infoWing >= 0)
                c.img(c.vip.wingIcon(infoWing), wingSlot[0] + 1, wingSlot[1] + 1);
            else
                c.pcCenter("Cánh", wingSlot[0] + 12, wingSlot[1] + 9);
            c.vip.badge(infoVip, 172, 54);
            c.pcCenter(VipRules.need(infoVip) == 0 ? "MAX" : VipRules.within(infoVip) + "/" + VipRules.need(infoVip),
                    182, 69);
            c.drawLevel(infoExp, 128, 130);
            // Keep EXP inside the middle column, clear of the new face slot.
            if (Progression.level(infoExp) == 70) {
                c.pcCenter("EXP MAX", 173, 140);
            } else {
                String progress = Progression.within(infoExp) + "/" + Progression.limit(infoExp);
                if (c.pcWidth(progress) <= 46) {
                    c.pcCenter("EXP", 173, 130);
                    c.pcCenter(progress, 173, 141);
                } else {
                    c.pcCenter("" + Progression.within(infoExp) + "/", 173, 130);
                    c.pcCenter("" + Progression.limit(infoExp), 173, 141);
                }
            }
            if (infoStats == null)
                infoStats = NativeUi.fit(c.combatRoomArt("item752-tooltip"), 99 * c.s, 36 * c.s, 4 * c.s);
            c.img(infoStats, 125, 156);
            int[] gear = ForgeRules.gear(infoMask, infoWeapon, infoForge, infoSex, infoLook[0], infoLook[1],
                    infoLook[4]);
            String[] labels = { "Công", "Thủ", "May" };
            for (int i = 0; i < 3; i++)
                c.pcText(labels[i] + " " + Progression.growth(infoExp, i) + " (+" + gear[i] + ")", 132, 158 + i * 11);
            c.img(c.bag.female, 101, 203);
            c.img(c.bag.male, 127, 203);
            int hp = Progression.baseHp(infoExp) + gear[1] + VipRules.hp(infoWing),
                    energy = 240 + Progression.growth(infoExp, 2) + gear[2];
            for (int i = 0; i < 2; i++) {
                int y = 203 + i * 8;
                c.rect(154, y, 65, 7, 0x35271d);
                c.rect(155, y + 1, 63, 5, i == 0 ? 0xd63832 : 0x3bba53);
                c.pcText((i == 0 ? "HP " + hp : "TL " + energy), 156, y);
            }
            int[] b = infoBox(infoFocus);
            if (infoHas(infoFocus))
                c.drawItemSelection(b[0], b[1], b[2], b[3], itemInfo);
            if (itemInfo && infoFocus == 7) {
                c.tooltip.goods(c.vip.wingName(infoWing), "Cánh", "+" + VipRules.hp(infoWing) + " HP khi trang bị.",
                        infoBox(7));
                c.all();
                return;
            }
            if (itemInfo && infoFocus == FACE_SLOT && infoHas(FACE_SLOT)) {
                String name = infoSex == 0 ? MaleFaceCatalog.NAMES[infoLook[5]]
                        : FemaleFaceCatalog.NAMES[infoLook[5]];
                c.tooltip.goods(name, "Mặt", "Đang trang bị", b);
                c.all();
                return;
            }
            if (itemInfo && infoFocus < 7) {
                int k = BagScreen.WORN[infoFocus], item = k == 0 ? infoWeapon : k == 1 ? infoSkin : infoLook[k - 2];
                c.tooltip.draw(k, item, b, "Đang trang bị", infoSex, infoRanks[ForgeRules.index(infoSex, k, item)]);
            }
        }
        c.all();
    }

    void openOffline() {
        returnToRanking = false;
        friendsPopup = false;
        offlineInvite = true;
        inviting = opened = true;
        tab = 2;
        page = selected = nav = 0;
        refresh();
    }

    void open(boolean room) {
        returnToRanking = false;
        offlineInvite = false;
        if (!net.socialCap) {
            c.message("Cập nhật server để dùng bạn bè.");
            return;
        }
        friendsPopup = !room;
        if (friendsPopup)
            net.chat.requestSocialContacts();
        inviting = true;
        opened = true;
        nav = page = selected = 0;
        tab = room ? 2 : 0;
        refresh();
    }

    volatile boolean loading, profileLoading, actionLoading, wantList;
    volatile String pendingOp = "";
    String listError = "", profileError = "";
    int generation, loadedTab = -1;
    long listPoll;

    void closeInfo() {
        viewing = profileLoading = itemInfo = false;
        profileError = "";
        c.battleAchievements.releaseIcons();
        infoAchievementView = false;
        infoScroll = 0;
        infoDragY = -1;
        if (pendingOp.equals("playerinfo"))
            pendingOp = "";
        if (returnToRanking) {
            returnToRanking = false;
            opened = false;
            c.ranking.opened = true; // Keep the previously selected ranking row/page.
        }
    }

    void cancelRequests() {
        returnToRanking = false;
        pendingOp = "";
        wantList = loading = profileLoading = actionLoading = opened = viewing = searching = false;
        infoAchievementView = false;
        infoScroll = 0;
        infoDragY = -1;
        generation++;
    }

    String nextRequest(long now) {
        if (pendingOp.length() > 0) {
            String op = pendingOp;
            pendingOp = "";
            return op;
        }
        if (opened && !offlineInvite && tab != 2 && !viewing && !searching && !actionLoading) {
            if (!loading && !wantList && now - listPoll > 2000)
                wantList = true;
            if (wantList) {
                wantList = false;
                loading = true;
                listPoll = now;
                return tab == 4 ? "findfriend" : "social";
            }
        }
        return "";
    }

    void failed(String op, String message) {
        if (op.equals("social") || op.equals("findfriend")) {
            loading = false;
            wantList = false;
            listError = "Không tải được danh sách";
            listPoll = System.currentTimeMillis();
        }
        if (op.equals("playerinfo")) {
            profileLoading = false;
            profileError = "Không tải được thông tin";
        }
        if (op.equals("friend"))
            actionLoading = false;
    }

    void refresh() {
        if (tab == 2) {
            count = BotRoster.COUNT;
            loading = false;
            return;
        }
        if (offlineInvite) {
            count = 0;
            return;
        }
        generation++;
        if (loadedTab != tab)
            count = 0;
        loading = true;
        listError = "";
        wantList = true;
    }

    String emptyText() {
        return loading ? "Đang tải..."
                : listError.length() > 0 ? listError
                        : tab == 0 ? "Chưa có bạn bè"
                                : tab == 3 ? "Chưa có lời mời"
                                        : tab == 4 ? "Không tìm thấy người chơi"
                                                : tab == 1 ? "Sảnh chưa có người chơi" : "Chưa có người chơi";
    }

    void read(DataInputStream in) throws IOException {
        if (tab == 2)
            return;
        loading = false;
        loadedTab = tab;
        listError = "";
        listPoll = System.currentTimeMillis();
        myId = in.readInt();
        int receivedCount = in.readUnsignedShort();
        if (receivedCount > 128)
            throw new IOException("Sai danh sách.");
        for (int i = 0; i < receivedCount; i++) {
            ids[i] = in.readInt();
            names[i] = in.readUTF();
            online[i] = in.readBoolean();
            sex[i] = in.readUnsignedByte();
            skin[i] = in.readUnsignedByte();
            custom[i] = in.readBoolean();
            masks[i] = in.readUnsignedByte();
            for (int k = 0; k < 6; k++)
                looks[i][k] = in.readUnsignedByte();
            experience[i] = net.actorsCap ? in.readInt() : 0;
        }
        count = receivedCount;
        page = Math.min(page, Math.max(0, (count - 1) / rows()));
    }

    int rowExperience(int index) {
        return tab == 2 ? Progression.botExperience(index) : experience[index];
    }

    // The old four-tab full-screen list has been retired. Always use the
    // same compact popup for friends, lobby players, requests, and invitations.
    void draw() {
        if (searching) {
            drawInvitePopup();
            c.popup.renderInput("Tìm kiếm bạn bè", searchQuery, searchFocus);
        } else if (viewing) {
            drawInfo();
        } else {
            drawInvitePopup();
        }
    }

    boolean friendsSearchTab() {
        return friendsPopup && (tab == 3 || tab == 4);
    }

    int rows() {
        return friendsSearchTab() ? 5 : 6;
    }

    Image searchPlus;
    boolean searching;
    int searchFocus;
    Image popup, popupTab, popupInvite, popupRefresh, person, arrowUp, arrowDown, scrollTrack, scrollThumb, female;
    static final int[] INVITE_TABS = { 2, 0, 1 };
    static final String[] FRIEND_TAB_LABELS = { "Bạn bè", "Thêm bạn", "Sảnh" };
    static final String[] INVITE_TAB_LABELS = { "Liên hệ", "Bạn bè", "Phòng" };

    int inviteTabIndex() {
        return friendsPopup ? (tab == 0 ? 0 : tab == 1 ? 2 : 1) : tab == 2 ? 0 : tab == 0 ? 1 : 2;
    }

    void popupLoad() {
        if (popup != null)
            return;
        popup = c.combatRoomArt("invite-popup");
        popupTab = c.combatRoomArt("invite-tab");
        popupInvite = c.combatRoomArt("invite-invite");
        popupRefresh = c.combatRoomArt("invite-refresh");
        person = c.combatRoomArt("invite-person");
        female = c.combatRoomArt("invite-female");
        arrowUp = c.combatRoomArt("invite-up");
        arrowDown = c.combatRoomArt("invite-down");
        close = c.combatRoomArt("bag715-close");
        searchPlus = c.combatRoomArt("friend767-plus");
        scrollTrack = c.combatRoomArt("invite-track");
        scrollThumb = c.combatRoomArt("invite-thumb");
    }

    void drawInvitePopup() {
        popupLoad();
        c.img(popup, 60, 8);
        HeaderArt.center(c, friendsPopup ? HeaderArt.FRIENDS : HeaderArt.INVITE, 151, 23);
        c.img(close, 233, 14);
        String[] labels = friendsPopup ? FRIEND_TAB_LABELS : INVITE_TAB_LABELS;
        for (int n = 0; n < labels.length; n++) {
            int x = 70 + n * 55;
            c.img(popupTab, x, 41);
            c.pcCenter(labels[n], x + 27, 47);
            if (friendsPopup ? inviteTabIndex() == n : tab == INVITE_TABS[n])
                c.drawSelectionGlow(x - 1, 40, 56, 22);
        }
        if (friendsSearchTab()) {
            c.pcText("Tìm kiếm bạn bè", 77, 74);
            // c.img(popupInvite, 198, 69); // khazg tắt
            c.img(searchPlus, 211, 70);
            if (nav == 1 && selected < 0)
                c.drawSelectionGlow(70, 66, 169, 23);
        }
        for (int slot = 0; slot < rows(); slot++) {
            int i = page * rows() + slot, y = 66 + (friendsSearchTab() ? 23 : 0) + slot * 23;
            if (i >= count)
                continue;
            c.img((tab == 2 ? c.botSex(i) : sex[i]) == 1 ? female : person, 74, y + 2);
            c.drawLevel(rowExperience(i), 90, y + 2);
            // One line per player: name -> full account ID -> status dot.
            // Reserve ID + dot space first. Only long names may be truncated.
            final int textX = 116;
            if (tab == 2) {
                c.pcText(c.pcShort(PhoneCanvas.BOT_NAMES[i], 78), textX, y + 8);
            } else {
                String idText = " ID:" + ids[i];
                String fullName = names[i] == null ? "" : names[i];
                int nameSpace = 191 - textX - c.pcWidth(idText) - 8;
                int dot;
                if (nameSpace >= 21) {
                    // Typical IDs fit alongside the (potentially shortened) name.
                    String name = c.pcShort(fullName, nameSpace);
                    c.pcText(name, textX, y + 8);
                    int idX = textX + c.pcWidth(name);
                    c.pcText(idText, idX, y + 8);
                    dot = idX + c.pcWidth(idText) + 2;
                } else {
                    // Large numeric IDs must remain complete: use the second
                    // line instead of pushing the ID into the action button.
                    c.pcText(c.pcShort(fullName, 75), textX, y + 2);
                    c.pcText(idText, textX, y + 12);
                    dot = textX + c.pcWidth(idText) + 2;
                }
                // Unread private message takes precedence over online green.
                boolean messageUnread = friendsPopup && tab == 0 && net.chat.unreadFrom(ids[i]);
                c.g.setColor(messageUnread ? 0x681515 : online[i] ? 0x174a18 : 0x555555);
                c.g.fillArc(c.ox + dot * c.s, c.oy + (y + 9) * c.s,
                        6 * c.s, 6 * c.s, 0, 360);
                c.g.setColor(messageUnread ? 0xff4242 : online[i] ? 0x66ef49 : 0xb3b3b3);
                c.g.fillArc(c.ox + (dot + 1) * c.s, c.oy + (y + 10) * c.s,
                        4 * c.s, 4 * c.s, 0, 360);
            }
            c.img(popupInvite, 198, y + 3);
            c.pcCenter(friendsPopup ? (tab == 3 ? "Nhận" : tab == 0 ? "Xem" : "Kết bạn")
                    : (tab == 2 && !offlineInvite && botAlreadyInRoom(i) ? "Đã có" : "Mời"), 218, y + 8);
            if (nav == 1 && selected == slot)
                c.drawSelectionGlow(70, y, 169, 23);
        }
        c.img(scrollTrack, 240, 80);
        c.img(arrowUp, 240, 66);
        c.img(arrowDown, 240, 191);
        int pages = Math.max(1, (count + rows() - 1) / rows());
        c.img(scrollThumb, 241, 81 + (pages <= 1 ? 0 : page * 88 / (pages - 1)));
        c.img(popupRefresh, 70, 208);
        c.pcCenter("Danh sách tạo mới", 120, 214);
        c.pcCenter((page + 1) + "/" + Math.max(1, (count + rows() - 1) / rows()), 211, 214);
        if (count == 0)
            c.pcCenter(emptyText(), 158, 126);
        if (nav == 2) {
            if (footer == 2)
                c.drawSelectionGlow(69, 207, 102, 22);
            else
                c.drawSelectionGlow(239, footer == 0 ? 66 : 191, 12, 15);
        }
    }

    void popupTab(int index) {
        if (friendsPopup)
            tab = index == 0 ? 0 : index == 1 ? 3 : 1;
        else
            tab = INVITE_TABS[index];
        page = 0;
        selected = friendsSearchTab() ? -1 : 0;
        refresh();
    }

    void popupPage(int delta) {
        int pages = Math.max(1, (count + rows() - 1) / rows());
        page = (page + pages + delta) % pages;
        selected = friendsSearchTab() ? -1 : 0;
        refresh();
    }

    void popupKey(int key, int dir, boolean ok) {
        if (key == -7) {
            opened = false;
            if (offlineInvite) {
                offlineInvite = false;
                if (c.mode != 19 && !c.offlineLobby.waiting)
                    c.mode = 10;
            }
            return;
        }
        if (key == '#') {
            popupTab((inviteTabIndex() + 1) % 3);
            return;
        }
        if (dir != 0) {
            if (nav == 0) {
                if (dir == 1 || dir == 2)
                    popupTab((inviteTabIndex() + (dir == 1 ? 2 : 1)) % 3);
                else if (dir == 8)
                    nav = 1;
            } else if (nav == 1) {
                if (dir == 4) {
                    if (selected == (friendsSearchTab() ? -1 : 0))
                        nav = 0;
                    else
                        selected--;
                } else if (dir == 8) {
                    if (selected >= Math.min(rows() - 1, count - page * rows() - 1)) {
                        nav = 2;
                        footer = 2;
                    } else
                        selected++;
                } else
                    popupPage(dir == 1 ? -1 : 1);
            } else {
                if (dir == 4)
                    nav = 1;
                else if (dir == 1 || dir == 2)
                    footer = (footer + (dir == 1 ? 2 : 1)) % 3;
            }
        } else if (ok || key == -6) {
            if (nav == 0)
                nav = 1;
            else if (nav == 1)
                choose();
            else if (footer == 2) {
                page = selected = 0;
                refresh();
            } else
                popupPage(footer == 0 ? -1 : 1);
        }
    }

    void popupPointer(int x, int y) {
        if (x >= 233 && x < 254 && y >= 14 && y < 33) {
            opened = false;
            if (offlineInvite) {
                offlineInvite = false;
                if (c.mode != 19 && !c.offlineLobby.waiting)
                    c.mode = 10;
            }
            return;
        }
        if (x < 60 || x >= 260 || y < 8 || y >= 233)
            return;
        if (y >= 41 && y < 62 && x >= 70 && x < 235) {
            popupTab(Math.min(2, (x - 70) / 55));
            nav = 0;
            return;
        }
        if (x >= 239 && y >= 65 && y < 80) {
            popupPage(-1);
            return;
        }
        if (x >= 239 && y >= 190 && y < 205) {
            popupPage(1);
            return;
        }
        if (y >= 208 && x >= 70 && x < 172) {
            nav = 2;
            footer = 2;
            page = selected = 0;
            refresh();
            return;
        }
        if (x >= 239 && x < 251 && y >= 80 && y < 190) {
            int pages = Math.max(1, (count + rows() - 1) / rows());
            page = Math.min(pages - 1, (y - 80) * pages / 110);
            selected = 0;
            return;
        }
        if (x >= 70 && x < 239 && y >= 66 && y < 204) {
            nav = 1;
            if (friendsSearchTab() && y < 89) {
                selected = -1;
                id();
                return;
            }
            selected = (y - 66 - (friendsSearchTab() ? 23 : 0)) / 23;
            choose();
        }
    }

    void editSearch() {
        c.typing.field("Tìm bạn bằng tên hoặc ID", searchQuery, 40, false, false,
                52, 103, 216, new InlineText.Done() {
                    public void accept(String value) {
                        searchQuery = value;
                        runSearch();
                    }
                });
    }

    boolean botAlreadyInRoom(int botId) {
        if (botId < 0 || botId >= PhoneCanvas.BOT_NAMES.length || net.roomId <= 0 || net.phase != 0)
            return false;
        String name = PhoneCanvas.BOT_NAMES[botId];
        for (int i = 0; i < net.count; i++)
            if (net.present[i] && net.bots[i] && name.equals(net.names[i]))
                return true;
        return false;
    }

    void choose() {
        if (friendsSearchTab() && selected < 0) {
            id();
            return;
        }
        int i = page * rows() + selected;
        if (i < 0 || i >= count)
            return;
        if (offlineInvite) {
            if (tab == 2) {
                if (c.offlineLobby.waiting) {
                    c.offlineLobby.inviteBot(i);
                    return;
                }
                c.botChoice = i;
                if (c.mode == 19) {
                    c.dungeon.inviteOfflineBot(i);
                    return;
                }
                c.chooseRoomBot();
                opened = offlineInvite = false;
            }
            return;
        }
        if (actionLoading || profileLoading)
            return;
        if (tab == 2) {
            if (net.roomKind == 1) {
                c.message("Đấu đơn chỉ đấu với người thật.");
                return;
            }
            if (!inviting) {
                c.message("Mở Mời trong phòng để chọn AI.");
                return;
            }
            if (botAlreadyInRoom(i)) {
                c.message(PhoneCanvas.BOT_NAMES[i] + " đã có trong phòng");
                return;
            }
            bot = i;
            net.request("allyai");
            return;
        }
        target = ids[i];
        if (friendsPopup) {
            if (tab == 0) {
                viewing = profileLoading = true;
                profileError = "";
                itemInfo = false;
                pendingOp = "playerinfo";
                return;
            }
            action = tab == 3 ? 1 : 0;
            actionLoading = true;
            c.popup.notice("Bạn bè", action == 1 ? "Đang đồng ý kết bạn..." : "Đang gửi lời mời...");
            pendingOp = "friend";
            return;
        }
        if (tab == 0 && !inviting) {
            c.message("ID " + target + (online[i] ? " • Online" : " • Offline"));
            return;
        }
        if (tab == 3) {
            action = 1;
            net.request("friend");
        } else if (inviting) {
            net.request("invite");
        } else {
            action = 0;
            net.request("friend");
        }
    }

    void key(int key, int dir, boolean ok) {
        if (searching) {
            searchKey(key, dir, ok);
        } else if (viewing) {
            if (key == -7 || key == '0') {
                closeInfo();
            } else if (key == 'a' || key == 'A') {
                flipInfoView();
            } else if (infoAchievementView) {
                infoScroll = BattleAchievements.moveScroll(infoScroll, dir);
            } else if (!profileLoading && profileError.length() == 0) {
                if (dir != 0)
                    infoMove(dir);
                else if (key == -6 || ok)
                    infoToggle();
            }
        } else if (friendsPopup && (key == 'i' || key == 'I')) {
            id();
        } else {
            popupKey(key, dir, ok);
        }
    }

    void pointer(int x, int y) {
        if (searching) {
            searchPointer(x, y);
            return;
        }
        if (viewing) {
            if (infoAchievementView ? BattleAchievements.closeHit(x, y) : x >= 209 && x < 231 && y >= 12 && y < 33) {
                closeInfo();
                return;
            }
            if (infoToggleHit(x, y)) {
                flipInfoView();
                return;
            }
            if (infoAchievementView) {
                if (BattleAchievements.listHit(x, y)) {
                    if (x >= BattleAchievements.BAR_X)
                        infoScroll = BattleAchievements.touchScroll(infoScroll, y);
                    else
                        infoDragY = y;
                }
                return;
            }
            if (profileLoading || profileError.length() > 0)
                return;
            for (int n = 8; n < 10; n++) {
                int[] b = infoBox(n);
                if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
                    infoFocus = n;
                    infoToggle();
                    return;
                }
            }
            int[] faceBox = infoBox(FACE_SLOT);
            if (infoHas(FACE_SLOT) && x >= faceBox[0] && x < faceBox[0] + faceBox[2]
                    && y >= faceBox[1] && y < faceBox[1] + faceBox[3]) {
                if (infoFocus == FACE_SLOT)
                    infoToggle();
                else {
                    infoFocus = FACE_SLOT;
                    itemInfo = false;
                }
                return;
            }
            int[] wingBox = infoBox(7);
            if (infoWing >= 0 && x >= wingBox[0] && x < wingBox[0] + wingBox[2]
                    && y >= wingBox[1] && y < wingBox[1] + wingBox[3]) {
                infoFocus = 7;
                itemInfo = !itemInfo;
                return;
            }
            for (int n = 0; n < 7; n++) {
                int[] b = infoBox(n);
                if (x >= b[0] && x < b[0] + b[2]
                        && y >= b[1] && y < b[1] + b[3]
                        && infoIcons[BagScreen.WORN[n]] != null) {
                    if (infoFocus == n)
                        infoToggle();
                    else {
                        infoFocus = n;
                        itemInfo = false;
                    }
                    return;
                }
            }
        } else {
            popupPointer(x, y);
        }
    }

    void pulse(DataInputStream in) throws IOException {
        int room = in.readInt();
        String from = in.readUTF();
        if (room == 0) {
            inviteSeen = 0;
            return;
        }
        if (net.soloSearching())
            return;
        if (room == inviteSeen)
            return;
        inviteSeen = room;
        Image portrait = null;
        String name = from;
        int level = 1;
        if (net.playerUiCap && in.readBoolean()) {
            name = in.readUTF();
            int sex = in.readUnsignedByte(), skin = in.readUnsignedByte(), mask = in.readUnsignedByte();
            int[] look = new int[6];
            for (int i = 0; i < 6; i++)
                look[i] = in.readUnsignedByte();
            level = Progression.level(in.readInt());
            portrait = c.equipmentPreview(sex, skin, (mask & 2) == 0, look, mask, 48, 60);
        }
        c.popup.playerNotice("Mời vào đội",
                (portrait == null ? from + " mời bạn vào phòng #" : "Mời bạn vào phòng #") + room, portrait, name,
                level, new String[] { "Vào đội", "Từ chối" }, NativePopup.INVITE_TEAM);
    }

    boolean respond(boolean acceptInvite) {
        if (acceptInvite && c.requireWeapon())
            return false;
        answer = acceptInvite;
        return net.request("inviteanswer");
    }

    void invited(String message) {
        String heading = net.operation.equals("friend") ? "Bạn bè" : "Mời bạn bè";
        for (int i = 0; i < count; i++)
            if (ids[i] == target) {
                try {
                    Image hero = c.equipmentPreview(sex[i], skin[i], custom[i], looks[i], masks[i], 48, 60);
                    c.popup.playerNotice(heading, message, hero, names[i], Progression.level(experience[i]),
                            new String[] { "Đóng" }, 0);
                    return;
                } catch (IOException ignored) {
                }
            }
        c.popup.notice(heading, message);
    }

    void id() {
        searching = true;
        searchFocus = 0;
    }

    void runSearch() {
        searchQuery = searchQuery.trim();
        if (searchQuery.length() == 0) {
            c.popup.notice("Tìm bạn", "Hãy nhập tên hoặc ID.");
            return;
        }
        searching = false;
        tab = 4;
        page = selected = 0;
        refresh();
    }

    void searchKey(int key, int dir, boolean ok) {
        if (key == -7) {
            searching = false;
            return;
        }
        if (key == 8 || key == 127 || key == -8) {
            if (searchQuery.length() > 0)
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            return;
        }
        if (key >= 32 && key <= 126) {
            if (searchQuery.length() < 40)
                searchQuery += (char) key;
            searchFocus = 0;
            return;
        }
        if (dir != 0) {
            searchFocus = dir == 4 || dir == 1 ? 0 : 1;
            return;
        }
        if (ok || key == -6) {
            if (searchFocus == 0)
                editSearch();
            else
                runSearch();
        }
    }

    void searchPointer(int x, int y) {
        if (x >= 263 && x < 285 && y >= 57 && y < 78) {
            searching = false;
            return;
        }
        if (x >= 50 && x < 270 && y >= 99 && y < 123 || x >= 58 && x < 120 && y >= 153 && y < 176)
            editSearch();
        else if (x >= 200 && x < 263 && y >= 153 && y < 176)
            runSearch();
    }

    public void commandAction(Command cmd, Displayable screen) {
        answer = cmd == accept;
        net.request("inviteanswer");
        Display.getDisplay(c.app).setCurrent(c);
    }
}
