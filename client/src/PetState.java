import java.io.*;

/** Shared, deterministic pet inventory. Online mutations run only on the server. */
class PetState {
 static final int VERSION=4;
 final int[] gp=new int[PetPcCatalog.COUNT],hunger=new int[PetPcCatalog.COUNT],stars=new int[PetPcCatalog.COUNT],starExp=new int[PetPcCatalog.COUNT];
 final int[][] equipped=new int[PetPcCatalog.COUNT][4];
 final int[] items=new int[PetItems.COUNT],gear={-1,-1,-1};
 final int[] fragments=new int[PetPcCatalog.COUNT];
 int auxiliary=-1;
 int active=-1;
 PetState(){for(int i=0;i<PetPcCatalog.COUNT;i++){gp[i]=-1;stars[i]=1;}}
 boolean owns(int i){return i>=0&&i<PetPcCatalog.COUNT&&gp[i]>=0;}
 int level(int i){return owns(i)?PetPcCatalog.level(gp[i]):1;}
 boolean empty(){for(int i=0;i<PetPcCatalog.COUNT;i++)if(owns(i))return false;return true;}
 void write(DataOutputStream out)throws IOException{write(out,true);}
 void write(DataOutputStream out,boolean modern)throws IOException{
  out.writeInt(modern?VERSION:3);out.writeInt(PetPcCatalog.COUNT);out.writeInt(active);
  for(int i=0;i<PetPcCatalog.COUNT;i++){out.writeInt(gp[i]);out.writeInt(hunger[i]);for(int j=0;j<4;j++)out.writeInt(equipped[i][j]);}
  for(int i=0;i<PetPcCatalog.COUNT;i++){out.writeInt(stars[i]);out.writeInt(starExp[i]);}
  out.writeInt(items.length);for(int i=0;i<items.length;i++)out.writeInt(items[i]);
  for(int i=0;i<3;i++)out.writeInt(gear[i]);
  if(modern){out.writeInt(auxiliary);for(int i=0;i<fragments.length;i++)out.writeInt(fragments[i]);}
 }
 void writeLegacy(DataOutputStream out)throws IOException{
  out.writeInt(2);out.writeInt(active<4?active:-1);
  for(int i=0;i<4;i++){out.writeInt(Math.min(gp[i],PetPcCatalog.XP[49]));out.writeInt(hunger[i]);for(int j=0;j<4;j++)out.writeInt(equipped[i][j]);}
  for(int i=0;i<4;i++){out.writeInt(stars[i]);out.writeInt(starExp[i]);}
  out.writeInt(22);for(int i=0;i<22;i++)out.writeInt(items[i]);
  for(int i=0;i<3;i++)out.writeInt(gear[i]<22?gear[i]:-1);
 }
 byte[] encode()throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);write(o);o.close();return b.toByteArray();}
 void decode(byte[] b)throws IOException{PetState p=new PetState();DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));p.read(in);if(in.available()!=0)throw new IOException("Pet trailing bytes");copy(p);}
 void read(DataInputStream in)throws IOException{
  int v=in.readInt();if(v!=1&&v!=2&&v!=3&&v!=VERSION)throw new IOException("Pet version");int count=v>=3?in.readInt():4;if(count!=4&&count!=PetPcCatalog.COUNT)throw new IOException("Pet count");active=in.readInt();
  for(int i=0;i<count;i++){gp[i]=in.readInt();hunger[i]=in.readInt();for(int j=0;j<4;j++)equipped[i][j]=in.readInt();}
  if(v>=2){for(int i=0;i<count;i++){stars[i]=in.readInt();starExp[i]=in.readInt();}int itemCount=in.readInt();if(itemCount!=22&&itemCount!=85&&itemCount!=items.length)throw new IOException("Pet item catalog");for(int i=0;i<items.length;i++)items[i]=0;for(int i=0;i<itemCount;i++)items[i]=in.readInt();for(int i=0;i<3;i++)gear[i]=in.readInt();}
  auxiliary=-1;for(int i=0;i<fragments.length;i++)fragments[i]=0;if(v>=4){auxiliary=in.readInt();for(int i=0;i<fragments.length;i++)fragments[i]=in.readInt();}
  if(v==1)for(int i=0;i<count;i++)stars[i]=PetFullCatalog.STAR[i];
  validate();
 }
 void copy(PetState p){active=p.active;auxiliary=p.auxiliary;System.arraycopy(p.fragments,0,fragments,0,fragments.length);for(int i=0;i<PetPcCatalog.COUNT;i++){gp[i]=p.gp[i];hunger[i]=p.hunger[i];stars[i]=p.stars[i];starExp[i]=p.starExp[i];System.arraycopy(p.equipped[i],0,equipped[i],0,4);}System.arraycopy(p.items,0,items,0,items.length);System.arraycopy(p.gear,0,gear,0,3);}
 void validate()throws IOException{
  if(auxiliary!=-1&&!AngelRules.stock(auxiliary))throw new IOException("Pet auxiliary");for(int i=0;i<fragments.length;i++)if(fragments[i]<0||fragments[i]>999999)throw new IOException("Pet fragments");
  if(active< -1||active>=PetPcCatalog.COUNT||active>=0&&!owns(active))throw new IOException("Pet active");
  for(int i=0;i<PetPcCatalog.COUNT;i++){
   if(gp[i]<-1||gp[i]>PetPcCatalog.XP[PetPcCatalog.MAX_LEVEL-1]||hunger[i]<0||hunger[i]>10000||stars[i]<1||stars[i]>5||starExp[i]<0||starExp[i]>=20000)throw new IOException("Pet range");
   for(int j=0;j<4;j++){int id=equipped[i][j];if(id!=0&&(!owns(i)||j>=PetPcCatalog.slots(level(i))||!PetPcCatalog.knows(i,level(i),id)))throw new IOException("Pet skill");for(int k=0;k<j;k++)if(id!=0&&id==equipped[i][k])throw new IOException("Pet duplicate skill");}
  }
  for(int i=0;i<items.length;i++)if(items[i]<0||items[i]>999999)throw new IOException("Pet item range");
  for(int i=0;i<3;i++)if(gear[i]!=-1&&(gear[i]<4||gear[i]>=items.length||PetItems.SLOT[gear[i]]!=i))throw new IOException("Pet gear");
 }
 // Return the resulting wallet; never accept GP, stats or counts supplied by the client.
 int change(String op,int pet,int item,int quantity,int ownerLevel,int wallet){
  if(op.equals("aux")){int id=item==255?-1:item;if(id!=-1&&!AngelRules.stock(id))throw new IllegalArgumentException("Sai đạo cụ VK phụ.");auxiliary=id;return wallet;}
  if(op.equals("fragmentgrant")){if(pet<0||pet>=fragments.length||quantity<1||quantity>1000||fragments[pet]>999999-quantity)throw new IllegalArgumentException("Sai số mảnh.");fragments[pet]+=quantity;return wallet;}
  if(op.equals("fragmentexchange")){if(pet<0||pet>=fragments.length||!owns(pet)||item!=0||quantity<1||quantity>1249||fragments[pet]<quantity)throw new IllegalArgumentException("Chỉ đổi mảnh dư của Pet đã sở hữu.");fragments[pet]-=quantity;return wallet;}
  if(op.equals("fragmentbuy")){if(pet<0||pet>=fragments.length||quantity<1||quantity>1000||fragments[pet]>999999-quantity||wallet<quantity*125)throw new IllegalArgumentException("Không đủ tiền hoặc sai số mảnh.");fragments[pet]+=quantity;return wallet-quantity*125;}
  if(op.equals("adopt")){if(pet<0||pet>=fragments.length||owns(pet))throw new IllegalArgumentException("Pet không hợp lệ hoặc đã sở hữu.");if(fragments[pet]<10)throw new IllegalArgumentException("Cần đủ 10 mảnh của pet này.");fragments[pet]-=10;gp[pet]=0;stars[pet]=1;starExp[pet]=0;hunger[pet]=10000;int[] learned=PetPcCatalog.learned(pet,1);equipped[pet][0]=learned.length==0?0:learned[0];return wallet;}
  if(ownerLevel<PetPcCatalog.UNLOCK)throw new IllegalArgumentException("Thú cưng mở ở cấp 25.");
  if(op.equals("buy")){
   if(item<0||item>=items.length||quantity<1||quantity>1000||items[item]>999999-quantity)throw new IllegalArgumentException("Sai số lượng.");
   int cost=PetItems.PRICE[item]*quantity;if(wallet<cost)throw new IllegalArgumentException("Không đủ tiền mua sắm.");items[item]+=quantity;return wallet-cost;
  }
  if(pet<0||pet>=PetPcCatalog.COUNT)throw new IllegalArgumentException("Sai thú cưng.");
  if(!owns(pet))throw new IllegalArgumentException("Chưa nhận nuôi thú cưng.");
  if(op.equals("battle")){hunger[pet]=Math.max(0,hunger[pet]-40);return wallet;}
  if(op.equals("toggle")){active=active==pet?-1:pet;return wallet;}
  if(op.equals("feed")){
   if(!PetItems.food(item)||quantity<1||quantity>1000||items[item]<quantity)throw new IllegalArgumentException("Không đủ thức ăn.");
   int cap=PetPcCatalog.XP[Math.min(PetPcCatalog.MAX_LEVEL,ownerLevel)-1];
   if(gp[pet]>=cap&&hunger[pet]>=10000)throw new IllegalArgumentException("Pet đã đủ EXP và vui vẻ.");
   int need=Math.max((Math.max(0,cap-gp[pet])+PetItems.EXP[item]-1)/PetItems.EXP[item],(10000-hunger[pet]+PetItems.HUNGER[item]-1)/PetItems.HUNGER[item]);
   int used=Math.min(quantity,need);int before=level(pet);
   gp[pet]=(int)Math.min(cap,(long)gp[pet]+(long)used*PetItems.EXP[item]);hunger[pet]=Math.min(10000,hunger[pet]+used*PetItems.HUNGER[item]);items[item]-=used;upgradeSkills(pet,before);return wallet;
  }
  if(op.equals("skill")){
   if(item<0||item>=PetPcCatalog.slots(level(pet))||!PetPcCatalog.knows(pet,level(pet),quantity))throw new IllegalArgumentException("Kỹ năng chưa mở.");
   int old=equipped[pet][item];for(int i=0;i<4;i++)if(equipped[pet][i]==quantity)equipped[pet][i]=0;equipped[pet][item]=old==quantity?0:quantity;return wallet;
  }
  if(op.equals("gear")){
   if(item<4||item>=items.length||PetItems.SLOT[item]<0)throw new IllegalArgumentException("Sai trang bị Pet.");int slot=PetItems.SLOT[item];
   if(gear[slot]==item){if(items[item]>=999999)throw new IllegalArgumentException("Túi đã đầy.");items[item]++;gear[slot]=-1;return wallet;}
   if(level(pet)<PetItems.LEVEL[item])throw new IllegalArgumentException("Pet cần Lv"+PetItems.LEVEL[item]+".");
   if(items[item]<1)throw new IllegalArgumentException("Chưa có trang bị này.");
   int old=gear[slot];if(old>=0&&items[old]>=999999)throw new IllegalArgumentException("Túi đã đầy.");items[item]--;if(old>=0)items[old]++;gear[slot]=item;return wallet;
  }
  if(op.equals("star")){
   if(stars[pet]>=4)throw new IllegalArgumentException("SRC hiện có công thức nâng đến 4 sao.");
   if(quantity<1||quantity>1000||items[PetItems.DEW]<quantity)throw new IllegalArgumentException("Cần Linh Lộ Đơn.");
   int used=Math.min(quantity,(starCap(pet)-starExp[pet]+9)/10);items[PetItems.DEW]-=used;starExp[pet]+=used*10;
   if(starExp[pet]>=starCap(pet)){stars[pet]++;starExp[pet]=0;}return wallet;
  }
  throw new IllegalArgumentException("Lệnh Pet không hợp lệ.");
 }
 int starCap(int pet){return stars[pet]==1?480:stars[pet]==2?2000:20000;}
 void upgradeSkills(int pet,int oldLevel){if(level(pet)==oldLevel)return;for(int j=0;j<4;j++){int id=equipped[pet][j];if(id==0||PetPcCatalog.knows(pet,level(pet),id))continue;int replacement=id;for(int pass=0;pass<PetPcCatalog.RULES.length&&!PetPcCatalog.knows(pet,level(pet),replacement);pass++){int before=replacement;for(int k=0;k<PetPcCatalog.RULES.length;k++){int[] r=PetPcCatalog.RULES[k];if(r[0]!=PetPcCatalog.tree(pet)||r[1]>level(pet))continue;for(int h=3;h<r.length;h++)if(r[h]==replacement){replacement=r[2];break;}}if(before==replacement)break;}if(!PetPcCatalog.knows(pet,level(pet),replacement))replacement=0;for(int h=0;h<4;h++)if(h!=j&&equipped[pet][h]==replacement)replacement=0;equipped[pet][j]=replacement;}}
 // Original UsersPetInfo.BuildProp: growth changes at level 30 and 50. Fixed
 // midpoint rolls keep Offline/Online reproducible instead of rerolling on login.
 int stat(int pet,int stat){
  if(!owns(pet)||stat<0||stat>4)return 0;int lv=level(pet);int result=growthStat(pet,stat,lv,stars[pet]);if(hunger[pet]<8000)result=result*80/100;
  if(stat>0)for(int i=0;i<3;i++)if(gear[i]>=0&&lv>=PetItems.LEVEL[gear[i]])result+=PetItems.STATS[gear[i]][stat-1];return result;
 }
 static int growthStat(int pet,int stat,int lv,int star){
  int base=PetFullGrowth.BASE[pet][star-1][stat],grow=PetFullGrowth.GROW[pet][star-1][stat];
  long v=(long)base*4+(long)Math.min(29,lv-1)*grow*4+(long)Math.min(20,Math.max(0,lv-30))*grow*(stat==0?8:6)+(long)Math.max(0,lv-50)*grow*(stat==0?16:9);
  return (int)(((v+39)/40)/10);
 }
}
