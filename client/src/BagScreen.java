import javax.microedition.lcdui.Image;

final class BagScreen {
    void releaseArt() {
        pet.release();
        visibilityFrame=visibilityButton=visibilityCloseButton=null;
        pcSkin=null;pcAttempted=false;bagTabsLoaded=false;
        releaseWide();
        frame = cell = slot = equipOn = equipOff = fashionOn = fashionOff = pagePrevious = pageNext = input = close = preview = propsOn = propsOff = stoneIcon = statsPanel = moving = null;
        previewKey = "";
        for (int i = 0; i < icons.length; i++)
            icons[i] = null;
        for (int i = 0; i < worn.length; i++)
            worn[i] = null;
    }

    static final int STONE_KIND = -2, GIFT_KIND = -3, VIP_KIND = -4, WING_KIND = -5, QUEST_GIFT_KIND = -6, ANGEL_KIND = -7, PET_FRAGMENT_KIND = -8;
    final PhoneCanvas c;
    final PetScreen pet;
    int tab, filter, page, focus, selected, count;
    final int[] kinds = new int[256], items = new int[256];
    final Image[] icons = new Image[60 + Math.max(GarmentCatalog.COUNT, MaleGarmentCatalog.COUNT) - 10
            + HatCatalog.COUNT - 10 + GlassCatalog.COUNT - 10 + MaleHairCatalog.COUNT - 10 + MaleEyesCatalog.COUNT - 10
            + Math.max(MaleFaceCatalog.COUNT, FemaleFaceCatalog.COUNT) - 1 + MaleSuitCatalog.COUNT - 10],
            worn = new Image[8];
    Image frame, cell, slot, equipOn, equipOff, fashionOn, fashionOff, pagePrevious, pageNext, input, close, preview;
    // Dedicated inventory-only PC art. Do not replace the legacy art shared by Shop/OnlineSocial.
    private static final String[] PC_NAMES={"frame","cell","slot","input","prev","next","field","hp","mp"};
    private Image[] pcSkin;
    private boolean pcWide, pcAttempted;
    private void loadPcSkin(boolean wide){
        if(pcAttempted&&pcWide==wide)return;
        pcAttempted=true;pcWide=wide;pcSkin=null;
        Image[] candidate=new Image[PC_NAMES.length];
        String suffix=wide?"-wide":"";
        for(int i=0;i<candidate.length;i++){
            candidate[i]=c.combatRoomArt("bagpc-"+PC_NAMES[i]+suffix);
            if(candidate[i]==null)return;
        }
        candidate[3]=NativeUi.fit(candidate[3],(wide?132:129)*c.s,candidate[3].getHeight(),3*c.s);
        pcSkin=candidate;
    }
    private Image pcArt(int index,Image fallback){return c.mode==8&&pcSkin!=null?pcSkin[index]:fallback;}
    private boolean pcActive(){return c.mode==8&&pcSkin!=null;}

    String previewKey = "";
    int iconSex = -1;
    boolean info;
    boolean visibilityOpen; int visibilityFocus; Image visibilityFrame, visibilityButton, visibilityCloseButton;
    int infoKind, infoItem;
    Image propsOn, propsOff;
    boolean bagTabsLoaded;
    Image stoneIcon;
    Image statsPanel;
    Image moving;
    Image jewelMoving;int jewelInstance=-1,jewelSlot=-1,jewelFromX,jewelFromY;boolean jewelRemove,jewelOnline;String jewelToken="";
    int sx, sy, tx, ty, pendingKind, pendingItem;
    boolean pendingRemove;
    int heldSource = -1, wingHeld = -1;
    long moveAt;
    static final int PAGE = 25;
    static final int[] WORN = { 3, 4, 2, 1, 6, 5, 0 };

    BagScreen(PhoneCanvas owner) {
        c = owner;
        pet=new PetScreen(this);
    }

    void open() {
        cancelJewelryMove();
        pet.release();
        c.jewels.view.opened=false;
        tab = c.bagTab == 1 ? 1 : 0;
        filter = 0;
        page = selected = focus = 0;
        info = false;
        visibilityOpen=false;
        focus = 0;
        heldSource = wingHeld = -1;
        c.quests.gifts.refresh();
        c.gifts.invalidateStock();
        list();
    }

    void list() {
        if(tab==2){count=0;for(int i=0;i<kinds.length;i++)kinds[i]=items[i]=-1;}else count = c.bagLayout.fill(tab, filter, kinds, items);
        if(tab==0){
            JewelryState jewelry=c.jewels.state();int at=0;
            for(int i=0;i<JewelryState.CAPACITY;i++)if(jewelry.catalog(i)>=0&&jewelry.worn(i)<0){
                while(at<kinds.length&&kinds[at]>=0)at++;
                if(at==kinds.length)break;
                kinds[at]=9;items[at]=i;count=Math.max(count,++at);
            }
        }
        if(tab==2){PetState pets=c.pets.state();for(int i=0;i<PetPcCatalog.COUNT&&count<kinds.length;i++)if(pets.fragments[i]>0){kinds[count]=PET_FRAGMENT_KIND;items[count++]=i;}}
        if(tab==2)for(int i=0;i<AngelRules.COUNT&&count<kinds.length;i++)if(c.angels.count(i)>0){kinds[count]=ANGEL_KIND;items[count++]=i;}
        if (tab == 2)
            for (int type = 0; type < GiftBoxRules.END; type++)
                if (c.gifts.visible(type) && count < kinds.length) {
                    kinds[count] = GIFT_KIND;
                    items[count++] = type;
                }
        if (tab == 2) {
            QuestParcel[] parcels = c.quests.gifts.items();
            for (int i = 0; i < parcels.length && count < kinds.length; i++)
                if (QuestParcel.groupHead(parcels,i)) {
                    kinds[count] = QUEST_GIFT_KIND;
                    items[count++] = parcels[i].id;
                }
        }
        if (tab == 2)
            for (int type = 0; type < StoneShop.NAMES.length; type++)
                if ((type<7||type>=15)&&c.economy.material(type) > 0 && count < kinds.length) {
                    kinds[count] = STONE_KIND;
                    items[count++] = type;
                }
        if (tab == 2)
            for (int type = 0; type < 13 && count < kinds.length; type++)
                if (c.vip.cardCount(type) > 0) {
                    kinds[count] = VIP_KIND;
                    items[count++] = type;
                }
        if (tab == 1)
            for (int type = 0; type < 6 && count < kinds.length; type++)
                if (type == 5 ? c.onlineAccount() && c.economy.wings > 0 : (c.vip.wingOwned() & (1 << type)) != 0) {
                    kinds[count] = WING_KIND;
                    items[count++] = type;
                }
        page = Math.min(page, lastPage());
        selected = Math.min(selected, Math.max(0, count - 1));
        if (iconSex != c.gender) {
            for (int i = 0; i < icons.length; i++)
                icons[i] = null;
            iconSex = c.gender;
        }
    }

    int lastPage() {
        return heldSource >= 0 && tab!=2 ? (c.bagLayout.capacity(tab) - 1) / PAGE : Math.max(0, (count - 1) / PAGE);
    }

    void load() {
        if (frame != null)
            return;
        frame = c.combatRoomArt("bag715-frame");
        cell = c.combatRoomArt("bag715-cell");
        slot = c.combatRoomArt("bag715-worn");
        equipOn = c.combatRoomArt("bag715-equip-on");
        equipOff = c.combatRoomArt("bag715-equip-off");
        fashionOn = c.combatRoomArt("bag715-fashion-on");
        fashionOff = c.combatRoomArt("bag715-fashion-off");
        pagePrevious = c.combatRoomArt("shop716-previous");
        pageNext = c.combatRoomArt("shop716-next");
        input = c.combatRoomArt("bag715-filter");
        close = c.combatRoomArt("bag715-close");
    }

    Image itemIcon(int kind, int item) {
        if(kind==PET_FRAGMENT_KIND)return pet.fragmentIcon(item);
        if(kind==9){JewelryState s=c.jewels.state();return c.jewels.icon(s.catalog(item),s.rank[item]);}
        if(kind==ANGEL_KIND)return c.loadout.icon(AngelRules.IDS[item]);
        if (kind == 0)
            return c.weapons[item];
        int id = kind == 1 && item >= 10
                ? 194 + Math.max(MaleFaceCatalog.COUNT, FemaleFaceCatalog.COUNT) - 1 + item - 10
                : kind == 7 ? 194 + item - 1
                        : kind == 5 && item >= 10
                                ? 60 + Math.max(GarmentCatalog.COUNT, MaleGarmentCatalog.COUNT) - 10 + HatCatalog.COUNT
                                        - 10 + GlassCatalog.COUNT - 10 + MaleHairCatalog.COUNT - 10 + item - 10
                                : kind == 4 && item >= 10
                                        ? 60 + Math.max(GarmentCatalog.COUNT, MaleGarmentCatalog.COUNT) - 10
                                                + HatCatalog.COUNT - 10 + GlassCatalog.COUNT - 10 + item - 10
                                        : kind == 6 && item >= 10
                                                ? 60 + Math.max(GarmentCatalog.COUNT, MaleGarmentCatalog.COUNT) - 10
                                                        + HatCatalog.COUNT - 10 + item - 10
                                                : kind == 3 && item >= 10
                                                        ? 60 + Math.max(GarmentCatalog.COUNT, MaleGarmentCatalog.COUNT)
                                                                - 10 + item - 10
                                                        : kind == 2 && item >= 10 ? 60 + item - 10
                                                                : (kind - 1) * 10 + item;
        try {
            if (icons[id] == null)
                icons[id] = c.load("item" + c.gender + "_" + (kind - 1) + "_" + item);
        } catch (Exception ignored) {
        }
        return icons[id];
    }

    String itemName(int kind, int item) {
        if(kind==9){JewelryState s=c.jewels.state();int catalog=s.catalog(item);return catalog<0?"Trang sức":JewelryCatalog.NAMES[catalog];}
        if(kind==ANGEL_KIND)return AngelRules.NAMES[item];
        if (kind == QUEST_GIFT_KIND)
            return c.quests.gifts.name(item);
        if (kind == STONE_KIND)
            return StoneShop.NAMES[item];
        if (kind == GIFT_KIND)
            return c.gifts.name(item);
        return (MaleSuitCatalog.male(c.gender, kind) || MaleSuitCatalog.shared(kind, item))
                ? MaleSuitCatalog.NAMES[item]
                : kind == 7 ? (c.gender == 0 ? MaleFaceCatalog.NAMES[item] : FemaleFaceCatalog.NAMES[item])
                        : kind == 0 ? PhoneCanvas.WEAPON_NAMES[item]
                                : FemaleEyesCatalog.female(c.gender, kind) ? FemaleEyesCatalog.NAMES[item]
                                        : MaleEyesCatalog.male(c.gender, kind) ? MaleEyesCatalog.NAMES[item]
                                                : FemaleHairCatalog.female(c.gender, kind)
                                                        ? FemaleHairCatalog.NAMES[item]
                                                        : MaleHairCatalog.male(c.gender, kind)
                                                                ? MaleHairCatalog.NAMES[item]
                                                                : MaleGlassCatalog.male(c.gender, kind)
                                                                        ? MaleGlassCatalog.NAMES[item]
                                                                        : MaleHatCatalog.male(c.gender, kind)
                                                                                ? MaleHatCatalog.NAMES[item]
                                                                                : MaleGarmentCatalog.male(c.gender,
                                                                                        kind) ? MaleGarmentCatalog.NAMES[item]
                                                                                                : GlassCatalog.female(
                                                                                                        c.gender, kind)
                                                                                                                ? GlassCatalog.NAMES[item]
                                                                                                                : HatCatalog
                                                                                                                        .female(c.gender,
                                                                                                                                kind) ? HatCatalog.NAMES[item]
                                                                                                                                        : GarmentCatalog
                                                                                                                                                .female(c.gender,
                                                                                                                                                        kind) ? GarmentCatalog.NAMES[item]
                                                                                                                                                                : PhoneCanvas.BAG_TABS[kind]
                                                                                                                                                                        + " "
                                                                                                                                                                        + (item + 1);
    }

