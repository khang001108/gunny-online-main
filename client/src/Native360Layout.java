import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Native 640x360 layout. No screen bitmap, image resampling or nonuniform scaling. */
final class Native360Layout {
    final PhoneCanvas c;
    Graphics screen;
    boolean world, direct, nativePopup, shopMain;
    int groupOffset = 10000;
    int textMappedY = 10000;
    private final int[][] textRuns = new int[128][5];
    private int textCount;
    private final Image[] panels = new Image[160];
    private int panelCount;
    private final int[][] hits = new int[2048][8];
    private int hitCount;

    Native360Layout(PhoneCanvas canvas) { c = canvas; }

    void register(String name, Image image) {
        for (int i = 0; i < panelCount; i++) if (panels[i] == image) return;
        if (panelCount == panels.length) return;
        if (name.indexOf("frame") >= 0 || name.indexOf("panel") >= 0
                || name.indexOf("card") >= 0 || name.indexOf("cell") >= 0)
            panels[panelCount++] = image;
    }

    void releaseArt() {
        for (int i = 0; i < panelCount; i++) panels[i] = null;
        panelCount = hitCount = 0;
    }

    void begin(Graphics graphics) {
        screen = graphics;
        world = false;
        direct = nativePopup = shopMain = false;
        groupOffset = 10000;
        hitCount = 0;
        textCount = 0;
        textMappedY = 10000;
    }

    boolean ui() { return !world && !direct && !nativePopup && c.g == screen; }

    boolean room() {
        return c.mode == 10 || c.mode == 12 || c.mode == 13 || c.mode == 15 || c.mode == 19
                || c.mode == 16 && c.net != null && c.net.roomId > 0;
    }

    // Place native controls in the new 320x180 logical layout (2 native pixels/unit).
    int y(int x, int y) {
        if (!ui()) return y;
        if (textMappedY != 10000) return textMappedY;
        if (groupOffset != 10000) return y + groupOffset;
        if (c.mode == 16 && !c.net.logged && y >= 220) return Math.min(168,y-60);
        if (c.mode == 18 && !c.forge.info) {
            if (x >= 149) {
                if (y >= 34 && y < 52) return y - 29;
                if (y >= 55 && y < 78) return y - 39;
                if (y >= 78 && y < 208) return y - 42;
                if (y >= 208) return y - 43;
            } else {
                if (y >= 55 && y < 72) return y - 30;
                if (y >= 72 && y < 120) return y - 34;
                if (y >= 120 && y < 130) return y - 29;
                if (y >= 130 && y < 155) return y - 31;
                if (y >= 155 && y < 198) return y - 33;
                if (y >= 198) return y - (y < 203 ? 40 : 39);
            }
        }
        if (room()) {
            if (x < 214 && y >= 190) return y - 60;
            if (x >= 214) {
                if (y < 28) return y;
                if (y >= 30 && y < 42) return y - 2;
                if (y >= 42 && y < 72) return y - 4;
                if (y >= 75 && y < 84) return y - 7;
                if (y >= 88 && y < 136) return y - 6;
                if (y >= 196) return y - 63;
            }
        }
        if (shopMain) {
            if(c.shop.tab==2&&x>=150&&y>=81)return 54+(y-81)*4/5;
            return shopY(x,y);
        }
        if (c.mode == 8 && !c.bag.info) {
            if (((x>=16&&x<41)||(x>=113&&x<138))&&y>=43&&y<178) return y-14;
            if (x >= 41 && x < 142 && y >= 156 && y < 192) return y - 33;
            if (x >= 41 && x < 142 && y >= 130 && y < 140) return y - 26;
            if (x >= 41 && x < 142 && y >= 140 && y < 151) return y - 26;
            if (x >= 150 && x < 290 && y >= 64 && y < 194) return y - 30;
            if (x >= 150 && y >= 43 && y < 62) return y - 27;
            if (x >= 289 && y >= 45 && y < 150) return y - 12;
            if (y >= 200 && y < 220) return y - (x >= 70 && x < 150 ? (y>=211?42:45) : 39);
            if (y >= 40 && y < 56) return y - 29;
        }
        if (y >= 200) return y - 60;
        return y * 3 / 4;
    }

