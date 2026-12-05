import java.util.*;
public final class ForgeCharmSplitCheck {
 static int checks;
 static void ok(boolean v,String why){if(!v)throw new AssertionError(why);checks++;}
 static void bad(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException e){checks++;}}
 static Map<String,Object> forge(int rank,int percent){var p=new LinkedHashMap<String,Object>();p.put("sex",0);p.put("kind",0);p.put("item",0);p.put("rank",rank);p.put("grade",1);p.put("quantity",1);p.put("lucky",true);p.put("protect",false);p.put("luckyPercent",percent);return p;}
 public static void main(String[] args)throws Exception{
  var s=new CloudStore.Memory();s.register("charm-split@test.local","test-password-123","Charms");var p=s.profile(s.login("charm-split@test.local","test-password-123").userId);
  p.shoppingMoney=5000;p.coins=10000;p.stones=20;p.owned=1;for(int i=1;i<5;i++)p.forgeSupplies[i]=i*7;
  s.crafting(p.id,"supplybuy",Map.of("material",5,"quantity",2,"price",150),"red15",0);
  s.crafting(p.id,"supplybuy",Map.of("material",6,"quantity",2,"price",200),"gold25",0);
  s.crafting(p.id,"buy",Map.of("material",5,"quantity",2),"red25",0);
  ok(p.shoppingMoney==3700&&p.forgeSupplies[5]==2&&p.forgeSupplies[6]==2&&p.luckyCharms==2,"Three distinct stocks and purchase costs");
  ok(ForgeRules.chance(2,1,1,15)==4600&&ForgeRules.chance(2,1,1,25)==5000,"Red tickets multiply base rate, not percentage points");
  ok(ForgeExchangeRules.chance(4,5,ForgeExchangeRules.DEFAULT)==8500&&ForgeExchangeRules.chance(2,5,ForgeExchangeRules.DEFAULT)==10000,"Gold charm adds 25 points, capped at 100%");
  p.forgeLevels[0]=2;var red=forge(2,15);s.crafting(p.id,"forge",red,"use-red15",4599);
  ok(p.forgeLevels[0]==3&&p.forgeSupplies[5]==1&&p.forgeSupplies[6]==2&&p.luckyCharms==2&&p.stones==19,"15% strengthen consumes only red 15 ticket");
  s.crafting(p.id,"forge",red,"use-red15",9999);ok(p.stones==19&&p.forgeSupplies[5]==1,"New ticket receipt applies once");
  s.crafting(p.id,"forge",forge(3,25),"use-red25",0);ok(p.luckyCharms==1&&p.forgeSupplies[5]==1&&p.forgeSupplies[6]==2,"25% strengthen consumes only legacy red 25 stock");
  p.forgeSupplies[0]=3;p.craftStones[0]=10;p.craftStones[1]=0;var gold=Map.<String,Object>of("grade",2,"quantity",1,"charm",5,"rate",9000,"fee",1000);
  s.crafting(p.id,"fusion2",gold,"use-gold",1);ok(p.craftStones[0]==6&&p.craftStones[1]==1&&p.forgeSupplies[6]==1&&p.forgeSupplies[5]==1&&p.luckyCharms==1,"Fusion consumes only gold charm and correct stone quantities");
  for(int type=1;type<=4;type++){final int t=type;bad(()->s.crafting(p.id,"supplybuy",Map.of("material",t,"quantity",1,"price",50),"retired-buy"+t,0));bad(()->s.crafting(p.id,"fusion2",Map.of("grade",2,"quantity",1,"charm",t,"rate",9000,"fee",1000),"retired-use"+t,1));ok(p.forgeSupplies[t]==t*7,"Retired stock is retained without being silently converted");}
  p.forgeSupplies[5]=0;int before=p.stones;bad(()->s.crafting(p.id,"forge",forge(p.forgeLevels[0],15),"no-red",0));ok(p.stones==before&&p.forgeSupplies[6]==1&&p.luckyCharms==1,"Gold/red25 cannot substitute for red15");
  p.forgeSupplies[6]=0;int stones=p.craftStones[0];bad(()->s.crafting(p.id,"fusion2",gold,"no-gold",1));ok(p.craftStones[0]==stones&&p.luckyCharms==1,"Red tickets cannot substitute for gold fusion charm");
  ok(ForgeExchangeRules.supplyPrice(5,ForgeExchangeRules.DEFAULT)==150&&ForgeExchangeRules.supplyPrice(6,ForgeExchangeRules.DEFAULT)==200,"Admin-configurable new ticket prices retain existing defaults");
  System.out.println("PASS ForgeCharmSplitCheck: "+checks+" checks");
 }
}
