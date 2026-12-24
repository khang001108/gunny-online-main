import javax.microedition.lcdui.*;

/**
 * Two working slots and two inventory sections, following the supplied native
 * forge.
 */
final class ForgeScreen {
    void releaseArt(){for(int i=0;i<iconSources.length;i++)iconSources[i]=iconFits[i]=null;nextIcon=0;nameField=themeLeft=themeInventory=null;themeTab=-1;workshop.releaseArt();resultSuccess=resultFailure=glow=star=null;frame=stone=stoneSmall=left=inventoryPanel=cell=equipTab=equipment=material=percent=action=fill=success=slotSuccess=continuousText=stoneLabel=hammer=closeButton=luckyIcon=lucky15Icon=protectIcon=null;for(int i=0;i<strength.length;i++)strength[i]=null;running=false;}

    Image resultSuccess,resultFailure,glow,star;int resultKind;long resultUntil;
    final PhoneCanvas c;
    final ForgeWorkshop workshop;
    int tab;boolean tabsFocused;int tabSelection;
    int page, selection, count, kind, item, expected, expectedProgress, focus, confirm, animFrom, animTo, riseRank;
    final int[] kinds = new int[ForgeRules.SLOTS+JewelryState.CAPACITY], items = new int[ForgeRules.SLOTS+JewelryState.CAPACITY];
    final Image[] strength = new Image[16];
    String requestKey = "";
    Image closeButton,luckyIcon,lucky15Icon,protectIcon;
    Image nameField;
    final Image[] iconSources=new Image[32],iconFits=new Image[32];
    final int[] iconWidths=new int[32],iconHeights=new int[32];int nextIcon;
    Image themeLeft,themeInventory;int themeTab=-1;
    Image frame, stone, stoneSmall, left, inventoryPanel, cell, equipTab, equipment, material, percent, action, fill,
            success, slotSuccess, continuousText, stoneLabel, hammer;
    int grade=1,quantity=1;
    boolean lucky15,lucky25,protect;
    int luckyValue(){return (lucky15?15:0)+(lucky25?25:0);}
    void cycleLucky(){if(focus==10)lucky25=!lucky25;else lucky15=!lucky15;requestKey="";}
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
        c.jewels.refresh();
        gradeCount=0;for(int g=1;g<=5;g++)if(c.economy.material(g-1)>0)ownedGrades[gradeCount++]=g;stoneSelection=Math.min(stoneSelection,Math.max(0,gradeCount-1));
        previewStone();
        page=step==1?0:selection/PAGE_SIZE;
        count = 0;
        for (int k = 0; k < 7; k++)
            if (ForgeRules.allowed(k))
                for (int i = 0; i < GarmentCatalog.count(c.gender,k); i++)
                    if (c.inventory.owns(k, i) && !(k == 0 && !ShopCatalog.weapon(i))) {
                        kinds[count] = k;
                        items[count++] = i;
                    }
        JewelryState jewelry=c.jewels.state();for(int j=0;j<JewelryState.CAPACITY;j++)if(jewelry.catalog(j)>=0){kinds[count]=9;items[count++]=j;}
        selection = Math.min(selection, Math.max(0, count - 1));
        if (count > 0) {
            kind = kinds[selection];
            item = items[selection];
            if(kind==9){expected=jewelry.rank[item];expectedProgress=0;}
            else{int i = ForgeRules.index(c.gender, kind, item);
            expected = c.economy.ranks()[i];
            expectedProgress = c.economy.progress()[i];}
        }
    }

    boolean sending() {
        return c.net.operation.equals("forgechance") || c.net.pending.equals("forgechance") || kind==9&&(c.net.operation.equals("jeweldo")||c.net.pending.equals("jeweldo"));
    }

    void select(int index) {
        if (sending() || index < 0 || index >= count)
            return;
        running = false;
        resultUntil=successUntil=riseStart=0;
        selection = index;
        page = index / PAGE_SIZE;
        confirm = 0;
        requestKey = "";
        refresh();
    }

    void load() {
        c.bag.load();
        if (frame != null)
            return;
        frame = c.combatRoomArt("forge780-frame");
        closeButton = NativeUi.fit(c.bag.close,16*c.s,16*c.s,2*c.s);
        luckyIcon=NativeUi.fit(c.stoneShop.icon(5),12*c.s,12*c.s,0);lucky15Icon=NativeUi.fit(c.stoneShop.icon(16),12*c.s,12*c.s,0);protectIcon=NativeUi.fit(c.stoneShop.icon(6),12*c.s,12*c.s,0);
        stone = c.stoneShop.icon(0);
        stoneSmall = NativeUi.fit(stone, 12 * c.s, 12 * c.s, 2 * c.s);
        String prefix="forgepc-strength-"+(compact()?"wide-":"");
        left=forgeSkin(c.combatRoomArt(prefix+"work-skin"));inventoryPanel=forgeSkin(c.combatRoomArt(prefix+"bag-skin"));
        nameField=NativeUi.fit(c.bag.input,128*c.s,17*c.s,3*c.s);
        cell = NativeUi.fit(c.bag.cell, gridCell() * c.s, gridCell() * c.s, 2 * c.s);
        equipTab = NativeUi.fit(c.bag.equipOn, 21 * c.s, 43 * c.s, 2 * c.s);
        equipment = c.combatRoomArt("forge780-equipment");
        material = c.combatRoomArt("forge780-material");
        percent = NativeUi.fit(c.combatRoomArt("forge780-percent"), 82 * c.s, 10 * c.s, 3 * c.s);
        action = c.combatRoomArt("forgepc-strength-action");
        fill = NativeUi.fit(c.combatRoomArt("forge780-fill"), 76 * c.s, 6 * c.s, 2 * c.s);
        resultSuccess=c.combatRoomArt("forge789-success");resultFailure=c.combatRoomArt("forge789-failure");
        glow=c.combatRoomArt("forge789-glow");star=c.combatRoomArt("forge789-star");
        continuousText = c.combatRoomArt("forge780-continuous");
        stoneLabel = c.combatRoomArt("forge780-stone-label");
        hammer = NativeUi.fit(c.combatRoomArt("forge780-hammer"),
        14 * c.s, 14 * c.s, 2 * c.s);
    }

    int percent() {
        return count==0||expected>=ForgeRules.MAX_RANK?0:ForgeRules.chance(expected,grade,quantity,luckyValue())/100;
    }

    int shownPercent(){return percent();}
    void previewStone(){if(step==1&&gradeCount>0){grade=ownedGrades[stoneSelection];quantity=1;requestKey="";}}
    void drawForgeBurst(int cx,int cy,long now,long start){
        if(now<start||now-start>=1100)return;
        int elapsed=(int)(now-start),frame=Math.min(5,elapsed*6/1100);
        c.part(glow,frame*60,0,60,60,cx-30,cy-30,false);
        for(int i=0;i<4;i++){
            int p=(elapsed/100+i*2)%8;
            int dx=p<3?-24+p*24:p<5?24:p<7?24-(p-4)*24:-24;
            int dy=p<3?-20:p<5?-20+(p-2)*20:p<7?20:0;
            c.img(star,cx+dx-5,cy+dy-5);
        }
    }
    void drawRankRise(int rank,int cx,int cy,long now,long start){
        if(rank<=0||rank>=strength.length||now<start||now-start>=1100)return;
        if(strength[rank]==null)strength[rank]=c.combatRoomArt("strength780-"+rank);
        Image icon=strength[rank];
        if(icon==null)return;
        int w=icon.getWidth()/c.s,h=icon.getHeight()/c.s;
        int y=cy+6-(int)((now-start)*18/1100);
        c.img(icon,cx-w/2,y-h/2);
    }
    void drawUpgradeFx(long now){
        if(now<animStart)return;
        int cx=contentX(40)+51/2,cy=workY(72)+46/2;
        if(now<successUntil)drawForgeBurst(cx,cy,now,animStart);
        drawRankRise(riseRank,cx,cy,now,riseStart);
    }

    void drawResultOverlay() {
        long now=System.currentTimeMillis();
        if(now>=resultUntil)return;
        c.all();if(compact())c.wideLayout.direct=true;
        // Keep the rising rank readable below the success banner; failed and
        // fusion outcomes retain their original placement.
        int y=resultKind>0&&tab!=1?(compact()?8:32):(compact()?30:54);
        c.img(resultKind>0?resultSuccess:resultFailure,16,Math.max(0,y-(int)Math.min(10,Math.max(0L,now-animStart)/130)));
        endPage();
    }

    static final int CONTENT_OFFSET_X = 1, GRID_COLUMNS=5, PAGE_SIZE=25;
    int contentX(int x){return x+CONTENT_OFFSET_X;}
    boolean compact(){return c.wideLayout!=null;}
    int panelY(){return compact()?21:39;}
    int bagX(int x){return contentX(x)-2;}
    int closeY(){return compact()?4:10;}
    boolean closeHit(int x,int y){return x>=289&&x<305&&y>=closeY()&&y<closeY()+16;}
    int gridCell(){return compact()?22:25;}
    Image forgeSkin(Image im){return compact()&&im!=null?NativeUi.fit(im,im.getWidth(),152*c.s,5*c.s):im;}
    int gridY(){return panelY()+(compact()?20:21);}
    int rowPitch(){return compact()?23:28;}
    int colPitch(){return compact()?25:26;}
    int gridIndex(int x,int y){int col=(x-gridX(0))/colPitch(),row=(y-gridY())/rowPitch();if(x<gridX(0)||y<gridY()||col>=GRID_COLUMNS||row>=5||(x-gridX(0))%colPitch()>=gridCell()||(y-gridY())%rowPitch()>=gridCell())return -1;return row*GRID_COLUMNS+col;}
    int navY(){return panelY()+(compact()?135:159);}
    int workY(int y){
        int top=panelY()-(compact()?3:0);
        if(y<72)return top+(compact()?8:5)+y-57;
        if(y<123)return top+(compact()?18:22)+y-72;
        if(y<138)return top+(compact()?70:77)+y-123;
        if(y<155)return top+(compact()?82:90)+y-140;
        if(y<171)return top+(compact()?92:102)+y-155;
        if(y<185)return top+(compact()?104:116)+y-171;
        if(y<198)return top+(compact()?116:130)+y-185;
        return top+(compact()?130:151)+y-198;
    }
    int gridX(int n){return bagX(compact()?181:178)+n%GRID_COLUMNS*colPitch();}
    int gridRowY(int n){return gridY()+n/GRID_COLUMNS*rowPitch();}
    /** Each native PC panel includes its own rim, rather than the strengthen rim. */
    Image panelSkin(Image border,Image skin){
        if(skin==null)return border;
        int w=border.getWidth(),h=border.getHeight();
        if(skin.getWidth()!=w||skin.getHeight()!=h)throw new IllegalArgumentException("Sai kích thước nền Tiệm Rèn");
        return skin;
    }
    void prepareTheme(){
        if(tab==0||themeTab==tab)return;
        String name="forgepc-"+(tab==1?"fusion":"transfer")+(compact()?"-wide":"");
        themeLeft=panelSkin(left,forgeSkin(c.combatRoomArt(name+"-work-skin")));
        themeInventory=panelSkin(inventoryPanel,forgeSkin(c.combatRoomArt(name+"-bag-skin")));
        themeTab=tab;
    }
    void beginPage(String name){
        load();prepareTheme();c.economy.supplies.refresh();c.all();c.drawMenuBackground();c.img(frame,4,8);
        if(compact())c.wideLayout.direct=true;
        HeaderArt.panel(c,HeaderArt.PANEL_FORGE,14,compact()?12:18);
        c.img(closeButton,289,closeY());c.bag.drawBalancesAt(compact()?5:12);
        workshop.inactiveTabs();
        c.img(tab==0?left:themeLeft,contentX(35),panelY());c.img(tab==0?inventoryPanel:themeInventory,bagX(174),panelY());
        c.img(nameField,bagX(178),panelY()+2);c.pcText(c.pcShort(name,120),bagX(181),panelY()+7);
        workshop.activeTab();
    }
    void endPage(){if(compact())c.wideLayout.direct=false;}
    Image fittedIcon(Image source,int width,int height){
        for(int i=0;i<iconSources.length;i++)if(iconSources[i]==source&&iconWidths[i]==width&&iconHeights[i]==height)return iconFits[i];
        int sw=source.getWidth(),sh=source.getHeight(),x1=sw,y1=sh,x2=-1,y2=-1;int[] pixels=new int[sw*sh];source.getRGB(pixels,0,sw,0,0,sw,sh);
        for(int y=0;y<sh;y++)for(int x=0;x<sw;x++)if((pixels[y*sw+x]>>>24)>8){x1=Math.min(x1,x);x2=Math.max(x2,x);y1=Math.min(y1,y);y2=Math.max(y2,y);}
        if(x2<0)return source;
        Image icon=Image.createImage(source,x1,y1,x2-x1+1,y2-y1+1,0);
        int maxW=Math.min(23*c.s,(width-2)*c.s),maxH=Math.min(23*c.s,(height-2)*c.s),w=icon.getWidth(),h=icon.getHeight();
        if(w>maxW||h>maxH){int dw=w>maxW?maxW:w,dh=Math.max(1,h*dw/w);if(dh>maxH){dh=maxH;dw=Math.max(1,w*dh/h);}icon=NativeUi.fit(icon,dw,dh,0);}
        int at=nextIcon++%iconSources.length;iconSources[at]=source;iconWidths[at]=width;iconHeights[at]=height;return iconFits[at]=icon;
    }
    void centerIcon(Image source,int x,int y,int width,int height){
        if(source==null)return;Image icon=fittedIcon(source,width,height);
        c.g.drawImage(icon,c.ox+x*c.s+(width*c.s-icon.getWidth())/2,c.oy+y*c.s+(height*c.s-icon.getHeight())/2,20);
    }
    void gridSlot(int n,Image icon,String amount,boolean selected){int x=gridX(n),y=gridRowY(n);c.img(cell,x,y);centerIcon(icon,x,y,gridCell(),gridCell());if(amount!=null)c.pcText(amount,x+1,y+(compact()?gridCell()-10:16));if(selected&&!tabsFocused)c.drawSelectionGlow(x,y,gridCell(),gridCell());}
    int pageDirection(int x,int y){
        if(y<navY()-2||y>=navY()+15)return 0;
        if(Math.abs(x-bagX(192))<=12)return -1;
        if(Math.abs(x-bagX(292))<=12)return 1;
        return 0;
    }
    void pages(int page,int total){
        Image prev=c.bag.pagePrevious,next=c.bag.pageNext;
        if(prev!=null)c.img(prev,bagX(192)-prev.getWidth()/(2*c.s),navY());
        c.pcCenter("(space) "+(page+1)+"/"+Math.max(1,(total+PAGE_SIZE-1)/PAGE_SIZE),bagX(242),navY()+2);
        if(next!=null)c.img(next,bagX(292)-next.getWidth()/(2*c.s),navY());
    }
    void rateBar(int chance){c.img(percent,contentX(62),workY(123));int w=76*chance/10000;if(w>0)c.part(fill,0,0,w,6,contentX(65),workY(125),false);c.pcCenter("Tỉ lệ: "+chance/100+(chance%100==0?"":"."+(chance%100<10?"0":"")+chance%100)+"%",contentX(103),workY(123));}
    void actionButton(String label,boolean selected){c.img(action,contentX(64),workY(198));if(selected&&!tabsFocused)c.drawSelectionGlow(contentX(64),workY(198),78,21);}
    void workHint(String value){c.pcCenter(c.pcShort(value,128),contentX(103),workY(140));}
    void draw() {
        if(tab>0){workshop.draw();return;}
        load();refresh();long now=System.currentTimeMillis();
        beginPage(step==1&&gradeCount>0?StoneShop.NAMES[ownedGrades[stoneSelection]-1]:count>0?c.bag.itemName(kind,item):"");
        try{
            c.pcCenter("Đá cường hóa",contentX(103),workY(57));
            c.img(equipment,contentX(40),workY(72));c.img(material,contentX(115),workY(72));
            if(count>0)centerIcon(c.bag.itemIcon(kind,item),contentX(40),workY(72),51,46);
            if(c.economy.material(grade-1)>0)centerIcon(c.stoneShop.icon(grade-1),contentX(115),workY(72),51,46);
            drawUpgradeFx(now);c.pcCenter("+"+expected,contentX(67),workY(108));c.pcCenter("x"+c.economy.material(grade-1),contentX(141),workY(108));
            rateBar(ForgeRules.chance(expected,grade,quantity,luckyValue()));
            c.ui.checkbox(lucky15,contentX(40),workY(157)-12,10);c.img(lucky15Icon,contentX(54),workY(157)-12);c.pcText(c.pcShort("May 15% ("+c.economy.material(16)+")",98),contentX(69),workY(157)-11);
            c.ui.checkbox(lucky25,contentX(40),workY(157),10);c.img(luckyIcon,contentX(54),workY(157));c.pcText(c.pcShort("May 25% ("+c.economy.material(5)+")",98),contentX(69),workY(158));
            c.ui.checkbox(protect,contentX(40),workY(173),10);c.img(protectIcon,contentX(54),workY(173));c.pcText(c.pcShort("Bảo vệ ("+c.economy.material(6)+")",98),contentX(69),workY(174));
            if(focus==7&&!tabsFocused)c.drawSelectionGlow(contentX(39),workY(157)-13,128,12);
            if(focus==10&&!tabsFocused)c.drawSelectionGlow(contentX(39),workY(155),128,14);
            if(focus==8&&!tabsFocused)c.drawSelectionGlow(contentX(39),workY(171),128,14);
            c.ui.checkbox(continuous,contentX(40),workY(187),10);c.pcText("Liên tục",contentX(67),workY(187));if(focus==2&&!tabsFocused)c.drawSelectionGlow(contentX(39),workY(185),128,13);
            actionButton(running?"Dừng":"Cường hóa",focus==1);
            if(focus==9&&!tabsFocused)c.drawSelectionGlow(contentX(115),workY(72),52,53);
            for(int n=0;n<PAGE_SIZE;n++){
                int i=page*PAGE_SIZE+n;Image icon=null;String amount=null;
                if(step==1){if(i<gradeCount){icon=c.stoneShop.icon(ownedGrades[i]-1);amount="L"+ownedGrades[i];}}else if(i<count)icon=c.bag.itemIcon(kinds[i],items[i]);
                gridSlot(n,icon,amount,focus==0&&i==(step==1?stoneSelection:selection)&&(step==1?gradeCount:count)>0);
            }
            pages(page,step==1?gradeCount:count);
            if(info&&step==2&&(focus==7||focus==8||focus==9||focus==10))c.stoneShop.drawInfo(focus==7?16:focus==10?5:focus==8?6:grade-1,new int[]{contentX(115),workY(72),51,46});
            else if(info&&step==1&&gradeCount>0)c.stoneShop.drawInfo(ownedGrades[stoneSelection]-1,new int[]{gridX(stoneSelection),gridRowY(stoneSelection),25,25});
            else if(info&&count>0&&kind==9)c.tooltip.goods(c.bag.itemName(kind,item),"Trang sức",c.jewels.details(c.jewels.state().catalog(item),expected),new int[]{gridX(selection%PAGE_SIZE),gridRowY(selection%PAGE_SIZE),25,25});
            else if(info&&count>0)c.tooltip.draw(kind,item,new int[]{gridX(selection%PAGE_SIZE),gridRowY(selection%PAGE_SIZE),25,25});
            drawTouchGhost();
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
        boolean no15=lucky15&&c.economy.material(16)<1,no25=lucky25&&c.economy.material(5)<1;boolean noLucky=no15||no25;
        boolean noProtect=protect&&c.economy.material(6)<1;
        if(noLucky&&noProtect)return "Đã hết bùa may mắn và bùa bảo vệ.";
        if(noLucky)return "Đã hết vé đỏ Cường hóa "+(no15&&no25?"15% và 25":no15?"15":"25")+"%.";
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
        if(kind==9){c.jewels.grade=grade;c.jewels.amount=quantity;c.jewels.lucky=luckyValue();c.jewels.protect=protect;c.jewels.submit("forge",item,1,-1);return;}
        if(c.onlineAccount()&&(lucky15&&c.net.forgeExchangeVersion<3||luckyValue()==40&&c.net.forgeExchangeVersion<4)){c.popup.notice("Cường hóa","Cần cập nhật máy chủ cho bùa đã chọn.");return;}
        if (c.onlineAccount()) {
            if (requestKey.length() == 0)
                requestKey = c.nextEconomyKey();
            c.net.forgeKind = kind;
            c.net.forgeItem = item;
            c.net.forgeExpected = expected;
            c.net.forgeProgressExpected = expectedProgress;
            c.net.economyKey = requestKey;
            c.net.craftGrade=grade;c.net.craftQuantity=quantity;c.net.craftLucky=luckyValue()>0;c.net.craftLuckyPercent=luckyValue();c.net.craftProtect=protect;
            c.net.request("forgechance");
        } else if (c.economy.forgeChance(kind,item,expected,grade,quantity,luckyValue(),protect))
            complete();
        else
            failed();
    }

    void complete() {
        if(c.onlineAccount()&&lucky15)c.economy.supplies.loaded=false;
        int before = expected, beforeProgress = expectedProgress,
                from = before >= ForgeRules.MAX_RANK ? 100 : beforeProgress * 100 / ForgeRules.cost(before);
        confirm = 0;
        requestKey = "";
        refresh();
        animFrom = from;
        animTo = 100;
        animStart = System.currentTimeMillis();
        nextAt = animStart + 1100;
        riseStart=0;
        if (expected != before) {
            riseStart = animStart;
            riseRank = expected;
        }
        if (expected > before) successUntil = animStart + 1100;
        resultKind=expected>before?1:-1;resultUntil=animStart+1800;if(resultKind<0)successUntil=0;
        c.toastTicks=0; // outcome art and the new rank already communicate the result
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
        running=false;info=false;resultUntil=successUntil=riseStart=0;tab=value;tabSelection=value;tabsFocused=false;workshop.reset();refresh();
    }

    void focusTabs(){info=false;tabsFocused=true;tabSelection=tab;}
    void nextForgePage(){
        if(sending()||workshop.locked()||running)return;
        info=false;
        if(tab>0){workshop.nextPage();return;}
        if(step==1||count==0)return;
        int pages=Math.max(1,(count+PAGE_SIZE-1)/PAGE_SIZE);
        if(pages>1)select(((page+1)%pages)*PAGE_SIZE);
        focus=0;
        if(step==2)step=0;
    }
    void key(int key, int dir, boolean ok) {
        if(key=='*'||key=='#'||key=='p'||key=='P'||key=='l'||key=='L'){changeTab(workshop.nextTab(tab,key=='*'||key=='l'||key=='L'?1:-1));return;}
        if(key=='0'){if(tabsFocused)tabsFocused=false;else focusTabs();return;}
        if(tabsFocused){
            if(key==32)return;
            if(key==-7||dir==1||dir==2||ok){tabsFocused=false;return;}
            if(dir==4||dir==8){
                int next=workshop.nextTab(tab,dir==4?-1:1);
                changeTab(next);focusTabs();
            }
            return;
        }
        if(key==32){nextForgePage();return;}
        if(tab>0){workshop.key(key,dir,ok);return;}
        if(dir==1&&(step<2&&(step==1?stoneSelection:selection)%GRID_COLUMNS==0||step==2&&focus==1)){focusTabs();return;}
        if(step==2&&key==-7){step=1;focus=0;info=false;return;}if(step==2&&focus==0&&(dir!=0||ok))step=0;
        if(step<2){if(key==-7){if(step==1){step=0;info=false;}else leave();return;}if(key==-6){info=!info;return;}if(dir!=0){info=false;if(step==1){stoneSelection=Battle.clamp(stoneSelection+(dir==1?-1:dir==2?1:dir==4?-GRID_COLUMNS:GRID_COLUMNS),0,Math.max(0,gradeCount-1));previewStone();}else select(Battle.clamp(selection+(dir==1?-1:dir==2?1:dir==4?-GRID_COLUMNS:GRID_COLUMNS),0,count-1));return;}if(ok){info=false;if(step==0){if(count>0){step=1;focus=0;previewStone();}}else if(gradeCount>0){grade=ownedGrades[stoneSelection];quantity=1;step=2;focus=7;}else c.message("Chưa có đá cường hóa");}return;}

        if(!sending()&&!running){


            if(key=='l'||key=='L'){focus=7;cycleLucky();requestKey="";return;}
            if(key=='k'||key=='K'){focus=10;cycleLucky();return;}
            if(key=='p'||key=='P'){protect=!protect;focus=8;requestKey="";return;}
        }
        if(key==-6&&(focus==7||focus==8||focus==9||focus==10)){info=!info;return;}
        if(focus>=7&&focus<=10){
            if(dir==4)focus=focus==9?0:focus==7?9:focus==10?7:10;
            else if(dir==8)focus=focus==9?7:focus==7?10:focus==10?8:2;
            else if(dir==1||dir==2){if(focus==9&&!sending()&&!running){step=1;focus=0;info=false;}else focus=0;}
            else if(ok&&!sending()&&!running){if(focus==7||focus==10)cycleLucky();else if(focus==8)protect=!protect;else{step=1;focus=0;info=false;}requestKey="";}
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
        if (dir != 0) {
            if (focus == 0) {
                if (dir == 1 || dir == 2) {
                    int row = selection % PAGE_SIZE / GRID_COLUMNS;
                    if (dir == 1 && selection % GRID_COLUMNS == 0 && page > 0)
                        select(Math.min((page - 1) * PAGE_SIZE + row * GRID_COLUMNS + GRID_COLUMNS-1, count - 1));
                    else if (dir == 1 && selection % GRID_COLUMNS == 0)
                        focus = 1;
                    else if (dir == 2 && selection % GRID_COLUMNS == GRID_COLUMNS-1 && page < (count - 1) / PAGE_SIZE)
                        select(Math.min((page + 1) * PAGE_SIZE + row * GRID_COLUMNS, count - 1));
                    else if (dir == 2 && selection % GRID_COLUMNS == GRID_COLUMNS-1)
                        focus = 1;
                    else
                        select(Battle.clamp(selection + (dir == 1 ? -1 : 1), 0, count - 1));
                } else if (dir == 4) {
                    if (selection >= GRID_COLUMNS)
                        select(selection - GRID_COLUMNS);
                    else
                        focus = 3;
                } else if (selection + GRID_COLUMNS < count)
                    select(selection + GRID_COLUMNS);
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
                select(Battle.clamp(selection + (focus == 4 ? -PAGE_SIZE : PAGE_SIZE), 0, count - 1));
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

    int touchSlot=-1,touchTab,touchStep,touchX,touchY;long touchAt;boolean touchMoved,touchHeld;int touchNowX,touchNowY;
    boolean touchPress(int x,int y){touchSlot=-1;if(sending()||running||tab>0&&workshop.locked())return false;int slot=gridIndex(x,y);if(slot<0)return false;touchSlot=slot;touchTab=tab;touchStep=step;touchX=x;touchY=y;touchAt=System.currentTimeMillis();touchMoved=touchHeld=false;touchNowX=x;touchNowY=y;return true;}
    boolean touchDrag(int x,int y){if(touchSlot<0)return false;if(!touchMoved&&Math.abs(x-touchX)+Math.abs(y-touchY)>=5){touchHeld=System.currentTimeMillis()-touchAt>=450;touchMoved=true;if(touchHeld)info=false;}touchNowX=x;touchNowY=y;return true;}
    void drawTouchGhost(){if(touchSlot<0||!touchMoved||!touchHeld||tab!=touchTab||step!=touchStep)return;Image im=null;
        if(tab==0){int i=(step==1?0:page*PAGE_SIZE)+touchSlot;if(step==1&&i<gradeCount)im=c.stoneShop.icon(ownedGrades[i]-1);else if(step!=1&&i<count)im=c.bag.itemIcon(kinds[i],items[i]);}
        else{int i=workshop.selection/PAGE_SIZE*PAGE_SIZE+touchSlot;if(tab==1&&i<ForgeWorkshop.FUSION_ITEMS.length)im=c.stoneShop.icon(ForgeWorkshop.FUSION_ITEMS[i]);else if(tab==2&&i<workshop.count)im=c.bag.itemIcon(workshop.kinds[i],workshop.items[i]);}
        c.img(im,Battle.clamp(touchNowX-12,0,296),Battle.clamp(touchNowY-12,0,(compact()?180:240)-24));}
    boolean touchRelease(int x,int y){if(touchSlot<0)return false;int slot=touchSlot;touchSlot=-1;if(c.mode!=18||c.popup.opened||c.typing.active()||tab!=touchTab||step!=touchStep||sending()||running)return true;boolean drop=touchMoved&&touchHeld&&x>=contentX(39)&&x<contentX(170)&&y>=panelY()&&y<workY(185);if(!drop&&(touchMoved||gridIndex(x,y)!=slot))return true;tabsFocused=false;
        if(tab>0){workshop.touchItem(slot,drop);return true;}
        int id=(step==1?0:page*PAGE_SIZE)+slot;if(step==1){if(id>=gradeCount)return true;boolean again=info&&stoneSelection==id;stoneSelection=id;previewStone();focus=0;if(drop||again){info=false;key(10,0,true);}else info=true;}
        else if(id<count){boolean again=info&&selection==id;select(id);focus=0;if(step==2)step=0;if(drop||again){info=false;key(10,0,true);}else info=true;}return true;
    }
    void pointer(int x,int y){
        if(workshop.tabPointer(x,y))return;
        tabsFocused=false;
        if(tab>0){workshop.pointer(x,y);return;}
        if(closeHit(x,y)){leave();return;}
        x-=CONTENT_OFFSET_X; // Translate touch into the original content coordinates.
        int direction=pageDirection(x+CONTENT_OFFSET_X,y);if(direction!=0){if(step!=1){int target=(page+direction)*PAGE_SIZE;if(target>=0&&target<count)select(target);}return;}
        int slot=gridIndex(x+CONTENT_OFFSET_X,y);
        if(slot>=0){int id=(step==1?0:page*PAGE_SIZE)+slot;if(step==1){if(id<gradeCount){stoneSelection=id;key(10,0,true);}}else if(id<count){select(id);if(step==0)key(10,0,true);focus=0;}return;}
        if(step<2)return;
        if(!sending()&&!running&&x>=39&&x<170){
            if(y>=workY(157)-13&&y<workY(157)-1){focus=7;cycleLucky();return;}
            if(y>=workY(157)-1&&y<workY(173)-1){focus=10;cycleLucky();return;}
            if(y>=workY(171)&&y<workY(171)+14){protect=!protect;focus=8;requestKey="";return;}
            if(y>=workY(185)&&y<workY(198)){focus=2;toggle();return;}
            if(x>=115&&y>=workY(72)&&y<workY(72)+53){step=1;focus=0;info=false;return;}
        }
        if(x>=64&&x<142&&y>=workY(198)&&y<workY(198)+21){focus=1;upgrade();}
    }
}
