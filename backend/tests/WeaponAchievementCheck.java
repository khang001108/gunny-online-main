import java.io.*;
import java.util.*;
/** Catalog, isolated ledgers, migration, authoritative claims and inventory round trips. */
public class WeaponAchievementCheck {
 static int checks;
 static void ck(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
 static void rejects(Runnable action,String why){try{action.run();throw new AssertionError(why);}catch(IllegalArgumentException expected){checks++;}}
 static byte[] v5(QuestBook b)throws Exception{
  var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
  out.writeInt(0x51535431);out.writeByte(5);out.writeByte(b.scope);out.writeInt(b.day);out.writeInt(b.week);out.writeInt(b.cycleClaims);out.writeInt(b.weaponMask);out.writeInt(b.mapMask);out.writeLong(b.storySeen);out.writeLong(b.storyAvailable);out.writeByte(b.tutorialStep);
  for(int n:b.totals)out.writeInt(n);for(int n:b.wallet)out.writeInt(n);
  for(int i=0;i<99;i++){out.writeBoolean(b.rows[i]!=null);if(b.rows[i]!=null)b.rows[i].write(out);}
  out.writeInt(b.nextParcel);out.writeByte(b.parcelCount());for(var p:b.parcels)if(p!=null)p.write(out);
  out.writeInt(b.payoutId);out.writeInt(b.payoutSerial);for(int n:b.pendingPayout)out.writeInt(n);out.writeUTF(b.lastOpenKey);for(int n:b.lastGrant)out.writeInt(n);return bytes.toByteArray();
 }
 static void ledger()throws Exception{
  for(int scope=0;scope<2;scope++){
   var defs=QuestBook.defaults();var b=new QuestBook(scope);b.refresh(1800000000000L,35,77,defs,QuestData.TIERS);
   int mask=0;
   for(int id=87;id<=91;id++){
    var r=b.rows[id+12];int w=QuestData.rewardWeapon(id);
    ck(r!=null&&r.category==4&&!r.ready(),"Permanent achievement starts incomplete");
    ck(r.target==new int[]{50,30,100,100,20}[id-87],"Five distinct thresholds");
    ck(Arrays.stream(r.reward).sum()==0&&Arrays.stream(r.rewardMax).sum()==0,"Weapon cannot become money or random parcels");
    int[] d=new int[QuestData.COUNT];d[r.metric]=r.target-1;b.apply(d);ck(!r.ready(),"Near threshold does not unlock");
    rejects(()->b.claimToBag(r.slot,r.ticket,defs,QuestData.TIERS,12,35),"Early claim rejected");
    d[r.metric]=1;b.apply(d);ck(r.ready(),"Last verified event completes achievement");
    b.claimToBag(r.slot,r.ticket,defs,QuestData.TIERS,12,35);mask|=1<<w;
    ck(b.unlockedWeapons()==mask&&b.copy().unlockedWeapons()==mask,"Claim persists exact weapon mask");
    rejects(()->b.claimToBag(r.slot,r.ticket,defs,QuestData.TIERS,12,35),"Duplicate claim rejected");
   }
   for(int day=1;day<40;day++){b.refresh(1800000000000L+day*86400000L,35,77,defs,QuestData.TIERS);for(int slot=45;slot<57;slot++)ck(b.rows[slot]==null||QuestData.rewardWeapon(b.rows[slot].id)<0,"Daily/weekly draws never repeat weapon awards");}
   var old=new QuestBook(scope);old.refresh(1800000000000L,35,77,defs,QuestData.TIERS);int existing=scope==0?0:18;old.rows[existing].progress=2;old.totals[QuestData.KILL]=37;old.storySeen=1234;old.wallet[0]=5432;
   try(var in=new DataInputStream(new ByteArrayInputStream(v5(old)))){
    var restored=QuestBook.read(in);ck(in.available()==0,"V5 save read without consuming later fields");
    restored.refresh(1800000000000L,35,77,defs,QuestData.TIERS);
    ck(restored.rows[existing].progress==2&&restored.wallet[0]==5432&&restored.storySeen==1234,"Existing quests, wallet and story preserved");
    ck(restored.rows[102].progress==37&&!restored.rows[102].claimed,"New achievement honors existing verified totals");
   }
  }
  var off=new QuestBook(0);var on=new QuestBook(1);int[] d=new int[QuestData.COUNT];d[QuestData.KILL]=100;off.apply(d);ck(on.totals[QuestData.KILL]==0,"Online and offline counters stay isolated");
 }
 static void inventory()throws Exception{
  var store=new CloudStore.Memory();store.register("weapons@local.test","test-pass-123","Weapon test");String id=store.login("weapons@local.test","test-pass-123").userId;var p=store.profile(id);p.owned=1;p.shoppingMoney=5000;
  int[] cart=new int[7];for(int w=10;w<15;w++)cart[0]|=1<<w;
  int price=180+220+300+250+280;store.checkout(id,p.gender,cart);ck(p.shoppingMoney==5000-price,"Shop charges all five exact prices");
  store.checkout(id,p.gender,cart);ck(p.shoppingMoney==5000-price,"Already owned weapons are not charged twice");
  for(int w=10;w<15;w++){ck((p.owned&(1<<w))!=0,"Purchase owns weapon");store.equip(id,0,w);ck(p.equipped==w,"Can equip each new shop weapon");}
  for(int w=15;w<20;w++){final int weapon=w;int[] bad=new int[7];bad[0]=1<<w;rejects(()->ShopCatalog.validate(bad),"Reward weapon cannot enter checkout");rejects(()->store.buy(id,weapon),"Reward weapon cannot use legacy buy API");}
  var db=new QuestStore(store);int revision=0;
  for(int slot=99;slot<=103;slot++){
   int mask=1<<(slot-99+15);var req=Map.<String,Object>of("key","claim:"+slot+":0:0","revision",revision,"state","claimed-"+slot,"unlocks",mask);
   var result=db.call(id,"commit",req);revision++;ck((p.owned&mask)!=0&&Json.num(result,"revision",0)==revision,"Authoritative transaction owns reward weapon");
   ck(Boolean.TRUE.equals(db.call(id,"commit",req).get("duplicate")),"Network retry cannot duplicate claim");
  }
  int[] layout=new int[WeaponCatalog.BAG_SLOTS];Arrays.fill(layout,-1);for(int w=10;w<20;w++)layout[w-10]=WeaponCatalog.bagValue(0,w);
  CloudStore.validateLayout(p,layout);store.bagLayout(id,layout);ck(Arrays.equals(p.bagLayout,layout),"Ten weapon IDs retain unique bag slots");
  layout[10]=layout[0];rejects(()->CloudStore.validateLayout(p,layout),"Duplicate bag position rejected");
  for(int w=10;w<20;w++){var u=new Battle.Unit();u.weapon=w;ItemRules.apply(u,3);ForgeRules.apply(u,new int[3],p.forgeLevels);ItemRules.weapon(u,w);ck(u.maxHp>0&&u.maxEnergy>0&&u.weapon==w,"Stats and switching support new ID");}
  ck(ShopCatalog.price(0,1)==180&&ShopCatalog.price(0,9)==180,"Old weapon prices retained");
 }
 static byte[] request(QuestService q,GunnyServer.Session session,int slot)throws Exception{
  var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeByte(4);out.writeByte(0);
  String op="quests3";if(slot>=0){op="questclaim3";var b=QuestService.decode(Json.str(q.db.call(session.id,"load",Map.of()),"state"));out.writeByte(slot);out.writeUTF(QuestService.ticket(b,b.rows[slot]));}
  var response=new ByteArrayOutputStream();q.handle(op,session,new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),new DataOutputStream(response));return response.toByteArray();
 }
 static void service()throws Exception{
  var store=new CloudStore.Memory();var session=Expansion780Check.session(store,"HF53 claim",1);session.profile.owned=1;
  try(var server=new GunnyServer(new java.net.InetSocketAddress("127.0.0.1",0),java.nio.file.Path.of("backend/assets"),store)){
   server.clock.shutdownNow();var q=server.quests;request(q,session,-1);
   int[] delta=new int[QuestData.COUNT];delta[QuestData.KILL]=99;q.event(session.id,"match:verified-99",delta,0);
   try{request(q,session,102);throw new AssertionError("Premature online claim accepted");}catch(IllegalArgumentException expected){checks++;}
   ck((session.profile.owned&(1<<18))==0,"Client claim cannot supply completion");
   delta[QuestData.KILL]=1;q.event(session.id,"match:verified-100",delta,0);byte[] wire=request(q,session,102);
   var fixture=java.nio.file.Path.of("client/build/weapon-unlock-review/online-reward.bin");java.nio.file.Files.createDirectories(fixture.getParent());java.nio.file.Files.write(fixture,wire);
   ck((session.profile.owned&(1<<18))!=0,"Service grants weapon after verified kill total");
   request(q,session,102);var saved=QuestService.decode(Json.str(q.db.call(session.id,"load",Map.of()),"state"));
   ck(saved.rows[102].claimed&&saved.totals[QuestData.KILL]==100,"Service retry keeps exact counters and claim receipt");
  }
 }
 public static void main(String[] args)throws Exception{ledger();inventory();service();System.out.println("PASS WeaponAchievementCheck: "+checks+" checks");}
}
