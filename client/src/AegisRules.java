/** Dungeon-gift-only shield. Charges count incoming projectiles, never player turns. */
final class AegisRules {
 static final int ID=15,STOCK=8,REWARD=19,CHANCE=20,MIN=5,MAX=10;
 static int drop(int roll,int amountRoll){return roll<CHANCE?MIN+amountRoll%(MAX-MIN+1):0;}
 static boolean block(Battle.Unit u){if(u.aegisHits<=0)return false;u.aegisHits--;u.aegisTicks=12;u.aegisGuard=true;u.guardTicks=30;return true;}
}
