import javax.microedition.lcdui.*;

/**
 * Two working slots and two inventory sections, following the supplied native
 * forge.
 */
final class ForgeScreen {
    void releaseArt(){themeLeft=themeInventory=null;themeTab=-1;workshop.releaseArt();resultSuccess=resultFailure=glow=star=null;frame=stone=stoneSmall=left=inventoryPanel=cell=equipTab=equipment=material=percent=on=off=action=fill=success=slotSuccess=continuousText=stoneLabel=hammer=closeButton=luckyIcon=protectIcon=titleLabel=null;for(int i=0;i<strength.length;i++)strength[i]=null;running=false;}

    Image resultSuccess,resultFailure,glow,star;int resultKind;long resultUntil;
    final PhoneCanvas c;
    final ForgeWorkshop workshop;
    int tab;boolean tabsFocused;int tabSelection;
    int page, selection, count, kind, item, expected, expectedProgress, focus, confirm, animFrom, animTo, riseRank;
    final int[] kinds = new int[ForgeRules.SLOTS], items = new int[ForgeRules.SLOTS];
    final Image[] strength = new Image[16];
    String requestKey = "";
    Image closeButton,luckyIcon,protectIcon,titleLabel;
    Image themeLeft,themeInventory;int themeTab=-1;
    Image frame, stone, stoneSmall, left, inventoryPanel, cell, equipTab, equipment, material, percent, on, off, action, fill,
            success, slotSuccess, continuousText, stoneLabel, hammer;
    int grade=1,quantity=1;
    boolean lucky,protect;
    boolean info;int step,stoneSelection;final int[] ownedGrades=new int[5];int gradeCount;
    boolean continuous, running;
    long nextAt, animStart, successUntil, riseStart;

    ForgeScreen(PhoneCanvas canvas) {
        c = canvas;
        workshop = new ForgeWorkshop(this);
    }

    void open() {
        if(!workshop.locked()){tab=tabSelection=0;tabsFocused=false;workshop.reset();}
        page = selection = focus = confirm = 0;
        step=0;resultUntil=successUntil=riseStart=0;quantity=1;continuous = running = false;
        requestKey = "";
        c.mode = 18;
        refresh();
        if (c.onlineAccount())
            {c.economy.supplies.loaded=false;c.net.request(c.net.forgeExchangeVersion>=2?"forgestock":"economy");}
    }

    void refresh() {
        gradeCount=0;for(int g=1;g<=5;g++)if(c.economy.material(g-1)>0)ownedGrades[gradeCount++]=g;stoneSelection=Math.min(stoneSelection,Math.max(0,gradeCount-1));
        previewStone();
        page=step==1?0:selection/25;
        count = 0;
        for (int k = 0; k < 7; k++)
            if (ForgeRules.allowed(k))
                for (int i = 0; i < GarmentCatalog.count(c.gender,k); i++)
                    if (c.inventory.owns(k, i) && !(k == 0 && !ShopCatalog.weapon(i))) {
                        kinds[count] = k;
                        items[count++] = i;
                    }
        selection = Math.min(selection, Math.max(0, count - 1));
        if (count > 0) {
            kind = kinds[selection];
            item = items[selection];
            int i = ForgeRules.index(c.gender, kind, item);
            expected = c.economy.ranks()[i];
            expectedProgress = c.economy.progress()[i];
        }
    }

    boolean sending() {
        return c.net.operation.equals("forgechance") || c.net.pending.equals("forgechance");
    }

    void select(int index) {
        if (sending() || index < 0 || index >= count)
            return;
        running = false;
        selection = index;
        page = index / 25;
        confirm = 0;
        requestKey = "";
        refresh();
    }

