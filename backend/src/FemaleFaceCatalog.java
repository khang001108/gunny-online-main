/** Native female face decorations, independent from eyes and male decorations. Each equipped decoration grants 5 attack, defense and luck. */
final class FemaleFaceCatalog {
 static final int COUNT=23,WORDS=1,BAG_BASE=MaleFaceCatalog.BAG_BASE;
 static final String[] NAMES={"Không trang trí", "Vòng ngọc xanh biếc", "Cầu sắt lạnh buốt", "Hoa văn đỏ rực", "Hoa văn lạnh giá", "Bông tai bướm", "Bông tai thiên sứ", "Cá heo xanh", "Dấu ấn trái tim", "Trân châu xanh", "Anh đào vui vẻ", "Fan cuồng nhiệt", "Bánh đậu đỏ", "Bong bóng", "E thẹn", "Tủi tỉ", "Fan dâu tây", "Tổng đài viên", "Dấu môi son", "Dấu ấn Ai Cập", "cô gái ngỗ ngược", "Thẹn thùng", "Tròn trịa"},PICS={"default", "eff75", "eff79", "eff78", "eff80", "eff67", "eff68", "eff81", "eff69", "eff73", "eff76", "eff71", "eff61", "eff62", "eff3", "eff66", "eff56", "eff50", "eff51", "eff52", "eff40", "eff8", "eff17"};
 static final int[] PRICES={0, 15, 15, 15, 15, 15, 15, 15, 30, 30, 30, 35, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30, 30};
 static boolean valid(int sex,int item){return item==0||sex==1&&item>0&&item<COUNT;}
 static boolean owns(int sex,int[] bits,int item){return valid(sex,item)&&(item==0||bits!=null&&(bits[0]&(1<<item))!=0);}
 static void grant(int[] bits,int item){if(item<=0||item>=COUNT)throw new IllegalArgumentException("Sai trang trí mặt nữ");bits[0]|=1<<item;}
 static int price(int sex,int item){return sex==0?MaleFaceCatalog.PRICES[item]:PRICES[item];}
 static void grantFace(int sex,int[] male,int[] female,int item){if(sex==0)MaleFaceCatalog.grant(male,item);else grant(female,item);}
}