    String entryName(int id) {
        if(kinds[id]==PET_FRAGMENT_KIND)return "Mảnh "+PetPcCatalog.NAMES[items[id]];
        if (kinds[id] == QUEST_GIFT_KIND)
            return c.quests.gifts.name(items[id]);
        if (kinds[id] == VIP_KIND)
            return VipRules.cardName(items[id]);
        if (kinds[id] == WING_KIND)
            return c.vip.wingName(items[id]);
        return kinds[id] == STONE_KIND ? StoneShop.NAMES[items[id]]
                : kinds[id] == GIFT_KIND ? c.gifts.name(items[id])
                        : kinds[id] >= 0 ? itemName(kinds[id], items[id]) : "Vật phẩm";
    }

    String itemName(int id) {
        return itemName(kinds[id], items[id]);
    }

    int wornItem(int kind) {
        return kind == 0 ? c.equipped : kind == 1 ? c.skin : c.look[kind - 2];
    }

    void character() {
        characterFor(c.wornMask, c.customLook, c.skin, c.look, c.equipped);
    }

    void characterFor(int mask, boolean custom, int skin, int[] parts, int weapon) {
        if (c.wideLayout != null) c.wideLayout.groupOffset = c.mode==6 ? -17 : -24;
        load();
        boolean compactBag = c.mode == 8 && c.wideLayout == null;
        String key = (compactBag ? "legacybag-v34:" : "") + c.gender + ":" + mask + ":" + skin + ":" + custom + ":" + (c.mode==8?c.hiddenAccessories:0);
        for (int k = 0; k < 6; k++)
            key += ":" + parts[k];
        if (!key.equals(previewKey)) {
            previewKey = key;
            try {
                preview = c.equipmentPreview(c.gender, skin, custom, parts, mask, compactBag ? 60 : 64, compactBag ? 75 : 80);
            } catch (Exception ignored) {
                preview = null;
            }
        }
        // Phòng thử cho phép tháo cánh (-1) mà không thay đổi cánh trang bị thật.
        if(compactBag)c.clip(42,57,71,86);
        c.vip.back(c.vip.exp(), c.mode == 6 ? c.shop.previewWing() : c.vip.wing(), 76, compactBag ? 143 : 138, 0, false);
        c.img(preview, compactBag ? 46 : 44, compactBag ? 68 : c.wideLayout!=null&&c.mode==6?62:58);
        if(compactBag)c.all();
        if(c.wideLayout!=null&&c.mode==8)c.wideLayout.groupOffset=-14;
        for (int i = 0; i < 7; i++) {
            int[] b = box(31 + i);
            int kind = WORN[i];
            c.img(pcArt(2,slot), b[0], b[1]);
            if ((mask & (1 << kind)) != 0 && !(moving != null && !pendingRemove && pendingKind == kind))
                c.img(itemIcon(kind, kind == 0 ? weapon : kind == 1 ? skin : parts[kind - 2]), b[0] + 1, b[1] + 1);
            else
                c.pcCenter(
                        kind == 0 ? "Vũ khí"
                                : kind == 1 ? "Set"
                                        : kind == 2 ? "Áo"
                                                : kind == 3 ? "Nón" : kind == 4 ? "Tóc" : kind == 5 ? "Mắt" : "Kính",
                        b[0] + 12, b[1] + 10);
        }
        {
            int[] b = box(42);
            c.img(pcArt(2,slot), b[0], b[1]);

            if ((mask & 128) != 0 && parts.length > 5 && parts[5] > 0)
                c.img(itemIcon(7, parts[5]), b[0] + 1, b[1] + 1);
            else
                c.pcCenter("Mặt", b[0] + 12, b[1] + 9);
        }
        if (c.wideLayout != null) c.wideLayout.groupOffset = 10000;
    }

    void draw() {
        if(c.jewels.view.opened){c.jewels.view.draw();return;}
        if(tab==0)c.jewels.refresh();
        if(pet.opened){pet.draw();return;}
        drawInventory(false);
    }
    void drawInventory(boolean petView) {
        if(wideBag()){draw360(petView);return;}
        c.economy.supplies.refresh();
        list();
        load();
        loadPcSkin(false);
        c.all();
        c.drawMenuBackground();
        c.img(pcArt(0,frame), 3, 8);
        drawExtendedGridPanel();


        drawClose();
        if(!petView)drawPcPersonal(false);
        c.img(pcArt(3,input), 153, 43);
        drawPageHeader(false);
        for (int i = 0; i < PAGE; i++) {
            int[] b=box(i);int x=b[0],y=b[1];
            Image base=pcArt(1,cell);
            if(base!=null){
                if(fittedCell==null||cellSource!=base||fittedCell.getWidth()!=b[2]*c.s||fittedCell.getHeight()!=b[3]*c.s){
                    cellSource=base;fittedCell=NativeUi.fit(base,b[2]*c.s,b[3]*c.s,2*c.s);
                }
                c.img(fittedCell,x,y);
            }
            int id = page * PAGE + i;
            if(id<count&&kinds[id]==PET_FRAGMENT_KIND){c.img(itemIcon(PET_FRAGMENT_KIND,items[id]),x+1,y+1);c.pcText(GiftBag.quantity(c.pets.state().fragments[items[id]]),x+1,y+16);}
            else if(id<count&&kinds[id]==ANGEL_KIND){c.img(c.loadout.icon(AngelRules.IDS[items[id]]),x+1,y+1);c.pcText(GiftBag.quantity(c.angels.count(items[id])),x+1,y+16);}
            else if (id < count && kinds[id] == QUEST_GIFT_KIND)
                c.quests.gifts.draw(items[id], x + 1, y + 1);
            else if (id < count && kinds[id] == VIP_KIND) {
                c.img(c.vip.cardIcon(items[id]), x + 1, y + 1);
                c.pcText(items[id] == 12 ? "MAX" : items[id] >= 9 ? "EXP" : "V" + (items[id] + 1), x + 1, y);
                c.pcText(GiftBag.quantity(c.vip.cardCount(items[id])), x + 1, y + 16);
            } else if (id < count && kinds[id] == WING_KIND) {
                c.img(c.vip.wingIcon(items[id]), x + 1, y + 1);
                if (c.vip.wing() == items[id])
                    c.pcText("Đeo", x + 1, y + 16);
            } else if (id < count && kinds[id] == GIFT_KIND) {
                c.img(c.gifts.icon(items[id]), x + 1, y + 1);
                if(DungeonGiftRules.bag(items[id]))c.pcText("L"+DungeonGiftRules.tier(items[id]),x+11,y+1);
                c.pcText(items[id] == 0 ? "Lv" + c.gifts.value(0) : GiftBag.quantity(c.gifts.value(items[id])), x + 1,
                        y + 16);
            } else if (id < count && kinds[id] == STONE_KIND) {
                c.img(c.stoneShop.icon(items[id]), x + 1, y + 1);
                if(items[id]==16||items[id]==17)c.pcText((items[id]==16?15:25)+"%",x+1,y+3);
                if (items[id] < 5)
                    c.pcText("L" + (items[id] + 1), x + 12, y + 1);
                c.pcText(GiftBag.quantity(c.economy.material(items[id])), x + 1, y + 16);
            } else if (id < count && kinds[id] >= 0 && !isWorn(id)
                    && !(moving != null && pendingRemove && kinds[id] == pendingKind && items[id] == pendingItem))
                c.img(itemIcon(kinds[id], items[id]), x + 1, y + 1);
        }
        if(!petView)drawVisibilityButton();
        drawUnifiedTabs(tab);
        c.pcCenter(pageText(),215,pageLabelY());
        int[] b = box(focus);
        if(!petView&&valid(focus)&&focus!=43&&focus!=44&&focus!=25&&focus!=26)c.drawItemSelection(b[0], b[1], b[2], b[3], info);
        drawMove();
        if (tab!=2 && heldSource >= 0 && focus < PAGE && page * PAGE + focus != heldSource && page*PAGE+focus<c.bagLayout.capacity(tab)) {
            int value = c.bagLayout.current()[c.bagLayout.position(tab, heldSource)];
            if (value >= 0 && c.bagLayout.current()[c.bagLayout.position(tab, page * PAGE + focus)] < 0)
                c.img(itemIcon(WeaponCatalog.bagKind(value), WeaponCatalog.bagItem(value)), b[0] + 1, b[1] + 1);
        }
        if (info)
            drawInfo();
        drawTouchGhost();
        if(visibilityOpen)drawVisibilityPopup();
    }
    void drawPetFrame(){
        boolean wide=wideBag(),old=wide&&c.wideLayout.direct;
        load();loadPcSkin(wide);if(wide)c.wideLayout.direct=true;
        try{c.all();c.drawMenuBackground();c.img(petFrame(wide),3,wide?2:8);drawPetGoodsPanel(wide);HeaderArt.panel(c,HeaderArt.PANEL_PET,14,wide?16:24);drawClose();}
        finally{if(wide)c.wideLayout.direct=old;}
    }

