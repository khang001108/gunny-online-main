/** Compact basic shop; stable template IDs preserve all existing owned jewelry. */
final class JewelryShop {
    // Five bracelets, six rings, five necklaces, each with a distinct base icon.
    // Legacy/VIP/anniversary/stat variants remain readable/equippable in the bag.
    static final int[] IDS={8002,8003,8004,8005,8006,
        9002,9003,9004,9005,9006,9007,
        14001,14002,14003,14004,14005};
    static int count(){return IDS.length;}
    static int item(int position){return position>=0&&position<IDS.length?JewelryCatalog.index(IDS[position]):-1;}
    static int icon(int catalog,int rank){
        int original=JewelryCatalog.ICON[catalog][rank];
        // Keep source icons reused by any basic item at any enhancement level.
        for(int i=0;i<IDS.length;i++){
            int basic=item(i);
            for(int level=0;level<=15;level++)if(JewelryCatalog.ICON[basic][level]==original)return original;
        }
        // Removed variants retain their IDs, stats and ownership. Only their
        // display art falls back to the basic piece of the same category/rank.
        int category=JewelryCatalog.CAT[catalog];
        int basic=JewelryCatalog.index(category==8?8002:category==9?9002:14001);
        return JewelryCatalog.ICON[basic][rank];
    }
}

