/** Shared cumulative EXP and equipment rating, CLDC compatible. */
final class Progression {
 static final int[] XP={0,150,350,600,900,1250,1650,2100,2600,3150,3750,4400,5100,5850,6650,7650,8750,9950,11250,12650,14150,15750,17450,19250,21150,23150,25250,27450,29750,32150,34650,37350,40250,43350,46650,50150,53850,57750,61850,66150,70650,75350,80250,85350,90650,96150,101850,107750,113850,120150,126875,134000,141525,149450,157775,166500,175625,185150,195075,205400,217400,230400,244400,259400,275400,292400,310400,329400,349400,370400};
 static int level(int exp){int lo=1,hi=70;while(lo<hi){int mid=(lo+hi+1)/2;if(exp>=XP[mid-1])lo=mid;else hi=mid-1;}return lo;}
 static int experienceForLevel(int lv){return XP[Math.max(1,Math.min(70,lv))-1];}
 // Preserve level and fractional progress; keep surplus XP above the cap.
 static int migrateLegacy(int exp){int x=Math.max(0,exp),lv=1;while(lv<70&&x>=25*lv*(lv+1))lv++;if(lv==70)return (int)Math.min(2147483647L,(long)XP[69]+x-120750);int old=25*(lv-1)*lv;return XP[lv-1]+(int)((long)(x-old)*(XP[lv]-XP[lv-1])/(50*lv));}
 static int baseHp(int exp){int lv=level(exp),hp=950+50*lv;for(int i=10;i<=60;i+=10)if(lv>i)hp+=(lv-i)*(i+20);return hp;}
 static int maxHp(int exp,int defense,int wingHp){return baseHp(exp)+Math.max(0,defense)/10+Math.max(0,wingHp);}
 static int energy(int exp){return 240;}
 static int bonus(int exp){return growth(exp,0);}
 static int growth(int exp,int stat){return stat==0?(baseHp(exp)-1000)/7:(level(exp)-1)*(stat==1?3:2); }
 static final int[] BOT_LEVELS=BotRoster.LEVEL;
 static int botForgeRank(int exp){return Math.min(15,level(exp)/4);}
 static int botExperience(int bot){return experienceForLevel(BOT_LEVELS[Math.max(0,Math.min(BotRoster.COUNT-1,bot))]);}
 // Offline only: match roster bots to the local player. Online keeps botExperience().
 static int matchedBotExperience(int bot,int playerExp){
  int id=Math.max(0,Math.min(BotRoster.COUNT-1,bot));
  int lv=level(playerExp),original=BOT_LEVELS[id];
  // Stable per-bot offset; the original roster level is a hard ceiling.
  return experienceForLevel(Math.min(original,lv+id%4));
 }
 static int within(int exp){int lv=level(exp);return lv==70?0:Math.max(0,exp-XP[lv-1]);}
 static int limit(int exp){int lv=level(exp);return lv==70?0:XP[lv]-XP[lv-1];}
 static int windLimit(int exp){return Math.min(30,9+level(exp));}
 static int power(int mask,int weapon){return ItemRules.baseStat(mask,weapon,0)+ItemRules.baseStat(mask,weapon,1)+ItemRules.baseStat(mask,weapon,2);}
 static int power(int mask,int weapon,int exp){return power(mask,weapon)+growth(exp,0)+growth(exp,1)+growth(exp,2);}
 static boolean reward(int winner,int team,int damage){return winner<2&&(winner==team||damage>0);}
}
