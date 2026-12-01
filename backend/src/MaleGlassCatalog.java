/** Native male glasses. Original IDs/art remain stable; price affects luck only. */
final class MaleGlassCatalog {
 static final int COUNT=30,WORDS=(COUNT+31)/32,FORGE_BASE=MaleHatCatalog.FORGE_BASE+MaleHatCatalog.COUNT-10;
 static final String[] NAMES={"Kính Hacker","Kính quân dụng","Mặt nạ báo","Kính gọng thép","Kính màu trà","Kính 6","Kính Radar","Kính Laser","Kính tròn","Kính Xayda","Tigress","Kính chống bức xạ","Bông hồng","Hầu vương","Kính mắt gọng đỏ","Mắt bướm","San hô","Vải băng","Kính bốn mắt","Chấm xanh lấp lánh","Mặt trời","Kính marathon","Kính trái tim","Kính cánh hoa","Kính bơi hồng","Kính 7 màu","Viền đen","Mắt khói quyến rũ","Kính màu trà","Kính lặn"},PICS={"glass1","glass2","glass3","glass4","glass5","glass6","glass7","glass8","glass9","glass10","glass62","glass66","glass43","glass61","glass57","glass67","glass68","glass45","glass64","glass63","glass19","glass55","glass60","glass59","glass54","glass52","glass46","glass65","glass56","glass37"};
 static final int[] PRICES={0,100,100,100,100,100,125,125,100,100,45,45,45,45,125,45,45,125,125,130,125,125,125,125,125,125,125,125,130,125},LUCK={-1,-1,-1,-1,-1,-1,6,6,-1,-1,2,2,2,2,6,2,2,6,6,7,6,6,6,6,6,6,6,6,7,6};
 static boolean male(int sex,int kind){return sex==0&&kind==6;}
 static boolean matched(int sex,int kind,int item){return male(sex,kind)&&item>=0&&item<COUNT&&LUCK[item]>=0;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[item>>>5]&(1<<(item&31)))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai kính nam");bits[item>>>5]|=1<<(item&31);}
}
