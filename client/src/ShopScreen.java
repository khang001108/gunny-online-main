import javax.microedition.lcdui.*;

final class ShopScreen {
    void releaseArt(){closeCart();frame=card=cartArt=buyArt=buyArtWide=previous=next=money=coin=close=shopTitle=subTab=activeSubTab=narrowSubTab=narrowActiveSubTab=null;for(int i=0;i<mainTabs.length;i++)for(int j=0;j<2;j++)mainTabs[i][j]=null;}

    final PhoneCanvas c;
    int tab, kind, page, selected, focus, trialMask, trialSkin, trialWeapon;
    boolean trialCustom, previewArmed;
    int pickedWing=-1; String trialLabel="";
    int extraCloth=-1,sentCloth=-1,extraHat=-1,sentHat=-1,extraGlass=-1,sentGlass=-1,extraHair=-1,sentHair=-1,extraEyes=-1,sentEyes=-1,extraFace=-1,sentFace=-1,extraSuit=-1,sentSuit=-1;
    final int[] cart = new int[7], sentCart = new int[7], trialLook = new int[6];
    Image frame, card, cartArt, buyArt,buyArtWide, previous, next, money, coin, close;
    Image shopTitle, subTab, activeSubTab, narrowSubTab,narrowActiveSubTab,goldBuy;
    // Confirmation is local. No ownership or currency changes until Buy.
    boolean cartOpen, cartOnline;String cartToken="",batchToken="";int batchSex;
    int cartMode, cartSex, cartCount, cartCursor, cartPage, checkedMask, cartQuantity=1;
    final int[] cartKinds=new int[StoneShop.SHOP_NAMES.length], cartItems=new int[StoneShop.SHOP_NAMES.length], cartPrices=new int[StoneShop.SHOP_NAMES.length], cartQty=new int[StoneShop.SHOP_NAMES.length];
    static final int PROP_ROW=-1,WING_ROW=-2,JEWEL_ROW=9,CART_LIMIT=31;
    final int[] pickedWear=new int[8], pickedProps=new int[StoneShop.SHOP_NAMES.length], pickedJewels=new int[JewelryCatalog.COUNT];
    final int[] batchKinds=new int[CART_LIMIT],batchItems=new int[CART_LIMIT],batchQty=new int[CART_LIMIT],batchPrice=new int[CART_LIMIT];
    boolean batchBuying,batchWaiting,batchOnline;
    int batchIndex,batchSize,batchBefore,batchCount;
    long batchDeadline;
    Image confirmFrame, confirmButton, confirmCard, confirmClose;
    static final int CART_ROWS=4, CART_TOP=44, CART_ROW=30;

    final Image[][] mainTabs = new Image[4][2];

    final Command exchangeOK = new Command("Đổi", Command.OK, 1), exchangeBack = new Command("Hủy", Command.BACK, 2);
    static final int[] TAB_VALUES={0,1,3,2},TAB_IDS={6,7,19,18};
    boolean headerFocus(){return focus==6||focus==7||focus==19||focus==18;}
    static final int[] EQUIPMENT = { 0, 2, 3, 6, 9 }, BEAUTY = { 4, 5, 7, 1, 8 }, FEMALE_BEAUTY={4,5,1,8};

    ShopScreen(PhoneCanvas owner) {
        c = owner;
        for(int i=0;i<pickedWear.length;i++)pickedWear[i]=-1;
    }

    void open() {
        if(c.onlineAccount())c.economy.supplies.loaded=false;
        closeCart();batchBuying=batchWaiting=false;
        tab = kind = page = selected = focus = 0;c.vip.trialWing=-2;
        for(int i=0;i<pickedWear.length;i++)pickedWear[i]=-1;
        for(int i=0;i<pickedProps.length;i++)pickedProps[i]=0;
        for(int i=0;i<pickedJewels.length;i++)pickedJewels[i]=0;
        pickedWing=-1;resetTrial();
        if (c.onlineAccount() && c.net.shopCap && !c.net.busy && c.net.pending.length() == 0) {
            c.inventory.onlineLoaded = false;
            c.net.request("shop");
        }
    }

    void resetTrial() {
        previewArmed=false;trialLabel="";
        trialMask = c.wornMask;
        trialSkin = c.skin;
        trialWeapon = c.equipped;
        trialCustom = c.customLook;
        for (int i = 0; i < 6; i++)
            trialLook[i] = c.look[i];
        rebuildCart();
    }

    int[] categories() {
        return tab==0?EQUIPMENT:BEAUTY;
    }

    boolean jewelryCategory(){return tab==0&&kind==9;}
    boolean wingCategory() { return tab == 1 && kind == 8; }

    // -2: giữ cánh đang đeo, -1: tháo cánh chỉ trong phòng thử.
    int previewWing() {
        return c.vip.trialWing == -2 ? c.vip.wing() : c.vip.trialWing;
    }

    // Ô Cánh nằm ngay dưới ô Bộ (các ô cách nhau 27 px).
    static final int WING_FOCUS = 27;


    int count() {
        return jewelryCategory()?JewelryShop.count():wingCategory() ? 5 : kind == 0 ? WeaponCatalog.SHOP.length : kind==7?GarmentCatalog.count(c.gender,7)-1:GarmentCatalog.count(c.gender,kind);
    }

    int item(int index) {
        if(jewelryCategory())return JewelryShop.item(index);
        return kind==7?index+1:kind == 0 ? WeaponCatalog.SHOP[index] : index;
    }

