import java.io.*;
import javax.microedition.lcdui.*;

final class Ranking793 {
    final PhoneCanvas c;
    boolean opened;
    int count, selected;
    long poll;

    final int[] id = new int[128], xp = new int[128], weapon = new int[128], damage = new int[128], wins = new int[128];
    final String[] names = new String[128];
    final int[] sex = new int[128], skin = new int[128], mask = new int[128];
    final boolean[] custom = new boolean[128];
    final int[][] look = new int[128][6];

    Image frame, title, close;
    final Image[] heads = new Image[128], levels = new Image[128], weapons = new Image[WeaponCatalog.COUNT];

    Ranking793(PhoneCanvas c) {
        this.c = c;
    }

    void releaseArt() {
        frame = title = close = rank360Frame = null;rank360Art=null;
        for (int i = 0; i < 128; i++) levels[i] = heads[i] = null;
        for (int i = 0; i < weapons.length; i++) weapons[i] = null;
    }

    void open() {
        if (!c.onlineAccount()) {
            opened=true;selected=0;releaseArt();count=BotRoster.COUNT+1;
            for(int i=0;i<count;i++){int b=i-1;id[i]=-i-1;names[i]=i==0?c.playerName:BotRoster.NAMES[b];xp[i]=i==0?c.experience:Progression.matchedBotExperience(b,c.experience);sex[i]=i==0?c.gender:BotRoster.SEX[b];skin[i]=i==0?c.skin:BotRoster.SKIN[b];weapon[i]=i==0?c.equipped:BotRoster.WEAPON[b];wins[i]=i==0?c.wins:0;damage[i]=0;custom[i]=i==0?c.customLook:BotRoster.custom(b);mask[i]=i==0?c.visualMask():BotRoster.mask(b);int[] l=i==0?c.look:BotRoster.look(b);System.arraycopy(MaleFaceCatalog.parts(l),0,look[i],0,6);}
            for(int i=0;i<count-1;i++)for(int j=i+1;j<count;j++)if(xp[j]>xp[i]){swap(id,i,j);swap(xp,i,j);swap(weapon,i,j);swap(damage,i,j);swap(wins,i,j);swap(sex,i,j);swap(skin,i,j);swap(mask,i,j);String nm=names[i];names[i]=names[j];names[j]=nm;boolean cu=custom[i];custom[i]=custom[j];custom[j]=cu;int[] l=look[i];look[i]=look[j];look[j]=l;}
            return;
        }
        opened = true;
        selected = 0;
        c.net.request("ranking");
    }

    static void swap(int[] a,int i,int j){int v=a[i];a[i]=a[j];a[j]=v;}
    void read(DataInputStream in) throws IOException {
        int n = in.readUnsignedShort();
        if (n > 128) throw new IOException("Sai danh sách xếp hạng");
        for (int i = 0; i < n; i++) {
            id[i] = in.readInt();
            xp[i] = in.readInt();
            names[i] = in.readUTF();
            weapon[i] = in.readUnsignedByte();
            damage[i] = in.readInt();
            wins[i] = in.readInt();
        }
        if (in.available() > 0) {
            int portraits = in.readUnsignedShort();
            if (portraits != n) throw new IOException("Sai ảnh xếp hạng");
            for (int i = 0; i < n; i++) {
                sex[i] = in.readUnsignedByte();
                skin[i] = in.readUnsignedByte();
                custom[i] = in.readBoolean();
                mask[i] = in.readUnsignedByte();
                for (int k = 0; k < 6; k++) look[i][k] = in.readUnsignedByte();
                if (sex[i] > 1 || !GarmentCatalog.valid(sex[i], 1, skin[i]))
                    throw new IOException("Sai ảnh nhân vật xếp hạng");
            }
        }
        for (int i = 0; i < n; i++) levels[i] = heads[i] = null;
        count = n;
        selected = Math.min(selected, Math.max(0, n - 1));
        poll = System.currentTimeMillis();
    }

