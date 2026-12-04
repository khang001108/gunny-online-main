/** Separate native face-decoration layer; each equipped decoration grants 5 attack, defense and luck; eyes remain independent. */
final class MaleFaceCatalog {
 static final int KIND=7,COUNT=21,WORDS=1,BAG_BASE=1280;
 static final String[] NAMES={"Không trang trí", "Ấn mê hồn", "Vòng ngọc xanh biếc", "Cầu sắt lạnh buốt", "Cá heo xanh", "Hoa văn lạnh giá", "Hoa văn đỏ rực", "Fan cuồng nhiệt", "Bong bóng", "Tổng đài viên", "Dấu môi son", "Dấu ấn Ai Cập", "Nhân gian nhạc gia", "Nhất Tiễn Mai", "Khẩu trang MT", "Nam tử hán", "Thánh giá", "Thẹn thùng", "Bập bồng", "Nghịch ngợm", "Tròn trịa"},PICS={"default", "eff3", "eff75", "eff79", "eff81", "eff80", "eff78", "eff71", "eff62", "eff50", "eff51", "eff52", "eff48", "eff47", "eff38", "eff40", "eff4", "eff8", "eff31", "eff10", "eff17"};
 static final int[] PRICES={0, 25, 15, 15, 15, 15, 15, 35, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30};
 static boolean valid(int sex,int id){return id==0||sex==0&&id>0&&id<COUNT;}
 static boolean owns(int sex,int[] bits,int id){return valid(sex,id)&&(id==0||bits!=null&&(bits[0]&(1<<id))!=0);}
 static void grant(int[] bits,int id){if(id<=0||id>=COUNT)throw new IllegalArgumentException("Sai trang trí mặt");bits[0]|=1<<id;}
 static int[] parts(int[] old){int[] p=new int[6];System.arraycopy(old,0,p,0,Math.min(6,old.length));return p;}
}