    void load() {
        if (frame != null)
            return;
        c.bag.load();
        frame = c.combatRoomArt("shop716-frame");
        card = c.combatRoomArt("shop718-cell");
        cartArt = c.combatRoomArt("shop716-cart");
        buyArt = c.combatRoomArt("shop-pc-buy");buyArtWide=c.wideLayout==null?c.combatRoomArt("shop-pc-buy-wide"):NativeUi.fit(buyArt,58*c.s,20*c.s,0);
        previous = c.combatRoomArt("shop716-previous");
        next = c.combatRoomArt("shop716-next");
        money = c.combatRoomArt("wallet-money");
        coin = c.combatRoomArt("wallet-coin");
        close = c.combatRoomArt("bag715-close");
        shopTitle = c.combatRoomArt("shop-pc-title");
        subTab = c.combatRoomArt("shop-sub-normal");
        activeSubTab = c.combatRoomArt("shop-sub-active");
        narrowSubTab=NativeUi.fit(subTab,32*c.s,20*c.s,3*c.s);narrowActiveSubTab=NativeUi.fit(activeSubTab,32*c.s,20*c.s,3*c.s);
        if(c.wideLayout!=null){
            subTab=NativeUi.fit(subTab,38*c.s,17*c.s,3*c.s);
            activeSubTab=NativeUi.fit(activeSubTab,38*c.s,17*c.s,3*c.s);
            narrowSubTab=NativeUi.fit(narrowSubTab,30*c.s,17*c.s,3*c.s);
            narrowActiveSubTab=NativeUi.fit(narrowActiveSubTab,30*c.s,17*c.s,3*c.s);
        }
        String[] names = {"equipment", "beauty", "props", "exchange"};
        for (int i = 0; i < names.length; i++) {
            mainTabs[i][0] = NativeUi.fit(c.combatRoomArt("shop-tab-" + names[i]),39*c.s,(c.wideLayout!=null?18:20)*c.s,0);
            mainTabs[i][1] = NativeUi.fit(c.combatRoomArt("shop-tab-" + names[i] + "-active"),39*c.s,(c.wideLayout!=null?18:20)*c.s,0);
        }
    }

    Image icon(int k, int i) {
        return k==9?c.jewels.icon(i,0):c.bag.itemIcon(k, i);
    }

    String name(int k, int i) {
        return k==9?JewelryCatalog.NAMES[i]:c.bag.itemName(k, i);
    }

    int trialItem(int k) {
        return k == 0 ? trialWeapon : k == 1 ? trialSkin : trialLook[k - 2];
    }

    void rebuildCart() {
        extraCloth=extraHat=extraGlass=extraHair=extraEyes=extraFace=extraSuit=-1;
        for(int k=0;k<pickedWear.length;k++){
            int i=pickedWear[k];
            if(i>=0&&c.inventory.owns(k,i)){pickedWear[k]=-1;i=-1;}
            if(k==7){extraFace=i;continue;}
            cart[k]=0;
            if(i<0)continue;
            if(k==1&&i>=10)extraSuit=i;
            else if(k==2&&i>=10)extraCloth=i;
            else if(k==3&&i>=10)extraHat=i;
            else if(k==4&&i>=10)extraHair=i;
            else if(k==5&&i>=10)extraEyes=i;
            else if(k==6&&i>=10)extraGlass=i;
            else cart[k]=1<<i;
        }
    }
    void previewSelected(){
        if(jewelryCategory()){trialLabel=name(9,item(selected));return;}
        if(tab>=2||selected<0||selected>=count())return;
        if(wingCategory()){c.vip.shopFocus=selected;if(c.vip.trialWing!=selected){c.vip.trialWing=selected;c.bag.previewKey="";}}
        else trial(selected);
        trialLabel=wingCategory()?c.vip.wingName(selected):name(kind,item(selected));
    }
    void activateWear(){
        if(jewelryCategory()){c.jewels.buy(item(selected));return;}
        if(tab>=2||selected<0||selected>=count())return;
        if(!previewArmed){previewSelected();previewArmed=true;return;}
        if(wingCategory()){
            if((c.vip.wingOwned()&(1<<selected))==0&&(pickedWing>=0||roomInCart())) pickedWing=pickedWing==selected?-1:selected;
        }else chooseWear();

    }
    void chooseWear(){
        if(tab>=2||wingCategory()||selected<0||selected>=count())return;
        int i=item(selected);if(c.inventory.owns(kind,i))return;
        if(pickedWear[kind]<0&&!roomInCart())return;
        pickedWear[kind]=pickedWear[kind]==i?-1:i;rebuildCart();
    }
    int propCount(){int n=0;for(int i=0;i<pickedProps.length;i++)if(pickedProps[i]>0)n++;return n;}
    void chooseProp(final int type){
        if(batchBuying||cartOpen||c.typing.active()||type<0||type>=pickedProps.length||c.net.busy||c.net.pending.length()>0)return;
        c.stoneShop.infoType=-1;
        if(c.net.roomId>0){c.message("Rời phòng trước khi mua");return;}
        final boolean online=c.onlineAccount();
        final int price=c.stoneShop.price(type);
        c.typing.openQuantity(StoneShop.SHOP_NAMES[type],price,new InlineText.Done(){
            public void accept(String value){
                if(c.mode!=6||tab!=3||cartOpen||batchBuying||online!=c.onlineAccount()||c.net.busy||c.net.pending.length()>0||c.net.roomId>0)return;
                try{
                    int n=Integer.parseInt(value);
                    if(n<1||n>1000)throw new NumberFormatException();
                    if(pickedProps[type]==0&&!roomInCart())return;
                    if(price!=c.stoneShop.price(type)){c.message("Giá đã thay đổi. Hãy chọn lại.");return;}
                    if((long)price*n>c.shoppingMoney){c.message("Chưa đủ tiền mua sắm");return;}
                    if(c.stoneShop.stock(type)>999999-n){c.message("Túi đầy");return;}
                    pickedProps[type]=n;
                }catch(NumberFormatException e){c.popup.notice("Số lượng","Nhập từ 1 đến 1000.");}
            }
        });
    }
    int jewelCount(){int n=0;for(int i=0;i<pickedJewels.length;i++)if(pickedJewels[i]>0)n++;return n;}
    int buyCount(){return amount()+propCount()+jewelCount()+(pickedWing>=0&&(c.vip.wingOwned()&(1<<pickedWing))==0?1:0);}
    boolean roomInCart(){if(buyCount()<CART_LIMIT)return true;c.message("Giỏ đồ đầy. Thanh toán trước.");return false;}
    int jewelQuantityExcept(int item){int n=0;for(int i=0;i<pickedJewels.length;i++)if(i!=item)n+=pickedJewels[i];return n;}
    void queueJewelry(int item,int quantity){if(pickedJewels[item]!=0||roomInCart())pickedJewels[item]=quantity;}
    void queueProp(int item,int quantity){if(pickedProps[item]!=0||roomInCart())pickedProps[item]=quantity;}
    void trial(int index) {
        if(jewelryCategory()){c.jewels.info(item(index));return;}
        selected = index;
        int i = item(index);
        trialMask = ItemRules.maskAfter(trialMask, kind, false);
        if (kind == 0)
            trialWeapon = i;
        else if (kind == 1)
            trialSkin = i;
        else
            trialLook[kind - 2] = i;
        trialCustom = kind>=2||ItemRules.customAfter(trialMask,trialCustom,kind,false);
        rebuildCart();
    }

