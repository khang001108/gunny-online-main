/** Stable native gift art IDs and level bands; no battle random state is used. */
final class QuestGifts {
 static final int TYPES=12,ICONS=27;
 static final String[] ART={"exp1","exp2","exp3","exp4","exp5","RedPackage","redpackage1","redpackage2","redpackage3","redpackage4","redpackage5","haidao","package1","package2","package3","package4","package5","package6","package7","package8","package9","package10","package11","package12","package13","package14","rollout"};
 static final int[] STONE_ICONS={13,15,23,17,12};
 static final String[] NAMES={"Xu","EXP","Đá Lv1","Đá Lv2","Đá Lv3","Đá Lv4","Đá Lv5","May mắn","Bảo vệ","Thẻ VIP1","Túi quà","Tiền"};
 static int band(int level){return level<15?0:level<30?1:level<45?2:level<60?3:4;}
 static int icon(int type,int level){int b=band(level);return type==0?7+b:type==1?1+b:type>=2&&type<=6?STONE_ICONS[type-2]:type==11?27:0;}
 static boolean valid(int icon,int type){return icon==0||icon>=1&&icon<=5&&type==1||icon>=6&&icon<=11&&type==0||icon>=12&&icon<=27&&(type==0||type==1||type>=2&&type<=6||type==10||type==11);}
 static String label(int type,int icon){if(icon>=6&&icon<=11)return "Lì xì"+(icon==6?"":" Lv"+(icon-6));if(icon>=12&&icon<=27)return type>=2&&type<=6?"Hòm đá Lv"+(type-1):type==0?"Hòm xu":type==1?"Hòm EXP":type==11?"Hòm tiền":"Hộp quà";return NAMES[type];}
 static String amount(int type,int min,int max){if(type>=2&&type<=6){int cap=type==2?5:type==3?3:type<=5?2:1;min=Math.min(min,cap);max=Math.min(max,cap);}String n=min==max?""+min:min+"-"+max;return n+(type==0?" xu":type==1?" EXP":type==11?" tiền":"");}
 static void defaults(int[] min,int[] max,int[] icons,int id,int cat,int level){int b=band(level),grade=Math.min(4,b),base=cat==2?600:cat==4?1000:cat==3?300:cat==1?200:100;
  for(int i=0;i<TYPES;i++){min[i]=max[i]=0;icons[i]=icon(i,level);}
  if(QuestData.gearQuest(id)){int grade2=grade;min[0]=500;max[0]=1500;min[1]=max[1]=100;min[2+grade2]=max[2+grade2]=Math.max(1,3-grade2/2);return;}
  if(QuestData.extra(id)){int x=id-QuestData.EXTRA;int multiplier=cat==2?2:1;if(QuestData.rewardWeapon(id)>=0)return;
   int[] type={2,3,7,8,6,9,4,0,4,5},lo={3,2,1,1,1,1,2,0,1,1},hi={6,4,2,2,1,1,4,0,3,2};int t=type[x];min[t]=lo[x]*multiplier;max[t]=hi[x]*multiplier;
   min[0]=200*multiplier;max[0]=500*multiplier;min[1]=max[1]=(x==2||x==3||x==4?500:250)*multiplier;return;}
  int[] low={2000,3000,4000,5500,7000},high={4000,5500,7000,8500,10000};min[0]=low[b];max[0]=high[b];min[1]=max[1]=base*(b+1);
  if(cat==1||cat==2||cat==3||cat==4){int[] stoneMin={2,1,1,1,1},stoneMax={5,3,2,2,1};min[2+grade]=stoneMin[grade];max[2+grade]=stoneMax[grade];}
  if(cat==2){min[7]=max[7]=1;min[11]=20*(b+1);max[11]=50*(b+1);}
  if(cat==3)min[7]=max[7]=1;
  if(cat==4){min[9]=max[9]=1;min[10]=max[10]=1;icons[10]=12+(id%16);}
 }
 static int roll(int min,int max,int seed,int type){if(type>=2&&type<=6){int cap=type==2?5:type==3?3:type<=5?2:1;min=Math.min(min,cap);max=Math.min(max,cap);}int x=seed^((type+1)*0x45d9f3b);x^=x>>>16;x*=0x45d9f3b;x^=x>>>16;return min+(int)((x&0x7fffffffL)%((long)max-min+1));}
}
