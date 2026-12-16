/** HF45: server-selected equipment maxima. Immutable array replaced only on startup / client health. */
final class BalanceSettings {
 static final String[] KEYS={"weaponAttackPct","armorAttack","armorDefense","armorLuck","hatAttack","hatDefense","hatLuck","glassesAttack","glassesDefense","glassesLuck","critCapPct","penetrationCapPct","defenseCapPct","equalTurnCapPct"};
 static final int[] DEFAULT={100,30,120,20,25,120,20,25,25,100,25,100,45,100};
 static final int[] MIN={25,5,10,5,5,10,5,5,5,10,0,0,0,50};
 static final int[] MAX={150,200,600,200,200,600,200,200,600,500,45,100,80,100};
 static volatile int[] values=DEFAULT;
 static int[] validate(int[] a){if(a.length!=KEYS.length)throw new IllegalArgumentException("Sai so luong thong so");for(int i=0;i<a.length;i++)if(a[i]<MIN[i]||a[i]>MAX[i])throw new IllegalArgumentException("Thong so ngoai gioi han: "+KEYS[i]);a[13]=100;return a;}
 static String encode(int[] a){StringBuffer b=new StringBuffer();for(int i=0;i<a.length;i++){if(i>0)b.append(',');b.append(a[i]);}return b.toString();}
 static int[] decode(String s){int[] a=new int[KEYS.length];int start=0;for(int i=0;i<a.length;i++){int end=s.indexOf(',',start);if(i==a.length-1){if(end>=0)throw new IllegalArgumentException("Sai cau hinh");end=s.length();}else if(end<0)throw new IllegalArgumentException("Thieu cau hinh");a[i]=Integer.parseInt(s.substring(start,end));start=end+1;}return validate(a);}
 static final int[] FORGE_FACTOR={10000,11000,12100,13310,14641,16105,17716,19487,21436,23579,25937,28531,31384,34523,37975,41772};
 static int weaponAttack(int item,int rank,int[] a){int base=ItemRules.weaponEffectiveAttack(item);int upgraded=(base*FORGE_FACTOR[Math.max(0,Math.min(15,rank))]+5000)/10000;return base+(upgraded-base)*a[0]/100;}
 static int equipmentStat(int kind,int item,int rank,int stat,int[] a){int base=stat==0?ItemRules.attack(kind,item):stat==1?ItemRules.defense(kind,item):ItemRules.luck(kind,item);rank=Math.max(0,Math.min(15,rank));if(kind==0)return stat==0?weaponAttack(item,rank,a):base;int offset=kind==2?1:kind==3?4:kind==6?7:-1;return offset<0?base:base+(a[offset+stat]-base)*rank/15;}
 static int equipmentStat(int sex,int kind,int item,int rank,int stat,int[] a){
  if(GlassCatalog.matched(sex,kind,item)&&stat==2){int base=GlassCatalog.base(sex,item),target=(a[9]*base+5)/10;return base+(target-base)*Math.max(0,Math.min(15,rank))/15;}
  if(HatCatalog.matched(sex,kind,item)&&stat==1){int base=HatCatalog.base(sex,item),target=(a[5]*base+5)/10;return base+(target-base)*Math.max(0,Math.min(15,rank))/15;}
  if(!GarmentCatalog.matched(sex,kind,item))return equipmentStat(kind,item,rank,stat,a);
  int base=GarmentCatalog.base(sex,item),reference=stat==1?10:5,target=(a[1+stat]*base+reference/2)/reference;
  return base+(target-base)*Math.max(0,Math.min(15,rank))/15;
 }
}
