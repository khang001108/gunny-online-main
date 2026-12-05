import java.io.*;import javax.microedition.rms.RecordStore;
/** Separate RMS record preserves the original offline inventory and login snapshot. */
final class EconomyInventory {
 final ForgeSupplies supplies;
 final PhoneCanvas c;int offlineStones,onlineStones;boolean offlineClear,onlineClear,loaded;final int[] offlineRanks=new int[ForgeRules.SLOTS],onlineRanks=new int[ForgeRules.SLOTS],offlineProgress=new int[ForgeRules.SLOTS],onlineProgress=new int[ForgeRules.SLOTS];
 final int[] offlineMaterials=new int[6],onlineMaterials=new int[6];
 int giftLevel=1,giftBags,vipTickets;long vipUntil;
 int wings,vipSpears;boolean wingEquipped,testCheats,testGod;
 final java.util.Random random=new java.util.Random();
 int material(int type){if(type>=15&&type<18)return supplies.count(type==15?0:type==16?5:6);return type==0?stones():(c.onlineAccount()?onlineMaterials:offlineMaterials)[type-1];}
 EconomyInventory(PhoneCanvas canvas){c=canvas;supplies=new ForgeSupplies(canvas);}
 void resetOnline(){
  supplies.reset();loaded=false;giftLevel=1;giftBags=vipTickets=0;vipUntil=0;testCheats=testGod=false;wings=vipSpears=0;wingEquipped=false;
  onlineStones=0;for(int i=0;i<6;i++)onlineMaterials[i]=0;
  onlineClear=false;
  for(int i=0;i<onlineRanks.length;i++)onlineRanks[i]=onlineProgress[i]=0;
 }
 int stones(){return c.onlineAccount()?onlineStones:offlineStones;}int[] ranks(){return c.onlineAccount()?onlineRanks:offlineRanks;}int[] progress(){return c.onlineAccount()?onlineProgress:offlineProgress;}boolean clear(){return c.onlineAccount()?onlineClear:offlineClear;}
 static final int LEGACY_FORGE_MARK=0x46543534,HAT_FORGE_MARK=0x46543535,GLASS_FORGE_MARK=0x46543536,MALE_CLOTH_FORGE_MARK=0x46543537,MALE_HAT_FORGE_MARK=0x46543538,MALE_GLASS_FORGE_MARK=0x46543539,MALE_HAIR_FORGE_MARK=0x46543630,MALE_EYES_FORGE_MARK=0x46543631,MALE_SUITS_FORGE_MARK=0x46543633,FEMALE_HAIR_FORGE_MARK=0x46543634,FORGE_MARK=0x46543635;
 void writeExtra(DataOutputStream out)throws IOException{out.writeInt(FORGE_MARK);out.writeShort(ForgeRules.SLOTS-130);for(int i=130;i<ForgeRules.SLOTS;i++)out.writeByte(offlineRanks[i]);for(int i=130;i<ForgeRules.SLOTS;i++)out.writeShort(offlineProgress[i]);}
 void load(){for(int i=130;i<ForgeRules.SLOTS;i++)offlineRanks[i]=offlineProgress[i]=0;try{RecordStore r=RecordStore.openRecordStore("gunny-economy780",true);if(r.getNumRecords()>0){DataInputStream in=new DataInputStream(new ByteArrayInputStream(r.getRecord(1)));int version=in.readInt();if(version!=780&&version!=781&&version!=784)throw new IOException();offlineStones=in.readInt();offlineClear=in.readBoolean();for(int i=0;i<130;i++)offlineRanks[i]=Math.min(ForgeRules.MAX_RANK,in.readUnsignedByte());if(version>=781)for(int i=0;i<130;i++)offlineProgress[i]=in.readUnsignedShort();if(version>=784)for(int i=0;i<6;i++)offlineMaterials[i]=in.readInt();if(in.available()>=4){int mark=in.readInt(),extra=mark==LEGACY_FORGE_MARK?51:(mark==HAT_FORGE_MARK||mark==GLASS_FORGE_MARK||mark==MALE_CLOTH_FORGE_MARK||mark==MALE_HAT_FORGE_MARK||mark==MALE_GLASS_FORGE_MARK||mark==MALE_HAIR_FORGE_MARK||mark==MALE_EYES_FORGE_MARK||mark==MALE_SUITS_FORGE_MARK||mark==FEMALE_HAIR_FORGE_MARK||mark==FORGE_MARK)?in.readUnsignedShort():0;if(extra<0||extra>ForgeRules.SLOTS-130)throw new IOException("Sai ô rèn mở rộng");for(int i=130;i<130+extra;i++)offlineRanks[i]=Math.min(ForgeRules.MAX_RANK,in.readUnsignedByte());for(int i=130;i<130+extra;i++)offlineProgress[i]=in.readUnsignedShort();}}r.closeRecordStore();}catch(Exception ignored){}}
 void save(){if(c.onlineAccount())return;try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);o.writeInt(784);o.writeInt(offlineStones);o.writeBoolean(offlineClear);for(int i=0;i<130;i++)o.writeByte(offlineRanks[i]);for(int i=0;i<130;i++)o.writeShort(offlineProgress[i]);for(int i=0;i<6;i++)o.writeInt(offlineMaterials[i]);writeExtra(o);o.close();RecordStore r=RecordStore.openRecordStore("gunny-economy780",true);byte[] data=b.toByteArray();if(r.getNumRecords()==0)r.addRecord(data,0,data.length);else r.setRecord(1,data,0,data.length);r.closeRecordStore();}catch(Exception ignored){}}
 void read(DataInputStream in)throws IOException{onlineStones=in.readInt();onlineClear=in.readBoolean();if(onlineStones<0)throw new IOException("Sai số đá");for(int i=0;i<ForgeRules.SLOTS;i++){onlineRanks[i]=in.readUnsignedByte();if(onlineRanks[i]>ForgeRules.MAX_RANK)throw new IOException("Sai cấp rèn");}for(int i=0;i<ForgeRules.SLOTS;i++){onlineProgress[i]=in.readUnsignedShort();if(onlineRanks[i]>=ForgeRules.MAX_RANK||onlineProgress[i]>=ForgeRules.cost(onlineRanks[i]))onlineProgress[i]=0;}if(in.available()>=24)for(int i=0;i<6;i++)onlineMaterials[i]=in.readInt();if(in.available()>=9){wings=in.readInt();wingEquipped=in.readBoolean();vipSpears=in.readInt();}if(in.available()>=2){testCheats=in.readBoolean();testGod=in.readBoolean();}if(in.available()>=20){giftLevel=in.readInt();giftBags=in.readInt();vipTickets=in.readInt();vipUntil=in.readLong();}loaded=true;}
 int[] bonuses(){return ForgeRules.equipped(ranks(),c.gender,c.wornMask,c.equipped,c.skin,c.look);}
 boolean buy(int quantity){if(c.onlineAccount())return false;if(quantity<1||quantity>1000||c.shoppingMoney<quantity*80||offlineStones>999999-quantity){c.message("Chưa đủ tiền hoặc số lượng không hợp lệ");return false;}c.shoppingMoney-=quantity*80;offlineStones+=quantity;c.inventory.save();c.saveSettings();save();return true;}
 boolean buyMaterial(int type,int quantity){
  if(c.onlineAccount())return false;
  int cost=ForgeRules.price(type)*quantity;
  if(type<0||type>6||quantity<1||quantity>1000||c.shoppingMoney<cost||material(type)>999999-quantity){
   c.message("Chưa đủ tiền hoặc số lượng không hợp lệ");return false;
  }
  c.shoppingMoney-=cost;
  if(type==0)offlineStones+=quantity;else offlineMaterials[type-1]+=quantity;
  c.saveSettings();save();return true;
 }
 boolean forgeChance(int kind,int item,int expected,int grade,int quantity,boolean lucky,boolean protect){return forgeChance(kind,item,expected,grade,quantity,lucky?25:0,protect);}
 boolean forgeChance(int kind,int item,int expected,int grade,int quantity,int luckyPercent,boolean protect){
  if(c.onlineAccount())return false;
  int index=ForgeRules.index(c.gender,kind,item),chance=ForgeRules.chance(expected,grade,quantity,luckyPercent);
  if(!ForgeRules.allowed(kind)||!c.inventory.owns(kind,item)||offlineRanks[index]!=expected||chance==0){
   c.message("Trang bị hoặc cấp rèn đã thay đổi");return false;
  }
  if(material(grade-1)<quantity||(luckyPercent==15||luckyPercent==40)&&material(16)<1||(luckyPercent==25||luckyPercent==40)&&material(5)<1||protect&&material(6)<1){
   c.message("Thiếu đá hoặc bùa đã chọn");return false;
  }
  if(luckyPercent==15||luckyPercent==40)ForgeLocal.ready(c);
  if(grade==1)offlineStones-=quantity;else offlineMaterials[grade-2]-=quantity;
  if(luckyPercent==25||luckyPercent==40)offlineMaterials[4]--;if(luckyPercent==15||luckyPercent==40)supplies.local[5]--;if(protect)offlineMaterials[5]--;
  offlineRanks[index]=ForgeRules.result(expected,random.nextInt(10000)<chance,protect);
  offlineProgress[index]=0;if(luckyPercent==15||luckyPercent==40)ForgeLocal.commit(c);else save();if(offlineRanks[index]>expected){c.quests.refreshLocal();int[] d=new int[QuestData.COUNT];d[QuestData.FORGE]=1;c.quests.local.book.apply(d);c.quests.local.save();}return true;
 }
 boolean fuseStones(int grade,int quantity,int charm){
  if(c.onlineAccount())return false;ForgeLocal.ready(c);
  ForgeExchangeRules.fusion(grade,quantity,charm,grade>=1&&grade<=4?material(grade-1):0,grade>=1&&grade<=4?material(grade):0,supplies.local,c.coins,supplies.settings);
  int successes=0,chance=ForgeExchangeRules.chance(grade,charm,supplies.settings);for(int i=0;i<quantity;i++)if(random.nextInt(10000)<chance)successes++;
  int spent=2*(quantity+successes);if(grade==1)offlineStones-=spent;else offlineMaterials[grade-2]-=spent;
  offlineMaterials[grade-1]+=successes;supplies.local[0]-=quantity;if(charm>0)supplies.local[6]-=quantity;
  c.coins-=quantity*supplies.settings[4];supplies.successes=successes;supplies.attempts=quantity;
  ForgeLocal.commit(c);return true;
 }
 boolean transferForge(int kind,int source,int target,int rank,int progress,int targetRank,int targetProgress){
  if(c.onlineAccount())return false;ForgeLocal.ready(c);
  if(!GarmentCatalog.valid(c.gender,kind,source)||!GarmentCatalog.valid(c.gender,kind,target)||!c.inventory.owns(kind,source)||!c.inventory.owns(kind,target)||kind==0&&(!ShopCatalog.weapon(source)||!ShopCatalog.weapon(target)))throw new IllegalArgumentException("Chưa sở hữu trang bị");
  ForgeExchangeRules.transfer(kind,source,target,rank,progress,targetRank,targetProgress);
  int from=ForgeRules.index(c.gender,kind,source),to=ForgeRules.index(c.gender,kind,target);
  if(offlineRanks[from]!=rank||offlineProgress[from]!=progress||offlineRanks[to]!=targetRank||offlineProgress[to]!=targetProgress)throw new IllegalArgumentException("Cấp rèn đã thay đổi, hãy chọn lại");
  if(c.coins<ForgeExchangeRules.TRANSFER_FEE)throw new IllegalArgumentException("Cần 40.000 xu để dịch chuyển");
  offlineRanks[to]=rank;offlineProgress[to]=0;offlineRanks[from]=1;offlineProgress[from]=0;c.coins-=ForgeExchangeRules.TRANSFER_FEE;ForgeLocal.commit(c);return true;
 }
 boolean forge(int kind,int item,int expected,int expectedProgress){
  return forgeChance(kind,item,expected,1,1,false,false);
 }
}