    // Shop coordinates are expressed in 320x180 logical pixels. All other screens retain their old mapping.
    static int shopY(int x,int y) {
        if(x>=150){
            if(y>=38&&y<60)return 30+(y-38)*9/10;
            if(y>=63&&y<83)return 51+(y-63)*17/20;
            if(y>=87&&y<210){
                int row=(y-87)/41,off=(y-87)%41;
                return 72+row*29+(off<=7?off/2:off<=15?3+(off-7)*2/3:Math.min(26,8+(off-15)*2/3));
            }
            if(y>=211)return 160+(y-213)*3/4;
        }
        if(y<20)return y;
        return y*3/4;
    }
    int height(int y, int height) {
        if (!ui() || groupOffset != 10000 || height <= 32) return height;
        if (height >= 180) return height - 60;
        return Math.max(1, height * 3 / 4);
    }

    int textY(String value, int x, int y, int style) {
        if(shopMain)return y(x,y);
        int target = y(x, y), center = x + c.army.width(value, style) / 2;
        for (int i = textCount - 1; i >= 0; i--) {
            int[] run = textRuns[i];
            int dy = y - run[2];
            if (run[4] == style && dy >= 9 && dy <= 32
                    && (Math.abs(x - run[0]) <= 1 || Math.abs(center - run[1]) <= 1)) {
                target = run[3] + Math.max(style == ArmyFont.LARGE ? 16 : 11, dy * 3 / 4);
                break;
            }
        }
        if (textCount < textRuns.length) {
            int[] run = textRuns[textCount++];
            run[0] = x; run[1] = center; run[2] = y; run[3] = target; run[4] = style;
        }
        return target;
    }

    private boolean panel(Image image) {
        for (int i = 0; i < panelCount; i++) if (panels[i] == image) return true;
        return false;
    }

    void hit(int x, int y, int w, int h, int targetY, int targetH) {
        if (!ui() || hitCount == hits.length || w >= 150 && h >= 100) return;
        int[] box = hits[hitCount++];
        int shift = c.g.getTranslateY() / c.s;
        box[0] = x; box[1] = y + shift; box[2] = w; box[3] = h;
        box[4] = x; box[5] = targetY + shift; box[6] = w; box[7] = targetH;
    }

    void control(int oldX, int oldY, int oldW, int oldH, int x, int y, int w, int h) {
        if (hitCount == hits.length) return;
        int[] b = hits[hitCount++];
        b[0] = oldX; b[1] = oldY; b[2] = oldW; b[3] = oldH;
        b[4] = x; b[5] = y; b[6] = w; b[7] = h;
    }

    void mapPicker() {
        MapPicker m = c.maps;
        m.drawFrame("Chọn bản đồ");
        hitCount = 0;
        direct = true;
        try {
            // Three native-size cards per row; the old separate detail column becomes a popup.
            for (int slot = 0; slot < MapPicker.PAGE_SIZE; slot++) {
                int item = m.page * MapPicker.PAGE_SIZE + slot;
                if (item >= m.banners.length) break;
                int x = 12 + slot % 3 * 100, y = 27 + slot / 3 * 40;
                c.img(m.banner(item), x, y);
                if (item != 0 || !m.randomPreviewNative)
                    c.pcCenter(c.pcShort(item == 0 ? "Ngẫu nhiên" : PhoneCanvas.MAPS[MapCatalog.fromChoice(item)], 83), x + 44, y + 10);
                if (m.choice == item) c.drawSelectionGlowPhase(x - 1, y - 1, 90, 34, 0);
                control(12 + slot % 2 * 95, 28 + slot / 2 * 42, 88, 32, x, y, 88, 32);
            }
            if (m.navPrevious == null) m.navPrevious = c.combatRoomArt("shop716-previous");
            if (m.navNext == null) m.navNext = c.combatRoomArt("shop716-next");
            c.img(m.navPrevious, 12, 160);
            c.img(m.navNext, 112, 160);
            c.pcCenter((m.page + 1) + "/" + ((m.banners.length + 7) / 8), 82, 163);
            control(12, 207, 40, 24, 12, 158, 28, 20);
            control(155, 207, 40, 24, 112, 158, 28, 20);
            for (int i = 0; i < MapPicker.TIMES.length; i++) {
                int x = 147 + i * 33;
                c.button("" + MapPicker.TIMES[i], x, 159, 31, 18, m.seconds == MapPicker.TIMES[i]);
                control(213 + i * 33, 52, 30, 19, x, 159, 31, 18);
            }
            c.button("Chọn", 250, 158, 56, 20, m.focus == MapPicker.CONFIRM_FOCUS);
            control(MapPicker.CONFIRM_X, MapPicker.CONFIRM_Y, MapPicker.CONFIRM_W, MapPicker.CONFIRM_H, 250, 158, 56, 20);
            c.pcText("Trái: thông tin", 212, 144);
            if (m.infoOpen) {
                direct = false;
                c.tooltip.goods(m.name(), "Bản đồ", m.description(), new int[] {12, 55, 88, 32});
                direct = true;
            }
        } finally { direct = false; }
    }

