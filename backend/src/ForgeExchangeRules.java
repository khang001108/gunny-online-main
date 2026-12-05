/** Gunny Java forge rules, shared by MIDP and server. Percentages use basis points. */
final class ForgeExchangeRules {
 static final int TRANSFER_FEE=40000;
 static final int[] DEFAULT={10000,9000,7500,6000,1000,50,50,100,150,200};
 static int[] validate(int[] cfg){if(cfg==null||cfg.length!=10)throw new IllegalArgumentException("Sai cấu hình dung luyện");for(int i=0;i<10;i++)if(cfg[i]<0||cfg[i]>(i<4?10000:999999))throw new IllegalArgumentException("Sai tỷ lệ hoặc chi phí");return cfg;}
 static int chance(int grade,int charm,int[] cfg){if(grade<1||grade>4||charm!=0&&charm!=5)throw new IllegalArgumentException("Sai cấp đá hoặc bùa");return Math.min(10000,cfg[grade-1]+(charm==5?2500:0));}
 static boolean activeSupply(int type){return type==0||type==5||type==6;}
 static int supplyPrice(int type,int[] cfg){if(!activeSupply(type))throw new IllegalArgumentException("Bùa cũ đã ngừng bán");return cfg[type==0?5:type==5?8:9];}
 static void fusion(int grade,int quantity,int charm,int available,int destination,int[] supplies,int coins,int[] cfg){
  validate(cfg);chance(grade,charm,cfg);
  if(quantity<1||quantity>1000)throw new IllegalArgumentException("Số lần dung luyện phải từ 1 đến 1000");
  if(available<quantity*4)throw new IllegalArgumentException("Cần đủ 4 đá cùng cấp cho mỗi lần");
  if(destination>999999-quantity)throw new IllegalArgumentException("Đá cấp kế đã đầy");
  if(supplies[0]<quantity)throw new IllegalArgumentException("Chưa đủ Ngưng Tụ");
  if(charm>0&&supplies[6]<quantity)throw new IllegalArgumentException("Chưa đủ bùa đã chọn");
  if(coins<cfg[4]*quantity)throw new IllegalArgumentException("Chưa đủ xu dung luyện");
 }
 static void transfer(int kind,int source,int target,int rank,int progress,int targetRank,int targetProgress){
  if(!ForgeRules.allowed(kind)||source==target)throw new IllegalArgumentException("Chọn hai trang bị khác nhau cùng loại");
  if(rank<1||rank>15||targetRank<0||targetRank>=rank)throw new IllegalArgumentException("Chỉ chuyển từ cấp cao sang cấp thấp");
  if(progress<0||progress>=(rank==15?1:ForgeRules.cost(rank))||targetProgress<0||targetProgress>=ForgeRules.cost(targetRank))throw new IllegalArgumentException("Tiến độ rèn không hợp lệ");
 }
}