    WideModalArt rank360Art;Image rank360Frame;
    void draw360(){
        if(rank360Art==null)rank360Art=new WideModalArt(c);WideModalArt a=rank360Art;
        if(rank360Frame==null)rank360Frame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),308,174,c.s);
        if(close==null)close=c.combatRoomArt("bag715-close");boolean old=c.wideLayout.direct;c.wideLayout.direct=true;
        try{c.all();c.img(rank360Frame,6,3);c.pcCenter("Xếp hạng",160,11);a.img(close,289,6,19,19);a.blank();a.map(289,6,19,19,285,10,21,21);
            c.rect(16,30,288,17,0x987342);String[] labels={"#","Cấp","Tên","Vũ khí","Dame","Thắng"};int[] xx={20,37,86,157,214,267};for(int i=0;i<6;i++)c.pcText(labels[i],xx[i],33);
            int first=selected/6*6;
            for(int row=0;row<6&&first+row<count;row++){int i=first+row,y=48+row*18;
                c.pcText(""+(i+1),20,y+3);a.img(c.levelIcon(xp[i]),36,y,17,17);
                if(heads[i]==null)try{heads[i]=head(i);}catch(IOException ignored){}a.img(heads[i],62,y,17,17);
                c.pcText(c.pcShort(names[i],69),86,y+3);int w=weapon[i];if(WeaponCatalog.valid(w))a.img(c.weapons[w],170,y,17,17);
                c.pcText(""+damage[i],214,y+3);c.pcText(""+wins[i],271,y+3);if(i==selected)c.drawSelectionGlow(16,y,288,18);
                a.map(16,y,288,18,16,70+row*24,288,24);
            }
            c.pcCenter(count==0?"Chưa có tài khoản đủ điều kiện":((selected/6+1)+"/"+Math.max(1,(count+5)/6)+(c.onlineAccount()?"":" • Offline BOT")),160,160);
            if(count>6){a.img("shop716-previous",22,157,20,14);a.img("shop716-next",278,157,20,14);a.map(20,156,24,20,5,225,24,12);a.map(277,156,24,20,291,225,24,12);}
        }finally{c.wideLayout.direct=old;}
    }
    void draw() {
        if(c.wideLayout!=null){draw360();return;}
        if (frame == null) frame = NativeUi.fit(c.combatRoomArt("settings743-popup"), 308 * c.s, 228 * c.s, 5 * c.s);
        if (close == null) close = c.combatRoomArt("bag715-close");
        if (title == null) try { title = c.load("home-label-6"); } catch (IOException ignored) {}

        c.all();
        c.img(frame, 6, 0);
        if (title != null) c.img(title, 160 - title.getWidth() / c.s / 2, 8);
        else c.pcCenter("Xếp hạng", 160, 9);
        if(!c.onlineAccount())c.pcCenter("Offline • BOT (xếp theo cấp)",160,31);
        c.img(close, 285, 10);

        final int left = 16;
        final int right = 304;
        final int headerY = 47;
        final int headerH = 20;
        final int listTop = 70;
        final int rowH = 24;
        final int rowTextY = 8;

        c.rect(left, headerY, right - left, headerH, 0x987342);
        c.pcText("#", 20, headerY + 4);
        c.pcText("Cấp", 37, headerY + 4);
        c.pcText("Tên", 86, headerY + 4);
        c.pcText("Vũ khí", 157, headerY + 4);
        c.pcText("Dame", 214, headerY + 4);
        c.pcText("Thắng", 267, headerY + 4);

        int first = selected / 6 * 6;

        for (int row = 0; row < 6 && first + row < count; row++) {
            int i = first + row;
            int y = listTop + row * rowH;

            c.pcText("" + (i + 1), 20, y + rowTextY);
            if (levels[i] == null) levels[i] = NativeUi.fit(c.levelIcon(xp[i]), 22 * c.s, 22 * c.s, 0);
            c.img(levels[i], 35, y + 2);

            if (heads[i] == null) try { heads[i] = head(i); } catch (IOException ignored) {}
            if (heads[i] != null) c.img(heads[i], 60, y + 2);

            c.pcText(c.pcShort(names[i], 66), 86, y + rowTextY);

            int w = weapon[i];
            if (WeaponCatalog.valid(w) && c.weapons[w] != null) {
                if (weapons[w] == null) weapons[w] = NativeUi.fit(c.weapons[w], 22 * c.s, 22 * c.s, 0);
                c.img(weapons[w], 166, y + 2);
            }

            c.pcText("" + damage[i], 214, y + rowTextY);
            c.pcText("" + wins[i], 271, y + rowTextY);

            if (i == selected) c.drawSelectionGlow(16, y, 288, 24);
        }

        if (count == 0) c.pcCenter("Chưa có tài khoản đủ điều kiện", 160, 136);
    }

    Image head(int i) throws IOException {
        int[] pixels = new int[80 * 100 * c.s * c.s];
        if (custom[i]) {
            c.blendOutfit(pixels,sex[i],look[i],mask[i],new int[pixels.length]);
        } else {
            c.blendCutin(pixels, c.load("cutin" + sex[i] + "_0_" + skin[i]));
        }
        int side = 22 * c.s;
        int[] crop = new int[side * side];
        for (int y = 0; y < side; y++)
            for (int x = 0; x < side; x++)
                crop[y * side + x] = pixels[(y * 65 * c.s / side) * 80 * c.s + x * 80 * c.s / side];
        return Image.createRGBImage(crop, side, side, true);
    }

    void close() { opened = false; }

    void failed() {
        opened = false;
        count = selected = 0;
        poll = System.currentTimeMillis();
        releaseArt();
        c.popup.notice("Xếp hạng", "Chưa tải được bảng xếp hạng. Thử mở lại sau.");
    }

    void key(int key, int dir, boolean ok) {
        if (key == -7) { close(); return; }
        if (dir != 0) {
            selected = Battle.clamp(selected + (dir == 4 || dir == 1 ? -1 : 1), 0, Math.max(0, count - 1));
        } else if (ok && count > 0) {
            if(!c.onlineAccount())return;
            opened = false;
            c.net.social.returnToRanking = true;
            c.net.social.opened = c.net.social.viewing = c.net.social.profileLoading = true;
            c.net.social.profileError = "";
            c.net.social.itemInfo = false;
            c.net.social.target = id[selected];
            c.net.request("playerinfo");
        }
    }

    void pointer(int x, int y) {
        if(c.wideLayout!=null&&y>=225&&y<237){if(x<29)selected=Math.max(0,selected-6);else if(x>=291)selected=Math.min(Math.max(0,count-1),selected+6);return;}
        if (x >= 285 && x < 306 && y >= 10 && y < 31) { close(); return; }
        final int listTop = 70, rowH = 24, listBottom = listTop + 6 * rowH;
        if (y < listTop || y >= listBottom || x < 16 || x > 304) return;
        int row = (y - listTop) / rowH;
        if (row < 0 || row >= 6) return;
        int i = selected / 6 * 6 + row;
        if (i < count) {
            if (i == selected) key(0, 0, true);
            else selected = i;
        }
    }
}
