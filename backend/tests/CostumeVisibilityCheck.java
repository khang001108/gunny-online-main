import java.util.Arrays;
/** Regression for persistent appearance and independent equipment slots. */
public class CostumeVisibilityCheck {
 static int n;static void check(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args)throws Exception{
  int[] look={0,0,0,0,0,0};
  for(int mask=0;mask<256;mask++){
   int suit=ItemRules.maskAfter(mask,1,false);check(suit==(mask|2));check(ItemRules.validAppearance(suit,false));check(ItemRules.validAppearance(suit,true));
   for(int k=0;k<8;k++){check(ItemRules.maskAfter(suit,k,false)==(suit|(1<<k)));check(ItemRules.maskAfter(suit,k,true)==(suit&~(1<<k)));}
   check(!ItemRules.customAfter(suit,true,1,false));check(ItemRules.customAfter(suit,true,3,false));check(!ItemRules.customAfter(suit,false,3,false));check(ItemRules.customAfter(suit&~2,false,1,true));
  }
  CloudStore.Memory store=new CloudStore.Memory();CloudStore.Profile p=new CloudStore.Profile("costume","costume");store.accounts.put("test",new CloudStore.Memory.Account(new byte[0],new byte[0],p));p.wornMask=125;p.custom=true;p.look=look.clone();
  Arrays.fill(p.wardrobe,1023);
  store.equip(p.id,1,0);check(p.wornMask==127&&!p.custom);int[] parts=p.look.clone();int mask=p.wornMask;
  store.equip(p.id,8,0);check(p.custom&&p.wornMask==mask&&Arrays.equals(p.look,parts));
  store.equip(p.id,8,1);check(!p.custom&&p.wornMask==mask&&Arrays.equals(p.look,parts));
  store.equip(p.id,8,0);store.switchGender(p,1);store.switchGender(p,0);check(p.custom&&p.wornMask==mask&&Arrays.equals(p.look,parts));
  store.equip(p.id,1,-1);check(p.custom&&p.wornMask==125);try{store.equip(p.id,8,1);throw new AssertionError("Accepted hidden unequipped costume");}catch(IllegalArgumentException ok){n++;}
  // Each real shared suit contributes its full local stat value while other slots stay active.
  p.gender=0;p.wornMask=125;p.custom=true;p.look=new int[6];p.equipped=0;
  for(int item=10;item<MaleSuitCatalog.COUNT;item++){
   MaleSuitCatalog.grant(p.maleSuits,item);int[] old=ForgeRules.gear(p.wornMask,p.equipped,Expansion780.bonuses(p));
   store.equip(p.id,1,item);int[] shown=ForgeRules.gear(p.wornMask,p.equipped,Expansion780.bonuses(p));
   for(int stat=0;stat<3;stat++)check(shown[stat]-old[stat]==MaleSuitCatalog.base(item));
   int[] bonus=Expansion780.bonuses(p);Battle.Unit u=new Battle.Unit();u.weapon=p.equipped;ForgeRules.apply(u,bonus);ItemRules.apply(u,p.wornMask);
   check(u.maxHp==Progression.maxHp(u.experience,u.defense,u.wingHp));int hp=u.maxHp;
   store.equip(p.id,8,0);check(Arrays.equals(shown,ForgeRules.gear(p.wornMask,p.equipped,Expansion780.bonuses(p))));
   ForgeRules.apply(u,Expansion780.bonuses(p));ItemRules.apply(u,p.wornMask);check(u.maxHp==hp);
   store.equip(p.id,1,-1);check(Arrays.equals(old,ForgeRules.gear(p.wornMask,p.equipped,Expansion780.bonuses(p))));
  }
  System.out.println("PASS "+n+" costume checks");
 }
}
