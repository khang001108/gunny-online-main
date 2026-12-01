import java.io.*;import java.util.*;import java.nio.file.*;
public class FemaleHatsCheck {
 static int checks;static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}static void bad(Runnable r){try{r.run();throw new AssertionError("Invalid operation accepted");}catch(IllegalArgumentException expected){checks++;}}
 public static void main(String[]args)throws Exception{
  ck(ForgeRules.SLOTS==403&&WeaponCatalog.BAG_SLOTS==475,"Expanded arrays");Set<Integer> positions=new HashSet<>();
  for(int sex=0;sex<2;sex++)for(int k=0;k<7;k++)for(int item=0;item<GarmentCatalog.count(sex,k);item++){int at=ForgeRules.index(sex,k,item);ck(at<403,"Slot in range");if(k!=0||sex==0)ck(positions.add(at),"No slot collisions");if(item<10)ck(at==(k==0?item:10+sex*60+(k-1)*10+item),"Legacy slot stable");}
  for(int item=10;item<HatCatalog.COUNT;item++){
   int base=HatCatalog.DEFENSE[item];ck(base==Map.of(60,2,100,4,150,8,159,8).get(HatCatalog.PRICES[item]),"Screenshot price/defense");ck(ItemRules.attack(1,3,item)==5&&ItemRules.luck(1,3,item)==5,"Attack/luck unchanged");
   for(int rank=0;rank<=15;rank++){
    ck(BalanceSettings.equipmentStat(1,3,item,rank,0,BalanceSettings.DEFAULT)==BalanceSettings.equipmentStat(3,0,rank,0,BalanceSettings.DEFAULT),"Attack unchanged at every rank");
    ck(BalanceSettings.equipmentStat(1,3,item,rank,2,BalanceSettings.DEFAULT)==BalanceSettings.equipmentStat(3,0,rank,2,BalanceSettings.DEFAULT),"Luck unchanged at every rank");
    int[] ranks=new int[208],look={0,item,0,0,0};ranks[ForgeRules.index(1,3,item)]=rank;Battle.Unit u=new Battle.Unit();u.weapon=0;ForgeRules.apply(u,ForgeRules.equipped(ranks,1,9,0,0,look),ranks);ItemRules.apply(u,9);
    int def=BalanceSettings.equipmentStat(1,3,item,rank,1,BalanceSettings.DEFAULT);ck(u.defense==ItemRules.defense(0,0)+def&&u.hatDefense==base,"Actual battle defense matches enhanced hat");ck(u.luck==ItemRules.luck(0,0)+BalanceSettings.equipmentStat(3,0,rank,2,BalanceSettings.DEFAULT),"Actual battle luck unchanged");
   }
   int value=WeaponCatalog.bagValue(3,item);ck(WeaponCatalog.bagKind(value)==3&&WeaponCatalog.bagItem(value)==item,"Hat bag codec roundtrip");
  }
  var store=new CloudStore.Memory();store.register("hat@hf55.test","test-password","Hat tester");String id=store.login("hat@hf55.test","test-password").userId;var p=store.profile(id);p.gender=1;p.shoppingMoney=99999;
  for(int i=10;i<37;i++){final int item=i;bad(()->store.equip(id,3,item));int before=p.shoppingMoney;store.checkout(id,1,new int[7],-1,item);ck(HatCatalog.owns(p.femaleHats,item)&&p.shoppingMoney==before-HatCatalog.PRICES[item],"Buy exact requested price");store.checkout(id,1,new int[7],-1,item);ck(p.shoppingMoney==before-HatCatalog.PRICES[item],"Retry no double charge");store.equip(id,3,item);ck(p.look[1]==item&&(p.wornMask&8)!=0,"Equip high head ID");var payload=Map.<String,Object>of("sex",1,"kind",3,"item",item,"rank",0,"grade",1,"quantity",1,"lucky",false,"protect",false);p.stones=10;store.crafting(id,"forge",payload,"hat-"+item,0);store.crafting(id,"forge",payload,"hat-"+item,0);ck(p.forgeLevels[ForgeRules.index(1,3,item)]==1&&p.stones==9,"Forge authoritative, idempotent");}
  // Atomic mixed checkout: owned hats cannot hide an unpaid garment.
  p.shoppingMoney=0;bad(()->store.checkout(id,1,new int[7],50,36));ck(!GarmentCatalog.owns(p.femaleClothes,50)&&p.shoppingMoney==0,"Insufficient mixed checkout is atomic");p.shoppingMoney=10000;store.checkout(id,1,new int[7],50,36);ck(GarmentCatalog.owns(p.femaleClothes,50),"Mixed purchase");bad(()->store.checkout(id,0,new int[7],-1,36));
  int[] layout=new int[WeaponCatalog.BAG_SLOTS];Arrays.fill(layout,-1);for(int i=10;i<37;i++)layout[225+i-10]=WeaponCatalog.bagValue(3,i);store.bagLayout(id,layout);ck(Arrays.equals(layout,p.bagLayout),"New hat positions");layout[25]=256;bad(()->CloudStore.validateLayout(store.profile(id),layout));layout[25]=-1;
  for(int size:new int[]{175,225}){int[] old=new int[size];Arrays.fill(old,-1);old[100]=20;store.bagLayout(id,old);ck(p.bagLayout.length==475&&p.bagLayout[100]==20&&p.bagLayout[274]==-1,"Old layouts extend without shifting");}
  p.testCheats=true;store.testCheat(id,1,true);for(int i=10;i<37;i++)ck(p.forgeLevels[ForgeRules.index(1,3,i)]==15,"Forge cheat honors hats");
  var session=Expansion780Check.session(store,"Hat fixture",1);session.equipment=session.bagLayout=session.expansion=true;p=session.profile;p.gender=1;p.look[0]=50;p.look[1]=36;p.wornMask=13;p.custom=true;GarmentCatalog.grant(p.femaleClothes,50);HatCatalog.grant(p.femaleHats,36);p.forgeLevels[180]=9;p.forgeLevels[207]=12;
  var bytes=new ByteArrayOutputStream();GunnyServer.equipmentState(new DataOutputStream(bytes),session);Path target=Path.of("client/build/female-hats-review/equipment.bin");Files.write(target,bytes.toByteArray());
  System.out.println("PASS FemaleHatsCheck: "+checks+" checks");
 }
}