    void load() {
        c.bag.load();
        if (frame != null)
            return;
        frame = c.combatRoomArt("forge780-frame");
        closeButton = NativeUi.fit(c.bag.close,17*c.s,16*c.s,2*c.s);
        luckyIcon=NativeUi.fit(c.stoneShop.icon(5),12*c.s,12*c.s,0);protectIcon=NativeUi.fit(c.stoneShop.icon(6),12*c.s,12*c.s,0);
        stone = c.stoneShop.icon(0);
        stoneSmall = NativeUi.fit(stone, 12 * c.s, 12 * c.s, 2 * c.s);
        Image panelSource=c.combatRoomArt("forge780-left");
        left = NativeUi.fit(panelSource,111*c.s,(compact()?153:168)*c.s,5*c.s);
        inventoryPanel = NativeUi.fit(panelSource,142*c.s,(compact()?149:168)*c.s,5*c.s);
        cell = NativeUi.fit(c.bag.cell, 25 * c.s, 25 * c.s, 2 * c.s);
        equipTab = NativeUi.fit(c.bag.equipOn, 21 * c.s, 43 * c.s, 2 * c.s);
        if(titleLabel==null)titleLabel = c.combatRoomArt("home-label-7");
        equipment = c.combatRoomArt("forge780-equipment");
        material = c.combatRoomArt("forge780-material");
        percent = NativeUi.fit(c.combatRoomArt("forge780-percent"), 82 * c.s, 10 * c.s, 3 * c.s);
        action = NativeUi.fit(c.combatRoomArt("auth714-button"), 78 * c.s, 21 * c.s, 5 * c.s);
        fill = NativeUi.fit(c.combatRoomArt("forge780-fill"), 76 * c.s, 6 * c.s, 2 * c.s);
        resultSuccess=c.combatRoomArt("forge789-success");resultFailure=c.combatRoomArt("forge789-failure");
        glow=c.combatRoomArt("forge789-glow");star=c.combatRoomArt("forge789-star");
        continuousText = c.combatRoomArt("forge780-continuous");
        stoneLabel = c.combatRoomArt("forge780-stone-label");
        hammer = NativeUi.fit(c.combatRoomArt("forge780-hammer"),
        14 * c.s, 14 * c.s, 2 * c.s);
        on = c.combatRoomArt("auth-check-on");
        off = c.combatRoomArt("auth-check-off");
    }

    int percent() {
        return count==0||expected>=ForgeRules.MAX_RANK?0:ForgeRules.chance(expected,grade,quantity,lucky)/100;
    }

    int shownPercent(){return percent();}
    void previewStone(){if(step==1&&gradeCount>0){grade=ownedGrades[stoneSelection];quantity=1;requestKey="";}}
    void drawUpgradeFx(long now){
        if(now>=successUntil)return;
        int elapsed=(int)(now-animStart),frame=Math.min(5,elapsed*6/1100);
        c.part(glow,frame*60,0,60,60,44,workY(65),false);
        for(int i=0;i<4;i++){int p=(elapsed/100+i*2)%8;int x=p<3?21+p*24:p<5?69:p<7?69-(p-4)*24:21;int y=p<3?68:p<5?68+(p-2)*20:p<7?108:88;c.img(star,x+24,workY(y));}
    }

    void drawResultOverlay() {
        long now=System.currentTimeMillis();
        if(now>=resultUntil)return;
        c.all();if(compact())c.wideLayout.direct=true;
        c.img(resultKind>0?resultSuccess:resultFailure,16,(compact()?30:54)-(int)Math.min(10,Math.max(0L,now-animStart)/130));
        endPage();
    }

