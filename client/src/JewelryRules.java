/** Four PC attributes. Agility contributes stamina through the PC Agility/30 rule. */
final class JewelryRules {
 static void configure(Battle.Unit u,JewelryState s){u.jewelAttack=s.total(0);u.jewelDefense=s.total(1);u.jewelAgility=s.total(2);u.jewelLuck=s.total(3);u.jewelHp=s.total(4);}
 static void bind(Battle.Unit u,JewelryState s){if(s.total(0)+s.total(1)+s.total(2)+s.total(3)+s.total(4)==0)return;configure(u,s);ItemRules.apply(u,u.wornMask);}
}
