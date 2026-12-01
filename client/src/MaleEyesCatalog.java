/** Native male facial expressions (eyes). Stable legacy IDs; unchanged stats and no forging. */
final class MaleEyesCatalog {
 static final int COUNT=31,WORDS=(COUNT+31)/32,BAG_BASE=1024,FORGE_BASE=MaleHairCatalog.FORGE_BASE+MaleHairCatalog.COUNT-10;
 static final String[] NAMES={"Trung thực","Kiên cường","Trầm tư","Lương thiện","Tự tin","Buồn rầu","Ngầu","Ngây thơ","Đau thương","Lạc lõng","Không vừa lòng","Mắt rực lửa","Hết cách","Chau mày trợn mắt","Cười gian","Vô cảm","Nhếch mép","Cười mỉm","Vòi vĩnh","Vui mừng","Nụ cười đắc thắng","Sầu não","Mắt xanh","Hớn hở","Đạm định đề","Nhẫn nhịn","Thư giãn","Bông tai","Xuất thần","Cương trực","Thư thái"},PICS={"face1","face2","face3","face4","face5","face6","face7","face8","face9","face10","face36","face53","face50","face51","face22","face52","face47","face43","face41","face46","face42","face39","face34","face30","face31","face27","face16","face13","face23","face15","face14"};
 static final int[] PRICES={0,75,75,35,35,35,35,35,35,35,30,30,30,30,75,30,75,79,75,75,75,75,75,75,75,75,75,75,75,75,75};
 static boolean male(int sex,int kind){return sex==0&&kind==5;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[item>>>5]&(1<<(item&31)))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai mắt nam");bits[item>>>5]|=1<<(item&31);}
}