    boolean compact(){return c.wideLayout!=null;}
    int gridY(){return compact()?36:78;}
    int navY(){return compact()?165:208;}
    int workY(int y){if(!compact())return y;if(y<72)return y-30;if(y<123)return y-35;if(y<138)return y-31;if(y<155)return y-36;if(y<171)return y-40;if(y<185)return y-43;if(y<198)return y-44;return y-42;}
    int gridX(int n){return 154+n%5*26;}
    int gridRowY(int n){return gridY()+n/5*26;}
    /** Copy the function's native PC texture inside the existing panel borders. */
    Image panelSkin(Image border,Image skin){
        if(skin==null)return border;
        int w=border.getWidth(),h=border.getHeight(),edge=5*c.s;
        if(skin.getWidth()!=w||skin.getHeight()!=h)throw new IllegalArgumentException("Sai kích thước nền Tiệm Rèn");
        int[] pixels=new int[w*h],texture=new int[w*h];border.getRGB(pixels,0,w,0,0,w,h);skin.getRGB(texture,0,w,0,0,w,h);
        for(int y=edge;y<h-edge;y++)System.arraycopy(texture,y*w+edge,pixels,y*w+edge,w-2*edge);
        return Image.createRGBImage(pixels,w,h,true);
    }
    void prepareTheme(){
        if(tab==0||themeTab==tab)return;
        String name="forgepc-"+(tab==1?"fusion":"transfer")+(compact()?"-wide":"");
        themeLeft=panelSkin(left,c.combatRoomArt(name+"-work-skin"));
        themeInventory=panelSkin(inventoryPanel,c.combatRoomArt(name+"-bag-skin"));
        themeTab=tab;
    }
    void beginPage(String name){
        load();prepareTheme();c.all();c.img(c.lobbyBackground,0,0);c.img(frame,4,8);
        if(compact())c.wideLayout.direct=true;
        if(titleLabel!=null)c.img(titleLabel,40,compact()?4:31);else c.pcText("Tiệm rèn",40,compact()?5:31);
        c.img(closeButton,289,compact()?3:10);c.wallet(compact()?135:153,compact()?5:34);
        c.img(tab==0?left:themeLeft,35,compact()?25:55);c.img(tab==0?inventoryPanel:themeInventory,149,compact()?17:55);
        c.img(c.bag.input,153,compact()?18:57);c.pcText(c.pcShort(name,120),160,compact()?22:62);
        workshop.tabs();
        if(compact())c.pcText("0/*",7,167);else c.pcText("0: chọn mục   *: mục tiếp",38,226);
    }
    void endPage(){if(compact())c.wideLayout.direct=false;}
    void gridSlot(int n,Image icon,String amount,boolean selected){int x=gridX(n),y=gridRowY(n);c.img(cell,x,y);c.img(icon,x+2,y);if(amount!=null)c.pcText(amount,x+1,y+16);if(selected&&!tabsFocused)c.drawSelectionGlow(x,y,25,25);}
    void pages(int page,int total){c.img(c.bag.pagePrevious,155,navY());c.pcCenter((page+1)+"/"+Math.max(1,(total+24)/25),222,navY()+2);c.img(c.bag.pageNext,269,navY());}
    void rateBar(int chance){c.img(percent,52,workY(123));int w=76*chance/10000;if(w>0)c.part(fill,0,0,w,6,55,workY(125),false);c.pcCenter("Tỉ lệ: "+chance/100+(chance%100==0?"":"."+(chance%100<10?"0":"")+chance%100)+"%",91,workY(123));}
    void actionButton(String label,boolean selected){c.img(action,52,workY(198));c.pcCenter(c.pcShort(label,72),91,workY(203));if(selected&&!tabsFocused)c.drawSelectionGlow(52,workY(198),78,21);}
    void workHint(String value){c.pcCenter(c.pcShort(value,106),91,workY(140));}
    void draw() {
        if(tab>0){workshop.draw();return;}
        load();refresh();long now=System.currentTimeMillis();
        beginPage(step==1&&gradeCount>0?StoneShop.NAMES[ownedGrades[stoneSelection]-1]:count>0?c.bag.itemName(kind,item):"");
        try{
            c.pcCenter("Đá cường hóa",91,workY(57));
            c.img(equipment,40,workY(72));c.img(material,94,workY(72));
            if(count>0)c.img(c.bag.itemIcon(kind,item),54,workY(83));
            if(c.economy.material(grade-1)>0)c.img(c.stoneShop.icon(grade-1),107,workY(83));
            drawUpgradeFx(now);c.pcCenter("+"+expected,67,workY(108));c.pcCenter("x"+c.economy.material(grade-1),120,workY(108));
            rateBar(ForgeRules.chance(expected,grade,quantity,lucky));workHint(step==0?"Chọn trang bị":step==1?"Chọn đá cường hóa":"Chọn bùa và cường hóa");
            c.img(lucky?on:off,40,workY(157));c.img(luckyIcon,54,workY(157));c.pcText("May 25% ("+c.economy.material(5)+")",69,workY(158));
            c.img(protect?on:off,40,workY(173));c.img(protectIcon,54,workY(173));c.pcText("Bảo vệ ("+c.economy.material(6)+")",69,workY(174));
            if(focus==7&&!tabsFocused)c.drawSelectionGlow(39,workY(155),106,14);
            if(focus==8&&!tabsFocused)c.drawSelectionGlow(39,workY(171),106,14);
            c.img(continuous?on:off,40,workY(187));c.pcText("Liên tục",55,workY(187));if(focus==2&&!tabsFocused)c.drawSelectionGlow(39,workY(185),106,13);
            actionButton(running?"Dừng":"Cường hóa",focus==1);
            if(focus==9&&!tabsFocused)c.drawSelectionGlow(94,workY(72),52,53);
            for(int n=0;n<25;n++){
                int i=page*25+n;Image icon=null;String amount=null;
                if(step==1){if(i<gradeCount){icon=c.stoneShop.icon(ownedGrades[i]-1);amount="L"+ownedGrades[i];}}else if(i<count)icon=c.bag.itemIcon(kinds[i],items[i]);
                gridSlot(n,icon,amount,focus==0&&i==(step==1?stoneSelection:selection)&&(step==1?gradeCount:count)>0);
            }
            pages(page,step==1?gradeCount:count);
            if(info&&step==2&&(focus==7||focus==8||focus==9))c.stoneShop.drawInfo(focus==7?5:focus==8?6:grade-1,new int[]{94,workY(72),52,53});
            else if(info&&step==1&&gradeCount>0)c.stoneShop.drawInfo(ownedGrades[stoneSelection]-1,new int[]{gridX(stoneSelection),gridRowY(stoneSelection),25,25});
            else if(info&&count>0)c.tooltip.draw(kind,item,new int[]{gridX(selection%25),gridRowY(selection%25),25,25});
        }finally{endPage();}
    }

