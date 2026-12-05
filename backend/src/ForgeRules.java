/** Deterministic equipment growth, shared by server, MIDP and PostgreSQL tests. */
final class ForgeRules {
 static final int SLOTS=FemaleEyesCatalog.FORGE_BASE+FemaleEyesCatalog.COUNT-10,MAX_RANK=15,STONE_PRICE=80;
 static boolean allowed(int kind){return kind==0||kind==2||kind==3||kind==6;}
 static int index(int sex,int kind,int item){if(sex<0||sex>1||kind<0||kind>6||item<0||item>=GarmentCatalog.count(sex,kind))throw new IllegalArgumentException("Sai trang bị");return sex==1&&kind==5&&item>=10?FemaleEyesCatalog.FORGE_BASE+item-10:sex==1&&kind==4&&item>=10?FemaleHairCatalog.FORGE_BASE+item-10:kind==1&&item>=10?MaleSuitCatalog.FORGE_BASE+item-10:sex==0&&kind==5&&item>=10?MaleEyesCatalog.FORGE_BASE+item-10:sex==0&&kind==4&&item>=10?MaleHairCatalog.FORGE_BASE+item-10:sex==0&&kind==6&&item>=10?MaleGlassCatalog.FORGE_BASE+item-10:sex==0&&kind==3&&item>=10?MaleHatCatalog.FORGE_BASE+item-10:sex==0&&kind==2&&item>=10?MaleGarmentCatalog.FORGE_BASE+item-10:sex==1&&kind==6&&item>=10?GlassCatalog.FORGE_BASE+item-10:sex==1&&kind==3&&item>=10?HatCatalog.FORGE_BASE+item-10:kind==0?(item<10?item:130+item-10):sex==1&&kind==2&&item>=10?140+item-10:10+sex*60+(kind-1)*10+item;}
 static int cost(int rank){if(rank<0||rank>=MAX_RANK)throw new IllegalArgumentException("Đã đạt cấp rèn tối đa");return 250*(rank+1);}
 static final int[] BASE_CHANCE={8000,6000,4000,2500,1500,900,500,250,120,60,30,15,8,4,2};
 static int chance(int rank,int grade,int quantity,boolean lucky){return chance(rank,grade,quantity,lucky?25:0);}
 static int chance(int rank,int grade,int quantity,int luckyPercent){
  if(rank<0||rank>=MAX_RANK||grade<1||grade>5||quantity<1||quantity>3||(luckyPercent!=0&&luckyPercent!=15&&luckyPercent!=25&&luckyPercent!=40))return 0;
  int value=BASE_CHANCE[rank]*(1<<(grade-1))*quantity;
  return Math.min(10000,value*(100+luckyPercent)/100);
 }
 static int price(int material){return material<5?80*(1<<material):material==5?300:500;}
 static int result(int rank,boolean success,boolean protection){
  return success?Math.min(MAX_RANK,rank+1):rank>=5&&!protection?rank-1:rank;
 }
 // The old base damage is the reference at +1; unenhanced is half of that.
 static int weaponBonus(int item,int rank){return BalanceSettings.weaponAttack(item,rank,BalanceSettings.values)-ItemRules.attack(0,item);}
 static int statBonus(int kind,int item,int rank,int stat){int base=stat==0?ItemRules.attack(kind,item):stat==1?ItemRules.defense(kind,item):ItemRules.luck(kind,item);return BalanceSettings.equipmentStat(kind,item,rank,stat,BalanceSettings.values)-base;}
 static int statBonus(int sex,int kind,int item,int rank,int stat){int base=stat==0?ItemRules.attack(sex,kind,item):stat==1?ItemRules.defense(sex,kind,item):ItemRules.luck(sex,kind,item);return BalanceSettings.equipmentStat(sex,kind,item,rank,stat,BalanceSettings.values)-base;}
 static int rankBonus(int kind,int rank){return statBonus(kind,3,rank,0)+statBonus(kind,3,rank,1)+statBonus(kind,3,rank,2);}
 static int rank(int[] ranks,int sex,int kind,int item){if(kind==7)return 0;int index=index(sex,kind,item);return index<ranks.length?ranks[index]:0;}
 static int bonus(int[] ranks,int sex,int kind,int item){int r=rank(ranks,sex,kind,item);return statBonus(sex,kind,item,r,0)+statBonus(sex,kind,item,r,1)+statBonus(sex,kind,item,r,2);}
 static int[] equipped(int[] ranks,int sex,int mask,int weapon,int skin,int[] look){boolean nativeCloth=GarmentCatalog.matched(sex,2,look[0]),nativeHat=HatCatalog.matched(sex,3,look[1]),nativeGlass=GlassCatalog.matched(sex,6,look[4]);int[] b=new int[(mask&2)!=0?7:nativeGlass?6:nativeHat?5:nativeCloth?4:3];if(b.length>3)b[3]=nativeCloth?GarmentCatalog.base(sex,look[0]):-1;if(b.length>4)b[4]=nativeHat?HatCatalog.base(sex,look[1]):-1;if(b.length>5)b[5]=nativeGlass?GlassCatalog.base(sex,look[4]):-1;if(b.length>6)b[6]=MaleSuitCatalog.base(skin);for(int k=0;k<7;k++)if((mask&(1<<k))!=0){int item=k==0?weapon:k==1?skin:look[k-2];int rank=rank(ranks,sex,k,item);for(int stat=0;stat<3;stat++)b[stat]+=statBonus(sex,k,item,rank,stat);}return b;}
 static void apply(Battle.Unit u,int[] bonuses){u.clothBase=bonuses.length>3?bonuses[3]:-1;u.hatDefense=bonuses.length>4?bonuses[4]:-1;u.glassLuck=bonuses.length>5?bonuses[5]:-1;u.suitBase=bonuses.length>6?bonuses[6]:-1;u.forgeAttack=bonuses[0];u.forgeDefense=bonuses[1];u.forgeLuck=bonuses[2];}
 static void apply(Battle.Unit u,int[] bonuses,int[] ranks){apply(u,bonuses);for(int i=0;i<u.weaponForge.length;i++)u.weaponForge[i]=weaponBonus(i,rank(ranks,0,0,i));u.forgeWeaponBonus=u.weaponForge[u.weapon];}
 static int[] gear(int mask,int weapon,int[] forge,int sex,int cloth,int hat,int glass){int[] g=gear(mask,weapon,forge,sex,cloth,hat);if((mask&64)!=0&&GlassCatalog.matched(sex,6,glass))g[2]+=GlassCatalog.base(sex,glass)-10;return g;}
 static int[] gear(int mask,int weapon,int[] forge,int sex,int cloth,int hat){int[] g=gear(mask,weapon,forge,sex,cloth);if((mask&8)!=0&&HatCatalog.matched(sex,3,hat))g[1]+=HatCatalog.base(sex,hat)-10;return g;}
 static int suitBonus(int mask,int[] forge){return (mask&2)!=0&&forge.length>6&&forge[6]>=0?forge[6]-5:0;}
 static int[] gear(int mask,int weapon,int[] forge,int sex,int cloth){int suit=suitBonus(mask,forge);return new int[]{ItemRules.baseStat(mask,weapon,0,sex,cloth)+forge[0]+suit,ItemRules.baseStat(mask,weapon,1,sex,cloth)+forge[1]+suit,ItemRules.baseStat(mask,weapon,2,sex,cloth)+forge[2]+suit};}
 static int[] gear(int mask,int weapon,int[] forge){int suit=suitBonus(mask,forge);return new int[]{ItemRules.baseStat(mask,weapon,0)+forge[0]+suit,ItemRules.baseStat(mask,weapon,1)+forge[1]+suit,ItemRules.baseStat(mask,weapon,2)+forge[2]+suit};}
}
