/** Native female eyes/facial expressions, independent of male eyes and face decorations. */
final class FemaleEyesCatalog {
 static final int COUNT=28,WORDS=1,BAG_BASE=MaleEyesCatalog.BAG_BASE,FORGE_BASE=FemaleHairCatalog.FORGE_BASE+FemaleHairCatalog.COUNT-10;
 static final String[] NAMES={"Lãng mạn", "Chất phác", "Tình ý", "Long lanh", "Thuần khiết", "Khó chịu", "Lanh lợi", "Bất mãn", "Búp bê", "Vết thương", "Đắc ý", "Tiu nghỉu", "Dịu dàng", "Nhớ nhung", "Vô cảm", "Lạnh lùng", "Kinh ngạc", "Tội nghiệp", "Ngờ nghệch", "Ngơ ngác", "Ánh mắt đưa tình", "Giận dữ", "Đáng thương", "Mắt đỏ đói bụng", "Chí tình", "Mê ly", "poket", "Buồn ngủ"},PICS={"face1", "face2", "face3", "face4", "face5", "face6", "face7", "face8", "face9", "face10", "face50", "face51", "face54", "face52", "face53", "face47", "face49", "face43", "face48", "face44", "face45", "face40", "face38", "face41", "face34", "face32", "face28", "face18"};
 static final int[] PRICES={0, 35, 75, 35, 35, 35, 35, 35, 35, 35, 30, 30, 75, 30, 30, 79, 75, 79, 75, 75, 75, 75, 75, 75, 75, 75, 75, 75};
 static boolean female(int sex,int kind){return sex==1&&kind==5;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[0]&(1<<item))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai mắt nữ");bits[0]|=1<<item;}
 static int price(int sex,int item){return sex==0?MaleEyesCatalog.PRICES[item]:PRICES[item];}
 static void grantEyes(int sex,int[] male,int[] female,int item){if(sex==0)MaleEyesCatalog.grant(male,item);else grant(female,item);}
}