    void upgrade() {
        if (running) {
            running = false;
            return;
        }
        if (count == 0 || expected >= ForgeRules.MAX_RANK)
            return;
        if (c.net.roomId > 0) {
            c.message("Rời phòng trước khi rèn");
            return;
        }
        if (!checkMaterials()) return;
        if(c.onlineAccount()&&!c.net.forgeChanceCap){c.message("Cập nhật máy chủ cường hóa");return;}
        running = continuous;
        submit();
    }

    String materialError() {
        boolean noLucky=lucky&&c.economy.material(5)<1;
        boolean noProtect=protect&&c.economy.material(6)<1;
        if(noLucky&&noProtect)return "Đã hết bùa may mắn và bùa bảo vệ.";
        if(noLucky)return "Đã hết bùa may mắn 25%.";
        if(noProtect)return "Đã hết bùa bảo vệ.";
        if(c.economy.material(grade-1)<quantity)return "Chưa đủ đá cường hóa Lv"+grade+".";
        return null;
    }

    boolean checkMaterials() {
        String error=materialError();
        if(error==null)return true;
        failed();
        c.popup.notice("Thông báo",error);
        return false;
    }

    void submit() {
        if (sending() || c.net.pending.length() > 0)
            return;
        if(!checkMaterials())return;
        if (c.onlineAccount()) {
            if (requestKey.length() == 0)
                requestKey = c.nextEconomyKey();
            c.net.forgeKind = kind;
            c.net.forgeItem = item;
            c.net.forgeExpected = expected;
            c.net.forgeProgressExpected = expectedProgress;
            c.net.economyKey = requestKey;
            c.net.craftGrade=grade;c.net.craftQuantity=quantity;c.net.craftLucky=lucky;c.net.craftProtect=protect;
            c.net.request("forgechance");
        } else if (c.economy.forgeChance(kind,item,expected,grade,quantity,lucky,protect))
            complete();
        else
            failed();
    }

