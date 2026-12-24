import java.io.*;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.Sprite;

/**
 * Server-owned inventory and source-derived graphics. All image caches are
 * screen-local.
 */
final class VipSystem {
    final PhoneCanvas c;
    int experience, owned, equipped = -1;
    final int[] cards = new int[13];
    boolean loaded;
    long poll;
    int item, shopFocus;
    String requestKey = "", requestOp = "";
    int requestItem;
    final Image[][] staticRings = new Image[3][3], staticWings = new Image[6][3];
    final Image[][] rings = new Image[3][4], wings = new Image[6][3];
    // HF34: independent static HUD cache survives releaseLoadingArt().
    final Image[][] battleRings = new Image[3][2];
    // Separate low-memory equipment fallback; never controlled by weapon VFX.
    final Image[] battleFallbackWings = new Image[6];
    final Image[] badges = new Image[10], wingIcons = new Image[6], cardIcons = new Image[2];
    Image progress, fill;
    Image powWingImage;int powWingId=-1;
    int barFrom, barTo;
    long barAt;
    static final int[] SIZE = { 72, 44, 24, 144 };

    VipSystem(PhoneCanvas c) {
        this.c = c;
    }

    void resetAccount() {
        experience = owned = 0;
        equipped = -1;
        loaded = false;
        poll = 0;
        requestKey = requestOp = "";
        for (int i = 0; i < 13; i++)
            cards[i] = 0;
    }

    int exp() {
        return c.onlineAccount() ? experience : c.offlineVip.exp;
    }

    int wing() {
        return c.onlineAccount() ? equipped : c.offlineVip.wingEquipped;
    }

    int wingOwned(){return c.onlineAccount()?owned:c.offlineVip.wingOwned;}
    int hp() {
        return VipRules.hp(wing());
    }

