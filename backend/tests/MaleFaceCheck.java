import java.io.*;import java.util.*;import java.nio.file.*;
public class MaleFaceCheck {
 static int checks;static void ck(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}static void bad(Runnable r){try{r.run();throw new AssertionError("Invalid action accepted");}catch(IllegalArgumentException expected){checks++;}}
 public static void main(String[]args)throws Exception{
  ck(ForgeRules.SLOTS==403&&WeaponCatalog.BAG_SLOTS==475&&!ForgeRules.allowed(7),"No stat slots or forging added");
  var store=new CloudStore.Memory();store.register("face@hf62.test","test-password","Face tester");String id=store.login("face@hf62.test","test-password").userId;var p=store.profile(id);p.gender=0;p.shoppingMoney=99999;
  store.checkout(id,0,new int[7],-1,-1,-1,-1,30);store.equip(id,5,30);
  for(int item=1;item<MaleFaceCatalog.COUNT;item++){
   final int face=item;bad(()->store.equip(id,7,face));int money=p.shoppingMoney;
   store.checkout(id,0,new int[7],-1,-1,-1,-1,-1,face);ck(p.shoppingMoney==money-MaleFaceCatalog.PRICES[face],"Requested price");store.checkout(id,0,new int[7],-1,-1,-1,-1,-1,face);ck(p.shoppingMoney==money-MaleFaceCatalog.PRICES[face],"Retry does not charge");
   store.equip(id,7,face);ck(p.look[5]==face&&p.look[3]==30&&(p.wornMask&160)==160,"Eyes independent from decoration");
   int code=WeaponCatalog.bagValue(7,face);ck(WeaponCatalog.bagKind(code)==7&&WeaponCatalog.bagItem(code)==face,"Separate bag codec");
   for(int rank=0;rank<16;rank++)for(int stat=0;stat<3;stat++)ck(BalanceSettings.equipmentStat(0,7,face,rank,stat,BalanceSettings.DEFAULT)==5,"Face decoration grants five in each stat");
   var a=new Battle.Unit();a.weapon=0;ForgeRules.apply(a,Expansion780.bonuses(p),p.forgeLevels);ItemRules.apply(a,p.wornMask);var b=new Battle.Unit();b.weapon=0;ForgeRules.apply(b,Expansion780.bonuses(p),p.forgeLevels);ItemRules.apply(b,p.wornMask&127);ck(a.hp==b.hp+5&&a.defense==b.defense+5&&a.luck==b.luck+5&&a.attackBonus==b.attackBonus+5,"Face stats apply in actual battle");
   bad(()->store.crafting(id,"forge",Map.of("sex",0,"kind",7,"item",face,"rank",0,"grade",1,"quantity",1,"lucky",false,"protect",false),"face-"+face,0));
  }
  p.maleFace[0]&=~(1<<20);store.equip(id,7,-1);p.shoppingMoney=20;int[] previous=p.maleEyes.clone();int money=p.shoppingMoney;bad(()->store.checkout(id,0,new int[7],51,36,29,31,30,20));ck(p.shoppingMoney==money&&!MaleFaceCatalog.owns(0,p.maleFace,20)&&Arrays.equals(previous,p.maleEyes),"Atomic mixed checkout");
  p.shoppingMoney=5000;store.checkout(id,0,new int[7],51,36,29,31,30,20);store.equip(id,7,20);int[] layout=new int[475];Arrays.fill(layout,-1);layout[424]=WeaponCatalog.bagValue(7,20);store.bagLayout(id,layout);ck(p.bagLayout[424]==1299,"Last male bag slot");layout[100]=1299;bad(()->CloudStore.validateLayout(p,layout));layout[100]=-1;
  p.gender=1;bad(()->store.equip(id,7,20));bad(()->store.checkout(id,0,new int[7],-1,-1,-1,-1,-1,20));p.gender=0;
  var session=Expansion780Check.session(store,"Male face fixture",1);session.equipment=session.bagLayout=session.expansion=true;session.profile=p;p.forgeLevels[318]=11;var bytes=new ByteArrayOutputStream();GunnyServer.equipmentState(new DataOutputStream(bytes),session);Files.createDirectories(Path.of("client/build/male-face-review/equipment.bin").getParent());Files.write(Path.of("client/build/male-face-review/equipment.bin"),bytes.toByteArray());
  System.out.println("PASS MaleFaceCheck: "+checks+" checks");
 }
}