    void complete() {
        int before = expected, beforeProgress = expectedProgress,
                from = before >= ForgeRules.MAX_RANK ? 100 : beforeProgress * 100 / ForgeRules.cost(before);
        confirm = 0;
        requestKey = "";
        refresh();
        animFrom = from;
        animTo = 100;
        animStart = System.currentTimeMillis();
        nextAt = animStart + 1100;
        if (expected > before) {
            successUntil = animStart + 1100;
            riseStart = animStart;
            riseRank = expected;
        }
        resultKind=expected>before?1:-1;resultUntil=animStart+1800;if(resultKind<0)successUntil=0;
        c.message(expected > before ? "Trang bị +" + expected : expected<before?"Giảm xuống +"+expected:"Giữ cấp +"+expected);
    }

    void failed() {
        running = false;
        confirm = 0;
    }

    void tick() {
        if (c.mode != 18) {
            running = false;
            return;
        }
        if (!running || c.net.busy || c.net.pending.length() > 0 || System.currentTimeMillis() < nextAt)
            return;
        refresh();
        if (count == 0 || expected >= ForgeRules.MAX_RANK) {
            running = false;
            c.message(expected >= ForgeRules.MAX_RANK ? "Đã đạt +15" : "Dừng: chưa chọn trang bị");
            return;
        }
        if(!checkMaterials())return;
        submit();
    }

    void toggle() {
        continuous = !continuous;
        if (!continuous)
            running = false;
    }

    void leave() {
        running = false;
        c.openLobby();
    }

    void changeTab(int value){
        if(sending()||workshop.locked()){c.message("Chờ xác nhận giao dịch trước");return;}
        running=false;info=false;resultUntil=successUntil=0;tab=value;tabSelection=value;tabsFocused=false;workshop.reset();refresh();
    }

