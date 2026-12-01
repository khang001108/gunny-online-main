import java.io.*;import java.util.*;import java.nio.file.*;
public class FemaleGlassesCheck {
 static int checks;static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}static void bad(Runnable r){try{r.run();throw new AssertionError("Invalid operation accepted");}catch(IllegalArgumentException expected){checks++;}}
 public static void main(String[]args)throws Exception{
  ck(ForgeRules.SLOTS==403&&WeaponCatalog.BAG_SLOTS==475,"Append only forge slots; existing bag capacity sufficient");Set<Integer> positions=new HashSet<>();
  for(int sex=0;sex<2;sex++)for(int k=0;k<7;k++)for(int item=0;item<GarmentCatalog.count(sex,k);item++){int at=ForgeRules.index(sex,k,item);ck(at<403,"Slot in range");if(k!=0||sex==0)ck(positions.add(at),"No slot collisions");if(item<10)ck(at==(k==0?item:10+sex*60+(k-1)*10+item),"Legacy slot stable");}
  for(int item=10;item<GlassCatalog.COUNT;item++){
   int base=GlassCatalog.LUCK[item];ck(base==Map.of(45,2,75,3,125,6,130,7,150,8).get(GlassCatalog.PRICES[item]),"Screenshot price/luck");ck(ItemRules.attack(1,6,item)==5&&ItemRules.defense(1,6,item)==5,"Attack/defense unchanged");
   for(int rank=0;rank<=15;rank++){
    ck(BalanceSettings.equipmentStat(1,6,item,rank,0,BalanceSettings.DEFAULT)==BalanceSettings.equipmentStat(6,0,rank,0,BalanceSettings.DEFAULT),"Attack unchanged at every rank");
    ck(BalanceSettings.equipmentStat(1,6,item,rank,1,BalanceSettings.DEFAULT)==BalanceSettings.equipmentStat(6,0,rank,1,BalanceSettings.DEFAULT),"Defense unchanged at every rank");
    int[] ranks=new int[230],look={0,0,0,0,item};ranks[ForgeRules.index(1,6,item)]=rank;Battle.Unit u=new Battle.Unit();u.weapon=0;ForgeRules.apply(u,ForgeRules.equipped(ranks,1,65,0,0,look),ranks);ItemRules.apply(u,65);
    int luck=BalanceSettings.equipmentStat(1,6,item,rank,2,BalanceSettings.DEFAULT);ck(u.luck==ItemRules.luck(0,0)+luck&&u.glassLuck==base,"Actual battle luck matches enhanced glasses");ck(u.defense==ItemRules.defense(0,0)+BalanceSettings.equipmentStat(6,0,rank,1,BalanceSettings.DEFAULT),"Actual battle defense unchanged");
   }
   int value=WeaponCatalog.bagValue(6,item);ck(WeaponCatalog.bagKind(value)==6&&WeaponCatalog.bagItem(value)==item,"Glasses bag codec roundtrip");
  }
  var store=new CloudStore.Memory();store.register("glass@hf56.test","test-password","Glass tester");String id=store.login("glass@hf56.test","test-password").userId;var p=store.profile(id);p.gender=1;p.shoppingMoney=99999;
  for(int i=10;i<GlassCatalog.COUNT;i++){final int item=i;bad(()->store.equip(id,6,item));int before=p.shoppingMoney;store.checkout(id,1,new int[7],-1,-1,item);ck(GlassCatalog.owns(p.femaleGlasses,item)&&p.shoppingMoney==before-GlassCatalog.PRICES[item],"Buy exact requested price");store.checkout(id,1,new int[7],-1,-1,item);ck(p.shoppingMoney==before-GlassCatalog.PRICES[item],"Retry no double charge");store.equip(id,6,item);ck(p.look[4]==item&&(p.wornMask&64)!=0,"Equip extended glasses ID");var payload=Map.<String,Object>of("sex",1,"kind",6,"item",item,"rank",0,"grade",1,"quantity",1,"lucky",false,"protect",false);p.stones=10;store.crafting(id,"forge",payload,"glass-"+item,0);store.crafting(id,"forge",payload,"glass-"+item,0);ck(p.forgeLevels[ForgeRules.index(1,6,item)]==1&&p.stones==9,"Authoritative, idempotent forge");}
  p.shoppingMoney=100;int owned=p.owned;bad(()->store.checkout(id,1,new int[]{1024,0,0,0,0,0,0},50,36,31));ck(!GarmentCatalog.owns(p.femaleClothes,50)&&!HatCatalog.owns(p.femaleHats,36)&&p.owned==owned&&p.shoppingMoney==100,"Mixed checkout failure is atomic");p.shoppingMoney=10000;store.checkout(id,1,new int[7],50,36,31);ck(GarmentCatalog.owns(p.femaleClothes,50)&&HatCatalog.owns(p.femaleHats,36),"Mixed clothing/hat/glasses purchase");bad(()->store.checkout(id,0,new int[7],-1,-1,31));
  int[] layout=new int[WeaponCatalog.BAG_SLOTS];Arrays.fill(layout,-1);for(int i=10;i<32;i++)layout[250+i-10]=WeaponCatalog.bagValue(6,i);store.bagLayout(id,layout);ck(Arrays.equals(layout,p.bagLayout),"Glasses fit existing bag positions");layout[25]=512;bad(()->CloudStore.validateLayout(store.profile(id),layout));layout[25]=-1;
  p.testCheats=true;store.testCheat(id,1,true);for(int i=10;i<32;i++)ck(p.forgeLevels[ForgeRules.index(1,6,i)]==15,"Forge cheat honors glasses");
  var session=Expansion780Check.session(store,"Glass fixture",1);session.equipment=session.bagLayout=session.expansion=true;p=session.profile;p.gender=1;p.look[0]=50;p.look[1]=36;p.look[4]=31;p.wornMask=77;p.custom=true;GarmentCatalog.grant(p.femaleClothes,50);HatCatalog.grant(p.femaleHats,36);GlassCatalog.grant(p.femaleGlasses,31);p.forgeLevels[180]=9;p.forgeLevels[207]=12;p.forgeLevels[229]=11;
  var bytes=new ByteArrayOutputStream();GunnyServer.equipmentState(new DataOutputStream(bytes),session);Files.createDirectories(Path.of("client/build/female-glasses-review/equipment.bin").getParent());Files.write(Path.of("client/build/female-glasses-review/equipment.bin"),bytes.toByteArray());
  System.out.println("PASS FemaleGlassesCheck: "+checks+" checks");
 }
}
