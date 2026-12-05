import java.util.*;
import java.util.concurrent.*;
public final class ForgeExchangeCheck {
 static int checks;
 static void ok(boolean v,String why){if(!v)throw new AssertionError(why);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException e){checks++;}}
 static Map<String,Object> transfer(int sex,int kind,int from,int to,int rank,int progress,int targetRank,int targetProgress){return Map.of("sex",sex,"kind",kind,"source",from,"target",to,"rank",rank,"progress",progress,"targetRank",targetRank,"targetProgress",targetProgress);}
 public static void main(String[] args)throws Exception{
  var store=new CloudStore.Memory();store.register("exchange@test.local","test-password-123","Forge");
  var p=store.profile(store.login("exchange@test.local","test-password-123").userId);p.shoppingMoney=5000;p.stones=100;p.owned=1048575;
  p.coins=900000;Arrays.fill(p.forgeSupplies,100);
  for(int grade=1;grade<=4;grade++){
   p.stones=100;Arrays.fill(p.craftStones,100);Arrays.fill(p.forgeSupplies,100);p.coins=900000;
   var payload=Map.<String,Object>of("grade",grade,"quantity",3,"charm",5,"rate",ForgeExchangeRules.DEFAULT[grade-1],"fee",1000);
   store.crafting(p.id,"fusion2",payload,"fuse"+grade,1);
   ok((grade==1?p.stones:p.craftStones[grade-2])==92&&p.craftStones[grade-1]==101,"One success and two failures consume eight stones");
   ok(p.forgeSupplies[0]==97&&p.forgeSupplies[6]==97&&p.coins==897000,"Every attempt spends condenser, one selected charm and fee");
   store.crafting(p.id,"fusion2",payload,"fuse"+grade,3);ok(p.craftStones[grade-1]==101&&store.fusionSuccesses(p.id,"fuse"+grade)==1,"Retry reuses stored outcome");
  }
  for(int grade=1;grade<=4;grade++)for(int charm:new int[]{0,5})ok(ForgeExchangeRules.chance(grade,charm,ForgeExchangeRules.DEFAULT)==Math.min(10000,ForgeExchangeRules.DEFAULT[grade-1]+(charm==5?2500:0)),"Additive chance capped at 100%");
  var fusion=Map.<String,Object>of("grade",1,"quantity",1,"charm",0,"rate",10000,"fee",1000);
  p.stones=10;p.craftStones[0]=0;p.forgeSupplies[0]=0;bad(()->store.crafting(p.id,"fusion2",fusion,"no-condenser",1));ok(p.stones==10,"Rejected attempts spend nothing");
  p.forgeSupplies[0]=10;p.coins=999;bad(()->store.crafting(p.id,"fusion2",fusion,"no-coins",1));p.coins=900000;
  p.craftStones[0]=999999;bad(()->store.crafting(p.id,"fusion2",fusion,"full",1));p.craftStones[0]=0;
  p.stones=3;bad(()->store.crafting(p.id,"fusion2",fusion,"few",1));p.stones=10;
  bad(()->store.crafting(p.id,"fusion",Map.of("grade",1,"quantity",1),"legacy",0));
  p.forgeSupplies[1]=0;bad(()->store.crafting(p.id,"fusion2",Map.of("grade",1,"quantity",1,"charm",1,"rate",10000,"fee",1000),"no-charm",1));
  store.crafting(p.id,"supplybuy",Map.of("material",0,"quantity",2,"price",50),"goods",0);ok(p.forgeSupplies[0]==12&&p.shoppingMoney==4900,"Supplies purchased into correct stock");
  store.crafting(p.id,"supplybuy",Map.of("material",0,"quantity",2,"price",50),"goods",0);ok(p.forgeSupplies[0]==12&&p.shoppingMoney==4900,"Purchase retry once");
  int[][] bits={p.wardrobe,p.femaleClothes,p.femaleHats,p.femaleGlasses,p.maleClothes,p.maleHats,p.maleGlasses};for(var a:bits)Arrays.fill(a,-1);
  for(int sex=0;sex<2;sex++)for(int kind:new int[]{0,2,3,6}){
   p.gender=sex;p.coins=900000;int from=GarmentCatalog.count(sex,kind)-1,to=0,a=ForgeRules.index(sex,kind,from),b=ForgeRules.index(sex,kind,to);
   p.forgeLevels[a]=12;p.forgeProgress[a]=25;p.forgeLevels[b]=2;p.forgeProgress[b]=10;
   var payload=transfer(sex,kind,from,to,12,25,2,10);String key="transfer"+sex+"_"+kind;
   store.crafting(p.id,"transfer",payload,key,0);
   ok(p.forgeLevels[a]==1&&p.forgeProgress[a]==0&&p.forgeLevels[b]==12&&p.forgeProgress[b]==0&&p.coins==860000,"Transfer expanded catalog "+sex+"/"+kind);
   store.crafting(p.id,"transfer",payload,key,0);ok(p.forgeLevels[b]==12&&p.forgeLevels[a]==1&&p.coins==860000,"Transfer receipt retry");
   bad(()->store.crafting(p.id,"transfer",payload,key+"stale",0));
  }
  p.gender=0;p.coins=900000;p.forgeLevels[0]=15;p.forgeProgress[0]=0;p.forgeLevels[1]=0;p.forgeProgress[1]=0;
  var payload=transfer(0,0,0,1,15,0,0,0);
  var pool=Executors.newFixedThreadPool(2);try{var jobs=List.<Callable<Void>>of(()->{store.crafting(p.id,"transfer",payload,"race",0);return null;},()->{store.crafting(p.id,"transfer",payload,"race",0);return null;});for(var r:pool.invokeAll(jobs))r.get();}finally{pool.shutdownNow();}
  ok(p.forgeLevels[0]==1&&p.forgeLevels[1]==15&&p.coins==860000,"Concurrent transfer retries once");
  bad(()->store.crafting(p.id,"transfer",transfer(0,0,0,1,15,0,0,0),"other-key",0));
  bad(()->store.crafting(p.id,"transfer",transfer(0,0,1,1,15,0,0,0),"same",0));
  bad(()->store.crafting(p.id,"transfer",transfer(1,0,1,0,15,0,0,0),"sex",0));
  p.owned=2;bad(()->store.crafting(p.id,"transfer",transfer(0,0,1,0,15,0,0,0),"unowned",0));
  bad(()->ForgeExchangeRules.transfer(0,0,1,4,0,5,0));bad(()->ForgeExchangeRules.transfer(0,0,1,4,0,4,0));
  var restPayload=Map.<String,Object>of("grade",2,"quantity",3,"charm",5,"rate",9000,"fee",1000);
  var rest=new CloudStore(true){Object request(String path,String method,String body,boolean admin){return Json.parse(Json.write(List.of(Map.of("action","fusion2","payload",restPayload))));}};
  ok(rest.craftingRecorded(p.id,"fusion2",restPayload,"rest"),"REST numeric decoding preserves receipt equality");
  ok(!rest.craftingRecorded(p.id,"fusion2",Map.of("grade",2,"quantity",4),"rest"),"REST changed payload rejected");
  p.owned=3;p.gender=0;
  for(int[] levels:new int[][]{{15,1},{10,5},{12,8}}){p.forgeLevels[0]=levels[0];p.forgeLevels[1]=levels[1];p.forgeProgress[0]=p.forgeProgress[1]=0;p.coins=40000;store.crafting(p.id,"transfer",transfer(0,0,0,1,levels[0],0,levels[1],0),"example"+levels[0],0);ok(p.forgeLevels[0]==1&&p.forgeLevels[1]==levels[0]&&p.coins==0,"Specified transfer example");}
  p.forgeLevels[0]=12;p.forgeLevels[1]=8;p.coins=39999;bad(()->store.crafting(p.id,"transfer",transfer(0,0,0,1,12,0,8,0),"no-transfer-coins",0));ok(p.forgeLevels[0]==12&&p.forgeLevels[1]==8&&p.coins==39999,"Insufficient transfer coins preserve gear");
  ok(p.shoppingMoney==4900,"No unintended money changes");
  System.out.println("PASS ForgeExchangeCheck: "+checks+" checks");
 }
}
