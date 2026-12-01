/** Native female glasses. Stable IDs, price-dependent luck; attack/defense unchanged. */
final class GlassCatalog {
 static final int COUNT=32,WORDS=(COUNT+31)/32,BAG_BASE=512,FORGE_BASE=HatCatalog.FORGE_BASE+HatCatalog.COUNT-10;
 static final String[] NAMES={"Kính Hacker","Kính quân dụng","Mặt nạ báo","Kính gọng thép","Kính màu trà","Mặt nạ vũ hội","Kính Radar","Kính Laser","Kính tròn","Kính Xayda","Kính tròn đen hồng","Kính gọng đỏ","Kính chống bức xạ","Tigress","Bông hồng","Hầu vương","Mắt bướm","San hô","Kính bốn mắt","Chấm xanh lấp lánh","Mắt khói quyến rũ","Kính màu trà","Kính marathon","Kính trái tim","Kính cánh hoa","Kính bơi hồng","Kính 7 màu","Kính 3D","Mặt trời","Kính lặn","Kính Angel","Eye-II"},PICS={"glass1","glass2","glass3","glass4","glass5","glass6","glass7","glass8","glass9","glass10","glass53","glass57","glass66","glass62","glass43","glass61","glass67","glass68","glass64","glass63","glass65","glass56","glass55","glass60","glass59","glass54","glass52","glass46","glass19","glass37","glass13","glass22"};
 static final int[] PRICES={0,100,100,100,100,100,100,100,100,100,150,75,45,45,45,45,45,45,125,130,125,130,125,125,125,125,125,125,125,125,125,125},LUCK={-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,8,3,2,2,2,2,2,2,6,7,6,7,6,6,6,6,6,6,6,6,6,6};
 static boolean female(int sex,int kind){return sex==1&&kind==6;}
 static boolean matched(int sex,int kind,int item){return MaleGlassCatalog.matched(sex,kind,item)||female(sex,kind)&&item>=0&&item<COUNT&&LUCK[item]>=0;}
 static int base(int sex,int item){return sex==0?MaleGlassCatalog.LUCK[item]:LUCK[item];}
 static int price(int sex,int item){return sex==0?MaleGlassCatalog.PRICES[item]:PRICES[item];}
 static void grantGlass(int sex,int[] female,int[] male,int item){if(sex==0)MaleGlassCatalog.grant(male,item);else grant(female,item);}
 static int luck(int sex,int kind,int item,int legacy){return matched(sex,kind,item)?base(sex,item):legacy;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[item>>>5]&(1<<(item&31)))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai kính nữ");bits[item>>>5]|=1<<(item&31);}
}
