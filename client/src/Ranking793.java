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
    Image stage, gridHeader, gridRow, rowSelected, previous, next, equip, portrait;
    final Image[] rankMedals = new Image[3];
    int portraitIndex = -1;
    static final String[] LABELS={"#","Cấp","Tên","VK","Dame","Thắng"};
    static final int[] CENTERS={121,144,180,218,253,292}, WIDTHS={21,19,49,24,40,31};
    static final int ROWS=6, LIST_X=110, LIST_Y=52, ROW_H=26, LIST_W=200;
    final Image[] heads = new Image[128], levels = new Image[128], weapons = new Image[WeaponCatalog.COUNT];

    Ranking793(PhoneCanvas c) {
        this.c = c;
    }

    void releaseArt() {
        frame = title = close = stage = gridHeader = gridRow = rowSelected = previous = next = equip = portrait = null;
        portraitIndex = -1;
        for(int i=0;i<3;i++)rankMedals[i]=null;
        for (int i = 0; i < 128; i++) levels[i] = heads[i] = null;
        for (int i = 0; i < weapons.length; i++) weapons[i] = null;
    }

    void open() {
        if (!c.onlineAccount()) {
            opened=true;selected=0;releaseArt();count=BotRoster.COUNT+1;OfflineRankStats stats=new OfflineRankStats();
            for(int i=0;i<count;i++){int b=i-1;id[i]=-i-1;names[i]=i==0?c.playerName:BotRoster.NAMES[b];xp[i]=i==0?c.experience:Progression.matchedBotExperience(b,c.experience);sex[i]=i==0?c.gender:BotRoster.SEX[b];skin[i]=i==0?c.skin:BotRoster.SKIN[b];weapon[i]=i==0?c.equipped:BotRoster.WEAPON[b];wins[i]=i==0?c.wins:stats.wins[i];damage[i]=stats.damage[i];custom[i]=i==0?c.customLook:BotRoster.custom(b);mask[i]=i==0?c.visualMask():BotRoster.mask(b);int[] l=i==0?c.look:BotRoster.look(b);System.arraycopy(MaleFaceCatalog.parts(l),0,look[i],0,6);}
            for(int i=0;i<count-1;i++)for(int j=i+1;j<count;j++)if(xp[j]>xp[i]){swap(id,i,j);swap(xp,i,j);swap(weapon,i,j);swap(damage,i,j);swap(wins,i,j);swap(sex,i,j);swap(skin,i,j);swap(mask,i,j);String nm=names[i];names[i]=names[j];names[j]=nm;boolean cu=custom[i];custom[i]=custom[j];custom[j]=cu;int[] l=look[i];look[i]=look[j];look[j]=l;}
            return;
        }
        opened = true;
        selected = 0;
        releaseArt();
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
        portrait=null;portraitIndex=-1;
        count = n;
        selected = Math.min(selected, Math.max(0, n - 1));
        poll = System.currentTimeMillis();
    }

    private Image art(String name) { return c.combatRoomArt("rankpc-"+name); }

    private void prepareArt(boolean wide) {
        if(frame!=null)return;
        String suffix=wide?"-wide":"";
        Image base=c.combatRoomArt("settings743-popup");
        if(base!=null)frame=NativeUi.popupFrame(base,308,wide?174:236,c.s);
        title=art("title");close=c.combatRoomArt("bag715-close");
        int[] cb=PcBagLayout.closeBox(wide,true);if(close!=null)close=NativeUi.fit(close,cb[2]*c.s,cb[3]*c.s,2*c.s);
        stage=art("stage"+suffix);gridHeader=art("header"+suffix);
        gridRow=art("row"+suffix);rowSelected=art("selected"+suffix);
        previous=art("prev");next=art("next");equip=art("equip");
        for(int i=0;i<3;i++)rankMedals[i]=art("rank"+(i+1));
    }

    private void map(boolean wide,int x,int y,int w,int h,int ox,int oy,int ow,int oh){
        if(wide)c.wideLayout.control(ox,oy,ow,oh,x,y,w,h);
    }

    private void cellText(String value,int center,int y,int width){
        c.pcCenter(c.pcShort(value,width),center,y);
    }

    void draw() {
        boolean wide=c.wideLayout!=null, old=wide&&c.wideLayout.direct;
        if(wide)c.wideLayout.direct=true;
        try {
            prepareArt(wide);
            int listY=wide?47:LIST_Y, rowH=wide?17:ROW_H, footer=wide?153:212;
            int stageHeight=wide?116:166, stageY=33, equipY=wide?151:201;
            c.all();
            if(frame!=null)c.img(frame,6,wide?3:1);else c.rect(6,1,308,wide?174:236,0x49321c);
            if(wide)c.wideLayout.control(0,239,1,1,0,0,320,180);
            if(title!=null)c.img(title,108,2);else c.pcCenter("Xếp hạng",160,11);
            int[] cb=PcBagLayout.closeBox(wide,true);c.img(close,cb[0],cb[1]);map(wide,cb[0],cb[1],cb[2],cb[3],cb[0],cb[1],cb[2],cb[3]);

            if(stage!=null)c.img(stage,10,stageY);else c.rect(10,stageY,98,stageHeight,0x4a2240);
            if(count>0&&selected>=0&&selected<count){
                if(portraitIndex!=selected){
                    portrait=null;portraitIndex=selected;
                    try{portrait=c.equipmentPreview(sex[selected],skin[selected],custom[selected],look[selected],mask[selected],wide?56:72,wide?70:90);}catch(IOException ignored){}
                }
                c.pcCenter("Hạng "+(selected+1),59,stageY+7);
                c.img(portrait,59-(wide?28:36),stageY+(wide?20:25));
                cellText(names[selected],59,stageY+stageHeight-(wide?22:31),86);
                c.pcCenter("Cấp "+Progression.level(xp[selected]),59,stageY+stageHeight-(wide?11:18));
            }else cellText("Chưa có dữ liệu",59,stageY+35,86);
            if(count>0&&c.onlineAccount()){
                if(equip!=null)c.img(equip,22,equipY);else{c.rect(22,equipY,75,26,0x986127);c.pcCenter("Xem trang bị",59,equipY+7);}
                map(wide,22,equipY,75,26,22,201,75,26);
            }else c.pcCenter(c.onlineAccount()?"Online":"Offline BOT",59,equipY+5);

            if(gridHeader!=null)c.img(gridHeader,LIST_X,33);else c.rect(LIST_X,33,LIST_W,listY-33,0x987342);
            for(int j=0;j<6;j++)cellText(LABELS[j],CENTERS[j],33+(listY-33-11)/2,WIDTHS[j]);
            int first=selected/ROWS*ROWS;
            for(int row=0;row<ROWS;row++){
                int i=first+row,y=listY+row*rowH;
                if(gridRow!=null)c.img(gridRow,LIST_X,y);else c.rect(LIST_X,y,LIST_W,rowH,0x352819);
                if(i>=count)continue;
                int textY=y+(rowH-11)/2, icon=wide?15:20;
                if(i<3&&rankMedals[i]!=null)c.img(rankMedals[i],115,y+(rowH-14)/2);
                else cellText(""+(i+1),121,textY,21);
                if(levels[i]==null){Image level=c.levelIcon(xp[i]);if(level!=null)levels[i]=NativeUi.fit(level,icon*c.s,icon*c.s,0);}
                c.img(levels[i],144-icon/2,y+(rowH-icon)/2);
                cellText(names[i],180,textY,49);
                int w=weapon[i];
                if(WeaponCatalog.valid(w)&&c.weapons[w]!=null){if(weapons[w]==null)weapons[w]=NativeUi.fit(c.weapons[w],icon*c.s,icon*c.s,0);c.img(weapons[w],218-icon/2,y+(rowH-icon)/2);}
                cellText(""+damage[i],253,textY,40);cellText(""+wins[i],292,textY,31);
                if(i==selected){if(rowSelected!=null)c.img(rowSelected,LIST_X,y);else c.drawSelectionGlowPhase(LIST_X,y,LIST_W,rowH,0);}
                map(wide,LIST_X,y,LIST_W,rowH,LIST_X,LIST_Y+row*ROW_H,LIST_W,ROW_H);
            }
            if(count==0)c.pcCenter("Chưa có xếp hạng",210,listY+rowH*2);
            if(first>0){c.img(previous,112,footer);map(wide,112,footer,44,17,112,212,44,17);}
            if(first+ROWS<count){c.img(next,264,footer);map(wide,264,footer,44,17,264,212,44,17);}
            c.pcCenter((selected/ROWS+1)+"/"+Math.max(1,(count+ROWS-1)/ROWS),210,footer+3);
        }finally{if(wide)c.wideLayout.direct=old;}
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

    void page(int delta){int current=selected/ROWS, target=Battle.clamp(current+delta,0,Math.max(0,(count-1)/ROWS));if(current!=target)selected=Math.min(target*ROWS+selected%ROWS,count-1);}
    void key(int key, int dir, boolean ok) {
        if (key == -7) { close(); return; }
        if(dir==1){page(-1);return;}if(dir==2){page(1);return;}
        if (dir != 0) {
            selected = Battle.clamp(selected + (dir == 4 ? -1 : 1), 0, Math.max(0, count - 1));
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
        if(BagScreen.contains(PcBagLayout.closeBox(c.wideLayout!=null,true),x,y)){close();return;}
        if(x>=22&&x<97&&y>=201&&y<227){if(c.onlineAccount())key(0,0,true);return;}
        if(y>=212&&y<229){if(x>=112&&x<156&&selected/ROWS>0)page(-1);else if(x>=264&&x<308&&selected/ROWS*ROWS+ROWS<count)page(1);return;}
        if(y<LIST_Y||y>=LIST_Y+ROWS*ROW_H||x<LIST_X||x>=LIST_X+LIST_W)return;
        int i=selected/ROWS*ROWS+(y-LIST_Y)/ROW_H;
        if(i<count){if(i==selected)key(0,0,true);else selected=i;}
    }
}