    void key(int key, int dir, boolean ok) {
        if(key=='*'||key=='#'){changeTab((tab+(key=='*'?1:2))%3);return;}
        if(key=='0'){info=false;tabsFocused=!tabsFocused;tabSelection=tab;return;}
        if(tabsFocused){if(key==-7||dir==2){tabsFocused=false;return;}if(dir==4||dir==8)tabSelection=(tabSelection+(dir==4?2:1))%3;else if(ok)changeTab(tabSelection);return;}
        if(tab>0){workshop.key(key,dir,ok);return;}
        if(step==2&&key==-7){step=1;focus=0;info=false;return;}if(step==2&&focus==0&&(dir!=0||ok))step=0;
        if(step<2){if(key==-7){if(step==1){step=0;info=false;}else leave();return;}if(key==-6){info=!info;return;}if(dir!=0){info=false;if(step==1){stoneSelection=Battle.clamp(stoneSelection+(dir==1||dir==4?-1:1),0,Math.max(0,gradeCount-1));previewStone();}else select(Battle.clamp(selection+(dir==1?-1:dir==2?1:dir==4?-5:5),0,count-1));return;}if(ok){info=false;if(step==0){if(count>0){step=1;focus=0;previewStone();}}else if(gradeCount>0){grade=ownedGrades[stoneSelection];quantity=1;step=2;focus=7;}else c.message("Chưa có đá cường hóa");}return;}

        if(!sending()&&!running){


            if(key=='l'||key=='L'){lucky=!lucky;focus=7;requestKey="";return;}
            if(key=='p'||key=='P'){protect=!protect;focus=8;requestKey="";return;}
        }
        if(key==-6&&(focus==7||focus==8||focus==9)){info=!info;return;}
        if(focus>=7&&focus<=9){
            if(dir==4)focus=focus==9?0:focus==7?9:7;
            else if(dir==8)focus=focus==9?7:focus==7?8:2;
            else if(dir==1||dir==2){if(focus==9&&!sending()&&!running){step=1;focus=0;info=false;}else focus=0;}
            else if(ok&&!sending()&&!running){if(focus==7)lucky=!lucky;else if(focus==8)protect=!protect;else{step=1;focus=0;info=false;}requestKey="";}
            else if(key==-7)leave();
            return;
        }
        if (key == -6) {
            if (info)
                info = false;
            else if (count > 0)
                info = true;
            return;
        }
        if (key == -7) {
            leave();
            return;
        }
        // QWERTY Space swaps between the forge controls and the equipment bag.
        // Enter/5/center-FIRE remains the activation key.
        if (key == 32) {
            info = false;
            focus = focus == 0 ? 1 : 0;
            return;
        }
        if (dir != 0) {
            if (focus == 0) {
                if (dir == 1 || dir == 2) {
                    int row = selection % 25 / 5;
                    if (dir == 1 && selection % 5 == 0 && page > 0)
                        select(Math.min((page - 1) * 25 + row * 5 + 4, count - 1));
                    else if (dir == 1 && selection % 5 == 0)
                        focus = 1;
                    else if (dir == 2 && selection % 5 == 4 && page < (count - 1) / 25)
                        select(Math.min((page + 1) * 25 + row * 5, count - 1));
                    else if (dir == 2 && selection % 5 == 4)
                        focus = 1;
                    else
                        select(Battle.clamp(selection + (dir == 1 ? -1 : 1), 0, count - 1));
                } else if (dir == 4) {
                    if (selection >= 5)
                        select(selection - 5);
                    else
                        focus = 3;
                } else if (selection + 5 < count)
                    select(selection + 5);
                else
                    focus = 6;
            } else if (focus == 6)
                focus = dir == 4 ? 0 : dir == 1 ? 2 : dir == 2 ? 0 : 1;
            else if (focus == 2)
                focus = dir == 4 ? 8 : dir == 2 ? 0 : 1;
            else if (focus == 1) {
                if (dir == 2) {
                    focus = 0;
                } else if (dir == 4) {
                    focus = 2;
                } else if (dir == 1) {
                    focus = 1;
                } else {
                    focus = 2;
                }
            }
            else
                focus = 0;
            return;
        }
        if (ok) {
            if (focus == 3)
                leave();
            else if (focus == 4 || focus == 5)
                select(Battle.clamp(selection + (focus == 4 ? -25 : 25), 0, count - 1));
            else if (focus == 2)
                toggle();
            else if (focus == 6) {
                if (dir == 1) {
                    focus = 1;
                } else {
                    focus = 0;
                }
            } else {
                focus = 1;
                upgrade();
            }
        }
    }

    void pointer(int x,int y){
        if(workshop.tabPointer(x,y))return;
        tabsFocused=false;
        if(tab>0){workshop.pointer(x,y);return;}
        if(x>=289&&y<(compact()?25:33)){leave();return;}
        if(y>=navY()&&y<navY()+16){if(x>=150&&x<185){if(step!=1)select(Math.max(0,(page-1)*25));return;}if(x>=265&&x<300){if(step!=1&&(page+1)*25<count)select((page+1)*25);return;}}
        if(x>=154&&x<284&&y>=gridY()&&y<gridY()+130){int id=(step==1?0:page*25)+(y-gridY())/26*5+(x-154)/26;if(step==1){if(id<gradeCount){stoneSelection=id;key(10,0,true);}}else if(id<count){select(id);if(step==0)key(10,0,true);focus=0;}return;}
        if(step<2)return;
        if(!sending()&&!running&&x>=39&&x<146){
            if(y>=workY(155)&&y<workY(155)+14){lucky=!lucky;focus=7;requestKey="";return;}
            if(y>=workY(171)&&y<workY(171)+14){protect=!protect;focus=8;requestKey="";return;}
            if(y>=workY(185)&&y<workY(198)){focus=2;toggle();return;}
            if(x>=94&&y>=workY(72)&&y<workY(72)+53||y>=workY(140)&&y<workY(140)+12){step=1;focus=0;info=false;return;}
        }
        if(x>=52&&x<130&&y>=workY(198)&&y<workY(198)+21){focus=1;upgrade();}
    }
}