    void roomMap(boolean online, boolean dungeon) {
        int choice = online ? c.net.roomChoice : c.randomMap ? -1 : c.pvpMap();
        String name = dungeon ? "Ải viễn chinh" : MapCatalog.choice(choice) == 0 ? "Bản đồ ngẫu nhiên"
                : PhoneCanvas.MAPS[MapCatalog.fromChoice(MapCatalog.choice(choice))];
        direct = true;
        try {
            c.button(c.pcShort(name, 188), 5, 116, 202, 18, c.roomSelection == 29 || c.roomSelection == 4);
            control(220, 147, 96, 46, 5, 116, 202, 18);
        } finally { direct = false; }
    }

    private void tile(Image image, int sx, int sy, int sw, int sh, int x, int y, int w, int h) {
        for (int row = 0; row < h; row += sh)
            for (int col = 0; col < w; col += sw)
                c.g.drawRegion(image, sx * c.s, sy * c.s, Math.min(sw,w-col) * c.s, Math.min(sh,h-row) * c.s,
                        0, (x+col)*c.s, (y+row)*c.s, 20);
    }

    private void box(Image image, int x, int y, int w, int h) {
        int sw = image.getWidth()/c.s, sh = image.getHeight()/c.s, edge = 3;
        for (int row=0;row<3;row++) for(int col=0;col<3;col++) {
            int sx=col==0?0:col==1?edge:sw-edge, sy=row==0?0:row==1?edge:sh-edge;
            int dx=x+(col==0?0:col==1?edge:w-edge), dy=y+(row==0?0:row==1?edge:h-edge);
            tile(image,sx,sy,col==1?sw-2*edge:edge,row==1?sh-2*edge:edge,dx,dy,col==1?w-2*edge:edge,row==1?h-2*edge:edge);
        }
    }

    void creation() {
        direct = true;
        try {
            c.all();
            c.img(c.creation,0,0);
            c.creationFrame(57,2,206,19,true);
            c.center("CHỌN NHÂN VẬT",160,4);
            for (int i=0;i<2;i++) {
                int x=15+i*160;
                if(c.creationCard!=null) box(c.creationCard,x,21,130,142);
                else c.creationFrame(x,21,130,142,c.gender==i);
                c.pcCenter(i==0?"NAM":"NỮ",x+65,22);
                Image hero=c.chooseArt[i];
                if(hero!=null)c.img(hero,x+(130-hero.getWidth()/c.s)/2,33);
                c.creationGoldButton(c.creationChoiceButton,c.gender==i?"ĐÃ CHỌN":"CHỌN",x+29,144,72,18,c.gender==i&&c.createFocus==0);
                control(x,30,130,152,x,21,130,142);
            }
            c.pcText("Tên:",8,166);
            if(c.creationNameInput!=null)box(c.creationNameInput,40,164,152,16);
            else c.panel(40,164,152,16);
            c.pcText(c.pcShort(c.playerName,142),45,166);
            control(84,184,193,22,40,164,152,16);
            if(c.creationEnterButton!=null)box(c.creationEnterButton,202,163,116,17);
            else c.panel(202,163,116,17);
            c.pcCenter("VÀO GAME",260,166);
            control(102,211,116,25,202,163,116,17);
        } finally { direct=false; }
    }

    void popup(String title, String[] choices, int selected) {
        NativePopup p=c.popup;
        nativePopup=direct=true;
        try {
            box(p.frame,p.left,p.top,p.width,p.height);
            c.pcCenter(c.pcShort(title,p.width-62),160,p.top+9);
            if(p.opened&&p.action!=4)c.img(p.close,p.left+p.width-25,p.top+5);
            int y=p.top+31;
            if(p.playerPortrait!=null){
                c.img(p.playerPortrait,p.left+18,y);
                c.pcText(c.pcShort(p.playerName,p.width-100),p.left+80,y+10);
                c.pcText("Lv "+p.playerLevel,p.left+80,y+28);
                y+=66;
            }
            for(int row=0;row<p.visibleRows;row++)c.pcCenter(p.lines[p.scroll+row],160,y+row*12);
            if(p.rows>p.visibleRows&&p.playerPortrait==null&&!(p.opened&&p.action==4&&c.notices.hasAppeal()))c.pcCenter((p.scroll+1)+"/"+(p.rows-p.visibleRows+1)+" • ↑↓",160,p.top+p.height-(choices.length>2?65:41));
            if(p.opened&&p.action==4&&c.notices.hasAppeal())
                c.pcCenter(c.pcShort("Khiếu nại: "+c.notices.appeals[c.notices.index]+" (trái)",p.width-28),160,p.top+p.height-43);
            for(int i=0;i<choices.length;i++){
                int w=p.buttonWidth(choices[i]),x=p.choiceX(choices.length,i,w),by=p.choiceY(choices.length,i);
                box(p.fittedButton(i,w),x,by,w,20);
                c.pcCenter(c.pcShort(choices[i],w-16),x+w/2,by+4);
                if(selected==i)c.drawSelectionGlowPhase(x-1,by-1,w+2,22,0);
            }
        }finally{direct=false;}
    }

