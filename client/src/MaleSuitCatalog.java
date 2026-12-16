/** New shared costumes (IDs 10–15); original IDs 0–9 remain gender-specific. */
final class MaleSuitCatalog {
 static final int COUNT=16,WORDS=1,BAG_BASE=1536,FORGE_BASE=MaleEyesCatalog.FORGE_BASE+MaleEyesCatalog.COUNT-10;
 static final String[] NAMES={"Nguyên bộ 1", "Nguyên bộ 2", "Nguyên bộ 3", "Nguyên bộ 4", "Nguyên bộ 5", "Nguyên bộ 6", "Nguyên bộ 7", "Nguyên bộ 8", "Nguyên bộ 9", "Nguyên bộ 10", "Thợ săn", "Thuyền trưởng Jack", "Bumble Bee", "Siêu nhân điện quang", "Naruto", "Shin_Cậu Bé Bút Chì"},PICS={"suits54", "suits0", "suits1", "suits2", "suits3", "suits4", "suits5", "suits6", "suits7", "suits8", "suits112", "suits132", "suits111", "suits118", "suits84", "suits10"};
 static final int[] PRICES={0, 350, 350, 350, 350, 350, 350, 350, 350, 350, 300, 300, 300, 300, 300, 300};
 // Local Combat Balance V2 values, not verified original PC stats. Explicit per-ID table.
 static final int[] BASE_STATS={5,12,12,12,12,12,12,12,12,12,10,10,10,10,10,10};
 static int base(int item){return BASE_STATS[item];}
 static boolean shared(int kind,int item){return kind==1&&item>=10&&item<COUNT;}
 static boolean male(int sex,int kind){return sex==0&&kind==1;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[0]&(1<<item))!=0;}
 static boolean owns(int sex,int[] wardrobe,int[] bits,int item){return item>=0&&sex>=0&&sex<=1&&item<COUNT&&(item<10?(wardrobe[sex*6]&(1<<item))!=0:owns(bits,item));}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai nguyên bộ");bits[0]|=1<<item;}
 // Reuse the original PNGs for new shared suits; no duplicate female assets.
 static String resource(String name){if(name.startsWith("look1_0_")||name.startsWith("stand1_0_")||name.startsWith("cutin1_0_")||name.startsWith("item1_0_")){int at=name.indexOf("1_0_");try{int item=Integer.parseInt(name.substring(at+4));if(shared(1,item))return name.substring(0,at)+"0_0_"+item;}catch(NumberFormatException ignored){}}return name;}
}