    // Independent native 320x180 logical layout. Shared shop and legacy modes retain their original boxes.
    boolean wideBag(){return c.wideLayout!=null&&c.mode==8;}
    Image wideFrame,wideCell,wideSlot,wideInput,widePrev,wideNext;
    private Image fittedCell,cellSource,fittedClose,coinHeader,moneyHeader,previousHeader,nextHeader,extendedGridPanel,extendedPanelSource;
    Image[] wideTabs=new Image[4];
    private final Image[] originalTopTabs=new Image[4];
    private Image originalPersonal;private boolean originalPersonalWide;
    private final Image[] originalWorn=new Image[9];private final Image[] originalWornSources=new Image[9];
    private final Image[] slotIcons=new Image[9],slotIconSources=new Image[9];
    private final Image[] unifiedTabs=new Image[2], unifiedIcons=new Image[3];
    private boolean unifiedWide;
    Image wideLeftSkin,wideRightSkin,wideLeftLeather,wideRightLeather;
    Image wideStatPaper,wideStatField,wideHpMeter,wideMpMeter;
    Image legacyStatPaper,legacyStatField,legacyHpMeter,legacyMpMeter,legacyStatLeather;
    void releaseWide(){extendedGridPanel=extendedPanelSource=null;fittedCell=cellSource=fittedClose=coinHeader=moneyHeader=previousHeader=nextHeader=null;visibilityCloseButton=null;for(int i=0;i<6;i++)sharpTabs[i]=null;originalPersonal=null;for(int i=0;i<9;i++)originalWorn[i]=originalWornSources[i]=slotIcons[i]=slotIconSources[i]=null;for(int i=0;i<4;i++)originalTopTabs[i]=null;unifiedTabs[0]=unifiedTabs[1]=null;for(int i=0;i<3;i++)unifiedIcons[i]=null;legacyStatPaper=legacyStatField=legacyHpMeter=legacyMpMeter=legacyStatLeather=null;wideStatPaper=wideStatField=wideHpMeter=wideMpMeter=null;wideLeftSkin=wideRightSkin=wideLeftLeather=wideRightLeather=null;wideFrame=wideCell=wideSlot=wideInput=widePrev=wideNext=null;for(int i=0;i<4;i++)wideTabs[i]=null;}
    int[] box360(int id){
        if(c.mode==8){int[] b=new PcBagLayout(true).slot(id,tab);if(b!=null)return b;}
        if(id==44)return tabBox(2);
        if(id<PAGE)return new int[]{153+id%5*26,38+id/5*24,23,23};
        // Left: hat, hair, clothes, costume. Right: glasses, eyes, face, weapon.
        if(id>=31&&id<=34)return new int[]{13,38+(id-31)*25,24,24};
        if(id==35||id==36)return new int[]{117,38+(id-35)*25,24,24};
        if(id==42)return new int[]{117,88,24,24};
        if(id==37)return new int[]{117,113,24,24};
        // Wing and compact visibility button share the old gender-control row.
        if(id==41)return new int[]{39,113,24,24};
        if(id==43)return new int[]{68,120,42,16};
        if(id==25||id==26)return tabBox(id-25);
        // Raise paging buttons a little so they do not touch the bottom brown frame.
        if(id==27||id==28)return new int[]{id==27?150:263,pageLabelY()-1,20,12};
        if(id==30)return new int[]{170,25,92,12};
        if(id==38)return PcBagLayout.closeBox(true,false);
        return new int[]{0,0,0,0};
    }
    void small360(String value,int x,int y,int max){c.net.waiting.teamText(value,x,y,max);}
    // Both layers come from the original E6 bag715-frame artwork.
    // Source coordinates are relative to the frame (not the screen).
    Image bagSlice(int x,int y,int w,int h,int dw,int dh){
        int scale=c.s,sw=frame.getWidth()/scale,sh=frame.getHeight()/scale;
        x=Math.max(0,Math.min(x,sw-1));y=Math.max(0,Math.min(y,sh-1));
        w=Math.min(w,sw-x);h=Math.min(h,sh-y);
        Image part=Image.createImage(frame,x*scale,y*scale,w*scale,h*scale,0);
        return NativeUi.fit(part,dw*scale,dh*scale,2*scale);
    }
    void loadWideSkin(){
        if(wideLeftSkin!=null)return;
        int bottom=Math.min(214,frame.getHeight()/c.s-3);
        int split=Math.min(185,bottom-12);
        wideLeftSkin=bagSlice(8,31,133,split-31,138,114);
        wideLeftLeather=bagSlice(8,split,133,bottom-split,138,37);
        wideRightSkin=bagSlice(145,31,144,split-31,143,135);
        wideRightLeather=bagSlice(145,split,144,bottom-split,143,16);

    }
    void draw360(){draw360(false);}
    void draw360(boolean petView){
        c.economy.supplies.refresh();list();load();loadPcSkin(true);
        boolean previous=c.wideLayout.direct;c.wideLayout.direct=true;
        try{
            c.clip(0,0,320,180);
            if(!pcActive()&&wideFrame==null){wideFrame=NativeUi.fit(frame,314*c.s,176*c.s,6*c.s);wideCell=NativeUi.fit(cell,23*c.s,23*c.s,2*c.s);wideSlot=NativeUi.fit(slot,24*c.s,24*c.s,2*c.s);wideInput=NativeUi.fit(input,137*c.s,12*c.s,3*c.s);widePrev=NativeUi.fit(pagePrevious,20*c.s,12*c.s,2*c.s);wideNext=NativeUi.fit(pageNext,20*c.s,12*c.s,2*c.s);}
            c.drawMenuBackground();c.img(pcArt(0,wideFrame),3,2);
            drawClose();
            if(!pcActive()){
                loadWideSkin();
                c.img(wideLeftSkin,8,24);c.img(wideLeftLeather,8,138);
                c.img(wideRightSkin,148,24);c.img(wideRightLeather,148,159);
            }
            if(!petView){drawPcPersonal(true);drawVisibilityButton();}
            c.img(pcArt(3,wideInput),151,25);
            drawPageHeader(true);
            for(int i=0;i<PAGE;i++){
                int[] b=box360(i);int x=b[0],y=b[1];c.img(pcArt(1,wideCell),x,y);
                c.clip(x+1,y+1,21,21);
            int id = page * PAGE + i;
            if(id<count&&kinds[id]==PET_FRAGMENT_KIND){c.img(itemIcon(PET_FRAGMENT_KIND,items[id]),x+1,y+1);c.pcText(GiftBag.quantity(c.pets.state().fragments[items[id]]),x+1,y+16);}
            else if(id<count&&kinds[id]==ANGEL_KIND){c.img(c.loadout.icon(AngelRules.IDS[items[id]]),x+1,y+1);small360(GiftBag.quantity(c.angels.count(items[id])),x+12,y+14,21);}
            else if (id < count && kinds[id] == QUEST_GIFT_KIND){
                QuestParcel parcel=c.quests.gifts.find(items[id]);if(parcel!=null){c.part(c.quests.gifts.icon(items[id]),(parcel.icon-1)*22,0,22,22,x+1,y+1,false);small360(GiftBag.quantity(QuestParcel.groupQuantity(c.quests.gifts.items(),parcel)),x+12,y+14,21);}
            }
            else if (id < count && kinds[id] == VIP_KIND) {
                c.img(c.vip.cardIcon(items[id]), x + 1, y + 1);
                small360(items[id] == 12 ? "MAX" : items[id] >= 9 ? "EXP" : "V" + (items[id] + 1),x+12,y+1,22);
                small360(GiftBag.quantity(c.vip.cardCount(items[id])),x+12,y+14,21);
            } else if (id < count && kinds[id] == WING_KIND) {
                c.img(c.vip.wingIcon(items[id]), x + 1, y + 1);
                if (c.vip.wing() == items[id])
                    small360("Đeo",x+12,y+14,21);
            } else if (id < count && kinds[id] == GIFT_KIND) {
                c.img(c.gifts.icon(items[id]), x + 1, y + 1);
                if(DungeonGiftRules.bag(items[id]))small360("L"+DungeonGiftRules.tier(items[id]),x+15,y+1,14);
                small360(items[id] == 0 ? "Lv" + c.gifts.value(0) : GiftBag.quantity(c.gifts.value(items[id])),x+12,y+14,21);
            } else if (id < count && kinds[id] == STONE_KIND) {
                c.img(c.stoneShop.icon(items[id]), x + 1, y + 1);
                if(items[id]==16||items[id]==17)small360((items[id]==16?15:25)+"%",x+12,y+2,22);
                if (items[id] < 5)
                    small360("L"+(items[id]+1),x+15,y+1,14);
                small360(GiftBag.quantity(c.economy.material(items[id])),x+12,y+14,21);
            } else if (id < count && kinds[id] >= 0 && !isWorn(id)
                    && !(moving != null && pendingRemove && kinds[id] == pendingKind && items[id] == pendingItem))
                c.img(itemIcon(kinds[id], items[id]), x + 1, y + 1);
                c.clip(0,0,320,180);
            }
            drawUnifiedTabs(tab);
            small360(pageText(),219,pageLabelY(),90);
            int[] b=box(focus);if(!petView&&valid(focus)&&focus!=43&&focus!=44&&focus!=25&&focus!=26)c.drawItemSelection(b[0],b[1],b[2],b[3],info);
            drawMove();
            if(tab!=2&&heldSource>=0&&focus<PAGE&&page*PAGE+focus!=heldSource&&page*PAGE+focus<c.bagLayout.capacity(tab)){int value=c.bagLayout.current()[c.bagLayout.position(tab,heldSource)];if(value>=0&&c.bagLayout.current()[c.bagLayout.position(tab,page*PAGE+focus)]<0)c.img(itemIcon(WeaponCatalog.bagKind(value),WeaponCatalog.bagItem(value)),b[0]+1,b[1]+1);}
            if(info)drawInfo();drawTouchGhost();if(visibilityOpen)drawVisibilityPopup();
        }finally{c.wideLayout.direct=previous;c.all();}
        // Input uses precisely the same native coordinates as box360; prevent legacy Y remapping.
        c.wideLayout.control(0,0,320,180,0,0,320,180);
    }
    static String tabName(int t){return t==0?"Trang bị":t==1?"Thời trang":"Đạo cụ";}
    boolean reservedSlot(int id){return c.mode==8&&tab!=1&&((id>=31&&id<=36)||id==42);}
    String slotLabel(int id){
        if(tab!=1){switch(id){case 31:return "Nhẫn 1";case 32:return "Nhẫn 2";case 33:return "Vòng 1";case 34:return "Vòng 2";case 35:return "Dây chuyền";case 36:return "Trợ thủ";case 42:return "VK phụ";case 37:return "Vũ khí";case 41:return "Cánh";}}
        switch(id){case 31:return "Nón";case 32:return "Tóc";case 33:return "Áo";case 34:return "Set";case 35:return "Kính";case 36:return "Mắt";case 42:return "Mặt";case 41:return "Cánh";default:return "";}
    }
    // Original frame art stores the right inset independently of the 25 cells.
    // Extend only that rectangle, preserving the header, left panel and outer frame.
    // Pet-only horizontal offset; the ordinary inventory retains its layout.
    void drawPetGoodsPanel(boolean wide){
        Image raw=petFrame(wide);
        int dx=PetScreen.GOODS_SHIFT;
        if(!pcActive()||raw==null){if(!wide)drawExtendedGridPanel();return;}
        int y=wide?21:30, base=wide?2:8, h=wide?137:169;
        // Restore the exposed strip using the adjacent wooden frame texture.
        for(int strip=0;strip<dx;strip+=16){int width=Math.min(16,dx-strip);c.part(raw,290,y,width,wide?h:160,148+strip,base+y,false);if(!wide)c.part(raw,290,190,width,9,148+strip,base+190,false);}
        pet.drawGoodsPanel(raw,wide);
    }
    void drawExtendedGridPanel(){drawExtendedGridPanel(0);}
    void drawExtendedGridPanel(int dx){
        if(c.mode!=8||wideBag())return;
        Image raw=pcArt(0,frame);
        if(raw==null||raw.getWidth()<314*c.s||raw.getHeight()<224*c.s)return;
        if(!pcActive()){
            // Fallback for a missing dedicated skin: keep a continuous inset behind the last row.
            int end=box(PAGE-1)[1]+box(PAGE-1)[3]+4;
            c.rect(148,191,143,end-191,0x725639);
            c.rect(151,191,137,end-194,0xd9d3c1);
            return;
        }
        int[] r=PcBagLayout.gridPanelExtension();
        if(extendedGridPanel==null||extendedPanelSource!=raw||extendedGridPanel.getHeight()!=r[4]*c.s){
            Image inset=Image.createImage(raw,r[0]*c.s,r[1]*c.s,r[2]*c.s,r[3]*c.s,0);
            extendedGridPanel=NativeUi.fit(inset,(r[2]-4)*c.s,r[4]*c.s,4*c.s);
            extendedPanelSource=raw;
        }
        // Cover the old inset seam exposed by moving the right pane left.
        c.part(raw,294,r[1],7,r[3],1+r[0]+r[2]-4,8+r[1],false);
        c.img(extendedGridPanel,1+r[0]+dx,8+r[1]);
    }