    void settings() {
        GamePresentation p=c.presentation;
        direct=true;
        try{
            box(p.settingsPanel,32,2,256,176);
            HeaderArt.center(c,HeaderArt.SETTINGS,160,25);
            c.img(p.settingsClose,263,17);
            control(263,61,25,20,263,17,25,20);
            c.pcText(c.app.appVendor(),46,43);
            c.pcText("Ver "+c.app.appVersion(),46,54);c.pcText("D: log audio",185,54);
            for(int i=0;i<5;i++){
                boolean enabled=p.enabled(i);
                int y=58+i*18;
                c.pcText(GamePresentation.LABELS[i],51,y+2);c.ui.checkbox(enabled,243,y,14);
                control(45,86+i*19,218,19,45,y,218,18);
                if(p.option==i)c.drawSelectionGlowPhase(48,y,219,20,0);
            }
            c.button("Gán phím",46,155,124,20,p.option==5);
            control(45,181,223,19,46,155,124,20);
            if(c.onlineAccount()||p.canResetOffline()){
                c.button(c.onlineAccount()?"Đăng xuất":"Khôi phục",178,155,90,20,p.option==6);
                control(45,200,223,20,178,155,90,20);
            }
        }finally{direct=false;}
    }

    void cart() {
        ShopScreen s=c.shop;
        direct=true;
        try{
            box(s.confirmFrame,33,2,254,176);
            c.pcCenter("Xác nhận mua",160,10);
            c.img(s.close,262,7);control(262,17,21,19,262,7,21,19);
            if(s.cartPages()>1){
                c.img(s.previous,49,8);c.img(s.next,228,8);
                control(48,166,24,17,49,8,24,17);control(248,166,24,17,228,8,24,17);
            }
            c.pcCenter((s.cartPage+1)+"/"+s.cartPages(),89,11);
            c.pcText("Tổng",70,25);c.img(s.money,117,24);c.pcText(""+s.checkedTotal(),132,25);
            for(int row=0;row<ShopScreen.CART_ROWS;row++){
                int i=s.cartPage*ShopScreen.CART_ROWS+row,y=38+row*29;
                if(i>=s.cartCount)break;
                c.img(s.confirmCard,48,y);c.ui.checkbox((s.checkedMask&(1<<i))!=0,55,y+9,12);
                c.img(c.bag.slot,73,y+1);
                Image icon=s.cartIcon(i);
                if(icon!=null)c.img(icon,73+(25-icon.getWidth()/c.s)/2,y+1+(27-icon.getHeight()/c.s)/2);
                c.pcText(s.cartLabel(i),103,y+9);c.img(s.money,206,y+9);c.pcText(""+s.cartPrices[i],220,y+9);
                if(s.cartCursor==i)c.drawSelectionGlowPhase(48,y,224,29,0);
                control(48,ShopScreen.CART_TOP+row*ShopScreen.CART_ROW,224,ShopScreen.CART_ROW,48,y,224,29);
            }
            c.img(s.confirmButton,65,157);c.pcCenter("Mua",100,163);
            c.img(s.confirmButton,185,157);c.pcCenter("Hủy",220,163);
            control(65,201,70,22,65,157,70,22);control(185,201,70,22,185,157,70,22);
            if(s.cartCursor==s.cartCount)c.drawSelectionGlowPhase(65,157,70,22,0);
            if(s.cartCursor==s.cartCount+1)c.drawSelectionGlowPhase(185,157,70,22,0);
        }finally{direct=false;}
    }