    boolean ready() {
        return !c.onlineAccount() || c.net.equipmentCap && c.inventory.onlineLoaded;
    }

    int total() {
        return ready() ? c.inventory.total(cart,extraCloth,extraHat,extraGlass,extraHair,extraEyes,extraFace,extraSuit) : 0;
    }

    int amount() {
        int n = (extraSuit<0?0:1)+(extraFace<0?0:1)+(extraCloth<0?0:1)+(extraHat<0?0:1)+(extraGlass<0?0:1)+(extraHair<0?0:1)+(extraEyes<0?0:1);
        for (int k = 0; k < 7; k++)
            if (cart[k] != 0)
                n++;
        return n;
    }

    boolean category(int id){return id>=8&&id<=11||id==28;}
    int categoryIndex(int id){return id==28?4:id-8;}
    int categoryId(int index){return index==4?28:8+index;}
    int categoryWidth(){return tab==3?52:categories().length==5?32:40;}
    void draw() {
        if(jewelryCategory())c.jewels.refresh();
        load();
        rebuildCart();
        c.all();
        if(c.wideLayout!=null)c.wideLayout.shopMain=true;
        c.drawMenuBackground();
        c.img(frame, 3, 8);
        if(c.wideLayout!=null)c.wideLayout.direct=true;
        if(shopTitle!=null)c.img(shopTitle,(320-shopTitle.getWidth()/c.s)/2,c.wideLayout!=null?4:11);
        if(c.wideLayout!=null)c.wideLayout.direct=false;
        if(c.wideLayout!=null){
            c.wideLayout.direct=true;
            c.img(close,289,5);c.pcCenter("Phòng thử",77,32);
            c.wideLayout.direct=false;
        }else{c.img(close,289,12);c.pcCenter("Phòng thử",77,46);}
        c.bag.characterFor(trialMask, trialCustom, trialSkin, trialLook, trialWeapon);
        // Vị trí theo nhịp 27 px: ô Bộ Y=137, ô Cánh Y=164.
        int shownWing = previewWing();
        if(c.wideLayout!=null){
            c.wideLayout.direct=true;
            c.img(c.bag.slot,43,120);
            if(shownWing>=0)c.img(c.vip.wingIcon(shownWing),44,121);
            else c.pcCenter("Cánh",55,129);
            // Keep trial name above the wallet, not under a worn slot.
            if(tab<2&&trialLabel.length()>0&&buyCount()==0)c.pcCenter(c.pcShort(trialLabel,42),90,136);
            c.wideLayout.direct=false;
        }else{
            c.img(c.bag.slot,16,164);
            if(shownWing>=0)c.img(c.vip.wingIcon(shownWing),17,165);
            else c.pcCenter("Cánh",28,173);
            if(tab<2&&trialLabel.length()>0)c.pcCenter(c.pcShort(trialLabel,68),77,182);
        }
        for(int i=0;i<TAB_VALUES.length;i++){int value=TAB_VALUES[i],x=151+i*40;c.img(mainTabs[value==3?2:value==2?3:value][tab==value?1:0],x,38);}
        if (tab == 2) {
            c.exchangePanel.draw();
        } else if (tab == 3) {
            c.stoneShop.draw();
        } else {
            int[] cats = categories();
            for (int i = 0; i < cats.length; i++) {
                int x = 151 + i * categoryWidth();
                c.img(kind == cats[i] || focus == categoryId(i) ? (cats.length==5?narrowActiveSubTab:activeSubTab) : (cats.length==5?narrowSubTab:subTab), x, 63);
                c.pcCenter(
                        cats[i]==9?"T.sức":cats[i] == 8 ? "Cánh" : cats[i] == 0 ? "Vũ khí"
                                : cats[i] == 1 ? "Set"
                                        : cats[i] == 2 ? "Áo" : cats[i] == 3 ? "Nón" : PhoneCanvas.BAG_TABS[cats[i]],
                        x + categoryWidth()/2, 68);
            }
            if (wingCategory()) c.vip.drawShop();
            else {
            for (int slot = 0; slot < 6; slot++) {
                int id = page * 6 + slot;
                if (id >= count())
                    break;
                int i = item(id), x = 151 + slot % 2 * 80, y = 87 + slot / 2 * 41;
                c.img(card, x, y);
                c.img(icon(kind, i), x + 2, y + 7);
                if (c.wideLayout != null && c.inventory.owns(kind,i))
                    c.army.draw(c.pcShort(name(kind,i),43),x+29,y+4,ArmyFont.SMALL,c.army.image(ArmyFont.SMALL,ArmyFont.GREEN));
                else c.pcText(c.pcShort(name(kind, i), 43), x + 29, y + 4);
                if(kind<8&&pickedWear[kind]==i)c.pcText("(1)",x+3,y+26);
                else if(kind==9&&pickedJewels[i]>0)c.pcText("("+pickedJewels[i]+")",x+3,y+26);
                if (c.wideLayout == null && c.inventory.owns(kind, i))
                    c.pcText("Đã có", x + 29, y + 15);
                c.img(money, x + 29, y + 27);
                c.pcText("" + ShopCatalog.price(c.gender,kind, i), x + 43, y + 27);
            }
            c.img(previous, 151, 213);
            c.pcCenter((page + 1) + "/" + ((count() + 5) / 6), 229, 217);
            c.img(next, 284, 213);
            }
        }
        if(c.wideLayout!=null){
            c.wideLayout.direct=true;
            c.img(coin,16,146);c.pcText(""+c.coins,30,146);
            c.img(money,16,156);c.pcText(""+c.shoppingMoney,30,156);
            c.wideLayout.direct=false;
        }else{
            c.img(coin,12,196);c.pcText(""+c.coins,26,196);
            c.img(money,12,208);c.pcText(""+c.shoppingMoney,26,208);
        }
        if(tab==3&&c.wideLayout==null)c.pcText("Thông tin",4,229);
        if (tab != 2) {
            if(c.wideLayout==null)c.img(buyArt,76,201);else{
                c.wideLayout.direct=true;c.img(buyArtWide,83,149);c.wideLayout.direct=false;
            }
            int picked=buyCount();if(picked>0){
                if(c.wideLayout==null)c.pcCenter("("+picked+")",135,195);
                else{c.wideLayout.direct=true;c.pcCenter("("+picked+")",90,136);c.wideLayout.direct=false;}
            }
            if (focus == 14 && tab == 3)
                {int[] buy=box(14);drawShopFocus(14,buy,false);}
        }
        int[] b = box(focus);
        boolean tabFocus = headerFocus()
                || category(focus);
        if (!tabFocus && (tab != 3 || focus >= 6) && (tab != 2 || focus != 17))
            drawShopFocus(focus,b,true);
        if(c.wideLayout!=null){
            // Override generic image/glyph hit boxes with complete control rectangles.
            // The pointer dispatcher still receives the original 320x240 logical coordinates.
            for(int id=0;id<=29;id++)if(valid(id)&&!(tab==2&&(id==17||id==14))){
                int[] old=box(id),now=displayBox(id,old);
                c.wideLayout.control(old[0],old[1],old[2],old[3],now[0],now[1],now[2],now[3]);
            }
            c.wideLayout.shopMain=false;
        }
        if(wingCategory()&&c.vip.info)c.vip.drawInfo();
        else if(tab==3&&c.stoneShop.infoType>=0)c.stoneShop.drawInfo(c.stoneShop.infoType,box(c.stoneShop.focus%6));
        else if (c.bag.info && focus == WING_FOCUS && c.bag.infoKind == BagScreen.WING_KIND) {
            int w = c.bag.infoItem;
            if (w == 5) c.tooltip.goods(c.vip.wingName(w),"Cánh", "Cánh thưởng phó bản. Trang bị vĩnh viễn.",box(WING_FOCUS));
            else if (w >= 0 && w < 5) c.tooltip.goods(c.vip.wingName(w),"Cánh", "+" + VipRules.WING_HP[w] + " HP khi đeo. Cần VIP " + VipRules.WING_VIP[w] + " để mua. Vĩnh viễn.",box(WING_FOCUS));
        }
        else if (c.bag.info)
            c.bag.drawInfo();
        if(cartOpen)drawCart();

    }