    // Use the original eleven-pixel glyphs whenever possible, not the reduced 8px font.
    // Two lines fit even wide-profile 22px cells; shorten only lengthy labels.
    void drawSlotLabel(String label,int[] b){
        if(label==null||label.length()==0)return;
        int max=b[2]-2,center=b[0]+b[2]/2;
        if(c.pcWidth(label)<=max){c.pcCenter(label,center,b[1]+(b[3]-11)/2);return;}
        int sep=label.indexOf(' ');
        if(sep>=0&&b[3]>=22){
            String a=label.substring(0,sep),z=label.substring(sep+1);
            if("Dây".equals(a)&&"chuyền".equals(z)&&c.pcWidth(z)>max)z="ch.";
            if("Trợ".equals(a)&&"thủ".equals(z))z="thủ";
            int y=b[1]+(b[3]-22)/2;
            drawSlotLine(a,center,y,max);drawSlotLine(z,center,y+11,max);return;
        }
        drawSlotLine(label,center,b[1]+(b[3]-11)/2,max);
    }
    void drawSlotLine(String text,int center,int y,int width){
        if(c.pcWidth(text)<=width)c.pcCenter(text,center,y);
        else small360(text,center,y+1,width);
    }
    void drawPcPersonal(boolean wide){
        String key="pc-clean:"+wide+":"+c.gender+":"+c.wornMask+":"+c.skin+":"+c.customLook+":"+c.hiddenAccessories;
        for(int k=0;k<6;k++)key+=":"+c.look[k];
        int pw=wide?48:54,ph=wide?58:72;
        if(!key.equals(previewKey)){previewKey=key;try{preview=c.equipmentPreview(c.gender,c.skin,c.customLook,c.look,c.wornMask,pw,ph);}catch(Exception ignored){preview=null;}}
        int center=77,feet=wide?107:144;
        c.clip(40,wide?34:54,74,feet-(wide?34:54));
        c.vip.back(c.vip.exp(),c.vip.wing(),center,feet,0,false);c.img(preview,center-pw/2,feet-ph);c.clip(0,0,320,wide?180:240);
        c.pcCenter(c.pcShort(c.playerName,128),77,wide?26:43);
        c.drawLevel(c.experience,43,wide?112:151);c.vip.bagBadge(c.vip.exp(),wide?41:43,wide?34:56);
        for(int i=0;i<9;i++){
            int id=i<7?31+i:i==7?42:41;
            if(!valid(id))continue;
            int[] b=box(id);Image raw=null;
            if(reservedSlot(id)&&id>=31&&id<=35&&!(moving!=null&&pendingKind==9&&!pendingRemove&&c.jewels.state().gear[id-31]==pendingItem))raw=c.jewels.equippedIcon(id-31);
            if(reservedSlot(id)&&id==36){int pet=c.pets.state().active;if(pet>=0){if(this.pet.icons[pet]==null)this.pet.icons[pet]=c.combatRoomArt("pcpet-icon-"+pet);raw=this.pet.icons[pet];}}
            if(reservedSlot(id)&&id==42){int item=c.pets.state().auxiliary;if(item>=0)raw=c.loadout.icon(item);}
            if(!reservedSlot(id)){
                if(id==41){if(c.vip.wing()>=0)raw=c.vip.wingIcon(c.vip.wing());}
                else{int kind=id==42?7:WORN[id-31];if((c.wornMask&(1<<kind))!=0&&!(moving!=null&&!pendingRemove&&pendingKind==kind))raw=itemIcon(kind,wornItem(kind));}
            }
            Image bg=pcArt(2,slot);if(bg!=null){if(originalWornSources[i]!=bg||originalWorn[i]==null){originalWornSources[i]=bg;originalWorn[i]=NativeUi.fit(bg,b[2]*c.s,b[3]*c.s,2*c.s);}c.img(originalWorn[i],b[0],b[1]);}
            if(raw!=null){int side=Math.min(b[2],b[3])-2;int size=side*c.s;Image show=raw;if(raw.getWidth()>size||raw.getHeight()>size){if(slotIconSources[i]!=raw||slotIcons[i]==null||slotIcons[i].getWidth()!=size){slotIconSources[i]=raw;slotIcons[i]=NativeUi.fit(raw,size,size,0);}show=slotIcons[i];}c.img(show,b[0]+(b[2]-show.getWidth()/c.s)/2,b[1]+(b[3]-show.getHeight()/c.s)/2);}
            else drawSlotLabel(slotLabel(id),b);
        }
        if(wide)drawStats360();else drawStats();
    }

    void drawCharacter360(){
        String key="widebag-v22:"+c.gender+":"+c.wornMask+":"+c.skin+":"+c.customLook+":"+c.hiddenAccessories;
        for(int k=0;k<6;k++)key+=":"+c.look[k];
        if(!key.equals(previewKey)){previewKey=key;try{preview=c.equipmentPreview(c.gender,c.skin,c.customLook,c.look,c.wornMask,64,80);}catch(Exception ignored){preview=null;}}
        // The original portrait ratio (80:100) is preserved. Wings and rings
        // are clipped to the center column, never over equipped slots or stats.
        c.clip(32,34,92,90);
        c.vip.back(c.vip.exp(),c.vip.wing(),76,114,0,false);
        c.img(preview,44,38);
        c.clip(0,0,320,180);
        drawStats360();
        for(int i=0;i<9;i++){
            int id=i<7?31+i:i==7?42:41;int[] b=box360(id);int x=b[0],y=b[1];c.img(pcArt(2,wideSlot),x,y);c.clip(x+1,y+1,22,22);
            if(id==41){if(c.vip.wing()>=0)c.img(c.vip.wingIcon(c.vip.wing()),x+1,y+1);else small360("Cánh",x+12,y+8,22);}
            else{int kind=id==42?7:WORN[id-31];if((c.wornMask&(1<<kind))!=0&&!(moving!=null&&!pendingRemove&&pendingKind==kind))c.img(itemIcon(kind,wornItem(kind)),x+1,y+1);else small360(kind==0?"Vũ khí":kind==1?"Set":kind==2?"Áo":kind==3?"Nón":kind==4?"Tóc":kind==5?"Mắt":kind==6?"Kính":"Mặt",x+12,y+8,22);}
            c.clip(0,0,320,180);
        }
    }

    // PC-style stat table, assembled from existing game artwork. The two
    // meter sprites are tinted copies of settingspc-fill, not flat rectangles.
    void loadStats360(){
        if(wideStatPaper==null){
            Image art=c.combatRoomArt("settingspc-paper");
            if(art!=null)wideStatPaper=NativeUi.fit(art,132*c.s,35*c.s,3*c.s);
        }
        if(wideStatField==null&&input!=null)wideStatField=NativeUi.fit(input,44*c.s,10*c.s,2*c.s);
        if(wideHpMeter==null){
            Image art=c.combatRoomArt("bag360-hp-meter");
            if(art!=null)wideHpMeter=NativeUi.fit(art,44*c.s,10*c.s,3*c.s);
        }
        if(wideMpMeter==null){
            Image art=c.combatRoomArt("bag360-mp-meter");
            if(art!=null)wideMpMeter=NativeUi.fit(art,44*c.s,10*c.s,3*c.s);
        }
    }
    void statValue360(String label,int value,int y,int offset){
        small360(label,offset+22,y+1,22);
        c.img(drawingOwnStats?pcArt(6,wideStatField):wideStatField,offset+33,y);
        small360(String.valueOf(value),offset+55,y+1,40);
    }
    void statMeter360(String label,int value,int y,Image art,int offset){
        small360(label,offset+88,y+1,20);
        c.img(art==null?wideStatField:art,offset+98,y);
        small360(String.valueOf(value),offset+120,y+1,40);
    }
    // Both the bag and the friend profile use the same native-size stat renderer.
    private boolean drawingOwnStats;
    void drawSharedStats360(int offset,int exp,int xp,int[] gear,int hp,int energy){
        loadStats360();
        String progress=VipRules.need(xp)==0?"MAX":VipRules.within(xp)+"/"+VipRules.need(xp);
        if(!drawingOwnStats||!pcActive())c.img(wideStatPaper,offset+11,139);
        statValue360("Công",Progression.growth(exp,0)+gear[0],140,offset);
        statValue360("Thủ",Progression.growth(exp,1)+gear[1],151,offset);
        statValue360("May",Progression.growth(exp,2)+gear[2],162,offset);
        c.vip.badge(xp,offset+78,139);
        c.img(drawingOwnStats?pcArt(6,wideStatField):wideStatField,offset+98,140);
        small360(progress,offset+120,141,40);
        statMeter360("HP",hp,152,drawingOwnStats?pcArt(7,wideHpMeter):wideHpMeter,offset);
        statMeter360("MP",energy,163,drawingOwnStats?pcArt(8,wideMpMeter):wideMpMeter,offset);
    }
    void drawStats360(){
        int[] gear=ForgeRules.gear(c.wornMask,c.equipped,c.economy.bonuses(),c.gender,c.look[0],c.look[1],c.look[4]);gear[0]+=c.jewels.bonus(0);gear[1]+=c.jewels.bonus(1);gear[2]+=c.jewels.bonus(3);
        int hp=Progression.maxHp(c.experience,Progression.growth(c.experience,1)+gear[1],c.vip.hp());if(c.jewels.bonus(4)>0)hp=(int)Math.min(30000,(long)hp*(100+c.jewels.bonus(4))/100);
        int energy=Progression.energy(c.experience)+c.jewels.bonus(2)/30;
        drawingOwnStats=true;
        try{drawSharedStats360(0,c.experience,c.vip.exp(),gear,hp,energy);}finally{drawingOwnStats=false;}
    }

