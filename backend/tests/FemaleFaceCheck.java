import java.io.*;import java.util.*;import java.nio.file.*;
public class FemaleFaceCheck {
 static int checks;static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}static void bad(Runnable r){try{r.run();throw new AssertionError("Invalid action accepted");}catch(IllegalArgumentException expected){checks++;}}
 public static void main(String[]args)throws Exception{
  ck(ForgeRules.SLOTS==403&&WeaponCatalog.BAG_SLOTS==475&&!ForgeRules.allowed(7),"No stat slots or forging added");
  var store=new CloudStore.Memory();store.register("face@hf66.test","test-password","Face tester");String id=store.login("face@hf66.test","test-password").userId;var p=store.profile(id);p.gender=1;p.shoppingMoney=99999;
  store.checkout(id,1,new int[7],-1,-1,-1,-1,27);store.equip(id,5,27);
  for(int item=1;item<FemaleFaceCatalog.COUNT;item++){
   final int face=item;bad(()->store.equip(id,7,face));int money=p.shoppingMoney;
   store.checkout(id,1,new int[7],-1,-1,-1,-1,-1,face);ck(p.shoppingMoney==money-FemaleFaceCatalog.PRICES[face],"Requested price");store.checkout(id,1,new int[7],-1,-1,-1,-1,-1,face);ck(p.shoppingMoney==money-FemaleFaceCatalog.PRICES[face],"Retry does not charge");
   store.equip(id,7,face);ck(p.look[5]==face&&p.look[3]==27&&(p.wornMask&160)==160,"Eyes independent from decoration");
   int code=WeaponCatalog.bagValue(7,face);ck(WeaponCatalog.bagKind(code)==7&&WeaponCatalog.bagItem(code)==face,"Separate bag codec");
   for(int rank=0;rank<16;rank++)for(int stat=0;stat<3;stat++)ck(BalanceSettings.equipmentStat(1,7,face,rank,stat,BalanceSettings.DEFAULT)==5,"Face decoration grants five in each stat");
   var a=new Battle.Unit();a.weapon=0;ForgeRules.apply(a,Expansion780.bonuses(p),p.forgeLevels);ItemRules.apply(a,p.wornMask);var b=new Battle.Unit();b.weapon=0;ForgeRules.apply(b,Expansion780.bonuses(p),p.forgeLevels);ItemRules.apply(b,p.wornMask&127);ck(a.hp==b.hp+5&&a.defense==b.defense+5&&a.luck==b.luck+5&&a.attackBonus==b.attackBonus+5,"Face stats apply in actual battle");
   bad(()->store.crafting(id,"forge",Map.of("sex",1,"kind",7,"item",face,"rank",0,"grade",1,"quantity",1,"lucky",false,"protect",false),"face-"+face,0));
  }
  p.femaleFace[0]&=~(1<<22);store.equip(id,7,-1);p.shoppingMoney=20;int[] previous=p.femaleEyes.clone();int money=p.shoppingMoney;bad(()->store.checkout(id,1,new int[7],50,36,31,26,27,22));ck(p.shoppingMoney==money&&!FemaleFaceCatalog.owns(1,p.femaleFace,22)&&Arrays.equals(previous,p.femaleEyes),"Atomic mixed checkout");
  p.shoppingMoney=5000;store.checkout(id,1,new int[7],50,36,31,26,27,22);store.equip(id,7,22);int[] layout=new int[475];Arrays.fill(layout,-1);layout[474]=WeaponCatalog.bagValue(7,22);store.bagLayout(id,layout);ck(p.bagLayout[474]==1301,"Last female bag slot");layout[25]=1301;bad(()->CloudStore.validateLayout(p,layout));layout[25]=-1;
  int[] old=new int[450];Arrays.fill(old,-1);old[25]=10;store.bagLayout(id,old);ck(p.bagLayout.length==475&&p.bagLayout[25]==10&&p.bagLayout[474]==-1,"Legacy layout extends without shifts");
  p.gender=0;bad(()->store.equip(id,7,22));bad(()->store.checkout(id,1,new int[7],-1,-1,-1,-1,-1,22));ck(p.maleFace[0]==0,"No male ownership leak");p.gender=1;
  var session=Expansion780Check.session(store,"Female face fixture",1);session.equipment=session.bagLayout=session.expansion=true;session.profile=p;p.forgeLevels[229]=11;store.equip(id,7,22);store.equip(id,5,27);var bytes=new ByteArrayOutputStream();GunnyServer.equipmentState(new DataOutputStream(bytes),session);Files.createDirectories(Path.of("client/build/female-face-review/equipment.bin").getParent());Files.write(Path.of("client/build/female-face-review/equipment.bin"),bytes.toByteArray());
  System.out.println("PASS FemaleFaceCheck: "+checks+" checks");
 }
}