    // Keep the canonical coordinates for old screens, keyboard navigation and hit dispatch.
    int[] displayBox(int id,int[] old){
        if(c.wideLayout==null)return old;
        if(id==WING_FOCUS)return new int[]{43,120,25,27};
        if(id==14)return new int[]{83,149,58,20};
        if(id==15)return new int[]{289,5,21,19};
        if(id>=20&&id<=26||id==29)return new int[]{old[0],old[1]-17,old[2],old[3]};
        int h=id<6?28:headerFocusId(id)?18:category(id)?17:old[3];
        return new int[]{old[0],Native360Layout.shopY(old[0],old[1]),old[2],h};
    }
    boolean headerFocusId(int id){return id==6||id==7||id==18||id==19;}
    void drawShopFocus(int id,int[] old,boolean inspecting){
        if(c.wideLayout==null){c.drawItemSelection(old[0],old[1],old[2],old[3],inspecting);return;}
        int[] b=displayBox(id,old);
        c.wideLayout.direct=true;
        try{c.drawItemSelection(b[0],b[1],b[2],b[3],inspecting);}finally{c.wideLayout.direct=false;}
    }
    int[] box(int id) {
        if(id==29)return new int[]{113,137,25,27};
        if (id == WING_FOCUS)
            return new int[] { 16, 164, 25, 27 };
        if (id < 6)
            return new int[] { 151 + id % 2 * 80, 87 + id / 2 * 41, 76, 40 };
        for(int i=0;i<TAB_IDS.length;i++)if(id==TAB_IDS[i])return new int[]{151+i*40,38,39,20};
        if (category(id))
            return new int[] { 151 + categoryIndex(id) * categoryWidth(), 63, categoryWidth()-2, 20 };
        if (id == 12 || id == 13)
            return new int[] { id == 12 ? 151 : 284, 213, 22, 16 };
        if (id == 14)
            return c.wideLayout==null?new int[] { 76, 201, 66, 20 }:new int[]{106,201,37,21};
        if (id == 15)
            return new int[] { 289, 12, 21, 19 };
        if (id == 17)
            return new int[] { 178, 161, 48, 20 };
        return c.bag.box(31 + id - 20);
    }

    boolean valid(int id) {
        if(id==43)return false;
        if (id == 16)
            return false;
        if (id == 19)
            return true;
        if(id==28)return tab<2&&categories().length==5;
        if(id==29)return tab<2;
        if (id >= 20)
            return id <= 27;
        if (id == 17)
            return tab == 2;
        if (id < 6)
            return tab == 3 ? c.stoneShop.focus/6*6+id<c.stoneShop.count() : tab != 2 && page * 6 + id < count();
        if (category(id))
            return tab==3?categoryIndex(id)<3:tab < 2 && categoryIndex(id) < categories().length;
        if (id == 12 || id == 13)
            return tab != 2 && !wingCategory() && (tab!=3||c.stoneShop.count()>0);
        return true;
    }

    int header() {
        return tab == 3 ? 19 : tab == 2 ? 18 : 6 + tab;
    }

    void hover() {
        if (headerFocus()) {
            int value = focus == 19 ? 3 : focus == 18 ? 2 : focus - 6;
            if (tab != value)
                selectTab(value);
        } else if(category(focus)&&tab==3){
            c.stoneShop.selectGroup(categoryIndex(focus));
        } else if (category(focus) && tab < 2) {
            int value = categories()[categoryIndex(focus)];
            if (kind != value)
                chooseCategory(value);
        } else if (focus < 6) {
            if(tab==3)c.stoneShop.focus=c.stoneShop.focus/6*6+focus;
            else if(tab<2){int next=page*6+focus;if(next!=selected)previewArmed=false;selected=next;if(wingCategory())c.vip.shopFocus=selected;}
        }
    }

    int categoryFocus() {
        int[] cats = categories();
        for (int i = 0; i < cats.length; i++)
            if (cats[i] == kind)
                return categoryId(i);
        return 8;
    }

