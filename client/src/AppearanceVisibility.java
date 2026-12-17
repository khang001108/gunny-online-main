/** Appearance-only flags. Never pass visualMask to equipment/combat calculations. */
final class AppearanceVisibility {
    static final int HAT=1, GLASSES=2, SET=4;
    static int accessories(int flags){return flags&3;}
    static int visualMask(int worn,int flags){return worn&~(((flags&HAT)!=0?8:0)|((flags&GLASSES)!=0?64:0));}
    static boolean custom(int worn,int flags){return (worn&2)==0||(flags&SET)!=0;}
    static int selection(int worn,boolean custom,int flags){return accessories(flags)|((worn&2)!=0&&custom?SET:0);}
    // Old clients use readBoolean(): nonzero still means layered appearance.
    // A visible set is always zero; its accessory preferences are synced separately.
    static int wire(boolean custom,int flags){return custom?1|(accessories(flags)<<1):0;}
    static int fromWire(int wire){return (wire>>1)&3;}
}
