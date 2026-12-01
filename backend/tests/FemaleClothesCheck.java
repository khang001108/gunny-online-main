import java.io.*;import java.util.*;import java.nio.file.*;import java.net.*;
public class FemaleClothesCheck {
 static int checks;static void ck(boolean x,String why){if(!x)throw new AssertionError(why);checks++;}
 static void bad(Runnable r,String why){try{r.run();throw new AssertionError(why);}catch(IllegalArgumentException expected){checks++;}}
 static void stats(){
  var positions=new HashSet<Integer>();for(int sex=0;sex<2;sex++)for(int k=0;k<7;k++)for(int i=0;i<GarmentCatalog.count(sex,k);i++){int idx=ForgeRules.index(sex,k,i);ck(idx>=0&&idx<ForgeRules.SLOTS,"Forge slot in range");if(k==0&&sex==1)continue;ck(positions.add(idx),"No old/new forge slot collisions");}
  for(int id=10;id<GarmentCatalog.COUNT;id++){
   int base=GarmentCatalog.BASE[id];ck(base==Map.of(50,2,90,3,100,4,150,8,159,8,200,7,270,9,300,10,600,15).get(GarmentCatalog.PRICES[id]),"Base stats match the user price table");
   ck(ItemRules.attack(1,2,id)==base&&ItemRules.defense(1,2,id)==base&&ItemRules.luck(1,2,id)==base,"Three base stats match price");
   for(int stat=0;stat<3;stat++){int last=base;for(int rank=0;rank<=15;rank++){int total=BalanceSettings.equipmentStat(1,2,id,rank,stat,BalanceSettings.DEFAULT);ck(total>=last,"Forge grows from the selected garment base");last=total;}}
   int[] ranks=new int[ForgeRules.SLOTS];int[] look={id,0,0,0,0};Battle.Unit u=new Battle.Unit();u.weapon=0;ForgeRules.apply(u,ForgeRules.equipped(ranks,1,5,0,0,look),ranks);ItemRules.apply(u,5);
   ck(u.clothBase==base&&u.luck==ItemRules.luck(0,0)+base,"Actual battle uses selected female stats");int hp=u.maxHp;
   ranks[ForgeRules.index(1,2,id)]=15;ForgeRules.apply(u,ForgeRules.equipped(ranks,1,5,0,0,look),ranks);ItemRules.stats(u,5);ck(u.maxHp>hp&&u.forgeDefense>0,"Enhancing garment affects real HP and defense");
   ck(ItemRules.attack(0,2,0)==5&&ItemRules.defense(0,2,0)==10,"Male base stays unchanged");
  }
 }
 static void accounts()throws Exception{
  var store=new CloudStore.Memory();store.register("female@hf54.test","test-password","Female test");String id=store.login("female@hf54.test","test-password").userId;var p=store.profile(id);p.gender=1;p.shoppingMoney=99999;int[] cart=new int[7];
  for(int cloth=10;cloth<GarmentCatalog.COUNT;cloth++){
   final int item=cloth;int before=p.shoppingMoney;bad(()->store.equip(id,2,item),"Unowned female garment cannot equip");store.checkout(id,1,cart,item);
   ck(p.shoppingMoney==before-GarmentCatalog.PRICES[item]&&GarmentCatalog.owns(p.femaleClothes,item),"Correct price and high ownership bit");store.checkout(id,1,cart,item);ck(p.shoppingMoney==before-GarmentCatalog.PRICES[item],"Purchase retry never charges again");
   store.equip(id,2,item);ck(p.look[0]==item&&(p.wornMask&4)!=0,"New garment equips");
   int at=ForgeRules.index(1,2,item);p.stones=5;
   var payload=Map.<String,Object>of("sex",1,"kind",2,"item",item,"rank",0,"grade",1,"quantity",1,"lucky",false,"protect",false);
   store.crafting(id,"forge",payload,"cloth-"+item,0);ck(p.forgeLevels[at]==1&&p.stones==4,"Authoritative forge targets garment's own slot");
   store.crafting(id,"forge",payload,"cloth-"+item,0);ck(p.forgeLevels[at]==1&&p.stones==4,"Forge retry stays idempotent");
  }
  int[] layout=new int[225];Arrays.fill(layout,-1);for(int i=10;i<GarmentCatalog.COUNT;i++)layout[100+i-10]=WeaponCatalog.bagValue(2,i);CloudStore.validateLayout(p,layout);store.bagLayout(id,layout);ck(p.bagLayout.length==WeaponCatalog.BAG_SLOTS,"Expanded bag preserves all garments");
  int[] old=new int[175];Arrays.fill(old,-1);old[100]=20;store.bagLayout(id,old);ck(p.bagLayout.length==WeaponCatalog.BAG_SLOTS&&p.bagLayout[100]==20&&p.bagLayout[224]==-1,"Legacy 175 bag positions remain stable");
  p.testCheats=false;bad(()->store.testCheat(id,10,true),"Unauthorized weapon cheat denied");int owned=p.owned;p.testCheats=true;store.testCheat(id,10,true);for(int w=0;w<WeaponCatalog.COUNT;w++)ck(!WeaponCatalog.valid(w)||(p.owned&(1<<w))!=0,"Cheat unlocks each supported weapon");
  store.testCheat(id,1,true);for(int i=10;i<GarmentCatalog.COUNT;i++)ck(p.forgeLevels[ForgeRules.index(1,2,i)]==15,"Full forge includes new garments");for(int w=10;w<20;w++)ck(p.forgeLevels[ForgeRules.index(0,0,w)]==15,"Full forge includes new weapons");
 }
 static void fixture()throws Exception{
  var store=new CloudStore.Memory();var session=Expansion780Check.session(store,"Female wire",1);session.bagLayout=session.equipment=session.expansion=true;var p=session.profile;p.gender=1;p.look[0]=GarmentCatalog.COUNT-1;GarmentCatalog.grant(p.femaleClothes,p.look[0]);p.wornMask=5;p.custom=true;p.forgeLevels[ForgeRules.index(1,2,p.look[0])]=9;p.forgeLevels[1]=7;
  var bytes=new ByteArrayOutputStream();GunnyServer.equipmentState(new DataOutputStream(bytes),session);var dest=Path.of("client/build/female-clothes-review/equipment.bin");Files.createDirectories(dest.getParent());Files.write(dest,bytes.toByteArray());
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();byte[] command={10,1};p.testCheats=false;
   try{TestCheats.handle(server,session,new DataInputStream(new ByteArrayInputStream(command)),new DataOutputStream(new ByteArrayOutputStream()));throw new AssertionError("Unprivileged online unlock accepted");}catch(IllegalArgumentException expected){checks++;}
   p.testCheats=true;bytes.reset();TestCheats.handle(server,session,new DataInputStream(new ByteArrayInputStream(command)),new DataOutputStream(bytes));
   for(int w=0;w<WeaponCatalog.COUNT;w++)ck(!WeaponCatalog.valid(w)||(p.owned&(1<<w))!=0,"Online handler grants all supported weapon IDs");
   Files.write(dest.resolveSibling("cheat-online.bin"),bytes.toByteArray());
  }
 }
 public static void main(String[] args)throws Exception{stats();accounts();fixture();System.out.println("PASS FemaleClothesCheck: "+checks+" checks; 41 source-matched garments");}
}