    void move(int dir) {
        previewArmed=false;
        if (headerFocus()) {
            if(dir==1||dir==2){int at=0;for(int i=0;i<TAB_VALUES.length;i++)if(TAB_VALUES[i]==tab)at=i;at=Battle.clamp(at+(dir==1?-1:1),0,TAB_VALUES.length-1);focus=TAB_IDS[at];hover();}
            else if(dir==8){focus=tab==3?8+c.stoneShop.group:tab==2?17:categoryFocus();}
            return;
        }
        if (category(focus)) {
            if (dir == 4)
                focus = header();
            else if (dir == 8) {
                if(tab==3&&c.stoneShop.count()==0)return;
                focus = 0;
                hover();
            } else if (dir == 1 || dir == 2) {
                focus = categoryId(Battle.clamp(categoryIndex(focus) + (dir == 1 ? -1 : 1), 0, (tab==3?3:categories().length) - 1));
                hover();
            }
            return;
        }
        if (focus < 6) {
            int row = focus / 2, col = focus % 2;
            if (dir == 4) {
                focus = row > 0 ? focus - 2 : categoryFocus();
                hover();
                return;
            }
            if (dir == 8) {
                int candidate = focus + 2;
                focus = candidate < 6 && valid(candidate) ? candidate : col == 0 ? 12 : 13;
                hover();
                return;
            }
            if (dir == 1 || dir == 2) {
                if (dir == 1 && col == 1)
                    focus--;
                else if (dir == 2 && col == 0 && valid(focus + 1))
                    focus++;
                else if (dir == 1 && page > 0) {
                    page--;
                    focus = Math.min(row * 2 + 1, count() - 1 - page * 6);
                } else if (dir == 2 && page < (count() - 1) / 6) {
                    page++;
                    focus = Math.min(row * 2, count() - 1 - page * 6);
                } else if (dir == 1)
                    focus = nearestShopWorn(displayBox(focus,box(focus)));
                hover();
                return;
            }
        }
        int[] f = displayBox(focus,box(focus));
        int x = f[0] * 2 + f[2], y = f[1] * 2 + f[3], best = focus, score = 999999;
        for (int id = 0; id <= 29; id++)
            if (valid(id) && id != focus) {
                int[] b = displayBox(id,box(id));
                int dx = b[0] * 2 + b[2] - x, dy = b[1] * 2 + b[3] - y,
                        along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                        cross = dir == 1 || dir == 2 ? dy : dx;
                if (along > 0) {
                    int cost = along + Math.abs(cross) * 7;
                    if (cost < score) {
                        score = cost;
                        best = id;
                    }
                }
            }
        focus = best;
        hover();
    }

    int nearestShopWorn(int[] anchor) {
        int best = 20, score = 999999;
        for (int id = 20; id <= 29; id++) {
            if(c.wideLayout!=null&&(!valid(id)||id==28))continue;
            int[] b = displayBox(id,box(id));
            int cost = Math.abs(b[1] * 2 + b[3] - anchor[1] * 2 - anchor[3]) * 7
                    + Math.abs(b[0] - anchor[0]);
            if (cost < score) {
                score = cost;
                best = id;
            }
        }
        return best;
    }

    void chooseCategory(int k) {
        if(k==9)c.jewels.refresh();
        kind = k;
        page = selected = 0;previewArmed=false;
        c.vip.info=false;if(wingCategory())c.vip.shopFocus=0;
    }

    void selectTab(int value) {
        c.bag.info = false;
        c.vip.info=false;c.stoneShop.infoType=-1;tab = value;
        if (tab < 2)
            chooseCategory(categories()[0]);
    }

    void toggle() {
        trial(selected);
    }

    void closeCart(){
        cartOpen=false; cartCount=checkedMask=cartCursor=cartPage=0;
        confirmFrame=confirmButton=confirmCard=confirmClose=null;
    }

