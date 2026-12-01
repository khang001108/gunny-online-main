/** Native male hair. Stable legacy IDs, unchanged 5/5/5 stats and no hair forging. */
final class MaleHairCatalog {
 static final int COUNT=32,WORDS=(COUNT+31)/32,BAG_BASE=768,FORGE_BASE=MaleGlassCatalog.FORGE_BASE+MaleGlassCatalog.COUNT-10;
 static final String[] NAMES={"Mái xéo","Công tử đa tình","Kinh điển","Trẻ trung","Điển trai","Đầu trọc","La Mã","Kiểu Teen","Kiểu râu bắp","Năng động","Tóc 2 mái giản dị","Tóc rực lửa","Tóc bím vàng óng","Tiểu tư sản","Tóc mây bồng bềnh","Tóc vàng bồng bềnh","Tóc xanh chải ngược","Rocker","Phong lưu","Xoăn sành điệu","Nấm tứ sắc","Thần tượng","Sắc màu","Đẳng cấp","Dưa tây","Tóc sành điệu","Phi Luân Khải","Hiệp sĩ trẻ","Tóc che mặt","Bồng bềnh","Quả táo","Giận dữ"},PICS={"hair1","hair2","hair3","hair4","hair5","hair6","hair7","hair8","hair9","hair10","hair89","hair90","hair85","hair88","hair91","hair86","hair84","hair83","hair74","hair73","hair81","hair82","hair78","hair77","hair79","hair71","hair69","hair70","hair67","hair68","hair66","hair60"};
 static final int[] PRICES={0,100,100,100,100,100,100,100,100,100,45,45,45,45,45,130,130,130,135,130,130,130,130,130,130,130,130,130,130,130,130,130};
 static boolean male(int sex,int kind){return sex==0&&kind==4;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[item>>>5]&(1<<(item&31)))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai tóc nam");bits[item>>>5]|=1<<(item&31);}
}
