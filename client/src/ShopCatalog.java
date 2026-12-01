/** Shared shop catalog; prices are also enforced by the checkout SQL transaction. */
final class ShopCatalog {
 static final int[] PRICES=WeaponCatalog.PRICES;
 static boolean weapon(int id){return WeaponCatalog.valid(id);}
 static int price(int kind,int item){return item==0?0:kind==0?(item<10?180:PRICES[item]):kind==1?350:kind==2?200:kind==3?130:kind==5?35:100;}
 static int price(int sex,int kind,int item){return FemaleEyesCatalog.female(sex,kind)?FemaleEyesCatalog.PRICES[item]:FemaleHairCatalog.female(sex,kind)?FemaleHairCatalog.PRICES[item]:(MaleSuitCatalog.male(sex,kind)||MaleSuitCatalog.shared(kind,item))?MaleSuitCatalog.PRICES[item]:kind==7?FemaleFaceCatalog.price(sex,item):MaleEyesCatalog.male(sex,kind)?MaleEyesCatalog.PRICES[item]:MaleHairCatalog.male(sex,kind)?MaleHairCatalog.PRICES[item]:MaleGlassCatalog.male(sex,kind)?MaleGlassCatalog.PRICES[item]:MaleHatCatalog.male(sex,kind)?MaleHatCatalog.PRICES[item]:MaleGarmentCatalog.male(sex,kind)?MaleGarmentCatalog.PRICES[item]:GlassCatalog.female(sex,kind)?GlassCatalog.PRICES[item]:HatCatalog.female(sex,kind)?HatCatalog.PRICES[item]:GarmentCatalog.female(sex,kind)?GarmentCatalog.PRICES[item]:price(kind,item);}
 static void validate(int[] cart){if(cart.length!=7)throw new IllegalArgumentException("Sai giỏ hàng");for(int k=0;k<7;k++){if(cart[k]<0||(cart[k]&~(k==0?32767:1023))!=0)throw new IllegalArgumentException("Sai món hàng");for(int i=0;i<(k==0?WeaponCatalog.COUNT:10);i++)if((cart[k]&(1<<i))!=0&&k==0&&!WeaponCatalog.sold(i))throw new IllegalArgumentException("Sai vũ khí");}}
 static int total(int sex,int[] cart,int owned,int[] wardrobe){validate(cart);if(sex<0||sex>1)throw new IllegalArgumentException("Sai nhân vật");int total=0;for(int k=0;k<7;k++)for(int i=0;i<(k==0?WeaponCatalog.COUNT:10);i++)if((cart[k]&(1<<i))!=0&&((k==0?owned:wardrobe[sex*6+k-1])&(1<<i))==0)total+=price(sex,k,i);return total;}
 static void grant(int sex,int[] cart,int[] wardrobe){for(int k=1;k<7;k++)wardrobe[sex*6+k-1]|=cart[k];}
}