    void addCart(int kind,int item,int price){
        cartKinds[cartCount]=kind;cartItems[cartCount]=item;cartPrices[cartCount]=price;cartQty[cartCount]=1;cartCount++;
    }
    void beginCart(int mode){
        closeCart();cartMode=mode;cartSex=c.gender;cartOnline=c.onlineAccount();cartToken=c.net.token;cartQuantity=1;
        c.bag.info=false;c.vip.info=false;c.stoneShop.infoType=-1;
    }
    void showCart(){
        checkedMask=(1<<cartCount)-1;cartCursor=cartPage=0;cartOpen=true;c.held=0;
    }
    void openJewelryCart(int item,int quantity){queueJewelry(item,quantity);}
    void openStoneCart(int item){queueProp(item,1);}
    void openStoneCart(int item,int quantity){queueProp(item,quantity);}
    void openPropCart(){checkout();}
    void checkout(){
        if(tab==2||batchBuying||c.net.busy||c.net.pending.length()>0)return;
        if(c.onlineAccount()&&c.net.roomId>0){c.message("Mua đồ ở sảnh trước");return;}
        rebuildCart();
        if(buyCount()==0){c.message("Chọn vật phẩm thêm vào giỏ trước");return;}
        beginCart(0);
        for(int k=0;k<8;k++)if(pickedWear[k]>=0)addCart(k,pickedWear[k],ShopCatalog.price(c.gender,k,pickedWear[k]));
        if(pickedWing>=0&&(c.vip.wingOwned()&(1<<pickedWing))==0)addCart(WING_ROW,pickedWing,VipRules.WING_PRICE[pickedWing]);
        for(int i=0;i<pickedJewels.length;i++)if(pickedJewels[i]>0){addCart(JEWEL_ROW,i,JewelryCatalog.PRICE[i]*pickedJewels[i]);cartQty[cartCount-1]=pickedJewels[i];}
        for(int i=0;i<pickedProps.length;i++)if(pickedProps[i]>0){addCart(PROP_ROW,i,c.stoneShop.price(i)*pickedProps[i]);cartQty[cartCount-1]=pickedProps[i];}
        int group=rowGroup(cartKinds[0]);cartMode=group;
        for(int i=1;i<cartCount;i++)if(rowGroup(cartKinds[i])!=group){cartMode=4;break;}
        if(cartCount==1)cartQuantity=cartQty[0];showCart();
    }
    int rowGroup(int kind){return kind==WING_ROW?1:kind==PROP_ROW?2:kind==JEWEL_ROW?3:0;}
    int cartGroup(int i){return cartMode==4?rowGroup(cartKinds[i]):cartMode;}
    long checkedTotal(){long n=0;for(int i=0;i<cartCount;i++)if((checkedMask&(1<<i))!=0)n+=cartPrices[i];return n;}
    String cartLabel(int i){String suffix=cartGroup(i)>=2?" x"+cartQty[i]:"";return c.pcShort(cartName(i),Math.max(1,91-c.pcWidth(suffix)))+suffix;}
    void drawCartRow(int i,int y){
        c.img(confirmCard,48,y);
        c.ui.checkbox((checkedMask&(1<<i))!=0,55,y+8,12);
        Image im=cartIcon(i);
        c.img(c.bag.slot,73,y+1);
        if(im!=null)c.img(im,73+(25-im.getWidth()/c.s)/2,y+1+(27-im.getHeight()/c.s)/2);
        c.pcText(cartLabel(i),104,y+9);
        c.img(money,201,y+9);
        String price=String.valueOf(cartPrices[i]);
        c.pcText(c.pcShort(price,52),218,y+9);
        if(cartCursor==i)c.drawSelectionGlowPhase(48,y,224,29,0);
    }
    String cartName(int i){int group=cartGroup(i);return group==1?c.vip.wingName(cartItems[i]):group==2?StoneShop.SHOP_NAMES[cartItems[i]]:group==3?JewelryCatalog.NAMES[cartItems[i]]:name(cartKinds[i],cartItems[i]);}
    Image cartIcon(int i){int group=cartGroup(i);return group==1?c.vip.wingIcon(cartItems[i]):group==2?c.stoneShop.icon(cartItems[i]):group==3?c.jewels.icon(cartItems[i],0):icon(cartKinds[i],cartItems[i]);}
    int cartPages(){return Math.max(1,(cartCount+CART_ROWS-1)/CART_ROWS);}
    void drawCart(){
        if(confirmFrame==null){
            confirmFrame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),254,216,c.s);
            confirmButton=NativeUi.fit(c.combatRoomArt("popup751-button"),70*c.s,22*c.s,5*c.s);
            confirmCard=NativeUi.fit(card,224*c.s,29*c.s,5*c.s);
            confirmClose=NativeUi.fit(close,16*c.s,16*c.s,2*c.s);
        }
        if(c.wideLayout!=null){c.wideLayout.cart();return;}
        c.all();c.img(confirmFrame,33,12);c.pcCenter("Xác nhận mua",160,21);c.img(confirmClose,265,18);
        for(int row=0;row<CART_ROWS;row++){
            int i=cartPage*CART_ROWS+row,y=CART_TOP+row*CART_ROW;
            if(i>=cartCount)break;
            drawCartRow(i,y);
        }
        if(cartPages()>1){c.img(previous,49,166);c.img(next,250,166);}
        c.pcCenter((cartPage+1)+"/"+cartPages(),160,168);
        c.pcText("Tổng",70,185);c.img(money,117,184);c.pcText(""+checkedTotal(),132,185);
        c.img(confirmButton,65,201);c.pcCenter("Mua",100,207);
        c.img(confirmButton,185,201);c.pcCenter("Hủy",220,207);
        if(cartCursor==cartCount)c.drawSelectionGlow(65,201,70,22);
        if(cartCursor==cartCount+1)c.drawSelectionGlow(185,201,70,22);
    }
    void cartMove(int dir){
        if(cartCursor>=cartCount){
            if(dir==1||dir==2)cartCursor=dir==1?cartCount:cartCount+1;
            else if(dir==4)cartCursor=Math.min(cartCount-1,cartPage*CART_ROWS+CART_ROWS-1);
        }else if(dir==4)cartCursor=Math.max(0,cartCursor-1);
        else if(dir==8)cartCursor=Math.min(cartCount,cartCursor+1);
        else if(dir==1||dir==2){
            int next=cartPage+(dir==1?-1:1);
            if(next>=0&&next<cartPages())cartCursor=next*CART_ROWS;
        }
        if(cartCursor<cartCount)cartPage=cartCursor/CART_ROWS;
    }
    void cartActivate(){
        if(cartCursor<cartCount)checkedMask^=1<<cartCursor;
        else if(cartCursor==cartCount)confirmCart();else closeCart();
    }
    void cartKey(int key,int dir,boolean ok){
        if(key==-7||key==27||key=='0'){closeCart();return;}
        if(dir!=0)cartMove(dir);
        else if(ok||key==-6)cartActivate();
    }
    boolean within(int x,int y,int bx,int by,int w,int h){return x>=bx&&x<bx+w&&y>=by&&y<by+h;}
    void cartPointer(int x,int y){
        if(within(x,y,265,18,16,16)||within(x,y,185,201,70,22)){closeCart();return;}
        if(within(x,y,65,201,70,22)){cartCursor=cartCount;confirmCart();return;}
        if(within(x,y,48,166,24,17)){cartMovePage(-1);return;}
        if(within(x,y,248,166,24,17)){cartMovePage(1);return;}
        if(x>=48&&x<272&&y>=CART_TOP&&y<CART_TOP+CART_ROWS*CART_ROW){
            int i=cartPage*CART_ROWS+(y-CART_TOP)/CART_ROW;
            if(i<cartCount){cartCursor=i;cartActivate();}
        }
    }
    void cartMovePage(int delta){cartPage=Battle.clamp(cartPage+delta,0,cartPages()-1);cartCursor=cartPage*CART_ROWS;}
    void confirmCart(){
        if(checkedMask==0){c.message("Hãy chọn vật phẩm cần mua");return;}
        if(c.net.busy||c.net.pending.length()>0)return;
        if(cartSex!=c.gender||cartOnline!=c.onlineAccount()||cartOnline&&!cartToken.equals(c.net.token)||!ready()&&cartMode==0){closeCart();c.message("Giỏ hàng đã thay đổi. Hãy chọn lại.");return;}
        if(checkedTotal()>c.shoppingMoney){c.message("Chưa đủ tiền mua sắm");return;}
        if(cartMode!=0){startBatch();return;}
        if(c.onlineAccount()&&c.net.roomId>0){c.message("Mua đồ ở sảnh trước");return;}
        int[] purchase=new int[7];int cloth=-1,hat=-1,glass=-1,hair=-1,eyes=-1,face=-1,suit=-1;
        for(int i=0;i<cartCount;i++)if((checkedMask&(1<<i))!=0){
            int k=cartKinds[i],item=cartItems[i];
            if(c.inventory.owns(k,item)){closeCart();c.message("Giỏ hàng đã thay đổi. Hãy chọn lại.");return;}
            if(k==7)face=item;
            else if(k==1&&item>=10)suit=item;
            else if(k==2&&item>=10)cloth=item;
            else if(k==3&&item>=10)hat=item;
            else if(k==4&&item>=10)hair=item;
            else if(k==5&&item>=10)eyes=item;
            else if(k==6&&item>=10)glass=item;
            else purchase[k]=1<<item;
        }
        if(c.inventory.total(purchase,cloth,hat,glass,hair,eyes,face,suit)!=checkedTotal()){
            closeCart();c.message("Giá đã thay đổi. Hãy chọn lại.");return;
        }
        if(c.onlineAccount()){
            System.arraycopy(purchase,0,sentCart,0,7);
            sentCloth=cloth;sentHat=hat;sentGlass=glass;sentHair=hair;sentEyes=eyes;sentFace=face;sentSuit=suit;
            if(c.net.request("checkout"))closeCart();
        }else if(c.inventory.buy(purchase,cloth,hat,glass,hair,eyes,face,suit)){closeCart();bought();}
    }

    int purchasePrice(int kind,int item,int qty){return (kind==PROP_ROW?c.stoneShop.price(item):kind==WING_ROW?VipRules.WING_PRICE[item]:kind==JEWEL_ROW?JewelryCatalog.PRICE[item]:ShopCatalog.price(c.gender,kind,item))*qty;}
    int jewelFree(){int n=0;JewelryState state=c.jewels.state();for(int i=0;i<JewelryState.CAPACITY;i++)if(state.ids[i]==0)n++;return n;}
    int stockFor(int kind,int item){
        if(kind==PROP_ROW)return c.stoneShop.stock(item);
        if(kind==WING_ROW)return (c.vip.wingOwned()&(1<<item))!=0?1:0;
        if(kind==JEWEL_ROW){int n=0;JewelryState state=c.jewels.state();for(int i=0;i<JewelryState.CAPACITY;i++)if(state.catalog(i)==item)n++;return n;}
        return c.inventory.owns(kind,item)?1:0;
    }
    boolean canPurchase(int kind,int item,int qty){
        if(kind==PROP_ROW)return qty>0&&qty<=1000&&stockFor(kind,item)<=999999-qty;
        if(kind==JEWEL_ROW)return qty>0&&qty<=jewelFree()&&c.jewels.ready();
        if(kind==WING_ROW)return stockFor(kind,item)==0&&VipRules.level(c.vip.exp())>=VipRules.WING_VIP[item]&&(!c.onlineAccount()||c.net.vipCap&&c.vip.loaded);
        return ready()&&stockFor(kind,item)==0;
    }
    void startBatch(){
        int jewels=0;batchSize=0;
        for(int i=0;i<cartCount;i++)if((checkedMask&(1<<i))!=0){
            int kind=cartKinds[i],item=cartItems[i],qty=cartQty[i];
            if(purchasePrice(kind,item,qty)!=cartPrices[i]){c.message("Giá đã thay đổi. Mở lại giỏ hàng.");return;}
            if(!canPurchase(kind,item,qty)){c.message("Không thể mua "+cartName(i));return;}
            if(kind==JEWEL_ROW)jewels+=qty;
            batchKinds[batchSize]=kind;batchItems[batchSize]=item;batchQty[batchSize]=qty;batchPrice[batchSize++]=cartPrices[i];
        }
        if(jewels>0&&jewels>jewelFree()){c.message("Túi trang sức không đủ ô trống");return;}
        batchBuying=true;batchOnline=c.onlineAccount();batchToken=c.net.token;batchSex=c.gender;batchWaiting=false;batchIndex=batchCount=0;
        closeCart();tickPurchases();if(!batchOnline)tickPurchases();
    }
    void stopBatch(String message){batchBuying=batchWaiting=false;c.message(message);}
    boolean purchaseCleared(int kind,int item){
        if(kind==JEWEL_ROW)return c.jewels.key.length()==0;
        if(kind==PROP_ROW)return item>=StoneShop.PET_BASE?c.pets.key.length()==0:item>=7&&item<15?c.angels.key.length()==0:c.stoneShop.requestKey.length()==0;
        return true;
    }
    void removePurchased(int kind,int item){
        if(kind==PROP_ROW)pickedProps[item]=0;
        else if(kind==JEWEL_ROW)pickedJewels[item]=0;
        else if(kind==WING_ROW)pickedWing=-1;
        else{pickedWear[kind]=-1;rebuildCart();}
    }
    void submitBatchWear(int kind,int item){
        int[] purchase=new int[7];int cloth=-1,hat=-1,glass=-1,hair=-1,eyes=-1,face=-1,suit=-1;
        if(kind==7)face=item;else if(kind==1&&item>=10)suit=item;else if(kind==2&&item>=10)cloth=item;else if(kind==3&&item>=10)hat=item;else if(kind==4&&item>=10)hair=item;else if(kind==5&&item>=10)eyes=item;else if(kind==6&&item>=10)glass=item;else purchase[kind]=1<<item;
        if(c.onlineAccount()){System.arraycopy(purchase,0,sentCart,0,7);sentCloth=cloth;sentHat=hat;sentGlass=glass;sentHair=hair;sentEyes=eyes;sentFace=face;sentSuit=suit;c.net.request("checkout");}
        else c.inventory.buy(purchase,cloth,hat,glass,hair,eyes,face,suit);
    }
    void tickPurchases(){
        if(!batchBuying)return;
        if(c.mode!=6||batchOnline!=c.onlineAccount()||batchOnline&&!batchToken.equals(c.net.token)||batchSex!=c.gender||c.net.roomId>0){stopBatch("Đã dừng giỏ hàng");return;}
        if(batchWaiting){
            if(c.net.busy||c.net.pending.length()>0){if(System.currentTimeMillis()>batchDeadline)stopBatch("Chưa xác nhận xong. Kiểm tra túi trước khi mua tiếp.");return;}
            int kind=batchKinds[batchIndex],item=batchItems[batchIndex],qty=batchQty[batchIndex];
            if(!purchaseCleared(kind,item)||stockFor(kind,item)<batchBefore+qty){stopBatch("Dừng mua: giao dịch chưa được xác nhận");return;}
            removePurchased(kind,item);batchIndex++;batchCount++;batchWaiting=false;
        }
        if(c.net.busy||c.net.pending.length()>0)return;
        if(batchIndex>=batchSize){stopBatch("Đã mua "+batchCount+" loại vật phẩm");return;}
        int kind=batchKinds[batchIndex],item=batchItems[batchIndex],qty=batchQty[batchIndex],price=purchasePrice(kind,item,qty);
        if(price!=batchPrice[batchIndex]||price>c.shoppingMoney||!canPurchase(kind,item,qty)){stopBatch("Dừng mua: giá, số dư hoặc túi đã thay đổi");return;}
        batchBefore=stockFor(kind,item);batchWaiting=true;batchDeadline=System.currentTimeMillis()+60000;
        if(kind==PROP_ROW)c.stoneShop.confirmCartPurchase(item,qty);
        else if(kind==JEWEL_ROW)c.jewels.submit("buy",item,qty,-1);
        else if(kind==WING_ROW){c.vip.shopFocus=item;c.vip.buy();}
        else submitBatchWear(kind,item);
    }
    void bought() {
        rebuildCart();
        c.message("Đã mua đồ vào túi");
    }

    void exchange() {
        if (c.onlineAccount() && c.net.roomId > 0) {
            c.message("Đổi xu ở sảnh trước");
            return;
        }
        if (c.onlineAccount() && !c.net.equipmentCap) {
            c.message("Cập nhật server 7.1.8");
            return;
        }
        c.typing.open("Tiền muốn đổi (100 xu = 1)",""+c.exchangePanel.amount,4,true,false,
            new InlineText.Done(){
                public void accept(String value){
                    if(value.length()==0)c.popup.notice("Đổi xu","Nhập số tiền hợp lệ");
                    else c.exchangePanel.convert(Integer.parseInt(value));
                }
            });
    }

    void activate() {
        if(tab==3&&(focus==12||focus==13)){int page=c.stoneShop.focus/6+(focus==12?-1:1);c.stoneShop.focus=Battle.clamp(page,0,(c.stoneShop.count()-1)/6)*6;return;}
        if (tab == 3 && focus == 14) {
            openPropCart();
            return;
        }
        if ((c.net.busy || c.net.pending.length() > 0) && focus != 15)
            return;
        if (focus < 6) {
            if(tab==3){chooseProp(c.stoneShop.selectedType());}
            else if(tab<2){int next=page*6+focus;if(next!=selected)previewArmed=false;selected=next;activateWear();}
        }
        else if (headerFocus())
            selectTab(focus == 19 ? 3 : focus == 18 ? 2 : focus - 6);
        else if (category(focus)){
            if(tab==3)c.stoneShop.selectGroup(categoryIndex(focus));
            else chooseCategory(categories()[categoryIndex(focus)]);
        }
        else if (focus == 12 || focus == 13) {
            page = Battle.clamp(page + (focus == 12 ? -1 : 1), 0, (count() - 1) / 6);
            selected = page * 6;previewArmed=false;
        } else if (focus == 14)
            checkout();
        else if (focus == 15)
            leave();
        else if (focus == 17)
            exchange();
        else if (focus == WING_FOCUS) {
            // Chỉ tháo cánh trong phòng thử, không gửi lệnh vipequip lên server.
            c.vip.trialWing = -1;previewArmed=false;trialLabel="";
            c.bag.info = false;
            c.vip.info = false;
        }
        else if(focus==29){previewArmed=false;trialLabel="";trialMask&=~128;rebuildCart();}
        else if (focus >= 20&&focus<=26) {
            int k = BagScreen.WORN[focus - 20];
            previewArmed=false;trialLabel="";trialMask = ItemRules.maskAfter(trialMask, k, true);
            trialCustom = ItemRules.customAfter(trialMask,trialCustom,k,true);
            rebuildCart();
        }
    }

    void showInfo() {
        if(jewelryCategory()){c.jewels.info(item(selected));return;}
        if (focus == WING_FOCUS) {
            int wing = previewWing();
            if (wing >= 0) {
                c.bag.infoKind = BagScreen.WING_KIND;
                c.bag.infoItem = wing;
                c.bag.info = true;
            }
            return;
        }
        if(wingCategory()){c.vip.info=true;return;}
        int k = kind, i = -1;
        if(focus==29&&(trialMask&128)!=0){c.bag.infoKind=7;c.bag.infoItem=trialLook[5];c.bag.info=true;return;}
        if (focus < 6 && tab != 2)
            i = item(page * 6 + focus);
        else if (focus >= 20 && focus <= 26) {
            k = BagScreen.WORN[focus - 20];
            if ((trialMask & (1 << k)) != 0)
                i = trialItem(k);
        }
        if (i >= 0) {
            c.bag.infoKind = k;
            c.bag.infoItem = i;
            c.bag.info = true;
        }
    }

    void key(int key, int dir, boolean ok) {
        if(batchBuying){c.message("Đang mua giỏ hàng");return;}
        if(cartOpen){cartKey(key,dir,ok);return;}
        if(wingCategory()&&c.vip.info){c.vip.info=false;return;}
        if(key=='b'||key=='B'){c.stoneShop.infoType=-1;checkout();return;}
        if (tab == 3 && (focus < 6 || focus == 12 || focus == 13 || focus == 14)) {
            c.stoneShop.key(key, dir, ok);
            return;
        }
        if (tab == 2 && focus != 6 && focus != 7 && focus != 18) {
            c.exchangePanel.key(key, dir, ok);
            return;
        }
        if (c.bag.info) {
            c.bag.info = false;
            if (dir != 0)
                move(dir);
            return;
        }
        if (key == -6) {
            if(tab==3&&category(focus))return;
            showInfo();
            return;
        }
        if (key == -7) {
            leave();
            return;
        }
        if (dir != 0)
            move(dir);
        else if (ok || key == -6)
            activate();
    }

    void pointer(int x, int y) {
        if(batchBuying){c.message("Đang mua giỏ hàng");return;}
        if(cartOpen){cartPointer(x,y);return;}
        // Ô Cánh tham gia xử lý chạm như mọi ô trang bị bên dưới.
        if (y >= 38 && y < 59 && x >= 151) {
            int at=Math.min(TAB_VALUES.length-1,(x-151)/40);int value=TAB_VALUES[at];focus=TAB_IDS[at];
            selectTab(value);
            return;
        }
        if (tab == 3 && c.stoneShop.pointer(x, y))
            return;
        if (tab == 3 && x >= 106 && x < 143 && y >= 201 && y < 222) {
            focus = 14;
            openPropCart();
            return;
        }
        if (tab == 2 && c.exchangePanel.pointer(x, y))
            return;
        if (c.bag.info) {
            c.bag.info = false;
            return;
        }
        for (int id = 29; id >= 0; id--)
            if (valid(id)) {
                int[] b = box(id);
                if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
                    if(focus!=id)previewArmed=false;
                    focus = id;
                    hover();
                    activate();
                    return;
                }
            }
        if (y >= 232)
            leave();
    }

    void leave() {
        closeCart();
        c.vip.trialWing = -2;
        c.mode = c.shopReturnMode;
        // frame = card = cartArt = previous = next = money = coin = close = null;
        frame = card = cartArt = buyArt = buyArtWide = previous = next = money = coin = close = null;
        c.bag.release();
    }
}
