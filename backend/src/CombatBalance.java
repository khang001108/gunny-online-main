/** HF41: shared combat balance; integer arithmetic for Java ME. */
final class CombatBalance {
 static int critChance(int luck){return critChance(luck,BalanceSettings.values);}
 static int critChance(int luck,int[] cfg){return (int)Math.min(cfg[10]*100L,4500L*Math.max(0,luck)/(800L+Math.max(0,luck)));}
 static int penetration(int luck){return penetration(luck,BalanceSettings.values);}
 static int penetration(int luck,int[] cfg){return penetration(luck,600,cfg);}
 static int penetration(int luck,int defense,int[] cfg){return defense<=0?0:(int)Math.min(cfg[11],100L*Math.max(0,luck)/defense);}
 static int critical(int damage,int luck){return (int)((long)damage*(15000+Math.min(2000,Math.max(0,luck)*15/10))/10000);}
 static int mitigate(int damage,int defense,int luck){return mitigate(damage,defense,luck,false);}
 static int mitigate(int damage,int defense,int luck,boolean pvp){return mitigate(damage,defense,luck,BalanceSettings.values);}
 static int mitigate(int damage,int defense,int luck,int[] cfg){if(damage<=0)return 0;int d=Math.max(0,defense),effective=d-(int)Math.min(Math.max(0,luck),d*(long)cfg[11]/100);int reduce=(int)Math.min(cfg[12]*100L,9500L*effective/(600L+effective));return Math.max(1,(int)((long)damage*(10000-reduce)/10000));}
 static int projectileDamage(int base,int boost,boolean triple,int extra,boolean pow,boolean pvp){int value=base*(100+boost)/100;if(triple)value=value*50/100;for(int added=0;added<extra;added+=2)value=value*60/100;if(pow)value=value*170/100;return value;}
 static int hit(int damage,int defense,int luck,int roll){return hit(damage,defense,luck,roll,BalanceSettings.values);}
 static int hit(int damage,int defense,int luck,int roll,int[] cfg){int value=mitigate(damage,defense,luck,cfg);return roll<critChance(luck,cfg)?critical(value,luck):value;}
 static int roll(Battle b,int owner,int target,int x,int y,int age){return roll(b,owner,target,x,y,age,-1);}
 static int roll(Battle b,int owner,int target,int x,int y,int age,int serial){int h=b.turn*0x9e3779b9+(serial<0?b.shotSerial:serial)*0x85ebca6b+owner*0x27d4eb2d+target*0x165667b1+x*131+y*8191+age*257+b.wind;h^=h>>>16;h*=0x7feb352d;h^=h>>>15;h*=0x846ca68b;h^=h>>>16;return (h&0x7fffffff)%10000;}
 static int attackLuck(Battle b,int owner,int target){Battle.Unit a=b.units[owner];return a.statsEnabled&&!b.ally(owner,target)?a.luck:0;}
 static int targetDefense(Battle b,int target){Battle.Unit v=b.units[target];return (v.statsEnabled?v.defense:0)+v.armorBuff;}
 static int petCrit(Battle b,int owner,int target,int luck){return Battle.clamp(critChance(luck)+100*(PetSpecialSkills.critBonus(b.units[owner])-PetSpecialSkills.critResist(b.units[target])),0,10000);}
 static int damage(Battle b,int owner,int target,int raw,int x,int y,int age){return damage(b,owner,target,raw,x,y,age,-1);}
 static int damage(Battle b,int owner,int target,int raw,int x,int y,int age,int serial){return damage(b,owner,target,raw,x,y,age,serial,false);}
 static int damage(Battle b,int owner,int target,int raw,int x,int y,int age,int serial,boolean pierce){int luck=attackLuck(b,owner,target);raw=PetSpecialSkills.outgoing(b,owner,target,raw);int value=mitigate(raw,pierce?0:PetSpecialSkills.defense(b.units[owner],targetDefense(b,target)),luck,b.dungeonStage==0);return roll(b,owner,target,x,y,age,serial)<petCrit(b,owner,target,luck)?critical(value,luck):value;}

 // Only actual critical hits are red; passive penetration must not flash as a critical.
 static boolean special(Battle b,int owner,int target,int raw,int x,int y,int age){return special(b,owner,target,raw,x,y,age,-1);}
 static boolean special(Battle b,int owner,int target,int raw,int x,int y,int age,int serial){return raw>0&&roll(b,owner,target,x,y,age,serial)<petCrit(b,owner,target,attackLuck(b,owner,target));}
 // No per-turn PvP damage cap. Keep this method for source compatibility.
 static int limitTurnDamage(Battle b,int owner,int target,int value){return value;}
 static int firstWeight(Battle.Unit u){return u.hp>0?1:0;}
 static int firstActor(Battle b){int total=0;for(int i=0;i<b.unitCount;i++)total+=firstWeight(b.units[i]);if(total<=0)return 0;int roll=b.rand(total);for(int i=0;i<b.unitCount;i++){roll-=firstWeight(b.units[i]);if(roll<0)return i;}return 0;}
}
