/** Reward IDs and limits for specialized expedition boxes. */
final class GiftBoxRules {
 static final int FIRST=6,END=10,CONVERT=100,MAX=999999;
 static final int[] PROP={17,17,17,5,10,20,3,10,1},STONE={50,30,13,5,2};
 static final String[] NAMES={"Hộp đạo cụ","Hộp đá","Hộp tài lộc","Hộp thời trang"};
 static boolean special(int t){return t>=FIRST&&t<END;}
 static int pick(int roll,int[] weights){for(int i=0;i<weights.length;i++){roll-=weights[i];if(roll<0)return i;}return weights.length-1;}
 static int drop(int roll){return roll<45?0:roll<75?1:roll<95?2:3;}
 static int stoneCode(int grade){return grade==0?2:grade==1?3:grade+4;}
 static int grade(int code){return code==2?0:code==3?1:code>=6&&code<=8?code-4:-1;}
 static int fashionCount(int sex,int kind){return GarmentCatalog.count(sex,kind);}
 static int fashionKind(int roll){return roll==2?7:4+roll;}
 static int questCap(int type){return type==1?Integer.MAX_VALUE:MAX;}
 static int questExcess(int type,int amount,int old){return Math.max(0,amount-Math.max(0,questCap(type)-old));}
 static int questConvert(int type,int excess,int coins){return type==0?0:(int)Math.min((long)excess*CONVERT,Math.max(0,MAX-coins));}
 static int[] questGrant(int type,int amount,int old,int coins,boolean yes){int excess=questExcess(type,amount,old);int[] reward=new int[12];reward[type]=amount-excess;if(yes&&type!=0)reward[0]=questConvert(type,excess,coins);return reward;}
 static String name(int code){int g=grade(code),stock=DungeonGiftRules.stock(code);return g>=0?"Đá Lv"+(g+1):stock>=0?AngelRules.NAMES[stock]:code==1?"Xu":code==9?"Tiền mua sắm":code>=10&&code<=18?"Thẻ VIP "+(code-9):"Vật phẩm";}
 static String desc(int t){return t==6?"Mỗi hộp: 1 loại đạo cụ x1-5.\nThánh/Khiết/Sát: 17% mỗi loại.\nHồi sinh 5%, Xuyên giáp 10%, Đảo gió 20%, Nguyên tử 3%, Phòng hộ 10%, Aegis 1%.":t==7?"Một loại đá Lv1-5.\nTỉ lệ: 50/30/13/5/2%.\nSố lượng: Lv1 20-70; Lv2 10-35; Lv3 5-15; Lv4 2-8; Lv5 1-3.":t==8?"90%: 500-2000 xu.\n10%: 10-50 tiền mua sắm.":"1 món tóc, mắt hoặc mặt theo giới tính.\nTrùng: 50 tiền mua sắm.\nKhông có bộ hoặc cánh.";}
 static int[] pairs(int[] counts){int n=0;for(int i=0;i<counts.length;i++)if(counts[i]>0)n+=2;int[] p=new int[n];n=0;for(int i=0;i<counts.length;i++)if(counts[i]>0){p[n++]=i;p[n++]=counts[i];}return p;}
 static long overflowValue(int[] p){long n=0;for(int i=0;i<p.length;i+=2)if(p[i]!=1)n+=(long)p[i+1]*CONVERT;return n;}
 interface RandomSource{int next(int n);}
 static int[] roll(int type,int count,int lo,int hi,int vip,boolean online,RandomSource r){int[] a=new int[28];for(int i=0;i<count;i++){
  if(DungeonGiftRules.bag(type)){int lv=DungeonGiftRules.tier(type),l=DungeonGiftRules.stone(lo,lv),h=DungeonGiftRules.stone(hi,lv);a[3]+=l+r.next(h-l+1);if(online&&r.next(100)<vip)a[10+r.next(9)]++;for(int j=0;j<9;j++)if(r.next(100)<DungeonGiftRules.chance(lv,j))a[DungeonGiftRules.reward(j)]+=1+r.next(DungeonGiftRules.max(lv));}
  else if(type==6)a[DungeonGiftRules.reward(pick(r.next(100),PROP))]+=1+r.next(5);
  else if(type==7){int g=pick(r.next(100),STONE);int[] low={20,10,5,2,1},high={70,35,15,8,3};a[stoneCode(g)]+=low[g]+r.next(high[g]-low[g]+1);}
  else if(type==8){if(r.next(100)<90)a[1]+=500+r.next(1501);else a[9]+=10+r.next(41);}
 }return a;}
}
