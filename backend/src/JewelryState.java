import java.io.*;
/** Stable template IDs and independent copies for two rings and two bracelets. */
final class JewelryState {
 static final int CAPACITY=192;
 final int[] ids=new int[CAPACITY],rank=new int[CAPACITY],gear={-1,-1,-1,-1,-1};
 JewelryState copy(){JewelryState s=new JewelryState();System.arraycopy(ids,0,s.ids,0,CAPACITY);System.arraycopy(rank,0,s.rank,0,CAPACITY);System.arraycopy(gear,0,s.gear,0,5);return s;}
 int catalog(int instance){return instance>=0&&instance<CAPACITY?JewelryCatalog.index(ids[instance]):-1;}
 int type(int instance){int i=catalog(instance);return i<0?-1:JewelryCatalog.CAT[i];}
 int worn(int instance){for(int i=0;i<5;i++)if(gear[i]==instance)return i;return -1;}
 static int category(int slot){return slot<2?9:slot<4?8:14;}
 static String slotName(int slot){return slot<2?"Nhẫn "+(slot+1):slot<4?"Vòng "+(slot-1):"Dây chuyền";}
 int stat(int instance,int s){int i=catalog(instance);return i<0?0:JewelryCatalog.stat(i,rank[instance],s);}
 int total(int s){int n=0;for(int i=0;i<5;i++)if(gear[i]>=0)n+=stat(gear[i],s);return n;}
 int buy(int item,int quantity,int money){
  if(item<0||item>=JewelryCatalog.COUNT||quantity<1||quantity>CAPACITY)throw new IllegalArgumentException("Sai số lượng trang sức");
  int free=0;for(int i=0;i<CAPACITY;i++)if(ids[i]==0)free++;
  if(free<quantity)throw new IllegalArgumentException("Túi trang sức không đủ ô trống");
  int cost=JewelryCatalog.PRICE[item]*quantity;if(money<cost)throw new IllegalArgumentException("Chưa đủ tiền mua sắm");
  for(int i=0;i<CAPACITY&&quantity>0;i++)if(ids[i]==0){ids[i]=JewelryCatalog.IDS[item];rank[i]=0;quantity--;}
  return money-cost;
 }
 void equip(int instance,int slot,int level){
  if(slot<0||slot>=5)throw new IllegalArgumentException("Sai ô trang bị");
  if(instance<0){gear[slot]=-1;return;}
  int i=catalog(instance);if(i<0||JewelryCatalog.CAT[i]!=category(slot))throw new IllegalArgumentException("Không đúng loại trang sức");
  if(level<JewelryCatalog.LEVEL[i])throw new IllegalArgumentException("Chưa đủ cấp nhân vật");
  int old=worn(instance);if(old>=0)gear[old]=-1;gear[slot]=instance;
 }
 boolean forge(int instance,int expected,int grade,int quantity,int lucky,boolean protect,int roll,int[] stock){
  if(catalog(instance)<0||rank[instance]!=expected||expected>=15)throw new IllegalArgumentException("Trang sức hoặc cấp rèn đã thay đổi");
  int chance=ForgeRules.chance(expected,grade,quantity,lucky);
  if(chance<=0||roll<0||roll>=10000||stock.length!=8)throw new IllegalArgumentException("Sai thông số cường hóa");
  if(stock[grade-1]<quantity||(lucky==15||lucky==40)&&stock[7]<1||(lucky==25||lucky==40)&&stock[5]<1||protect&&stock[6]<1)throw new IllegalArgumentException("Thiếu đá hoặc bùa đã chọn");
  stock[grade-1]-=quantity;if(lucky==15||lucky==40)stock[7]--;if(lucky==25||lucky==40)stock[5]--;if(protect)stock[6]--;
  boolean success=roll<chance;rank[instance]=ForgeRules.result(expected,success,protect);return success;
 }
 void validate()throws IOException{
  for(int i=0;i<CAPACITY;i++)if(ids[i]!=0&&catalog(i)<0||rank[i]<0||rank[i]>15||ids[i]==0&&rank[i]!=0)throw new IOException("Sai túi trang sức");
  for(int s=0;s<5;s++)if(gear[s]!=-1){if(catalog(gear[s])<0||type(gear[s])!=category(s))throw new IOException("Sai ô trang sức");for(int j=0;j<s;j++)if(gear[j]==gear[s])throw new IOException("Trùng bản trang sức");}
 }
 void write(DataOutputStream out)throws IOException{validate();out.writeInt(0x4a575231);out.writeShort(CAPACITY);for(int i=0;i<CAPACITY;i++){out.writeInt(ids[i]);out.writeByte(rank[i]);}for(int i=0;i<5;i++)out.writeShort(gear[i]+1);}
 byte[] encode()throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();write(new DataOutputStream(b));return b.toByteArray();}
 void read(DataInputStream in)throws IOException{
  JewelryState next=new JewelryState();if(in.readInt()!=0x4a575231)throw new IOException("Phiên bản trang sức");int n=in.readUnsignedShort();if(n<1||n>CAPACITY)throw new IOException("Túi trang sức");
  for(int i=0;i<n;i++){next.ids[i]=in.readInt();next.rank[i]=in.readUnsignedByte();}for(int i=0;i<5;i++)next.gear[i]=in.readUnsignedShort()-1;next.validate();
  System.arraycopy(next.ids,0,ids,0,CAPACITY);System.arraycopy(next.rank,0,rank,0,CAPACITY);System.arraycopy(next.gear,0,gear,0,5);
 }
 void decode(byte[] b)throws IOException{DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));JewelryState n=new JewelryState();n.read(in);if(in.available()!=0)throw new IOException("Dữ liệu trang sức dư");System.arraycopy(n.ids,0,ids,0,CAPACITY);System.arraycopy(n.rank,0,rank,0,CAPACITY);System.arraycopy(n.gear,0,gear,0,5);}
}
