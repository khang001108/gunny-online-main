import java.io.*;

/** Shared, authoritative rules for the extended battle loadout. ID 6 stays empty. */
final class BattleProps {
 static final int PIERCE=7,WIND=8,NUCLEAR=9,HOLY=10,PURITY=11,SLAY=12,SHIELD=13,AEGIS=15;
 static final String[] DETAILS={"Ẩn nhân vật trong 2 lượt.","Đạn tiếp theo đóng băng mục tiêu.",
  "Hồi 10% HP tối đa cho các đồng minh còn sống.","Ẩn cả đội trong 2 lượt.","Đạn tự điều chỉnh hướng khi gần mục tiêu.","Tăng 50 điểm nộ.","Ô trống",
  "Đạn trong lượt bỏ qua hộ giáp. Không dùng với bay / đạn băng.",
  "Đảo hướng gió, giữ nguyên độ mạnh. Gió lặng không dùng được.",
  "Thay đạn trong lượt bằng Nguyên tử, nổ rộng và đào đất. Không dùng chung bất kỳ buff khác trong lượt.",
  "Hồi 20% HP tối đa (tối đa 3.000) mỗi lượt trong 2 lượt. Không dùng chung buff khác trong lượt.",
  "Hấp thụ 15% HP tối đa (tối đa 1.000 sát thương) đến khi hết giáp. Không dùng chung buff khác trong lượt.",
  "Tăng 50% sát thương gốc (tối đa 1.000) của các phát bắn trong lượt nhận buff. Không dùng chung buff khác trong lượt.",
  "Tăng 1.000 hộ giáp trong lượt hiện tại và lượt kế của bản thân.","Ném trúng đồng đội đã ngã để hồi sinh 75% HP tối đa.","Chặn hoàn toàn 3 viên / tia đạn trúng người. Không tính theo lượt người chơi. Nhận từ túi phó bản Lv1-4 (1-4%) hoặc hộp đạo cụ (1%)."};
 static boolean valid(int id){return id>=0&&id<Battle.ITEM_COST.length&&id!=Battle.EMPTY_ITEM;}
 static int availableCount(){return Battle.ITEM_COST.length-1;}
 static int availableId(int index){return index<6?index:index+1;}
 static int availableIndex(int id){return id<6?id:id-1;}
 static boolean angel(int id){return AngelRules.is(id);}
 static boolean angelUsed(Battle b){return exclusiveUsed(b);}
 static boolean exclusiveItem(int id){return id==1||angel(id)||id==NUCLEAR;}
 static boolean propBlocked(Battle b,int id){return exclusiveUsed(b)||id==4&&turnBuff(b);}
 static boolean exclusiveUsed(Battle b){
  if(PetCombat.exclusive(b)||b.fly||b.freezeShot||b.angelShot>0||b.nuclearShot)return true;
  // Turn history is part of every snapshot; itemUsed persists for the match.
  for(int i=0;i<b.usedPropCount;i++)if(b.usedPropHistory[i]==4||exclusiveItem(b.usedPropHistory[i]-11))return true;
  return false;
 }
 static boolean turnBuff(Battle b){
  return b.usedPropCount>0||b.extra>0||b.triple||b.boost>0||b.pow||b.fly
    ||b.freezeShot||b.piercingShot||b.nuclearShot||b.units[b.active].assist;
 }
 static final String ANGEL_ONLY="Đạo cụ ném dùng riêng một lượt, không ghép buff hoặc đổi vũ khí.";
 static String blocked(Battle b,int actor,int id){
  Battle.Unit u=b.units[actor];
  if(exclusiveItem(id)&&turnBuff(b)||exclusiveUsed(b))return ANGEL_ONLY;
  if(AngelRules.stock(id)&&u.angelCounts[AngelRules.index(id)]<1)return "Không có vật phẩm này.";
  if(AngelRules.stock(id)&&id!=AEGIS&&id!=SHIELD&&u.propCooldown[id]>0)return "Đạo cụ cần chờ "+u.propCooldown[id]+" lượt nữa.";
  if(id==WIND&&b.wind==0)return "Gió đang lặng, chưa cần đảo gió.";
  if(id==PIERCE&&(b.piercingShot||b.fly||b.freezeShot))return "Xuyên giáp đã bật hoặc đang dùng bay / đạn băng.";
  if(id==NUCLEAR&&(b.nuclearShot||b.pow||b.fly||b.freezeShot))return "Nguyên tử đã bật hoặc đang dùng POW / bay / đạn băng.";
  if(id==AEGIS&&u.aegisHits>0)return "Khiên Aegis vẫn còn lượt đỡ đạn.";
  if(id==SHIELD&&u.armorBuff>=1000)return "Bạn đã có hộ giáp bằng hoặc mạnh hơn.";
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
  else if(id==SHIELD){int amount=1000;if(u.armorBuff>=amount)return false;u.armorBuff=amount;u.armorItem=id;u.armorTurns=2;}
  else if(id==AEGIS){u.aegisHits=3;u.aegisTicks=0;u.aegisGuard=u.aegisLeft=false;}
  else return false;
  return true;
 }
 static void guard(Battle.Unit u,int damage){if(damage>0&&u.armorBuff>0)u.guardTicks=30;}
 static void reset(Battle b){for(int i=0;i<b.units.length;i++){Battle.Unit u=b.units[i];u.armorBuff=u.armorTurns=u.attackBuff=u.armorItem=u.propHeal=u.aegisHits=u.aegisTicks=u.guardTicks=0;u.aegisGuard=u.aegisLeft=false;}}
 static void turn(Battle b,int actor){
  for(int i=0;i<b.units.length;i++)b.units[i].attackBuff=0;
  Battle.Unit u=b.units[actor];for(int i=0;i<u.propCooldown.length;i++)if(u.propCooldown[i]>0)u.propCooldown[i]--;if(u.armorTurns>0)u.armorTurns--;if(u.armorTurns==0)u.armorBuff=u.armorItem=0;
 }
 static void write(DataOutputStream out,Battle b)throws IOException{
  out.writeByte(5);out.writeByte(b.unitCount);out.writeByte(b.angelShot);out.writeBoolean(b.angelFired);out.writeBoolean(b.piercingShot);out.writeBoolean(b.nuclearShot);
  for(int i=0;i<b.unitCount;i++){Battle.Unit u=b.units[i];out.writeShort(u.armorBuff);out.writeShort(u.attackBuff);out.writeByte(u.armorItem);out.writeShort(u.propHeal);out.writeByte(u.angelHolding);for(int k=0;k<AngelRules.COUNT;k++)out.writeInt(u.angelCounts[k]);out.writeShort(u.angelShield);out.writeByte(u.angelHoly);out.writeByte(u.angelSlay);out.writeBoolean(u.angelSlayActive);out.writeByte(u.armorTurns);out.writeByte(u.aegisHits);out.writeByte(u.aegisTicks);out.writeByte(u.aegisGuard?(u.aegisLeft?2:1):0);out.writeByte(u.guardTicks);}
  for(int i=0;i<b.ballCount;i++){out.writeBoolean(b.balls[i].pierce);out.writeBoolean(b.balls[i].nuclear);out.writeByte(b.balls[i].angel);}
  for(int i=0;i<b.blastCount;i++){out.writeBoolean(b.blasts[i].nuclear);out.writeByte(b.blasts[i].angel);}
 }
 static void read(DataInputStream in,Battle b)throws IOException{
  if(in.readUnsignedByte()!=5||in.readUnsignedByte()!=b.unitCount)throw new IOException("Sai trạng thái đạo cụ.");
  b.angelShot=in.readUnsignedByte();b.angelFired=in.readBoolean();if(b.angelShot!=0&&!AngelRules.is(b.angelShot))throw new IOException("Sai Thiên sứ");
  b.piercingShot=in.readBoolean();b.nuclearShot=in.readBoolean();
  for(int i=0;i<b.unitCount;i++){
   Battle.Unit u=b.units[i];int armor=in.readUnsignedShort(),attack=in.readUnsignedShort(),item=in.readUnsignedByte(),heal=in.readUnsignedShort();
   if((armor!=0&&armor!=250&&armor!=1000)||(attack!=0&&attack!=1000)||(item!=0&&item!=PURITY&&item!=SHIELD))throw new IOException("Sai buff Thiên sứ.");
   u.armorBuff=armor;u.attackBuff=attack;u.armorItem=item;u.propHeal=heal;u.angelHolding=in.readUnsignedByte();for(int k=0;k<AngelRules.COUNT;k++){u.angelCounts[k]=in.readInt();if(u.angelCounts[k]<0||u.angelCounts[k]>999999)throw new IOException("Sai túi Thiên sứ");}u.angelShield=in.readUnsignedShort();u.angelHoly=in.readUnsignedByte();u.angelSlay=in.readUnsignedByte();u.angelSlayActive=in.readBoolean();u.armorTurns=in.readUnsignedByte();u.aegisHits=in.readUnsignedByte();u.aegisTicks=in.readUnsignedByte();int aegisSide=in.readUnsignedByte();if(aegisSide>2)throw new IOException("Sai hướng Khiên Aegis");u.aegisGuard=aegisSide!=0;u.aegisLeft=aegisSide==2;u.guardTicks=in.readUnsignedByte();if(u.guardTicks>30)throw new IOException("Sai hiệu ứng Guard");if(u.armorTurns>2||u.aegisHits>3||u.aegisTicks>12)throw new IOException("Sai trạng thái Khiên Aegis / phòng hộ");if(u.angelShield>1000||u.angelHoly>2||u.angelSlay>1||(u.angelHolding!=0&&!AngelRules.is(u.angelHolding)))throw new IOException("Sai trạng thái Thiên sứ");
  }
  for(int i=0;i<b.ballCount;i++){b.balls[i].pierce=in.readBoolean();b.balls[i].nuclear=in.readBoolean();b.balls[i].angel=in.readUnsignedByte();if(b.balls[i].angel!=0&&!AngelRules.is(b.balls[i].angel))throw new IOException("Sai đạn Thiên sứ");}
  for(int i=0;i<b.blastCount;i++){b.blasts[i].nuclear=in.readBoolean();b.blasts[i].angel=in.readUnsignedByte();if(b.blasts[i].angel!=0&&!AngelRules.is(b.blasts[i].angel))throw new IOException("Sai hiệu ứng Thiên sứ");}
 }
}
