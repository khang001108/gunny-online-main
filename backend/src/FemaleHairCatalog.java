/** Native female hair. Legacy IDs and stats stay unchanged; ownership is separate from male hair. */
final class FemaleHairCatalog {
 static final int COUNT=27,WORDS=1,BAG_BASE=MaleHairCatalog.BAG_BASE,FORGE_BASE=MaleSuitCatalog.FORGE_BASE+MaleSuitCatalog.COUNT-10;
 static final String[] NAMES={"Đuôi ngựa", "Công chúa", "Chun-li", "Nét cổ điển", "Thảo nguyên", "Phong cách Ý", "Nhí nhảnh", "Medusa", "Mỹ nhân", "Đáng yêu", "Tóc uốn xanh biếc", "Tóc quý phái thướt tha", "Tóc cuộn hoa hồng", "Tóc công chúa đỏ mận", "Tóc búi sang trọng", "Tóc nơ xinh xắn", "Mái ngố", "Tóc vàng óng", "Bươm bướm", "Rực rỡ", "Công chúa tóc vàng", "Rực lửa", "Tóc ngắn dễ thương", "Thảm cỏ xanh", "Trái tim hồng", "Tóc kẹp nơ", "BOBO"},PICS={"hair1", "hair2", "hair3", "hair4", "hair5", "hair6", "hair7", "hair8", "hair9", "hair10", "hair93", "hair94", "hair91", "hair92", "hair89", "hair90", "hair88", "hair87", "hair80", "hair81", "hair83", "hair86", "hair77", "hair74", "hair71", "hair65", "hair66"};
 static final int[] PRICES={0, 100, 100, 100, 100, 100, 100, 100, 100, 100, 45, 45, 45, 45, 130, 130, 130, 135, 130, 130, 130, 130, 130, 130, 130, 130, 130};
 static boolean female(int sex,int kind){return sex==1&&kind==4;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[0]&(1<<item))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai tóc nữ");bits[0]|=1<<item;}
 static int price(int sex,int item){return sex==0?MaleHairCatalog.PRICES[item]:PRICES[item];}
 static void grantHair(int sex,int[] male,int[] female,int item){if(sex==0)MaleHairCatalog.grant(male,item);else grant(female,item);}
}
