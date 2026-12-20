import java.io.*;import java.nio.file.*;import java.util.*;
public final class JewelryCheck {
 static int checks;static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 interface Action{void run()throws Exception;}static void bad(Action a)throws Exception{try{a.run();}catch(IllegalArgumentException|IOException expected){checks++;return;}throw new AssertionError("Rejected operation expected");}
 static Map<String,Object> args(int item,int qty,int slot,int rank,int grade,int stones,int lucky,boolean protect){Map<String,Object> a=new LinkedHashMap<>();a.put("item",item);a.put("quantity",qty);a.put("slot",slot);a.put("rank",rank);a.put("grade",grade);a.put("stones",stones);a.put("lucky",lucky);a.put("protect",protect);return a;}
 public static void main(String[] a)throws Exception{
  List<?> items=(List<?>)Json.obj(Json.parse(Files.readString(Path.of("client/source-assets/jewelry/catalog.json")))).get("items");
  ok(items.size()==JewelryCatalog.COUNT&&items.size()==85,"complete SRC family catalog");
  for(Object raw:items){Map<String,Object> x=Json.obj(raw);int id=Integer.parseInt(Json.str(x,"TemplateID")),index=JewelryCatalog.index(id);ok(index>=0,"retained original template ID");
   Map<String,Object> levels=Json.obj(x.get("levels"));for(var entry:levels.entrySet()){
    int rank=Integer.parseInt(entry.getKey());if(rank>15)continue;Map<String,Object> v=Json.obj(entry.getValue());String[] names={"Attack","Defence","Agility","Luck","Property1"};
    for(int s=0;s<5;s++)ok(JewelryCatalog.stat(index,rank,s)==(s==4&&JewelryCatalog.CAT[index]!=14?0:Integer.parseInt(Json.str(v,names[s]))),"exact source stats "+id+"+"+rank+"/"+s);
   }
   for(int r=0;r<16;r++)for(int s=0;s<5;s++)ok(JewelryCatalog.stat(index,r,s)>=0,"all +0..15 attributes bounded");
   ok(JewelryCatalog.PRICE[index]>=100,"explicit mobile price");
  }
  int ring=JewelryCatalog.index(9002),wrist=JewelryCatalog.index(8002),neck=JewelryCatalog.index(14001);
  JewelryState state=new JewelryState();int money=10000;
  money=state.buy(ring,2,money);money=state.buy(wrist,2,money);money=state.buy(neck,1,money);
  ok(money==10000-JewelryCatalog.PRICE[ring]*2-JewelryCatalog.PRICE[wrist]*2-JewelryCatalog.PRICE[neck],"exact purchase prices");
  for(int s=0;s<5;s++)state.equip(s,s,70);state.validate();ok(state.gear[0]!=state.gear[1],"two rings are different copies");
  bad(()->state.equip(0,4,70));bad(()->state.buy(ring,192,999999));bad(()->state.buy(ring,1,0));
  state.equip(0,1,70);ok(state.gear[0]==-1&&state.gear[1]==0,"moving one ring cannot duplicate its stats");state.equip(1,0,70);
  int[] stock={10,10,10,10,10,10,10,10};
  ok(state.forge(0,0,5,3,40,true,9999,stock)&&state.rank[0]==1&&stock[4]==7&&stock[5]==9&&stock[6]==9&&stock[7]==9,"same forge chance and materials as weapons");
  state.rank[0]=5;ok(!state.forge(0,5,1,1,0,false,9999,stock)&&state.rank[0]==4,"unprotected failure drops one rank");
  state.rank[0]=5;ok(!state.forge(0,5,1,1,0,true,9999,stock)&&state.rank[0]==5,"protection preserves rank");
  byte[] before=state.encode();int[] empty=new int[8];bad(()->state.forge(0,5,1,1,0,false,1,empty));ok(Arrays.equals(before,state.encode()),"rejected forge preserves state");
  JewelryState round=new JewelryState();round.decode(before);ok(Arrays.equals(before,round.encode()),"stable IDs/ranks/slots round trip");byte[] broken=Arrays.copyOf(before,before.length-1);bad(()->round.decode(broken));ok(Arrays.equals(before,round.encode()),"atomic decoder rejects partial state");
  Battle b=new Battle(new PetSystemCheck.Flat());b.start(true);Battle.Unit u=b.units[0];u.experience=Progression.experienceForLevel(30);ItemRules.apply(u,3);int attack=u.attackBonus,hp=u.maxHp,energy=u.maxEnergy;
  JewelryRules.bind(u,state);ok(u.attackBonus==attack+state.total(0)&&u.maxHp>hp&&u.maxEnergy==energy+state.total(2)/30,"real combat attack HP and PC agility stamina");int once=u.attackBonus;JewelryRules.bind(u,state);ok(once==u.attackBonus,"rebinding does not stack gear");
  CloudStore.Memory store=new CloudStore.Memory(true);store.register("jewel@test.local","test-password-123","Jewel");
  CloudStore.Profile p=store.profile(store.login("jewel@test.local","test-password-123").userId);p.shoppingMoney=10000;
  var buy=args(9002,2,-1,0,1,1,0,false);store.jewelry(p.id,"buy",buy,"buy");int wallet=p.shoppingMoney;store.jewelry(p.id,"buy",buy,"buy");ok(p.shoppingMoney==wallet&&p.jewelry.ids[2]==0,"lost response retry cannot charge or grant twice");
  bad(()->store.jewelry(p.id,"buy",args(9003,1,-1,0,1,1,0,false),"buy"));
  store.jewelry(p.id,"equip",args(0,1,0,0,1,1,0,false),"equip");ok(p.jewelry.gear[0]==0,"authoritative equip");
  System.out.println("PASS JewelryCheck: "+checks+" checks");
 }
}
