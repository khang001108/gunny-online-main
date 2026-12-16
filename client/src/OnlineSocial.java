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
        Image hero = c.equipmentPreview(sex, skin, (mask & 2) == 0, look, mask, c.wideLayout != null ? 64 : 60, c.wideLayout != null ? 80 : 75);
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
        int top=profileWide()&&!infoAchievementView?5:12;
        return x>=at&&x<at+41&&y>=top&&y<top+20;
    }

   void drawInfoToggle(){
        if(infoToggleIcon==null){
            Image icon=c.combatRoomArt("achievement-cap");
            if(icon!=null)
                infoToggleIcon=NativeUi.fit(icon,16*c.s,16*c.s,0);
        }

        int at=infoAchievementView?110:147;
        c.img(infoToggleIcon,at,13);
        if(c.presentation.showKeyHints)c.pcText("(A)",at+17,17);
    }

    void drawInfoChrome(String title) {
        c.img(infoFrame, 87, 8);
        c.pcText(title, 98, 17);
        c.img(c.bag.close, 209, 12);
        drawInfoToggle();
    }

    void drawFriendAchievements() {
        if(c.wideLayout!=null){boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
            try{c.battleAchievements.chrome("Thông tin");
                drawInfoToggle();c.battleAchievements.drawList(infoTitles,infoTitlesKnown,infoScroll);c.battleAchievements.drawMatchStats(infoResults,infoResultsKnown);
                c.wideLayout.control(110,12,41,20,110,7,41,22);
                if(!infoTitlesKnown)c.pcText("Cập nhật server",61,159);
            }finally{c.wideLayout.direct=old;}return;}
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

    boolean profileWide(){return c.wideLayout!=null;}

    // Same surrounding equipment arrangement as BagScreen V27. Gender preview
    // remains inside this narrow popup, beside the wing and below the hero.
    int[] infoBox(int n) {
        boolean wide=profileWide();
        int top=wide?38:63, step=wide?25:27, h=wide?24:27, w=wide?24:25;
        int bottom=top+3*step;
        if(n==FACE_SLOT)return new int[]{197,top+(wide?2:3)*step,w,h};
        if(n==7)return new int[]{127,bottom,w,h};
        if(n==8||n==9)return wide?new int[]{n==9?153:174,bottom+7,20,16}:new int[]{n==9?155:176,bottom+13,19,14};
        if(n>=0&&n<7){
            int row=n<4?n:n==6?(wide?3:2):n-4;
            return new int[]{n<4?100:197,top+row*step,w,h};
        }
        return new int[]{0,0,0,0};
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

    Image infoStats, infoWideFrame, infoWideSkin, infoWideLeather, infoWideSlot, infoLegacyLeather;
    Image infoMale, infoFemale, infoLevelSource, infoLevel;

    void loadProfileArt(){
        c.bag.load();
        if(infoFrame==null)infoFrame=c.combatRoomArt("friend763-frame");
        if(infoMale==null)infoMale=NativeUi.fit(c.bag.male,(profileWide()?20:19)*c.s,(profileWide()?16:14)*c.s,2*c.s);
        if(infoFemale==null)infoFemale=NativeUi.fit(c.bag.female,(profileWide()?20:19)*c.s,(profileWide()?16:14)*c.s,2*c.s);
        if(profileWide()){
            if(infoWideFrame==null)infoWideFrame=NativeUi.fit(infoFrame,147*c.s,176*c.s,5*c.s);
            if(infoWideSlot==null)infoWideSlot=NativeUi.fit(c.bag.slot,24*c.s,24*c.s,2*c.s);
            if(infoWideSkin==null){
                int bottom=Math.min(214,c.bag.frame.getHeight()/c.s-3),split=Math.min(185,bottom-12);
                infoWideSkin=c.bag.bagSlice(8,31,133,split-31,133,114);
                infoWideLeather=c.bag.bagSlice(8,split,133,bottom-split,133,37);
            }
            c.bag.loadStats360();
        }else{
            c.bag.loadLegacyStats();
            // Own this cached strip instead of depending on the bag's private layout state.
            if(infoLegacyLeather==null&&c.bag.frame!=null){
                int bottom=Math.min(214,c.bag.frame.getHeight()/c.s-3);
                int split=Math.min(185,bottom-12);
                infoLegacyLeather=c.bag.bagSlice(8,split,133,bottom-split,133,47);
            }
        }
    }

    void profileText(String text,int x,int y,int width){c.bag.small360(text,x,y,width);}

    void profileStatText(String value,int x,int y,int w){if(!profileWide()&&c.pcWidth(value)<=w)c.pcCenter(value,x,y);else profileText(value,x,y,w-2);}

    void profileStats(){
        boolean wide=profileWide();
        Image field=wide?c.bag.wideStatField:c.bag.legacyStatField;
        Image paper=wide?c.bag.wideStatPaper:c.bag.legacyStatPaper;
        Image hpArt=wide?c.bag.wideHpMeter:c.bag.legacyHpMeter;
        Image mpArt=wide?c.bag.wideMpMeter:c.bag.legacyMpMeter;
        int y=wide?140:182, step=wide?11:12, offset=84, w=wide?44:42;
        int[] gear=ForgeRules.gear(infoMask,infoWeapon,infoForge,infoSex,infoLook[0],infoLook[1],infoLook[4]);
        int hp=Progression.maxHp(infoExp,Progression.growth(infoExp,1)+gear[1],VipRules.hp(infoWing));
        int energy=Progression.energy(infoExp);
        if(wide){c.bag.drawSharedStats360(offset,infoExp,infoVip,gear,hp,energy);return;}
        String[] labels={"AT","DEF","LUK"};
        c.img(paper,offset+(wide?11:15),wide?139:180);
        for(int i=0;i<3;i++){
            int row=y+i*step;
            if(wide)profileText(labels[i],offset+22,row+1,20);else c.pcText(labels[i],offset+14,row+1);
            int x=offset+(wide?33:35);
            c.img(field,x,row);
            profileStatText(String.valueOf(Progression.growth(infoExp,i)+gear[i]),x+w/2,row+1,w-2);
        }
        c.vip.badge(infoVip,offset+77,y-1);
        int x=offset+98;
        c.img(field,x,y);
        profileStatText(VipRules.need(infoVip)==0?"MAX":VipRules.within(infoVip)+"/"+VipRules.need(infoVip),x+w/2,y+1,w-2);
        if(wide)profileText("HP",offset+88,y+step+1,20);else c.pcText("HP",offset+79,y+step+1);
        c.img(hpArt==null?field:hpArt,x,y+step);
        profileStatText(String.valueOf(hp),x+w/2,y+step+1,w-2);
        if(wide)profileText("MP",offset+88,y+2*step+1,20);else c.pcText("MP",offset+79,y+2*step+1);
        c.img(mpArt==null?field:mpArt,x,y+2*step);
        profileStatText(String.valueOf(energy),x+w/2,y+2*step+1,w-2);
    }

    void profileSlot(int n){
        int[] b=infoBox(n);int x=b[0],y=b[1];
        c.img(profileWide()?infoWideSlot:c.bag.slot,x,y);
        int k=n==FACE_SLOT?7:n==7?-1:BagScreen.WORN[n];
        Image icon=k<0?(infoWing>=0?c.vip.wingIcon(infoWing):null):infoIcons[k];
        c.clip(x+1,y+1,b[2]-2,b[3]-2);
        if(icon!=null)c.img(icon,x+1,y+1);
        else profileText(k<0?"Cánh":k==0?"Vũ khí":k==1?"Bộ":k==2?"Áo":k==3?"Nón":k==4?"Tóc":k==5?"Mắt":k==6?"Kính":"Mặt",x+b[2]/2,y+(b[3]-8)/2,b[2]-2);
        c.all();
    }

    void drawProfileBody(){
        boolean wide=profileWide();
        if(wide){
            c.img(infoWideFrame,87,2);
            c.pcText("Thông tin",98,10);
            c.img(c.bag.close,209,5);
            if(infoToggleIcon==null){Image art=c.combatRoomArt("achievement-cap");if(art!=null)infoToggleIcon=NativeUi.fit(art,16*c.s,16*c.s,0);}
            c.img(infoToggleIcon,147,6);if(c.presentation.showKeyHints)c.pcText("(A)",164,10);
        }else drawInfoChrome("Thông tin");
        if(profileLoading||profileError.length()>0){c.pcCenter(profileLoading?"Đang tải...":profileError,161,wide?84:110);return;}
        if(wide){c.img(infoWideSkin,95,24);c.img(infoWideLeather,95,138);}
        else c.img(infoLegacyLeather,95,177);
        // Keep the animated ring away from the name and equipment hitboxes.
        c.clip(124,wide?38:57,74,wide?91:86);
        c.vip.back(infoVip,infoWing,160,wide?114:143,0,false);
        c.img(infoHero,wide?128:130,wide?38:68);
        c.all();
        c.pcCenter(c.pcShort(infoName,69),160,wide?26:42);
        Image level=c.levelIcon(infoExp);
        if(level!=infoLevelSource){infoLevelSource=level;infoLevel=level==null?null:NativeUi.fit(level,18*c.s,18*c.s,0);}
        c.img(infoLevel,176,wide?41:57);
        for(int n=0;n<8;n++)profileSlot(n);
        profileSlot(FACE_SLOT);
        int[] male=infoBox(9),female=infoBox(8);
        c.img(infoMale,male[0],male[1]);c.img(infoFemale,female[0],female[1]);
        profileStats();
        int[] b=infoBox(infoFocus);
        if(infoHas(infoFocus))c.drawItemSelection(b[0],b[1],b[2],b[3],itemInfo);
    }

    void drawInfo() {
        c.bag.load();
        if(infoFrame==null)infoFrame=c.combatRoomArt("friend763-frame");
        c.all();c.img(c.lobbyBackground,0,0);
        if(infoAchievementView){drawFriendAchievements();c.all();return;}
        loadProfileArt();
        boolean wide=profileWide(),previous=wide&&c.wideLayout.direct;
        if(wide)c.wideLayout.direct=true;
        try{drawProfileBody();}finally{if(wide)c.wideLayout.direct=previous;c.all();}
        // Use native screen hit coordinates for the profile only. Achievements
        // and the existing tooltip renderer retain their original layout path.
        if(wide)c.wideLayout.control(0,0,320,180,0,0,320,180);
        if(profileLoading||profileError.length()>0||!itemInfo||!infoHas(infoFocus))return;
        int[] b=infoBox(infoFocus);
        if(wide)b=new int[]{b[0],b[1]*4/3,b[2],b[3]};
        if(infoFocus==7)c.tooltip.goods(c.vip.wingName(infoWing),"Cánh","+"+VipRules.hp(infoWing)+" HP khi trang bị.",b);
        else if(infoFocus==FACE_SLOT){String name=infoSex==0?MaleFaceCatalog.NAMES[infoLook[5]]:FemaleFaceCatalog.NAMES[infoLook[5]];c.tooltip.goods(name,"Mặt","Đang trang bị",b);}
        else if(infoFocus<7){int k=BagScreen.WORN[infoFocus],item=k==0?infoWeapon:k==1?infoSkin:infoLook[k-2];c.tooltip.draw(k,item,b,"Đang trang bị",infoSex,infoRanks[ForgeRules.index(infoSex,k,item)]);}
        if(wide)c.wideLayout.control(0,0,320,180,0,0,320,180);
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
        infoWideFrame=infoWideSkin=infoWideLeather=infoWideSlot=infoLegacyLeather=infoMale=infoFemale=infoLevel=infoLevelSource=null;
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
        return tab == 2 ? (offlineInvite && !c.onlineAccount() ? Progression.matchedBotExperience(index, c.experience) : Progression.botExperience(index)) : experience[index];
    }

    // The old four-tab full-screen list has been retired. Always use the
    // same compact popup for friends, lobby players, requests, and invitations.
    void draw() {
        if (searching) {
            drawInvitePopup();
            if(c.wideLayout!=null)drawSearch360();else c.popup.renderInput("Tìm kiếm bạn bè", searchQuery, searchFocus);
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

    WideModalArt list360Art;Image list360Frame,list360Border;
    Image search360Frame;
    void drawSearch360(){WideModalArt a=list360Art;boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{if(search360Frame==null)search360Frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),240,102,c.s);
            c.img(search360Frame,40,39);c.pcText("Tìm kiếm bạn bè",51,47);a.img(close,256,43,19,19);
            c.pcText("Tên hoặc ID",51,69);a.img("auth714-input",51,82,218,20);c.pcText(c.pcShort(searchQuery.length()==0?"Nhập tên hoặc ID...":searchQuery,205),56,87);
            c.button("Nhập",58,112,64,19,searchFocus==0);c.button("Tìm",198,112,64,19,searchFocus==1);
            a.blank();a.map(256,43,19,19,263,57,22,21);a.map(51,82,218,20,50,99,220,24);a.map(58,112,64,19,58,153,62,23);a.map(198,112,64,19,200,153,63,23);
        }finally{c.wideLayout.direct=old;}}
    void drawInvite360(){
        if(list360Art==null)list360Art=new WideModalArt(c);WideModalArt a=list360Art;
        if(list360Frame==null)list360Frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),216,174,c.s);
        boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{c.all();c.img(list360Frame,52,3);c.pcCenter(friendsPopup?"Bạn bè":"Mời",160,11);a.img(close,244,6,19,19);
            a.blank();a.map(244,6,19,19,233,14,21,19);
            String[] labels=friendsPopup?FRIEND_TAB_LABELS:INVITE_TAB_LABELS;
            for(int n=0;n<3;n++){int x=60+n*64;a.img(popupTab,x,28,61,18);c.pcCenter(labels[n],x+30,32);if(inviteTabIndex()==n)c.drawSelectionGlow(x,28,61,18);a.map(x,28,61,18,70+n*55,41,55,21);}
            int top=48;
            if(list360Border==null&&popup!=null){int iw=popup.getWidth()/c.s,ih=popup.getHeight()/c.s;int sx=8,sy=55,sw=iw-16,sh=Math.min(140,ih-sy-18);if(sw>0&&sh>0)list360Border=NativeUi.fit(Image.createImage(popup,sx*c.s,sy*c.s,sw*c.s,sh*c.s,0),198*c.s,105*c.s,3*c.s);}
            c.img(list360Border,58,47);
            if(friendsSearchTab()){c.pcText("Tìm kiếm bạn bè",65,51);a.img(searchPlus,225,49,17,15);a.map(60,48,183,18,70,66,169,23);top+=18;}
            int pages=Math.max(1,(count+rows()-1)/rows());
            for(int slot=0;slot<rows();slot++){int i=page*rows()+slot,y=top+slot*17;
                c.rect(61,y,182,17,slot%2==0?0xd9bc79:0xe2a44c);
                if(i>=count)continue;
                a.img((tab==2?c.botSex(i):sex[i])==1?female:person,62,y+1,13,15);
                a.img(c.levelIcon(rowExperience(i)),77,y,17,17);
                if(tab==2)c.pcText(c.pcShort(PhoneCanvas.BOT_NAMES[i],97),96,y+3);
                else{String id=" ID:"+ids[i],name=c.pcShort(names[i],Math.max(0,104-c.pcWidth(id)));if(c.pcWidth(id)<=104)c.pcText(name+id,96,y+3);else c.pcText(c.pcShort(id,104),96,y+3);c.oval(201,y+6,4,4,friendsPopup&&tab==0&&net.chat.unreadFrom(ids[i])?0xff4242:online[i]?0x60d548:0x999999);}
                a.img(popupInvite,208,y+1,34,15);c.pcCenter(friendsPopup?(tab==3?"Nhận":tab==0?"Xem":"Kết bạn"):(tab==2&&!offlineInvite&&botAlreadyInRoom(i)?"Đã có":"Mời"),225,y+3);
                if(nav==1&&selected==slot)c.drawSelectionGlow(60,y,183,17);
                a.map(60,y,183,17,70,66+(friendsSearchTab()?23:0)+slot*23,169,23);
            }
            c.line(59,47,259,47,0x51331d);c.line(59,47,59,151,0x51331d);c.line(59,151,259,151,0x51331d);c.line(259,47,259,151,0x51331d);
            a.img(arrowUp,246,49,10,11);a.img(scrollTrack,246,60,10,78);a.img(arrowDown,246,138,10,11);a.img(scrollThumb,247,61+(pages<=1?0:page*58/(pages-1)),8,18);
            a.map(246,49,10,11,239,65,12,15);a.map(246,60,10,78,239,80,12,110);a.map(246,138,10,11,239,190,12,15);
            a.img(popupRefresh,60,154,106,18);c.pcCenter("Danh sách tạo mới",113,158);c.pcCenter((page+1)+"/"+pages,224,158);a.map(60,154,106,18,70,208,102,22);
            if(count==0)c.pcCenter(emptyText(),153,93);
        }finally{c.wideLayout.direct=old;}
    }
    void drawInvitePopup() {
        popupLoad();if(c.wideLayout!=null){drawInvite360();return;}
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

    // Capture rows before pointerPressed can invite/open a player. Only a tap
    // dispatches the old action; a drag changes page without polling the server.
    private int listDownX, listDownY, listTapX, listTapY, listDownTab;
    private boolean listTouch, listMoved, listTrack;
    boolean listPress(int rawX,int rawY,int mappedX,int mappedY){
        listTouch=false;
        if(!opened||viewing||searching||!inviting)return false;
        boolean wide=c.wideLayout!=null;
        int top=wide?48:66, left=wide?60:70, right=wide?243:239, bottom=wide?150:204;
        int trackX=wide?246:239, trackTop=wide?60:80, trackEnd=wide?138:190;
        listTrack=rawX>=trackX&&rawX<trackX+(wide?10:12)&&rawY>=trackTop&&rawY<trackEnd;
        if(!listTrack&&!(rawX>=left&&rawX<right&&rawY>=top&&rawY<bottom))return false;
        listTouch=true;listMoved=false;listDownX=rawX;listDownY=rawY;listTapX=mappedX;listTapY=mappedY;listDownTab=tab;
        if(listTrack)listDrag(rawX,rawY);
        return true;
    }
    boolean listDrag(int x,int y){
        if(!listTouch)return false;
        if(!opened||viewing||searching||tab!=listDownTab){listMoved=true;return true;}
        boolean wide=c.wideLayout!=null;
        if(listTrack){page=ListSwipe.track(y,wide?60:80,wide?137:189,count,rows());listMoved=true;}
        else if(!listMoved&&ListSwipe.swipe(x-listDownX,y-listDownY,wide?10:14)){
            page=ListSwipe.page(page,y<listDownY?1:-1,count,rows());listMoved=true;
        }else return true;
        nav=1;selected=friendsSearchTab()?-1:0;
        return true;
    }
    boolean listRelease(int x,int y){
        if(!listTouch)return false;
        listDrag(x,y);listTouch=false;
        int threshold=c.wideLayout!=null?10:14;
        if(!listMoved&&!listTrack&&opened&&!viewing&&!searching&&tab==listDownTab&&Math.abs(x-listDownX)<threshold&&Math.abs(y-listDownY)<threshold)popupPointer(listTapX,listTapY);
        return true;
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
            if (infoAchievementView ? BattleAchievements.closeHit(x, y) : x >= 209 && x < 231 && y >= (profileWide()?5:12) && y < (profileWide()?26:33)) {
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
