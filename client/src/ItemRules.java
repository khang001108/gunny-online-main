/** Equipment stats are shared by client, authoritative server and tooltips. */
final class ItemRules {
 static final int[] DEFENSE={40,25,20,35,65,30,0,30,5,25,45,20,25,35,30,20,30,15,25,40};
 static final int[] LUCK={20,15,40,25,5,35,0,30,5,20,15,35,25,30,30,40,30,20,40,20};
 static boolean validMask(int mask){return mask>=0&&mask<=255&&((mask&2)==0||(mask&252)==0);}
 static int clothes(int mask){int n=0;for(int k=1;k<7;k++)if((mask&(1<<k))!=0)n++;return n;}
 static int attack(int kind,int item){return kind==7?(item>0?5:0):kind==1?MaleSuitCatalog.base(item):kind==0?Battle.baseDamage(item)/2:5;}
 static int defense(int kind,int item){return kind==7?(item>0?5:0):kind==1?MaleSuitCatalog.base(item):kind==0?DEFENSE[item]:kind==2||kind==3?10:5;}
 static int luck(int kind,int item){return kind==7?(item>0?5:0):kind==1?MaleSuitCatalog.base(item):kind==0?LUCK[item]:kind==6?10:5;}
 static int attack(int sex,int kind,int item){return GarmentCatalog.stat(sex,kind,item,attack(kind,item));}
 static int defense(int sex,int kind,int item){return HatCatalog.defense(sex,kind,item,GarmentCatalog.stat(sex,kind,item,defense(kind,item)));}
 static int luck(int sex,int kind,int item){return GlassCatalog.luck(sex,kind,item,GarmentCatalog.stat(sex,kind,item,luck(kind,item)));}
 static int baseStat(int mask,int weapon,int stat,int sex,int cloth,int hat,int glass,int skin){return baseStat(mask,weapon,stat,sex,cloth,hat,glass)+((mask&2)!=0?MaleSuitCatalog.base(skin)-5:0);}
 static int baseStat(int mask,int weapon,int stat,int sex,int cloth,int hat,int glass){int n=baseStat(mask,weapon,stat,sex,cloth,hat);if(stat==2&&(mask&64)!=0&&GlassCatalog.matched(sex,6,glass))n+=GlassCatalog.base(sex,glass)-10;return n;}
 static int baseStat(int mask,int weapon,int stat,int sex,int cloth,int hat){int n=baseStat(mask,weapon,stat,sex,cloth);if(stat==1&&(mask&8)!=0&&HatCatalog.matched(sex,3,hat))n+=HatCatalog.base(sex,hat)-10;return n;}
 static int baseStat(int mask,int weapon,int stat,int sex,int cloth){int n=baseStat(mask,weapon,stat);if((mask&4)!=0&&GarmentCatalog.matched(sex,2,cloth))n+=GarmentCatalog.base(sex,cloth)-(stat==1?10:5);return n;}
 static int baseStat(int mask,int weapon,int stat){int total=0;for(int k=0;k<8;k++)if((mask&(1<<k))!=0)total+=k==1||k==7?5:stat==0?attack(k,weapon):stat==1?defense(k,weapon):luck(k,weapon);return total;}
 static int maskAfter(int mask,int kind,boolean remove){if(remove)return mask&~(1<<kind);if(kind==1)return(mask&1)|2;if(kind>=2)return(mask&~2)|(1<<kind);return mask|1;}
 static void stats(Battle.Unit u,int mask){
  u.statsEnabled=true;u.wornMask=mask;
  int armor=(mask&4)!=0&&u.clothBase>=0?u.clothBase:-1,hat=(mask&8)!=0&&u.hatDefense>=0?u.hatDefense:-1,glass=(mask&64)!=0&&u.glassLuck>=0?u.glassLuck:-1;
  int suit=(mask&2)!=0&&u.suitBase>=0?u.suitBase-5:0;
  int gearAttack=baseStat(mask,u.weapon,0)+u.forgeAttack+suit+(armor<0?0:armor-5),gearDefense=baseStat(mask,u.weapon,1)+u.forgeDefense+suit+(armor<0?0:armor-10)+(hat<0?0:hat-10),gearLuck=baseStat(mask,u.weapon,2)+u.forgeLuck+suit+(armor<0?0:armor-5)+(glass<0?0:glass-10);
  u.attackBonus=Progression.growth(u.experience,0)+gearAttack-Battle.baseDamage(u.weapon);
  u.defense=Progression.growth(u.experience,1)+gearDefense;u.luck=Progression.growth(u.experience,2)+gearLuck;
  u.maxHp=Progression.baseHp(u.experience)+gearDefense+u.wingHp;u.maxEnergy=240+u.luck;
 }
 static void apply(Battle.Unit u,int mask){stats(u,mask);u.hp=u.maxHp;u.energy=u.maxEnergy;}
 static void weapon(Battle.Unit u,int id){u.forgeAttack+=u.weaponForge[id]-u.forgeWeaponBonus;u.forgeWeaponBonus=u.weaponForge[id];u.weapon=id;if(u.statsEnabled){stats(u,u.wornMask);u.hp=Math.min(u.hp,u.maxHp);u.energy=Math.min(u.energy,u.maxEnergy);}}
}
