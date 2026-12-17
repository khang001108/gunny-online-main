import java.lang.reflect.Field;
import sun.misc.Unsafe;

/** Desktop JVM regression using staged client classes, no assets/network needed. */
public final class Navigation7923Check {
    static final Unsafe U;
    static int checks;
    static {
        try { Field f=Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);U=(Unsafe)f.get(null); }
        catch(Exception e){throw new RuntimeException(e);}
    }
    static void set(Object o,String name,Object value)throws Exception{
        Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);f.set(o,value);
    }
    static void ck(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static void nav(OnlineRooms r,OnlineClient n,int from,int dir,int to){n.selection=from;r.key(0,dir,false);ck(n.selection==to,"Room: "+from+" dir="+dir+" expected="+to+" got="+n.selection);}
    static void bag(BagScreen b,int from,int dir,int to){b.focus=from;b.key(0,dir,false);ck(b.focus==to,"Bag: "+from+" dir="+dir+" expected="+to+" got="+b.focus);}
    public static void main(String[] args)throws Exception{
        PhoneCanvas c=(PhoneCanvas)U.allocateInstance(PhoneCanvas.class);
        OnlineClient n=(OnlineClient)U.allocateInstance(OnlineClient.class);
        set(n,"c",c);set(c,"net",n);set(c,"offlineLobby",new OfflineLobby(c));set(c,"entry",new GameEntry(c));
        QuestScreen q=(QuestScreen)U.allocateInstance(QuestScreen.class);set(q,"practice",new QuestPractice(c,null));set(c,"quests",q);set(c,"vip",new VipSystem(c));set(c,"offlineVip",new OfflineVip());
        OnlineRooms r=new OnlineRooms(n);n.roomCount=24;n.logged=true;
        BagScreen b=new BagScreen(c);c.mode=8;
        // 320x240 layouts: all pages, both columns, Online and Offline.
        for(int offline=0;offline<2;offline++){
            n.logged=offline==0;c.entry.offline=offline==1;c.offlineLobby.opened=offline==1;
            for(int p=0;p<4;p++){
                r.page=p;int first=2+p*6;
                nav(r,n,first,8,first+2);nav(r,n,first+1,8,first+3);
                nav(r,n,first+2,8,first+4);nav(r,n,first+3,8,first+5);
                nav(r,n,first+4,8,OnlineRooms.NEXT);nav(r,n,first+5,8,OnlineRooms.SOLO);
                nav(r,n,OnlineRooms.SOLO,4,first+5);
                n.selection=OnlineRooms.SOLO;r.key(0,8,false);ck(n.selection>=41,"Menu to toolbar");
            }
        }
        c.offlineLobby.opened=false;n.logged=true;n.roomCount=5;r.page=0;
        nav(r,n,6,8,OnlineRooms.NEXT);
        bag(b,41,2,43);bag(b,43,2,42);bag(b,42,1,43);bag(b,43,1,41);
        b.focus=43;b.key(0,0,true);ck(b.visibilityOpen,"OK opens Hide");b.key(0,8,false);ck(b.visibilityFocus==1,"Popup down");b.key(-7,0,false);ck(!b.visibilityOpen,"Back closes Hide");
        // Wide layout: same no-skip rule and lower row including weapon.
        c.wideLayout=new Native360Layout(c);n.roomCount=8;r.page=0;
        nav(r,n,3,8,5);nav(r,n,5,8,OnlineRooms.SOLO);nav(r,n,OnlineRooms.SOLO,4,5);
        bag(b,41,2,43);bag(b,43,2,37);bag(b,37,1,43);bag(b,43,1,41);
        // Shared friend/ranking popup: former gender controls never select.
        OnlineSocial social=new OnlineSocial(n);social.infoWing=-1;
        ck(!social.infoHas(8)&&!social.infoHas(9),"No gender focus targets");
        ck(social.firstInfoSlot()==-1,"Empty profile no focus");social.infoFocus=8;social.infoMove(2);ck(social.infoFocus==-1,"No ghost focus");
        social.infoWing=0;social.infoFocus=9;social.infoMove(1);ck(social.infoFocus==7,"First real slot is wing");
        social.viewing=true;social.returnToRanking=true;social.infoSex=1;social.infoFocus=7;social.pointer(160,120);ck(social.infoFocus==7&&social.infoSex==1,"Old wide button area inactive");
        c.wideLayout=null;social.returnToRanking=false;social.pointer(160,157);social.pointer(183,157);ck(social.infoFocus==7&&social.infoSex==1,"Old legacy buttons inactive");
        int p=NativeUi.goldPixel(0xff125aaf);ck(((p>>16)&255)>((p>>8)&255)&&((p>>8)&255)>(p&255),"Blue converted to gold");
        ck(NativeUi.goldPixel(0x00125aaf)==0x00125aaf,"Alpha transparent unchanged");
        ck(NativeUi.goldPixel(0xffefb030)==0xffefb030,"Original gold preserved");
        System.out.println("PASS Navigation7923Check: "+checks+" checks");
    }
}
