import java.io.*;

/** Shared, authoritative rules for the extended battle loadout. ID 6 stays empty. */
final class BattleProps {
 static final int PIERCE=7,WIND=8,NUCLEAR=9,HOLY=10,PURITY=11,SLAY=12,SHIELD=13;
 static final String[] DETAILS={"Ẩn nhân vật trong 2 lượt.","Đạn tiếp theo đóng băng mục tiêu.",
  "Hồi 10% HP tối đa cho các đồng minh còn sống.","Ẩn cả đội trong 2 lượt.","Đạn tự điều chỉnh hướng khi gần mục tiêu.","Tăng 50 điểm nộ.","Ô trống",
  "Đạn trong lượt bỏ qua hộ giáp. Không dùng với bay / đạn băng.",
  "Đảo hướng gió, giữ nguyên độ mạnh. Gió lặng không dùng được.",
  "Thay đạn trong lượt bằng Nguyên tử, nổ rộng và đào đất. Không dùng chung bất kỳ buff khác trong lượt.",
  "Hồi 3.000 HP cho bản thân khi mất máu, tối đa bằng HP tối đa. Không dùng chung buff khác trong lượt.",
  "Tạm tăng 1.000 hộ giáp đến đầu lượt kế của bản thân. Không dùng chung buff khác trong lượt.",
  "Tăng 1.000 sát thương gốc của các phát bắn trong lượt hiện tại. Không dùng chung buff khác trong lượt.",
  "Tạm tăng 250 hộ giáp đến đầu lượt kế của bản thân.","Ném trúng đồng đội đã ngã để hồi sinh 75% HP tối đa."};
 static boolean valid(int id){return id>=0&&id<Battle.ITEM_COST.length&&id!=Battle.EMPTY_ITEM;}
 static int availableCount(){return Battle.ITEM_COST.length-1;}
 static int availableId(int index){return index<6?index:index+1;}
 static int availableIndex(int id){return id<6?id:id-1;}
 static boolean angel(int id){return AngelRules.is(id);}
 static boolean angelUsed(Battle b){
  if(b.nuclearShot)return true;
  // Turn history is part of every snapshot; itemUsed persists for the match.
  for(int i=0;i<b.usedPropCount;i++)if(angel(b.usedPropHistory[i]-11)||b.usedPropHistory[i]==20)return true;
  return false;
 }
 static boolean turnBuff(Battle b){
  return b.usedPropCount>0||b.extra>0||b.triple||b.boost>0||b.pow||b.fly
    ||b.freezeShot||b.piercingShot||b.nuclearShot||b.units[b.active].assist;
 }
 static final String ANGEL_ONLY="Không ghép Nguyên tử / Thiên sứ với buff khác trong một lượt.";
 static String blocked(Battle b,int actor,int id){
  Battle.Unit u=b.units[actor];
  if((angel(id)||id==NUCLEAR)&&turnBuff(b)||!angel(id)&&id!=NUCLEAR&&angelUsed(b))return ANGEL_ONLY;
  if(AngelRules.stock(id)&&u.angelCounts[AngelRules.index(id)]<1)return "Không có vật phẩm này.";
  if(id==WIND&&b.wind==0)return "Gió đang lặng, chưa cần đảo gió.";
  if(id==PIERCE&&(b.piercingShot||b.fly||b.freezeShot))return "Xuyên giáp đã bật hoặc đang dùng bay / đạn băng.";
  if(id==NUCLEAR&&(b.nuclearShot||b.pow||b.fly||b.freezeShot))return "Nguyên tử đã bật hoặc đang dùng POW / bay / đạn băng.";
  if(id==SHIELD&&u.armorBuff>=250)return "Bạn đã có hộ giáp bằng hoặc mạnh hơn.";
  if(id==SLAY&&(u.attackBuff>0||b.fly||b.freezeShot))return "Thiên sứ sát đã bật hoặc đang dùng bay / đạn băng.";
  return null;
 }
 static boolean apply(Battle b,int id){
  if(blocked(b,b.active,id)!=null)return false;
  Battle.Unit u=b.units[b.active];
  if(angel(id))return AngelRules.arm(b,id);
  if(id==PIERCE){if(b.piercingShot||b.fly||b.freezeShot)return false;b.piercingShot=true;}
  else if(id==WIND){if(b.wind==0)return false;b.lastWind=b.wind;b.wind=-b.wind;}
  else if(id==NUCLEAR){if(b.nuclearShot||b.pow||b.fly||b.freezeShot)return false;b.nuclearShot=true;}
  else if(id==SHIELD){int amount=250;if(u.armorBuff>=amount)return false;u.armorBuff=amount;u.armorItem=id;}
  else return false;
  return true;
 }
 static void reset(Battle b){for(int i=0;i<b.units.length;i++){Battle.Unit u=b.units[i];u.armorBuff=u.attackBuff=u.armorItem=u.propHeal=0;}}
 static void turn(Battle b,int actor){
  for(int i=0;i<b.units.length;i++)b.units[i].attackBuff=0;
  b.units[actor].armorBuff=b.units[actor].armorItem=0;
 }
 static void write(DataOutputStream out,Battle b)throws IOException{
  out.writeByte(3);out.writeByte(b.unitCount);out.writeByte(b.angelShot);out.writeBoolean(b.angelFired);out.writeBoolean(b.piercingShot);out.writeBoolean(b.nuclearShot);
  for(int i=0;i<b.unitCount;i++){Battle.Unit u=b.units[i];out.writeShort(u.armorBuff);out.writeShort(u.attackBuff);out.writeByte(u.armorItem);out.writeShort(u.propHeal);out.writeByte(u.angelHolding);for(int k=0;k<AngelRules.COUNT;k++)out.writeInt(u.angelCounts[k]);out.writeShort(u.angelShield);out.writeByte(u.angelHoly);out.writeByte(u.angelSlay);out.writeBoolean(u.angelSlayActive);}
  for(int i=0;i<b.ballCount;i++){out.writeBoolean(b.balls[i].pierce);out.writeBoolean(b.balls[i].nuclear);out.writeByte(b.balls[i].angel);}
  for(int i=0;i<b.blastCount;i++){out.writeBoolean(b.blasts[i].nuclear);out.writeByte(b.blasts[i].angel);}
 }
 static void read(DataInputStream in,Battle b)throws IOException{
  if(in.readUnsignedByte()!=3||in.readUnsignedByte()!=b.unitCount)throw new IOException("Sai trạng thái đạo cụ.");
  b.angelShot=in.readUnsignedByte();b.angelFired=in.readBoolean();if(b.angelShot!=0&&!AngelRules.is(b.angelShot))throw new IOException("Sai Thiên sứ");
  b.piercingShot=in.readBoolean();b.nuclearShot=in.readBoolean();
  for(int i=0;i<b.unitCount;i++){
   Battle.Unit u=b.units[i];int armor=in.readUnsignedShort(),attack=in.readUnsignedShort(),item=in.readUnsignedByte(),heal=in.readUnsignedShort();
   if((armor!=0&&armor!=250&&armor!=1000)||(attack!=0&&attack!=1000)||(item!=0&&item!=PURITY&&item!=SHIELD))throw new IOException("Sai buff Thiên sứ.");
   u.armorBuff=armor;u.attackBuff=attack;u.armorItem=item;u.propHeal=heal;u.angelHolding=in.readUnsignedByte();for(int k=0;k<AngelRules.COUNT;k++){u.angelCounts[k]=in.readInt();if(u.angelCounts[k]<0||u.angelCounts[k]>999999)throw new IOException("Sai túi Thiên sứ");}u.angelShield=in.readUnsignedShort();u.angelHoly=in.readUnsignedByte();u.angelSlay=in.readUnsignedByte();u.angelSlayActive=in.readBoolean();if(u.angelShield>1000||u.angelHoly>2||u.angelSlay>1||(u.angelHolding!=0&&!AngelRules.is(u.angelHolding)))throw new IOException("Sai trạng thái Thiên sứ");
  }
  for(int i=0;i<b.ballCount;i++){b.balls[i].pierce=in.readBoolean();b.balls[i].nuclear=in.readBoolean();b.balls[i].angel=in.readUnsignedByte();if(b.balls[i].angel!=0&&!AngelRules.is(b.balls[i].angel))throw new IOException("Sai đạn Thiên sứ");}
  for(int i=0;i<b.blastCount;i++){b.blasts[i].nuclear=in.readBoolean();b.blasts[i].angel=in.readUnsignedByte();if(b.blasts[i].angel!=0&&!AngelRules.is(b.blasts[i].angel))throw new IOException("Sai hiệu ứng Thiên sứ");}
 }
}
