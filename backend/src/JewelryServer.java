import java.io.*;import java.util.*;
final class JewelryServer {
 static final class Rejected extends IllegalArgumentException{
  Rejected(String m){super("JEWEL_REJECT:"+message(m));}
  static String message(String m){return m.contains("shopping money")?"Chưa đủ tiền mua sắm":m.contains("Missing stones")?"Thiếu đá hoặc bùa đã chọn":m.contains("bag full")?"Túi trang sức đầy":m.contains("forge")?"Cấp rèn đã thay đổi hoặc thiếu nguyên liệu":m.contains("category")?"Không đúng loại trang sức":m;}
 }
 static void hydrate(CloudStore.Profile p,Map<String,Object> row)throws IOException{
  if(!row.containsKey("jewelry_items"))return;
  p.jewelrySupported=true;List<?> ids=(List<?>)row.get("jewelry_items"),ranks=(List<?>)row.get("jewelry_ranks"),gear=(List<?>)row.get("jewelry_equipped");
  if(ids.size()!=JewelryState.CAPACITY||ranks.size()!=ids.size()||gear.size()!=5)throw new IOException("Jewelry profile");
  for(int i=0;i<ids.size();i++){p.jewelry.ids[i]=((Number)ids.get(i)).intValue();p.jewelry.rank[i]=((Number)ranks.get(i)).intValue();}for(int i=0;i<5;i++)p.jewelry.gear[i]=((Number)gear.get(i)).intValue();p.jewelry.validate();
 }
 static int[] stock(CloudStore.Profile p){return new int[]{p.stones,p.craftStones[0],p.craftStones[1],p.craftStones[2],p.craftStones[3],p.luckyCharms,p.protectionCharms,p.forgeSupplies[5]};}
 static void setStock(CloudStore.Profile p,int[] s){p.stones=s[0];for(int i=0;i<4;i++)p.craftStones[i]=s[i+1];p.luckyCharms=s[5];p.protectionCharms=s[6];p.forgeSupplies[5]=s[7];}
 static void handle(GunnyServer server,GunnyServer.Session session,String action,DataInputStream in,DataOutputStream out)throws Exception{
  if(action.equals("jeweldo")){
   if(session.room!=0)throw new Rejected("Thay hoặc rèn trang sức ở đại sảnh trước khi vào phòng.");
   String op=in.readUTF();int item=in.readShort(),quantity=in.readUnsignedShort(),slot=in.readByte(),rank=in.readUnsignedByte(),grade=in.readUnsignedByte(),stones=in.readUnsignedByte(),lucky=in.readUnsignedByte();boolean protect=in.readBoolean();String key=in.readUTF();
   if(!Set.of("buy","equip","forge").contains(op)||key.length()<1||key.length()>110)throw new Rejected("Lệnh trang sức không hợp lệ");
   if(op.equals("buy")){if(item<0||item>=JewelryCatalog.COUNT)throw new Rejected("Không có trang sức");item=JewelryCatalog.IDS[item];}
   Map<String,Object> data=new LinkedHashMap<>();data.put("item",item);data.put("quantity",quantity);data.put("slot",slot);data.put("rank",rank);data.put("grade",grade);data.put("stones",stones);data.put("lucky",lucky);data.put("protect",protect);
   session.profile=server.store.jewelry(session.id,op,data,key);
  }else session.profile=server.store.profile(session.id);
  if(!session.profile.jewelrySupported)throw new Rejected("Máy chủ cần cập nhật GUNNY-ALL.sql để mở Trang sức");
  session.profile.jewelry.write(out);out.writeInt(session.profile.shoppingMoney);for(int n:stock(session.profile))out.writeInt(n);
 }
}