    boolean image(Image image, int x, int y) {
        if (!ui()) return false;
        int w = image.getWidth() / c.s, h = image.getHeight() / c.s;
        int top = y(x, y), targetH = h;
        if(c.mode==8&&image==c.bag.statsPanel){box(image,x,top,67,h);return true;}
        if (c.mode == 6 && image == c.shop.curtain) {
            // Restore the original E6 curtain, including the full repeating drapes.
            // Crop only the middle if the original would touch the close button.
            int width=Math.min(w,282-x),cap=Math.min(10,width);
            c.g.drawRegion(image,0,0,(width-cap)*c.s,h*c.s,0,c.ox+x*c.s,c.oy+6*c.s,20);
            c.g.drawRegion(image,(w-cap)*c.s,0,cap*c.s,h*c.s,0,c.ox+(x+width-cap)*c.s,c.oy+6*c.s,20);
            return true;
        }
        if (panel(image) && groupOffset == 10000 && h >= 24) {
            targetH = height(y, h);
            if (shopMain && image == c.shop.card) targetH = 28;
            if (image == c.bag.cell || image == c.bag.slot) targetH = h;
        }
        if (w <= 32 && h <= 32) targetH = h;
        if(shopMain && image==c.shop.card)targetH=28;
        if (image == c.shop.frame || image == c.bag.frame || image == c.forge.frame) { top = 2; targetH = 176; }
        if (image == c.forge.inventoryPanel) { top=17; targetH=149; }
        if (c.mode==8 && image==c.bag.input) { top=16; targetH=17; }
        hit(x, y, w, h, top, targetH);
        if (targetH != h) {
            // Rebuild panel height from native top/bottom ornaments and repeated body rows.
            // Every source pixel is copied at 1:1; icons, text and character art never enter here.
            int scale = c.s, head = Math.min(h >= 100 ? 40 : 3, targetH / 3), foot = Math.min(h >= 100 ? 28 : 3, targetH / 3);
            Graphics g = c.g;
            int px = c.ox + x * scale, py = c.oy + top * scale;
            g.drawRegion(image, 0, 0, w * scale, head * scale, 0, px, py, 20);
            for (int row = head; row < targetH - foot; row += 16) {
                int count = Math.min(16, targetH - foot - row);
                g.drawRegion(image, 0, head * scale, w * scale, count * scale, 0, px, py + row * scale, 20);
            }
            g.drawRegion(image, 0, (h - foot) * scale, w * scale, foot * scale, 0,
                    px, py + (targetH - foot) * scale, 20);
        } else c.g.drawImage(image, c.ox + x * c.s, c.oy + top * c.s, 20);
        return true;
    }

    private int hitAt(int x, int y) {
        for (int i = hitCount - 1; i >= 0; i--) {
            int[] b = hits[i];
            if (x >= b[4] && y >= b[5] && x < b[4] + b[6] && y < b[5] + b[7]) return i;
        }
        return -1;
    }

    boolean guideDirectPointer(){return c.quests.guide.opened&&!c.popup.opened&&!c.typing.active();}

    int pointerX(int px, int py) {
        if(c.mode==18)return px;
        if(nativePopup||guideDirectPointer())return px;
        if(c.quests.wideBoardInput())return c.quests.wideBoardPointer(px/c.s,py/c.s,true)*c.s;
        if(c.home.wideHomeInput())return c.home.widePointer(px,py,true);
        int x = px / c.s, y = py / c.s;
        if (c.mode >= 1 && c.mode <= 4) {
            if (y >= 125 && y < 149 && x >= 50 && x < 180) return (296 + (x - 50) % 26) * c.s;
            return px;
        }
        int at = hitAt(x, y);
        return at < 0 ? px : (hits[at][0] + (x - hits[at][4]) * hits[at][2] / hits[at][6]) * c.s;
    }

    int pointerY(int px, int py) {
        if(c.mode==18)return py;
        if(nativePopup||guideDirectPointer())return py;
        if(c.quests.wideBoardInput())return c.quests.wideBoardPointer(px/c.s,py/c.s,false)*c.s;
        if(c.home.wideHomeInput())return c.home.widePointer(px,py,false);
        int x = px / c.s, y = py / c.s;
        if (c.mode >= 1 && c.mode <= 4) {
            if (y >= 125 && y < 149 && x >= 50 && x < 180) return (50 + (x - 50) / 26 * 27 + y - 125) * c.s;
            if (y >= 110 && y < 134 && x >= 184 && x < 271) return py + 60*c.s;
            return y >= 120 ? py + 60 * c.s : py;
        }
        int at = hitAt(x, y);
        if (at >= 0) {
            int[] b = hits[at];
            return (b[1] + (y - b[5]) * b[3] / b[7]) * c.s;
        }
        int best = 0, distance = 10000;
        for (int old = 0; old < 240; old++) {
            int d = Math.abs(y(x, old) - y);
            if (d < distance) { best = old; distance = d; }
        }
        return best * c.s;
    }
}
