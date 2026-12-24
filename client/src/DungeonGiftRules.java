/** Dungeon gift levels: old ungraded bags are Lv1. No combat-time work. */
final class DungeonGiftRules {
 static final int LEVELS=4, CAP=999999, BATCH=10000;
 static final int[] CHANCE={3,3,3,1,2,4,1,3,1}; // AngelRules stock order
 static int level(int difficulty){return Math.max(1,Math.min(4,difficulty+1));}
 static int type(int level){return level==1?1:level+1;}
 static boolean bag(int type){return type==1||type>=3&&type<=5;}
 static int tier(int type){return type==1?1:type-1;}
 static int max(int level){return level==4?5:level;}
 static int chance(int level,int stock){return CHANCE[stock]+level-1;}
 static int stone(int base,int level){return Math.max(1,(base*(level+1)+9)/10);}
 static int reward(int stock){return stock==8?19:20+stock;}
 static int stock(int reward){return reward==19?8:reward>=20&&reward<=27?reward-20:-1;}
}