    // E6/E72 and other legacy Java profiles share the original 320x240 logical canvas.
    // Keep their original frame/grid and use the same artwork as the 640x360 stat table.
    void loadLegacyStats(){
        // Extend the actual leather layer from the original bag frame, not the white panel.
        if(legacyStatLeather==null&&frame!=null){
            int bottom=Math.min(214,frame.getHeight()/c.s-3);
            int split=Math.min(185,bottom-12);
            legacyStatLeather=bagSlice(8,split,133,bottom-split,133,47);
        }
        if(legacyStatPaper==null){
            Image art=c.combatRoomArt("settingspc-paper");
            if(art!=null)legacyStatPaper=NativeUi.fit(art,126*c.s,41*c.s,3*c.s);
        }
        if(legacyStatField==null&&input!=null)legacyStatField=NativeUi.fit(input,42*c.s,11*c.s,2*c.s);
        if(legacyHpMeter==null){Image art=c.combatRoomArt("bag360-hp-meter");if(art!=null)legacyHpMeter=NativeUi.fit(art,42*c.s,11*c.s,3*c.s);}
        if(legacyMpMeter==null){Image art=c.combatRoomArt("bag360-mp-meter");if(art!=null)legacyMpMeter=NativeUi.fit(art,42*c.s,11*c.s,3*c.s);}
    }
    void legacyStatCell(String label,String value,int y,boolean right,Image art){
        int x=right?97:35;
        c.pcText(label,right?79:14,y+1);
        c.img(art==null?pcArt(6,legacyStatField):art,x,y);
        if(c.pcWidth(value)<=40)c.pcCenter(value,x+21,y+1);else small360(value,x+21,y+2,40);
    }
    void drawStats(){
        loadLegacyStats();
        int xp=c.vip.exp();
        int[] gear=ForgeRules.gear(c.wornMask,c.equipped,c.economy.bonuses(),c.gender,c.look[0],c.look[1],c.look[4]);gear[0]+=c.jewels.bonus(0);gear[1]+=c.jewels.bonus(1);gear[2]+=c.jewels.bonus(3);
        int hp=Progression.maxHp(c.experience,Progression.growth(c.experience,1)+gear[1],c.vip.hp());if(c.jewels.bonus(4)>0)hp=(int)Math.min(30000,(long)hp*(100+c.jewels.bonus(4))/100);
        int energy=Progression.energy(c.experience)+c.jewels.bonus(2)/30;
        String progress=VipRules.need(xp)==0?"MAX":VipRules.within(xp)+"/"+VipRules.need(xp);
        if(!pcActive()){c.img(legacyStatLeather,11,177);
        c.img(legacyStatPaper,15,180);}
        legacyStatCell("AT",String.valueOf(Progression.growth(c.experience,0)+gear[0]),182,false,null);
        legacyStatCell("DEF",String.valueOf(Progression.growth(c.experience,1)+gear[1]),194,false,null);
        legacyStatCell("LUK",String.valueOf(Progression.growth(c.experience,2)+gear[2]),206,false,null);
        c.vip.badge(xp,77,181);
        c.img(pcArt(6,legacyStatField),97,181);
        if(c.pcWidth(progress)<=40)c.pcCenter(progress,118,182);else small360(progress,118,183,40);
        legacyStatCell("HP",String.valueOf(hp),194,true,pcArt(7,legacyHpMeter));
        legacyStatCell("MP",String.valueOf(energy),206,true,pcArt(8,legacyMpMeter));
    }