    void release() {
        for(int i=0;i<roomRings.length;i++){roomRings[i]=roomLargeRings[i]=null;roomRingTried[0][i]=roomRingTried[1][i]=false;}for(int i=0;i<roomWings.length;i++){roomWings[i]=roomLargeWings[i]=null;roomWingTried[0][i]=roomWingTried[1][i]=false;}
        battleReady=false; battleBytes=0;
        clearPackedWings();
        clearBattleRings();
        for(int i=0;i<6;i++){battleWingIds[i]=-1; battleXp[i]=0;}
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                staticRings[i][j] = null;
        for (int i = 0; i < 6; i++)
            for (int j = 0; j < 3; j++)
                staticWings[i][j] = null;
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 4; j++)
                rings[i][j] = null;
        for (int i = 0; i < 6; i++)
            for (int j = 0; j < 3; j++)
                wings[i][j] = null;
        for (int i = 0; i < 10; i++)
            badges[i] = bagBadges[i] = null;
        for (int i = 0; i < 6; i++)
            wingIcons[i] = null;
        cardIcons[0] = cardIcons[1] = null;
        progress = fill = sparkle = null;
        powWingImage=null;powWingId=-1;
    }

    void releaseLoadingArt() {
        // Animated wide loading previews are temporary; keep equipped battle art.
        for(int i=0;i<roomRings.length;i++){roomRings[i]=roomLargeRings[i]=null;roomRingTried[0][i]=roomRingTried[1][i]=false;}
        for(int i=0;i<roomWings.length;i++){roomWings[i]=roomLargeWings[i]=null;roomWingTried[0][i]=roomWingTried[1][i]=false;}
        for(int i=0;i<staticRings.length;i++)for(int j=0;j<staticRings[i].length;j++)staticRings[i][j]=null;
        for(int i=0;i<staticWings.length;i++)for(int j=0;j<staticWings[i].length;j++)staticWings[i][j]=null;
    }

    // Encounter caches are immutable after loading, even as the player changes pose.
    boolean battleReady;
    int battleBytes;
    final int[] battleWingIds=new int[6],battleXp=new int[6];
    boolean battleScreen(){return c.mode==1||c.mode==2||c.mode==14;}
    boolean roomFor(int bytes){
        return battleBytes+bytes<=(c.s==1?6:20)*1024*1024
            && Runtime.getRuntime().freeMemory()>bytes+(c.s==1?1024:3072)*1024;
    }
    // V4: each pose retains all 19 frames. Shared per-wing/angle cache.
    final WingPackedArt[][] packedWings=new WingPackedArt[6][15];
    WingPackedArt.Work wingWork;
    void clearPackedWings(){
        for(int w=0;w<6;w++)for(int a=0;a<15;a++)packedWings[w][a]=null;
        wingWork=null;
    }
    int wingAvailable(boolean essential){
        long free=Runtime.getRuntime().freeMemory()-(c.s==1?(essential?128:512):(essential?1024:3072))*1024L;
        return (int)Math.max(0L,Math.min(free,(c.s==1?6:20)*1024L*1024L-battleBytes));
    }
    boolean loadPackedAngle(int w,int a,boolean essential){
        if(packedWings[w][a]!=null)return true;
        try{
            WingPackedArt art=WingPackedArt.load(w,a,wingAvailable(essential),wingWork==null&&c.s==1);
            if(art==null)return false;
            packedWings[w][a]=art;battleBytes+=art.bytes();return true;
        }catch(IOException bad){return false;}catch(IllegalArgumentException bad){return false;}catch(OutOfMemoryError low){return false;}
    }
    void promotePackedAngle(int w,int a){
        WingPackedArt art=packedWings[w][a];
        if(art==null||art.nativeAtlas!=null)return;
        int old=art.bytes(),nativeBytes=art.nativeBytes();
        // During creation both the temporary ARGB array and native image coexist.
        if(battleBytes+nativeBytes+WingPackedArt.OVERHEAD-old>(c.s==1?6:20)*1024*1024||
           Runtime.getRuntime().freeMemory()<=(c.s==1?nativeBytes+128*1024L:2L*nativeBytes+3072*1024L))return;
        try{
            if(c.s==1)art.promotePng(w,a);else art.promote(wingWork);
            battleBytes+=art.bytes()-old;
        }catch(IOException bad){ /* Keep lossless compact frames. */ }
        catch(OutOfMemoryError low){if(wingWork!=null)wingWork.invalidate();}
        catch(IllegalArgumentException unsupported){if(wingWork!=null)wingWork.invalidate();}
    }
    int equippedWingMask(){
        int mask=0;for(int i=0;i<6;i++)if(battleWingIds[i]>=0&&battleWingIds[i]<6)mask|=1<<battleWingIds[i];return mask;
    }
    int flatAngle(int w,int pose){return WingBalancedArt.select(w,WingAttachment.tilt(w,pose,1,0));}
    boolean missingFlatWings(int mask){
        for(int w=0;w<6;w++)if((mask&(1<<w))!=0)for(int pose=0;pose<22;pose++)
            if(packedWings[w][flatAngle(w,pose)]==null)return true;
        return false;
    }
    void retryPackedWingsAfterLoading(){
        if(c.lite||c.s!=1||!battleReady)return;
        int mask=equippedWingMask();
        if(mask==0)return;
        boolean retry=missingFlatWings(mask);
        // Also promote a compact required angle when releasing loading art frees RAM.
        if(!retry)for(int w=0;w<6;w++)if((mask&(1<<w))!=0)for(int pose=0;pose<22;pose++){
            WingPackedArt art=packedWings[w][flatAngle(w,pose)];
            if(art!=null&&art.nativeAtlas==null)retry=true;
        }
        if(!retry)return;
        // Loading portraits/background have now been released. Retry before first
        // battle paint; never read images in paint.
        System.gc();preparePackedWings(mask,true);
    }
    void preparePackedWings(int wingMask){preparePackedWings(wingMask,false);}
    void preparePackedWings(int wingMask,boolean retry){
        if(wingMask==0)return;
        int workBytes=WingPackedArt.workBytes(c.s);
        if(wingWork==null&&wingAvailable(true)>=workBytes){
            try{wingWork=new WingPackedArt.Work(c.s);battleBytes+=workBytes;}catch(OutOfMemoryError low){/* native-only E72 fallback */}
        }
        if(wingWork==null&&c.s!=1)return;
        int[] required=new int[6];
        // Ensure one visible animated angle per equipped wing before filling others.
        // Prefer the common crouch pose, then the configured throw pose.
        for(int pass=0;pass<24;pass++){
            int pose=pass==0?1:pass==1?18:pass-2;
            for(int w=0;w<6;w++)if((wingMask&(1<<w))!=0){
                int a=flatAngle(w,pose);
                if((required[w]&(1<<a))==0){required[w]|=1<<a;loadPackedAngle(w,a,true);}
            }
        }
        // No optional angles until every required pose is secured.
        if(!missingFlatWings(wingMask)){
            for(int pass=0;pass<24;pass++){
                int pose=pass==0?1:pass==1?18:pass-2;
                for(int w=0;w<6;w++)if((wingMask&(1<<w))!=0){
                    int a=flatAngle(w,pose);
                    if((required[w]&(1<<a))!=0){required[w]&=~(1<<a);promotePackedAngle(w,a);}
                }
            }
            if(!retry){
                for(int a=0;a<15;a++)for(int w=0;w<6;w++)if((wingMask&(1<<w))!=0&&a<WingBalancedArt.count(w))
                    loadPackedAngle(w,a,false);
                // On E72 leave optional terrain variants compact to save native memory.
                if(c.s!=1)for(int a=0;a<15;a++)for(int w=0;w<6;w++)if((wingMask&(1<<w))!=0&&a<WingBalancedArt.count(w))
                    promotePackedAngle(w,a);
            }
        }
        if(wingWork!=null)wingWork.invalidate();
    }
    WingPackedArt closestPackedAngle(int wing,int wanted){
        WingPackedArt best=null;int dist=361;
        for(int a=0;a<WingBalancedArt.count(wing);a++){
            WingPackedArt art=packedWings[wing][a];
            if(art==null||(art.nativeAtlas==null&&wingWork==null))continue;
            int d=WingOneArt.distance(WingBalancedArt.angle(wing,a),wanted);
            if(d<dist){best=art;dist=d;}
        }
        return best;
    }
    Image preloadSmall(String name,int bytes,boolean essential){
        if(!essential&&!roomFor(bytes))return null;
        try{Image image=c.combatRoomArt(name);if(image!=null)battleBytes+=bytes;return image;}
        catch(OutOfMemoryError low){return null;}
    }
    // Bpow uses a single tier-specific frame, prepared only during Loading.
    // No animated cut-in atlas, no image decoding in the draw path.
    void preparePowRings(int mask){
        int size=SIZE[3],pixelBytes=size*size*4*c.s*c.s;
        for(int k=0;k<3;k++)if((mask&(1<<k))!=0&&rings[k][3]==null)
            rings[k][3]=preloadSmall("vip-ring-hf18-"+k+"-1",pixelBytes,true);
    }
    void preparePowBack(int actor){
        int lv=VipRules.level(actorExp(actor));
        if(lv>0){int k=(lv-1)/3;if(rings[k][3]==null){try{rings[k][3]=c.combatRoomArt("vip-ring-hf18-"+k+"-1");}catch(OutOfMemoryError low){}}}
        int wing=actorWing(actor);
        if(wing<0||wing>=6)return;
        if(powWingImage!=null&&powWingId==wing)return;
        powWingImage=null;powWingId=-1;
        try{powWingImage=c.combatRoomArt("wing796-static-"+wing+"-112");if(powWingImage!=null)powWingId=wing;}catch(OutOfMemoryError low){}
    }
    void prepareBattle(){
        if(battleReady)return;
        int wingMask=0,ringMask=0;
        for(int i=0;i<6;i++){
            battleWingIds[i]=rawActorWing(i);battleXp[i]=rawActorExp(i);
            // Loading may precede the first battle snapshot: use authoritative lobby equipment.
            if(c.onlineBattle()){
                boolean player=i<c.net.count&&(c.net.roomKind==3?c.net.present[i]&&i%2==0:c.net.present[i]||c.net.bots[i]);
                battleWingIds[i]=player?c.net.actorWing[i]:-1;
                battleXp[i]=player?c.net.actorVip[i]:0;
            }
            if(battleWingIds[i]>=0&&battleWingIds[i]<6)wingMask|=1<<battleWingIds[i];
            int lv=VipRules.level(battleXp[i]);if(lv>0)ringMask|=1<<((lv-1)/3);
        }
        // HF34: six small static rings first (all tiers, both HUD sizes).
        // Do not let the optional animated wing caches starve these images.
        for(int k=0;k<3;k++)for(int context=1;context<=2;context++){
            int size=SIZE[context];
            if(battleRings[k][context-1]==null)
                battleRings[k][context-1]=preloadSmall("vip796-ring-static-"+k+"-"+size,size*size*4*c.s*c.s,true);
        }
        preparePowRings(ringMask);

        // Secure a visible equipment frame before optional animated/rotated atlases.
        for(int w=0;w<6;w++)if((wingMask&(1<<w))!=0&&battleFallbackWings[w]==null)
            battleFallbackWings[w]=preloadSmall("wing796-static-"+w+"-64",64*42*4*c.s*c.s,true);
        preparePackedWings(wingMask);
        for(int w=0;w<6;w++)if((wingMask&(1<<w))!=0)for(int context=1;context<=2;context++){
            int size=WING_SIZE[context];
            wings[w][context]=preloadSmall("wing796-show-"+w+"-"+size,20*size*WING_HEIGHT[context]*4*c.s*c.s,false);
        }
        // HF34: no animated HUD ring atlases in battle.
        battleReady=true;
    }

    void releaseLargeEffects() {
        for(int i=0;i<roomRings.length;i++){roomRings[i]=roomLargeRings[i]=null;roomRingTried[0][i]=roomRingTried[1][i]=false;}for(int i=0;i<roomWings.length;i++){roomWings[i]=roomLargeWings[i]=null;roomWingTried[0][i]=roomWingTried[1][i]=false;}
        powWingImage=null;powWingId=-1;
        if(battleReady&&battleScreen())return;
        for (int i = 0; i < 3; i++){
            rings[i][0] = rings[i][3] = null;
        }
        for (int i = 0; i < 6; i++)
            wings[i][0] = null;
    }

    Image cardIcon(int n) {
        int i = n == 12 ? 1 : 0;
        if (cardIcons[i] == null)
            cardIcons[i] = c.combatRoomArt("vip-card-" + i);
        return cardIcons[i];
    }

    Image wingIcon(int n) {
        if (wingIcons[n] == null)
            wingIcons[n] = c.combatRoomArt("vip-wing-icon-" + n);
        return wingIcons[n];
    }

    String wingName(int n) {
        return n == 5 ? "Cánh phó bản" : VipRules.WING_NAMES[n];
    }

    void read(DataInputStream in) throws IOException {
        int xp = in.readInt(), mask = in.readUnsignedByte(), wear = in.readByte();
        if (xp < 0 || xp > 21200 || mask > 31 || wear < -1 || wear > 5)
            throw new IOException("Sai trạng thái VIP");
        int[] next = new int[13];
        for (int i = 0; i < 13; i++) {
            next[i] = in.readInt();
            if (next[i] < 0 || next[i] > 999999)
                throw new IOException("Sai số thẻ VIP");
        }
        int money = in.readInt();
        barFrom = VipRules.level(xp) == VipRules.level(experience) && VipRules.need(experience) > 0
                ? 51 * VipRules.within(experience) / VipRules.need(experience)
                : 0;
        barTo = VipRules.need(xp) == 0 ? 51 : 51 * VipRules.within(xp) / VipRules.need(xp);
        barAt = System.currentTimeMillis();
        experience = xp;
        owned = mask;
        equipped = wear;
        for (int i = 0; i < 13; i++)
            cards[i] = next[i];
        c.shoppingMoney = money;
        loaded = true;
        poll = System.currentTimeMillis();
        c.bag.list();
    }

    int cardCount(int n){return c.onlineAccount()?cards[n]:c.offlineVip.cards[n];}
    void submit(String op, int selected) {
        if(!c.onlineAccount()&&op.equals("vipuse")){
            if(selected<0||selected>=13)return;
            int overflow=c.offlineVip.overflow(selected);
            if(c.shoppingMoney>999999-overflow){c.message("Ví xu mua sắm đầy; chưa trừ thẻ VIP");return;}
            if(c.offlineVip.use(selected)){c.shoppingMoney+=overflow;c.inventory.save();c.saveSettings();c.bag.list();c.message("Đã dùng thẻ VIP Offline");}else c.message("Không dùng được thẻ VIP Offline");return;
        }
        if(!c.onlineAccount()&&op.equals("vipequip")){OfflineVip v=c.offlineVip;if(selected< -1||selected>4||selected>=0&&(v.wingOwned&(1<<selected))==0){c.message("Chưa sở hữu cánh");return;}int old=v.wingEquipped;v.wingEquipped=selected;if(!c.inventory.saveChecked()){v.wingEquipped=old;c.message("Chưa lưu được cánh");return;}c.bag.previewKey="";c.bag.list();c.message(selected<0?"Đã tháo cánh":"Đã trang bị cánh");return;}
        if (!c.onlineAccount() || !c.net.vipCap) {
            c.message("Đăng nhập và cập nhật server VIP");
            return;
        }
        if (c.net.pending.startsWith("vip") || c.net.operation.equals("vipuse") || c.net.operation.equals("vipbuy")
                || c.net.operation.equals("vipequip"))
            return;
        if (!op.equals(requestOp) || selected != requestItem || requestKey.length() == 0) {
            requestKey = c.nextEconomyKey();
            requestOp = op;
            requestItem = selected;
        }
        item = selected;
        c.net.request(op);
    }

    void progress() {
        if (c.wideLayout != null) {
            c.wideLayout.direct = true;
            badge(exp(),116,VipRules.level(exp())>0?2:8);
            c.pcCenter(c.pcShort(VipRules.need(exp())==0?"MAX":VipRules.within(exp())+"/"+VipRules.need(exp()),24),127,17);
            c.wideLayout.direct = false;
            return;
        }
        badge(exp(), 88, 54);
        c.pcCenter(VipRules.need(exp()) == 0 ? "MAX" : VipRules.within(exp()) + "/" + VipRules.need(exp()), 98, 69);
    }

    final Image[] bagBadges=new Image[10];
    void bagBadge(int xp,int x,int y){
        int lv=VipRules.level(xp);
        if(lv<1||lv>9)return;
        if(bagBadges[lv]==null)bagBadges[lv]=NativeUi.fit(c.combatRoomArt("vip-icon-"+lv),24*c.s,17*c.s,0);
        c.img(bagBadges[lv],x,y);
    }
    void badge(int xp, int x, int y) {
        int lv = VipRules.level(xp);
        if (lv > 0 && lv <= 9) {
            if (badges[lv] == null)
                badges[lv] = NativeUi.fit(c.combatRoomArt("vip-icon-" + lv), 20 * c.s, 13 * c.s, 0);
            c.img(badges[lv], x, y);
        } else
            c.pcText("VIP", x, y);
    }

    void ring(int kind, int context, int frame, int x, int y) {
        int size = SIZE[context];

        if(context==3){
            // Bpow: fixed full-size frame, behind the cut-in actor.
            // Never load or rotate images while drawing the skill.
            Image image=rings[kind][3];
            if(image!=null)c.part(image,0,0,size,size,x-size/2,y-size,false);
            return;
        }
        if(battleScreen()&&(context==1||context==2)){
            Image image=battleRings[kind][context-1];
            c.img(image,x-size/2,y-size);
            return;
        }
        // Other screens retain their original animation.
        if(!battleScreen()&&context==0)for(int k=0;k<3;k++)if(k!=kind)rings[k][context]=null;
        if(rings[kind][context]==null&&!battleScreen())
            rings[kind][context]=c.combatRoomArt("vip-ring-"+kind+"-"+size);
        if(rings[kind][context]!=null)
            c.part(rings[kind][context],(frame%16)*size,0,size,size,x-size/2,y-size,false);
    }

    static final int[] WING_SIZE = { 112, 64, 32 }, WING_HEIGHT = { 72, 42, 22 };

    void back(int xp, int wing, int x, int feet, int context, boolean burst) {
        back(xp, wing, x, feet, context, burst, 0);
    }

    void back(int xp, int wing, int x, int feet, int context, boolean burst, int wingLift) {
        if (c.mode == 0 || c.mode == 5 || c.mode == 6 || c.mode == 8) {
            releaseBattleWings();
            if (context == 0)
                for (int w = 0; w < 6; w++)
                    if (w != wing)
                        wings[w][0] = null;
        }
        int lv = VipRules.level(xp);
        if (lv > 0)
            ring((lv - 1) / 3, context, (int) (System.currentTimeMillis() / 75 % 16), x, feet);
        if(context==3){
            if(wing>=0&&wing==powWingId&&powWingImage!=null)c.img(powWingImage,x-56,feet-84);
            return;
        }
        if (wing >= 0 && wing < 6 && context < 3) {
            int size = WING_SIZE[context], h = WING_HEIGHT[context];

            if (wings[wing][context] == null && !battleScreen())
                wings[wing][context] = c.combatRoomArt("wing796-show-" + wing + "-" + size);
            c.part(wings[wing][context], (int) (System.currentTimeMillis() / 65 % 20) * size, 0, size, h, x - size / 2,
                    feet - h * 3 / 4 - wingLift, false);
        }
    }

    private final Image[] roomRings=new Image[3],roomWings=new Image[6],roomLargeRings=new Image[3],roomLargeWings=new Image[6];
    private final boolean[][] roomRingTried=new boolean[2][3],roomWingTried=new boolean[2][6];
    private Image roomAtlas(String name,int frames,int w,int h){try{Image src=c.combatRoomArt(name);if(src==null||src.getWidth()<frames*c.s||src.getHeight()<c.s)return null;return NativeUi.fit(src,frames*w*c.s,h*c.s,0);}catch(OutOfMemoryError low){return null;}catch(IllegalArgumentException bad){return null;}}
    void roomBack(int xp,int wing,int x,int feet){roomBackSized(xp,wing,x,feet,false);}
    void roomBackLarge(int xp,int wing,int x,int feet){roomBackSized(xp,wing,x,feet,true);}
    void roomBackSized(int xp,int wing,int x,int feet,boolean large){
        int lv=VipRules.level(xp),rs=large?59:36,ws=large?90:50,wh=large?58:32;long now=System.currentTimeMillis();Image[] ra=large?roomLargeRings:roomRings,wa=large?roomLargeWings:roomWings;
        if(lv>0){int kind=(lv-1)/3;if(!roomRingTried[large?1:0][kind]){roomRingTried[large?1:0][kind]=true;ra[kind]=roomAtlas("vip-ring-"+kind+"-44",16,rs,rs);}
            c.part(ra[kind],(int)(now/75%16)*rs,0,rs,rs,x-rs/2,feet-rs,false);}
        if(wing>=0&&wing<6){if(!roomWingTried[large?1:0][wing]){roomWingTried[large?1:0][wing]=true;wa[wing]=roomAtlas("wing796-show-"+wing+"-64",20,ws,wh);}
            c.part(wa[wing],(int)(now/65%20)*ws,0,ws,wh,x-ws/2,feet-wh*3/4,false);}
    }
    void loadingBack360(int xp,int wing,int x,int feet,boolean large){
        roomBackSized(xp,wing,x,feet,large);
        int lv=VipRules.level(xp),context=large?0:1;
        if(lv>0){int k=(lv-1)/3;if((large?roomLargeRings:roomRings)[k]==null){
            int size=SIZE[context];if(staticRings[k][context]==null)try{staticRings[k][context]=c.combatRoomArt("vip796-ring-static-"+k+"-"+size);}catch(OutOfMemoryError low){}
            c.img(staticRings[k][context],x-size/2,feet-size);
        }}
        if(wing>=0&&wing<6&&(large?roomLargeWings:roomWings)[wing]==null){
            int size=WING_SIZE[context],h=WING_HEIGHT[context];if(staticWings[wing][context]==null)try{staticWings[wing][context]=c.combatRoomArt("wing796-static-"+wing+"-"+size);}catch(OutOfMemoryError low){}
            c.img(staticWings[wing][context],x-size/2,feet-h*3/4);
        }
    }

    void backStatic(int xp, int wing, int x, int feet, int context) {
        if(!battleScreen())releaseBattleWings();
        int lv = VipRules.level(xp);
        if (lv > 0) {
            int kind = (lv - 1) / 3, size = SIZE[context];
            if (staticRings[kind][context] == null)
                staticRings[kind][context] = c.combatRoomArt("vip796-ring-static-" + kind + "-" + size);
            c.img(staticRings[kind][context], x - size / 2, feet - size);
        }
        if (wing >= 0 && wing < 6) {
            int size = WING_SIZE[context], h = WING_HEIGHT[context];
            if (staticWings[wing][context] == null)
                staticWings[wing][context] = c.combatRoomArt("wing796-static-" + wing + "-" + size);
            c.img(staticWings[wing][context], x - size / 2, feet - h * 3 / 4);
        }
    }

    void clearBattleRings() {
        for(int w=0;w<6;w++)battleFallbackWings[w]=null;
        for(int k=0;k<3;k++)for(int i=0;i<2;i++)battleRings[k][i]=null;
    }

    void releaseBattleWings() {
        battleReady=false; battleBytes=0;
        clearPackedWings();
        clearBattleRings();
    }

    void battleWing(int actor, boolean outer) {
        int wing = actorWing(actor);
        if (wing < 0 || wing > 5) return;
        Battle.Unit u = c.game.units[actor];

        // Match the exact body draw branch in PhoneCanvas: shooting frames are
        // drawn upright, other frames share the terrain rotation about the feet.
        boolean shooting = c.attackPose(actor) || c.freezeHolding(actor);
        int slope = shooting ? 0 : u.slope;
        boolean compact = c.s == 1 && (c.onlineBattle() ? c.net.custom[actor] : actor == 0 && c.customLook);
        int pose = WingAttachment.pose(c.unitAnimation(actor), compact);
        int wanted=WingAttachment.tilt(wing,pose,u.face,slope);
        int selected=WingBalancedArt.select(wing,wanted);
        WingPackedArt art=packedWings[wing][selected];
        // If a slope variant cannot be loaded, keep the calibrated flat pose.
        if(art==null)art=packedWings[wing][WingBalancedArt.select(wing,WingAttachment.tilt(wing,pose,u.face,0))];
        // E72 must not vanish simply because one exact angle could not fit.
        // Keep full animation and the current pose anchor; approximate angle only as last resort.
        if(art==null||(art.nativeAtlas==null&&wingWork==null))art=closestPackedAngle(wing,wanted);
        if(art==null){
            // Keep wings visible even when a packed pose cannot fit in RAM.
            // Draw once behind the body, never on the front layer too.
            if(!outer){Image fallback=battleFallbackWings[wing];if(fallback!=null){int w=fallback.getWidth()/c.s,h=fallback.getHeight()/c.s;c.part(fallback,0,0,w,h,u.x-c.cameraX-w/2,u.y-c.cameraY-h*3/4,u.face<0);}}
            return;
        }
        int ax=WingAttachment.jointX(wing,pose,u.face,slope),ay=WingAttachment.jointY(wing,pose,u.face,slope);
        int scale=c.s;
        art.draw(c.g,c.frame/2%WingPackedArt.FRAMES,outer?1:0,u.face<0,
                 c.ox+(u.x-c.cameraX+ax)*scale,c.oy+(u.y-c.cameraY+ay)*scale,wingWork);
    }

    int trialWing = -2;
    boolean info;
    Image lock;

    void drawInfo() {
        c.tooltip
                .goods(wingName(shopFocus), "Cánh",
                        "+" + VipRules.WING_HP[shopFocus] + " HP khi trang bị. Cần VIP " + VipRules.WING_VIP[shopFocus]
                                + ". Giá " + VipRules.WING_PRICE[shopFocus] + " tiền. Vĩnh viễn.",
                        c.shop.box(shopFocus));
    }

    Image sparkle;

    Image star() {
        if (sparkle == null)
            sparkle = c.combatRoomArt("forge789-star");
        return sparkle;
    }

    int actorExp(int actor) {
        return battleReady&&battleScreen()&&actor>=0&&actor<6?battleXp[actor]:rawActorExp(actor);
    }

    int rawActorExp(int actor) {
        return actor < 0 || actor >= 6 || actor >= c.game.unitCount || c.game.units[actor].npc != 0 ? 0
                : c.onlineBattle() ? c.net.actorVip[actor] : actor == 0 ? exp() : 0;
    }

    int actorWing(int actor) {
        return battleReady&&battleScreen()&&actor>=0&&actor<6?battleWingIds[actor]:rawActorWing(actor);
    }

    int rawActorWing(int actor) {
        return actor < 0 || actor >= 6 || actor >= c.game.unitCount || c.game.units[actor].npc != 0 ? -1
                : c.onlineBattle() ? c.net.actorWing[actor] : actor == 0 ? wing() : -1;
    }

    void drawShop() {
        for (int i = 0; i < 5; i++) {
            int[] b = c.shop.box(i);
            c.img(c.shop.card, b[0], b[1]);
            c.img(wingIcon(i), b[0] + 3, b[1] + 3);
            c.pcText(c.pcShort(wingName(i), 48), b[0] + 27, b[1] + 3);
            if (VipRules.level(exp()) < VipRules.WING_VIP[i]) {
                if (lock == null)
                    lock = c.combatRoomArt("roomlist-lock");
                c.img(lock, b[0] + 61, b[1] + 24);
            }
            if ((wingOwned() & (1 << i)) != 0) {
                c.pcText("Đã có", b[0] + 4, b[1] + 28);
            } else if (VipRules.level(exp()) < VipRules.WING_VIP[i]) {
                c.pcText("Cần VIP " + VipRules.WING_VIP[i], b[0] + 4, b[1] + 28);
            } else {
                // HF32: same shopping-money icon and spacing as ordinary Shop items.
                c.img(c.shop.money, b[0] + 29, b[1] + 27);
                c.pcText("" + VipRules.WING_PRICE[i], b[0] + 43, b[1] + 27);
            }
            if(c.shop.pickedWing==i&&(wingOwned()&(1<<i))==0)c.pcText("(1)",b[0]+3,b[1]+26);
            if (i == shopFocus)
                c.shop.drawShopFocus(i,b,false);
        }
        c.pcCenter("OK: thử/chọn • B: mua", 229, 217);
    }

    void buy() {
        // HF29: validate the selected wing and show the actual rejection reason.
        if(shopFocus<0||shopFocus>=VipRules.WING_PRICE.length)return;
        if(!c.onlineAccount()){OfflineVip v=c.offlineVip;int w=shopFocus;if(VipRules.level(exp())<VipRules.WING_VIP[w]){c.message("Cần VIP "+VipRules.WING_VIP[w]);return;}if((v.wingOwned&(1<<w))!=0){c.message("Đã sở hữu cánh");return;}int price=VipRules.WING_PRICE[w];if(c.shoppingMoney<price){c.message("Chưa đủ tiền mua sắm");return;}int old=v.wingOwned,oldMoney=c.shoppingMoney;v.wingOwned|=1<<w;c.shoppingMoney-=price;if(!c.inventory.saveChecked()){v.wingOwned=old;c.shoppingMoney=oldMoney;c.message("Chưa lưu được cánh");return;}c.saveSettings();c.bag.list();c.message("Đã mua cánh Offline");return;}
        if(!c.net.vipCap){c.message("Đăng nhập và cập nhật server VIP");return;}
        if(!loaded){c.message("Chờ tải dữ liệu VIP");return;}
        if (VipRules.level(exp()) < VipRules.WING_VIP[shopFocus]) {
            c.message("Cần VIP " + VipRules.WING_VIP[shopFocus]);
            return;
        }
        if ((owned & (1 << shopFocus)) != 0) {
            c.message("Đã sở hữu cánh");
            return;
        }
        if(c.shoppingMoney<VipRules.WING_PRICE[shopFocus]){c.message("Thiếu "+(VipRules.WING_PRICE[shopFocus]-c.shoppingMoney)+" tiền mua sắm");return;}
        submit("vipbuy", shopFocus);
    }
}