    // Tab order is PC-style: equipment, props, fashion. Stored fashion index stays 1.
    int[] tabBox(int t){
        boolean wide=wideBag();int order=t==0?0:t==2?1:2;
        int[] first=box(0),last=box(PAGE-1);
        int height=last[1]+last[3]-first[1],start=height*order/3,end=height*(order+1)/3;
        // Put the whole tab rail outside the grid, beside its right-hand frame.
        // Inactive tabs slide left underneath this same panel seam.
        return new int[]{last[0]+last[2]+6,first[1]+start,wide?22:26,end-start-(order<2?1:0)};
    }
    String pageText(){return "(space) "+(page+1)+"/"+(lastPage()+1);}
    int pageLabelY(){int[] b=box(PAGE-1);return b[1]+b[3]+(wideBag()?6:7);}
    static boolean contains(int[] b,int x,int y){return x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3];}
    void drawClose(){
        int[] b=box(38);
        if(close!=null&&(fittedClose==null||fittedClose.getWidth()!=b[2]*c.s||fittedClose.getHeight()!=b[3]*c.s))
            fittedClose=NativeUi.fit(close,b[2]*c.s,b[3]*c.s,2*c.s);
        c.img(fittedClose,b[0],b[1]);
    }
    void drawPageHeader(boolean wide){
        int[] p=box(27),n=box(28);
        Image prev=pcArt(4,wide?widePrev:pagePrevious),next=pcArt(5,wide?wideNext:pageNext);
        if(prev!=null&&(previousHeader==null||previousHeader.getWidth()!=p[2]*c.s||previousHeader.getHeight()!=p[3]*c.s))
            previousHeader=NativeUi.fit(prev,p[2]*c.s,p[3]*c.s,2*c.s);
        if(next!=null&&(nextHeader==null||nextHeader.getWidth()!=n[2]*c.s||nextHeader.getHeight()!=n[3]*c.s))
            nextHeader=NativeUi.fit(next,n[2]*c.s,n[3]*c.s,2*c.s);
        c.img(previousHeader,p[0],p[1]);c.img(nextHeader,n[0],n[1]);
        String label=heldSource>=0?(c.presentation.showKeyHints?"OK: đặt / 0: mặc":"Chọn ô để đặt"):
            focus<PAGE&&page*PAGE+focus<count&&kinds[page*PAGE+focus]!=-1?entryName(page*PAGE+focus):tabName(tab);
        int[] b=box(30);int center=b[0]+b[2]/2;
        if(wide)small360(label,center,27,b[2]-4);
        else c.pcCenter(c.pcShort(label,b[2]-4),center,48);
    }
    void drawBalances(boolean wide){
        drawBalancesAt(wide?7:16);
    }
    void drawBalancesAt(int y){
        int size=12*c.s;
        if(coinHeader==null||coinHeader.getWidth()!=size){
            Image raw=c.combatRoomArt("wallet-coin");
            if(raw!=null)coinHeader=NativeUi.fit(raw,size,size,0);
        }
        if(moneyHeader==null||moneyHeader.getWidth()!=size){
            Image raw=c.combatRoomArt("wallet-money");
            if(raw!=null)moneyHeader=NativeUi.fit(raw,size,size,0);
        }
        c.img(coinHeader,116,y);c.img(moneyHeader,201,y);
        drawBalanceValue(c.coins,130,y,67);
        drawBalanceValue(c.shoppingMoney,215,y,67);
    }
    void drawBalanceValue(int value,int x,int y,int width){
        String text=String.valueOf(value);
        if(c.pcWidth(text)<=width-5)c.pcText(text,x,y+1);
        else {
            int w=0;for(int i=0;i<text.length();i++)w+=Math.max(1,(c.army.advance(text.charAt(i),ArmyFont.SMALL)*3+2)/4);
            small360(text,x+Math.min(width-2,w)/2,y+2,width);
        }
    }
    int[] infoTabBox(){return new int[]{12,wideBag()?5:13,61,wideBag()?18:22};}
    boolean infoTabHit(int x,int y){return false;}
    int[] tabDisplayBox(int t,int active){
        int[] b=tabBox(t);
        // One shared expansion for all selected tabs, including fashion.
        // Keep the centre fixed and remain inside the outer bag frame.
        if(t==active){b[0]-=2;b[1]--;b[2]+=4;b[3]+=2;}
        return b;
    }
    int tabHit(int x,int y){
        // The selected tab is painted last and owns its enlarged hit area.
        if(contains(tabDisplayBox(tab,tab),x,y))return tab;
        for(int t=0;t<3;t++)if(t!=tab){int[] b=tabBox(t);b[2]-=4;if(contains(b,x,y))return t;}
        return -1;
    }
    private Image[] sharpTabs=new Image[6];
    void drawUnifiedTabs(int active){
        boolean wide=wideBag();if(unifiedWide!=wide){unifiedWide=wide;for(int i=0;i<6;i++)sharpTabs[i]=null;}
        HeaderArt.panel(c,HeaderArt.PANEL_BAG,14,wide?16:24);
        drawBalances(wide);
        for(int order=0;order<3;order++){
            int t=order==2?active:order>=active?order+1:order;
            int[] b=tabDisplayBox(t,active);int id=t==2?44:25+t;
            // Artwork follows stored indices, NOT the visual order:
            // equipment 0/1, fashion 2/3, props 4/5 (normal/selected).
            // tabBox alone places them as equipment -> props -> fashion.
            int k=t*2+(t==active?1:0);
            if(sharpTabs[k]==null||sharpTabs[k].getWidth()!=b[2]*c.s||sharpTabs[k].getHeight()!=b[3]*c.s){
                Image raw=c.combatRoomArt("bag3-tab-"+k+(wide?"-wide":""));
                if(t==1&&t==active){
                    // Original SWF symbol 185, including the source selected paper,
                    // shirt and Vietnamese label. No generated colour replacement.
                    Image original=c.combatRoomArt("bag3-fashion-selected-original");
                    if(original!=null){
                        int width=original.getWidth(),height=original.getHeight();
                        int tabWidth=width*51/81;
                        raw=Image.createImage(original,width-tabWidth,0,tabWidth,height,0);
                    }
                }
                if(raw!=null)sharpTabs[k]=NativeUi.fit(raw,b[2]*c.s,b[3]*c.s,2*c.s);
            }
            if(t==active){
                // Selected tab projects to the right, next to the panel frame.
                c.img(sharpTabs[k],b[0],b[1]);
                if(!pet.opened&&focus==id)c.drawItemSelection(b[0],b[1],b[2],b[3],false);
            }else{
                // Recess the tab beneath the grid: its left edge is hidden by
                // the panel seam, without painting over the original gold border.
                c.clip(b[0],b[1],b[2]-4,b[3]);
                c.img(sharpTabs[k],b[0]-4,b[1]);
                c.all();
            }
        }
    }

    void loadPcSkinForPet(boolean wide){loadPcSkin(wide);}
    Image petFrame(boolean wide){if(pcActive())return pcArt(0,frame);if(wide){if(wideFrame==null)wideFrame=NativeUi.fit(frame,314*c.s,176*c.s,6*c.s);return wideFrame;}return frame;}
    void openPet(){heldSource=wingHeld=-1;info=false;touchId=-1;closeVisibility();petTab(2);pet.open();}
    void petTab(int value){tab=value;filter=page=selected=focus=0;heldSource=wingHeld=-1;info=false;list();}
    void showInfo() {
        if(reservedSlot(focus)&&focus==42){int id=AngelRules.index(c.pets.state().auxiliary);info=id>=0;infoKind=ANGEL_KIND;infoItem=id;return;}
        if(reservedSlot(focus)){info=false;if(focus>=31&&focus<=35){int instance=c.jewels.state().gear[focus-31];if(instance>=0){infoKind=9;infoItem=instance;info=true;}}else c.message(slotLabel(focus)+": chưa mở");return;}
        if (focus < PAGE && page * PAGE + focus < count && kinds[page * PAGE + focus] < -1) {
            infoKind = kinds[page * PAGE + focus];
            infoItem = items[page * PAGE + focus];
            info = true;
            return;
        }
        if (focus == 41) {
            if (c.vip.wing() >= 0) {
                infoKind = WING_KIND;
                infoItem = c.vip.wing();
                info = true;
            }
            return;
        }
        int kind = -1, item = 0;
        if (focus == 42) {
            if ((c.wornMask & 128) != 0) {
                infoKind = 7;
                infoItem = c.look[5];
                info = true;
            }
            return;
        }
        if (focus < PAGE && page * PAGE + focus < count && kinds[page * PAGE + focus] >= 0
                && !isWorn(page * PAGE + focus)) {
            int id = page * PAGE + focus;
            kind = kinds[id];
            item = items[id];
        } else if (focus >= 31 && focus <= 37) {
            kind = WORN[focus - 31];
            if ((c.wornMask & (1 << kind)) == 0)
                return;
            item = wornItem(kind);
        }
        if (kind >= 0) {
            infoKind = kind;
            infoItem = item;
            info = true;
        }
    }

    void drawInfo() {
        if(infoKind==PET_FRAGMENT_KIND){PetState p=c.pets.state();c.tooltip.goods("Mảnh "+PetPcCatalog.NAMES[infoItem],"Mảnh Pet","Có: "+p.fragments[infoItem]+"/10\n"+(p.owns(infoItem)?"Bấm lần 2 đổi 1 mảnh dư lấy 800 xu thường.":"Đủ 10 mảnh: bấm lần 2 để nhận Pet."),box(focus));return;}
        if(infoKind==9){JewelryState s=c.jewels.state();int catalog=c.mode==6?infoItem:s.catalog(infoItem);if(catalog>=0)c.tooltip.jewelry(catalog,c.mode==6?0:s.rank[infoItem],c.mode==6?c.shop.box(c.shop.focus):box(focus),c.mode==6?"Giá: "+JewelryCatalog.PRICE[catalog]+" tiền mua sắm":s.worn(infoItem)>=0?"Đang đeo":"Đã sở hữu");return;}
        if(infoKind==ANGEL_KIND){c.tooltip.goods(AngelRules.NAMES[infoItem],"Đạo cụ trận",AngelRules.description(infoItem)+"\nCó: "+c.angels.count(infoItem)+". Bấm lần 2 để gắn VK phụ. Vẫn chọn riêng ở phòng trận; mỗi ô dùng 1 lần.",box(focus));return;}
        if (infoKind == QUEST_GIFT_KIND) {
            c.tooltip.goods(c.quests.gifts.name(infoItem), "Quà nhiệm vụ", c.quests.gifts.description(infoItem),
                    box(focus));
            return;
        }
        if (infoKind == VIP_KIND) {
            c.tooltip
                    .goods(VipRules.cardName(infoItem), "Thẻ VIP",
                            infoItem == 12 ? "Dùng: đạt ngay VIP 9. Vật phẩm chỉ do quản trị cấp."
                                    : "Dùng: +" + ((infoItem + 1) * 100)
                                            + " EXP VIP. Khi MAX, 100 EXP đổi 100 xu mua sắm; EXP dư cũng đổi xu.",
                            box(focus));
            return;
        }
        if (infoKind == WING_KIND) {
            if (infoItem < 0)
                return;
            c.tooltip.goods(c.vip.wingName(infoItem), "Cánh",
                    infoItem == 5 ? "Cánh thưởng phó bản. Trang bị vĩnh viễn."
                            : "+" + VipRules.WING_HP[infoItem] + " HP khi đeo. Cần VIP " + VipRules.WING_VIP[infoItem]
                                    + " để mua. Vĩnh viễn.",
                    box(focus));
            return;
        }

        if (infoKind == GIFT_KIND) {
            String desc = infoItem == 0 ? "Thưởng: hòm Lv" + (c.gifts.value(0) + 1) + ", xu, đá Lv1 x50-100"
                    : GiftBoxRules.special(infoItem) ? GiftBoxRules.desc(infoItem) : DungeonGiftRules.bag(infoItem) ? c.gifts.dungeonDescription(DungeonGiftRules.tier(infoItem)) : "Quy đổi thành 1 thẻ VIP 1 (+100 EXP khi dùng).";
            c.tooltip.goods(c.gifts.name(infoItem), infoItem == 0 ? "Hòm Lv" + c.gifts.value(0) : "Quà", desc,
                    box(focus));
            return;
        }
        if (infoKind == STONE_KIND) {
            c.stoneShop.drawInfo(infoItem, box(focus));
            return;
        }
        c.tooltip.draw(infoKind, infoItem, c.mode == 6 ? c.shop.box(c.shop.focus) : box(focus));
    }

    boolean isWorn(int id) {
        int kind = kinds[id];
        if(kind==9)return c.jewels.state().worn(items[id])>=0;
        if (kind == WING_KIND)
            return c.vip.wing() == items[id];
        if (kind < 0)
            return false;
        return (c.wornMask & (1 << kind)) != 0 && items[id] == wornItem(kind);
    }

    int[] box(int id) {
        if(c.mode==8){int[] b=new PcBagLayout(wideBag()).slot(id,tab);if(b!=null)return b;}
        if(id==44)return tabBox(2);
        if(id==25||id==26)return tabBox(id-25);
        if(wideBag())return box360(id);
        if(id==43)return new int[]{70,155,40,16};
        if (id == 42)
            return new int[] { 113, c.mode == 8 ? 144 : 137, 25, 27 };
        if (id == 41)
            return c.mode == 8 ? new int[] { 43, 144, 25, 27 } : new int[] { 16, 168, 25, 27 };
        if (id < PAGE)
            return new int[] { 150 + id % 5 * 26, 64 + id / 5 * (c.mode==8?28:26), 25, c.mode==8?27:25 };
        if (id == 25 || id == 26)
            return new int[] { 292, id == 25 ? 45 : 91, 23, 45 };
        if (id == 27 || id == 28)
            return c.mode==8?new int[]{id==27?150:263,pageLabelY()-1,20,15}:new int[] { id == 27 ? 155 : 269, 203, 20, 15 };
        if (id == 30)
            return c.mode==8?new int[]{172,43,90,18}:new int[] { 153, 43, 135, 18 };
        if (id == 38)
            return c.mode==8?PcBagLayout.closeBox(false,false):new int[] { 289, 12, 21, 19 };
        int i = id - 31;
        int startY = c.mode == 8 ? 63 : 56;

        return new int[] { i < 4 ? 16 : 113,
                startY + (i < 4 ? i : i - 4) * 27, 25, 27 };
    }

    boolean valid(int id) {
        if(id==44)return c.mode==8;
        if(id==43)return c.mode==8;
        if(c.mode==8){if(id==37)return tab!=1;if(id==41)return tab==1;}
        if(id==39||id==40)return false;
        if (id == 42)
            return true;
        if (id == 29)
            return false;
        return id >= 0 && id <= 42;
    }

    void choose(int id) {
        focus = id;
        if(id==43||id==44){info=false;return;}
        if(reservedSlot(id)&&id==42){int item=AngelRules.index(c.pets.state().auxiliary);info=info&&infoKind==ANGEL_KIND&&infoItem==item;infoKind=ANGEL_KIND;infoItem=item;return;}
        if(reservedSlot(id)){
            int instance=id>=31&&id<=35?c.jewels.state().gear[id-31]:-1;
            boolean same=instance>=0&&info&&infoKind==9&&infoItem==instance;
            info=same;if(instance>=0){infoKind=9;infoItem=instance;}return;
        }
        if (id == 41) {
            infoKind = WING_KIND;
            infoItem = c.vip.wing();
            return;
        }
        if (id < PAGE && page * PAGE + id < count) {
            selected = page * PAGE + id;
            infoKind = kinds[selected];
            infoItem = items[selected];
        } else if (id >= 31 && id <= 37) {
            infoKind = WORN[id - 31];
            infoItem = wornItem(infoKind);
        }
    }

    int nearestBag(int[] anchor) {
        int best = -1, score = 999999;
        for (int i = 0; i < PAGE; i++)
            if (page * PAGE + i < count && kinds[page * PAGE + i] >= 0 && !isWorn(page * PAGE + i)) {
                int[] b = box(i);
                int cost = Math.abs(b[1] * 2 + b[3] - anchor[1] * 2 - anchor[3]) * 4 + Math.abs(b[0] - anchor[0]);
                if (cost < score) {
                    score = cost;
                    best = i;
                }
            }
        return best >= 0 ? best
                : Battle.clamp((anchor[1] + anchor[3] / 2 - (wideBag()?38:64)) / (wideBag()?24:c.mode==8?28:26), 0, 4) * 5 + (anchor[0] < 154 ? 0 : 4);
    }

    int nearestWorn(int[] a) {
        int best = 31, score = 999999;
        for (int id = 31; id <= 43; id++) {
            if(!valid(id))continue;
            int[] b = box(id);
            int cost = Math.abs(b[1] * 2 + b[3] - a[1] * 2 - a[3]) * 7 + Math.abs(b[0] - a[0]);
            if (cost < score) {
                best = id;
                score = cost;
            }
        }
        return best;
    }

    void move(int dir) {
        if(c.mode==8&&tabFocused()){
            if(dir==4||dir==8){
                int order=tab==0?0:tab==2?1:2;
                int next=Battle.clamp(order+(dir==4?-1:1),0,2);
                if(next!=order){switchTab(next==0?0:next==1?2:1);choose(tabFocus(tab));}
            }else if(dir==1)enterTab();
            return;
        }
        if (c.mode!=8 && !wideBag() && (dir == 1 && (focus == 25 || focus == 26) || dir == 2 && focus >= 31 && focus <= 37)) {
            choose(nearestBag(box(focus)));
            return;
        }
        if (focus < PAGE) {
            int row = focus / 5, col = focus % 5;
            if (dir == 2) {
                if (col < 4)
                    choose(focus + 1);
                else if(c.mode==8&&heldSource<0&&wingHeld<0){
                    info=false;choose(tabFocus(tab));
                }
                else if (page < lastPage()) {turnPage(1);choose(row * 5);}
                return;
            }
            if (dir == 1) {
                if (col > 0)
                    choose(focus - 1);
                else if(c.mode!=8&&page>0){turnPage(-1);choose(row*5+4);}
                else choose(nearestWorn(box(focus)));
                return;
            }
            if (dir == 4) {
                choose(row > 0 ? focus - 5 : c.mode==8?(col==0?27:col==4?28:30):30);
                return;
            }
            if (dir == 8) {
                choose(row < 4 ? focus + 5 : c.mode==8?focus:col < 2 ? 27 : 28);
                return;
            }
        }
        int[] f = box(focus);
        int x = f[0] * 2 + f[2], y = f[1] * 2 + f[3], best = focus, score = 999999;
        for (int id = 0; id <= 44; id++)
            if (valid(id) && id != focus) {
                int[] b = box(id);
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
        choose(best);
    }

    int tabFocus(int value){return value==0?25:value==2?44:26;}
    boolean tabFocused(){return focus==25||focus==26||focus==44;}
    void enterTab(){info=false;choose(0);}
    void nextInventoryPage(){
        info=false;
        page=(page+1)%(lastPage()+1);
        choose(0);
    }
    void switchTab(int value) {
        pet.release();
        heldSource = wingHeld = -1;
        info = false;
        tab = value;
        filter = page = selected = 0;
        focus = 0;
        list();
    }

    void turnPage(int delta) {
        page = Battle.clamp(page + delta, 0, lastPage());
        selected = page * PAGE;
    }

    static final int VIS_W=116,VIS_H=104;
    int visX(){return (320-VIS_W)/2;}
    int visY(){return (c.viewHeight()-VIS_H)/2;}
    int visibilitySelection(){return AppearanceVisibility.selection(c.wornMask,c.customLook,c.hiddenAccessories);}
    void drawVisibilityButton(){
        int[] b=box(43);
        if(visibilityButton==null||visibilityButton.getWidth()!=b[2]*c.s||visibilityButton.getHeight()!=b[3]*c.s){
            // Use the original popup button skin, not the blue ui752 button.
            Image art=c.combatRoomArt("popup751-button");
            if(art==null)art=c.combatRoomArt("ui752-button");
            if(art!=null)visibilityButton=NativeUi.goldButton(art,b[2]*c.s,b[3]*c.s,4*c.s);
        }
        c.img(visibilityButton,b[0],b[1]);
        c.pcCenter("Ẩn",b[0]+b[2]/2,b[1]+(b[3]-10)/2);
        if(focus==43&&!visibilityOpen)c.drawSelectionGlowPhase(b[0],b[1],b[2],b[3],0);
    }
    void openVisibility(){info=false;heldSource=wingHeld=-1;visibilityOpen=true;visibilityFocus=0;touchId=-1;}
    void closeVisibility(){visibilityOpen=false;visibilityFrame=null;touchId=-1;}
    void drawVisibilityPopup(){
        c.all();int x=visX(),y=visY();
        if(visibilityFrame==null)visibilityFrame=NativeUi.popupFrame(c.combatRoomArt("settings743-popup"),VIS_W,VIS_H,c.s);
        c.img(visibilityFrame,x,y);c.pcCenter("Ẩn trang bị",x+VIS_W/2,y+8);
        String[] names={"Ẩn mũ","Ẩn kính","Ẩn Set"};int flags=visibilitySelection();
        for(int i=0;i<3;i++){int row=y+27+i*17;c.ui.checkbox((flags&(1<<i))!=0,x+16,row+2,12);c.pcText(names[i],x+34,row+3);if(visibilityFocus==i)c.drawSelectionGlow(x+9,row,VIS_W-18,16);}
        if(visibilityCloseButton==null||visibilityCloseButton.getWidth()!=50*c.s){
            Image art=c.combatRoomArt("popup751-button");
            if(art==null)art=c.combatRoomArt("ui752-button");
            if(art!=null)visibilityCloseButton=NativeUi.goldButton(art,50*c.s,17*c.s,4*c.s);
        }
        c.img(visibilityCloseButton,x+33,y+81);
        c.pcCenter("Đóng",x+58,y+84);
        if(visibilityFocus==3)c.drawSelectionGlowPhase(x+33,y+81,50,17,0);
    }
    void toggleVisibility(int row){
        if(row==3){closeVisibility();return;}
        if(row<0||row>2)return;
        if(row==2&&(c.wornMask&2)==0){c.message("Chưa mặc Set");return;}
        int next=visibilitySelection()^(1<<row);
        if(c.onlineAccount()){
            if(c.net.inBattle||c.net.roomId>0&&c.net.phase>0){c.message("Không thay đồ khi đang trong trận");return;}
            if(c.net.pending.length()>0||c.net.busy){c.message("Đang đồng bộ, thử lại");return;}
            if(!c.net.visibilityCap){c.message("Cập nhật server để ẩn trang bị");return;}
            pendingKind=9;c.net.equipKind=9;c.net.equipItem=next;c.net.request("equip");
        }else{
            c.hiddenAccessories=AppearanceVisibility.accessories(next);c.customLook=AppearanceVisibility.custom(c.wornMask,next);
            c.loadLook();c.saveBag();previewKey="";
        }
    }
    void visibilityKey(int key,int dir,boolean ok){
        if(key==-7||key=='b'||key=='B'){closeVisibility();return;}
        if(dir==4)visibilityFocus=(visibilityFocus+3)%4;
        else if(dir==8)visibilityFocus=(visibilityFocus+1)%4;
        else if(ok||key==-6)toggleVisibility(visibilityFocus);
    }
    void visibilityPointer(int x,int y){
        int left=visX(),top=visY();
        if(x<left||x>=left+VIS_W||y<top||y>=top+VIS_H){closeVisibility();return;}
        if(y>=top+27&&y<top+78&&x>=left+9&&x<left+VIS_W-9){visibilityFocus=(y-top-27)/17;toggleVisibility(visibilityFocus);}
        else if(y>=top+81&&y<top+98&&x>=left+33&&x<left+83){closeVisibility();}
    }
    void change(int kind, int item, boolean remove) {
        if(kind==9){c.jewels.equipDirect(item,remove);return;}
        if (c.net.pending.length() > 0
                || c.net.busy && !c.net.operation.equals("sync") && !c.net.operation.equals("socialpulse")
                        && !c.net.operation.equals("presence") && !c.net.operation.equals("rooms"))
            return;
        if (c.onlineAccount() && (c.net.inBattle || c.net.roomId > 0 && c.net.phase > 0)) {
            c.message("Không thay đồ khi đang trong trận");
            return;
        }
        if (!remove && !c.inventory.owns(kind, item))
            return;
        pendingKind = kind;
        pendingItem = item;
        pendingRemove = remove;
        if (c.onlineAccount()) {
            if (!c.net.equipmentCap) {
                c.message("Cập nhật server 7.1.8");
                return;
            }
            c.net.equipKind = kind;
            c.net.equipItem = remove ? -1 : item;
            c.net.request("equip");
        } else {
            c.setEquipment(kind, item, remove);
            confirmMove();
        }
    }

    void cancelJewelryMove(){jewelInstance=jewelSlot=-1;jewelMoving=null;}
    void prepareJewelryMove(int instance,int target,boolean remove){
        cancelJewelryMove();if(c.mode!=8||pet.opened||c.jewels.view.opened)return;
        JewelryState state=c.jewels.state();int catalog=state.catalog(instance);if(catalog<0)return;
        int[] from=null;
        if(remove)from=box(31+target);
        else for(int i=page*PAGE;i<Math.min(count,(page+1)*PAGE);i++)if(kinds[i]==9&&items[i]==instance){from=box(i%PAGE);break;}
        if(from==null)return;
        jewelMoving=c.jewels.icon(catalog,state.rank[instance]);jewelInstance=instance;jewelSlot=target;jewelRemove=remove;jewelFromX=from[0]+1;jewelFromY=from[1]+1;
        jewelOnline=c.onlineAccount();jewelToken=c.net.token;
    }
    void finishJewelryMove(){
        if(jewelInstance<0)return;
        if(c.mode!=8||tab!=0||pet.opened||c.jewels.view.opened||jewelOnline!=c.onlineAccount()||!jewelToken.equals(c.net.token)){cancelJewelryMove();return;}
        JewelryState state=c.jewels.state();int instance=jewelInstance,slot=jewelSlot;boolean remove=jewelRemove;int[] to=null;int destFocus=31+slot;
        if(remove){
            if(state.worn(instance)>=0){cancelJewelryMove();return;}
            for(int i=0;i<count;i++)if(kinds[i]==9&&items[i]==instance){page=i/PAGE;destFocus=i%PAGE;to=box(destFocus);break;}
        }else if(state.gear[slot]==instance)to=box(destFocus);
        if(to==null){cancelJewelryMove();return;}
        sx=jewelFromX;sy=jewelFromY;tx=to[0]+1;ty=to[1]+1;moving=jewelMoving;pendingKind=9;pendingItem=instance;pendingRemove=remove;moveAt=System.currentTimeMillis();focus=destFocus;info=false;heldSource=-1;previewKey="";
        cancelJewelryMove();
    }

    void confirmMove() {
        if(pendingKind==8||pendingKind==9){previewKey="";moving=null;return;}
        if (c.mode != 8) {
            moving = null;
            return;
        }
        int slotId = pendingKind == 7 ? 42 : 37;
        for (int i = 0; i < 7; i++)
            if (WORN[i] == pendingKind)
                slotId = 31 + i;
        int[] wear = box(slotId);
        if (pendingRemove) {
            tab = pendingKind == 0 ? 0 : 1;
            filter = 0;
            list();
        }
        int id = -1;
        for (int i = 0; i < count; i++)
            if (kinds[i] == pendingKind && items[i] == pendingItem) {
                id = i;
                break;
            }
        if (id < 0){moving=null;return;}
        page = id / PAGE;
        selected = id;
        int[] bag = box(id % PAGE);
        sx = pendingRemove ? wear[0] : bag[0];
        sy = pendingRemove ? wear[1] : bag[1];
        tx = pendingRemove ? bag[0] : wear[0];
        ty = pendingRemove ? bag[1] : wear[1];
        moving = itemIcon(pendingKind, pendingItem);
        moveAt = System.currentTimeMillis();
        focus = pendingRemove ? id % PAGE : slotId;
    }

    void drawMove() {
        if (moving == null)
            return;
        int t = (int) (System.currentTimeMillis() - moveAt);
        if (t >= 320) {
            moving = null;
            return;
        }
        t = t * t * (960 - 2 * t) / (320 * 320);
        c.img(moving, sx + (tx - sx) * t / 320, sy + (ty - sy) * t / 320);
    }

    void equip() {
        int id = page * PAGE + focus;
        if (focus < PAGE && id < count && kinds[id] >= 0 && !isWorn(id)) {
            selected = id;
            change(kinds[id], items[id], false);
        }
    }

    void activate() {
        if(focus<PAGE&&page*PAGE+focus<count&&kinds[page*PAGE+focus]==PET_FRAGMENT_KIND){int species=items[page*PAGE+focus];if(!info||infoKind!=PET_FRAGMENT_KIND||infoItem!=species){showInfo();return;}info=false;PetState state=c.pets.state();if(state.owns(species)){int max=Math.min(state.fragments[species],(999999-c.coins)/800);if(max<1){c.message("Ví xu đã đầy");return;}c.quests.gifts.quantityPicker.exchange(species,max);}else{pet.choice=species;pet.ask("adopt",0,1,0);}return;}
        if(focus<PAGE&&page*PAGE+focus<count&&kinds[page*PAGE+focus]==9){if(!info){showInfo();return;}heldSource=-1;info=false;change(9,items[page*PAGE+focus],false);return;}
        if(c.mode==8&&tabFocused()){enterTab();return;}
        if(focus==44){switchTab(2);return;}
        if(reservedSlot(focus)&&focus==42){if(c.pets.state().auxiliary<0)return;if(!info){showInfo();return;}info=false;c.pets.submit("aux",0,255,1);return;}
        if(reservedSlot(focus)&&focus==36){openPet();return;}
        if(reservedSlot(focus)){if(focus>=31&&focus<=35){int instance=c.jewels.state().gear[focus-31];if(instance<0)return;if(!info){showInfo();return;}info=false;change(9,instance,true);}else c.message(slotLabel(focus)+": chưa mở");return;}
        if(focus==43){openVisibility();return;}
        if (focus == 42) {
            if ((c.wornMask & 128) != 0)
                change(7, c.look[5], true);
            return;
        }
        if (focus == 41) {
            if (c.vip.wing() >= 0)
                c.vip.submit("vipequip", -1);
            return;
        }
        if (focus < PAGE && page * PAGE + focus < count) {
            int id = page * PAGE + focus;
            if (kinds[id] == VIP_KIND) {
                c.vip.submit("vipuse", items[id]);
                return;
            }
            if (kinds[id] == WING_KIND) {
                if (wingHeld != id) {
                    wingHeld = id;
                    selected = id;
                    c.message("OK: mặc/tháo cánh • Mềm trái: thông tin");
                    return;
                }
                wingHeld = -1;
                c.vip.submit("vipequip", c.vip.wing() == items[id] ? -1 : items[id]);
                return;
            }
        }

        if(focus<PAGE&&page*PAGE+focus<count&&kinds[page*PAGE+focus]==ANGEL_KIND){heldSource=-1;int item=items[page*PAGE+focus];if(info&&infoKind==ANGEL_KIND&&infoItem==item){info=false;c.pets.submit("aux",0,AngelRules.IDS[item],1);}else{infoKind=ANGEL_KIND;infoItem=item;info=true;}return;}
        if (focus < PAGE && page * PAGE + focus < count && kinds[page * PAGE + focus] == QUEST_GIFT_KIND) {
            heldSource = -1;
            info = false;
            c.quests.gifts.use(items[page * PAGE + focus]);
            return;
        }
        if (focus < PAGE && page * PAGE + focus < count && kinds[page * PAGE + focus] == GIFT_KIND) {
            heldSource = -1;
            info = false;
            int type = items[page * PAGE + focus];
            if (GiftBoxRules.special(type) || DungeonGiftRules.bag(type) || type > 0 && c.gifts.value(type) > 1)
                c.quests.gifts.useLegacy(type);
            else
                c.gifts.use(type);
            return;
        }
        if (focus < PAGE && page * PAGE + focus < count && kinds[page * PAGE + focus] == STONE_KIND) {
            int m = items[page * PAGE + focus];
            if (m < 5 && c.onlineAccount()) {
                c.stoneShop.convert(m);
                return;
            }
            heldSource = -1;
            infoKind = STONE_KIND;
            infoItem = m;
            info = !info;
            return;
        }

        if (heldSource >= 0 && focus < PAGE && tab!=2) {
            int target = page * PAGE + focus;
            if(target<count&&kinds[target]==9){c.message("Hãy chọn ô trống để đặt đồ");return;}
            if (target == heldSource) {
                selected = heldSource;
                heldSource = -1;
                info = false;
                equip();
            } else if (c.bagLayout.move(tab, heldSource, target)) {
                heldSource = -1;
                info = false;
                list();
            } else
                c.message("Hãy chọn ô trống để đặt đồ");
            return;
        }
        if ((focus < PAGE || focus >= 31 && focus <= 37) && !info) {
            showInfo();
            if (info && focus < PAGE && tab!=2 && kinds[page*PAGE+focus]>=0&&kinds[page*PAGE+focus]<8)
                heldSource = page * PAGE + focus;
            return;
        }
        info = false;
        if (focus < PAGE)
            equip();
        else if (focus == 25 || focus == 26)
            switchTab(focus - 25);
        else if (focus == 27 || focus == 28)
            turnPage(focus == 27 ? -1 : 1);
        else if (focus == 30) {
            if(tab!=1)return;
            filter = filter == 0 ? 1 : filter == 7 ? 0 : filter + 1;
            page = selected = 0;
            list();
        } else if (focus == 38)
            leave();
        else if (focus >= 31 && focus <= 37) {
            int kind = WORN[focus - 31];
            if ((c.wornMask & (1 << kind)) != 0)
                change(kind, wornItem(kind), true);
        }
    }

    // Internal compatibility for existing tests and legacy callers; no bag UI route.
    void changeGender(int sex) {
        heldSource = -1;
        info = false;
        if (sex == c.gender)
            return;
        if (c.onlineAccount()) {
            if (c.net.inBattle || c.net.phase > 0 && c.net.roomId > 0) {
                c.message("Không đổi nhân vật trong trận");
                return;
            }
            if (!c.net.characterCap) {
                c.message("Cập nhật server 7.2.0");
                return;
            }
            if (c.net.busy || c.net.pending.length() > 0)
                return;
            c.net.genderDraft = sex;
            c.net.request("gender");
        } else {
            if(!OfflineOutfits.change(c,sex))return;
            c.loadLook();
            c.saveProfile();
            c.saveBag();
            c.inventory.save();
            previewKey = "";
            iconSex = -1;
            list();
        }
    }

    void leave() {
        heldSource = -1;
        closeVisibility();
        c.mode = c.bagReturnMode;
        release();
    }

    void release() {
        cancelJewelryMove();
        pet.release();c.jewels.view.opened=false;
        closeVisibility();
        releaseWide();
        pcSkin=null;pcAttempted=false;bagTabsLoaded=false;
        visibilityButton=null;
        propsOn = propsOff = null;
        frame = cell = slot = equipOn = equipOff = fashionOn = fashionOff = pagePrevious = pageNext = input = close = preview = moving = null;
        previewKey = "";
        info = false;
        for (int i = 0; i < icons.length; i++)
            icons[i] = null;
    }

    void key(int key, int dir, boolean ok) {
        if(c.jewels.view.opened){c.jewels.view.key(key,dir,ok);return;}
        if(key=='j'||key=='J'){c.jewels.openSlot(-1);return;}
        if(pet.opened){pet.key(key,dir,ok);return;}
        if(visibilityOpen){visibilityKey(key,dir,ok);return;}
        if(key==32){if(tabFocused()){switchTab(tab==0?2:tab==2?1:0);choose(tabFocus(tab));}else nextInventoryPage();return;}
        if(tabFocused()&&ok){enterTab();return;}
        if ((key == 'w' || key == 'W') && c.onlineAccount() && c.economy.wings > 0) {
            c.vip.submit("vipequip", c.vip.wing() == 5 ? -1 : 5);
            return;
        }
        if (key == 'l' || key == 'L' || key == 'p' || key == 'P') {
            switchTab(key == 'p' || key == 'P' ? 0 : 1);
            return;
        }
        if (heldSource >= 0 && (key == -7 || key == 'r' || key == 'R')) {
            heldSource = -1;
            info = false;
            return;
        }
        if (tab!=2 && heldSource >= 0 && key == '0') {
            int source = heldSource;
            page = source / PAGE;
            choose(source % PAGE);
            activate();
            return;
        }
        if (key == -6) {
            if(focus==43){openVisibility();return;}
            if(focus==44){switchTab(2);return;}
            if (info)
                info = false;
            else
                showInfo();
            return;
        }
        if (info) {
            if (dir != 0) {
                info = false;
                move(dir);
            } else if (ok) {
                activate();
            } else if (key == -6 || key == -7)
                info = false;
            return;
        }
        if (key == -7 || key == 'b' || key == 'B') {
            leave();
            return;
        }
        if (key == '#') {
            switchTab(tab==0?2:tab==2?1:0);
            return;
        }
        if (dir != 0)
            move(dir);
        else if (ok)
            activate();
    }

    int touchId=-1,touchPage,touchTab,touchX,touchY;long touchAt;boolean touchMoved,touchHeld;int touchNowX,touchNowY;
    int touchHit(int x,int y){for(int id=44;id>=0;id--)if(valid(id)){int[] b=box(id);if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3])return id;}return -1;}
    boolean touchPress(int x,int y){if(c.jewels.view.opened){c.jewels.view.pointer(x,y);return true;}if(pet.opened){pet.pointer(x,y);return true;}if(!visibilityOpen){int t=tabHit(x,y);if(t>=0){switchTab(t);return true;}}if(visibilityOpen){visibilityPointer(x,y);return true;}int id=touchHit(x,y);touchId=-1;if(id==38){leave();return true;}if(id==27||id==28){info=false;choose(id);activate();return true;}if(id<0||id>=PAGE&&id!=31&&id!=32&&id!=33&&id!=34&&id!=35&&id!=36&&id!=37&&id!=41&&id!=42&&id!=43)return false;touchId=id;touchPage=page;touchTab=tab;touchX=x;touchY=y;touchAt=System.currentTimeMillis();touchMoved=touchHeld=false;touchNowX=x;touchNowY=y;return true;}
    boolean touchDrag(int x,int y){if(touchId<0)return false;if(!touchMoved&&Math.abs(x-touchX)+Math.abs(y-touchY)>=5){touchHeld=System.currentTimeMillis()-touchAt>=450;touchMoved=true;if(touchHeld)info=false;}touchNowX=x;touchNowY=y;return true;}
    void drawTouchGhost(){if(touchId<0||touchId>=PAGE||!touchHeld||!touchMoved||page!=touchPage||tab!=touchTab)return;int at=page*PAGE+touchId;if(at>=count||kinds[at]<0)return;Image im=itemIcon(kinds[at],items[at]);c.img(im,Battle.clamp(touchNowX-12,0,296),Battle.clamp(touchNowY-12,0,(wideBag()?180:240)-24));}
    boolean touchRelease(int x,int y){if(touchId<0)return false;int id=touchId;touchId=-1;if(c.mode!=8||c.popup.opened||c.typing.active()||page!=touchPage||tab!=touchTab)return true;int target=touchHit(x,y);boolean longPress=touchHeld;
        if(touchMoved||target!=id){if(longPress&&id<PAGE&&target>=0&&target<PAGE&&id!=target&&page*PAGE+id<count&&kinds[page*PAGE+id]>=0&&kinds[page*PAGE+id]<8&&tab!=2&&filter==0&&(page*PAGE+target>=count||kinds[page*PAGE+target]==-1)&&c.bagLayout.move(tab,page*PAGE+id,page*PAGE+target)){info=false;heldSource=-1;list();choose(target);}else if(longPress&&id<PAGE&&target>=0&&target<PAGE&&id!=target)c.message("Chọn ô trống để chuyển trang bị");return true;}
        if(id==43){choose(43);info=false;heldSource=-1;openVisibility();return true;}
        if(id<PAGE&&(page*PAGE+id>=count||kinds[page*PAGE+id]==-1)){info=false;choose(id);return true;}boolean again=info&&focus==id;choose(id);heldSource=-1;
        if(again){if(id<PAGE&&page*PAGE+id<count&&kinds[page*PAGE+id]==WING_KIND)wingHeld=page*PAGE+id;activate();info=false;}else{info=false;showInfo();}return true;
    }
    void pointer(int x, int y) {
        if(c.jewels.view.opened){c.jewels.view.pointer(x,y);return;}
        if(pet.opened){pet.pointer(x,y);return;}if(!visibilityOpen){int t=tabHit(x,y);if(t>=0){switchTab(t);return;}}
        if(visibilityOpen){visibilityPointer(x,y);return;}
        int hit=touchHit(x,y);
        if(hit==38){leave();return;}
        if(hit==27||hit==28){info=false;choose(hit);activate();return;}
        if(hit==43){choose(43);info=false;openVisibility();return;}
        if(hit>=31&&hit<=35&&reservedSlot(hit)||hit>=0&&hit<PAGE&&page*PAGE+hit<count&&kinds[page*PAGE+hit]==9){
            boolean again=info&&focus==hit&&infoKind==9;choose(hit);heldSource=-1;
            if(again)activate();else{info=false;showInfo();}return;
        }
        if(wideBag()){
            if(info){info=false;return;}
            for(int id=42;id>=0;id--)if(valid(id)){int[] b=box(id);if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3]){boolean again=focus==id;choose(id);if(id>=PAGE||again||heldSource>=0)activate();return;}}
            return;
        }
        if (info) {
            info = false;
            return;
        }
        for (int id = 42; id >= 0; id--)
            if (valid(id)) {
                int[] b = box(id);
                if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
                    boolean again = focus == id;
                    choose(id);
                    if (id >= PAGE || again || heldSource >= 0)
                        activate();
                    return;
                }
            }
        if (y >= 232)
            leave();
    }
}
