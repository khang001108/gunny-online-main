/** Female hats: stable legacy IDs, native art and price-dependent defense only. */
final class HatCatalog {
 static final int COUNT=37,WORDS=(COUNT+31)/32,BAG_BASE=256,FORGE_BASE=140+GarmentCatalog.COUNT-10;
 static final String[] NAMES={"Hiphop Tím","Nón lông cừu","Siberia","Thượng Hải","Phù thuỷ teen","Nón 6","Nón len","Vòng thiên sứ","Kẹp tóc cam","Lông vũ trắng","Thỏ hồng xinh","Đai màu cà rốt","Mạo hiểm","Băng đô đỏ","Thủy thủ (nữ)","Hoa biển","Trân châu hồng","Bạch tuộc xúc tu","Nón Oa Oa","Nón tai cún","Cá khủng long","Gấu tai hồng","Thỏ hồng","Mèo phù thủy","Tai mèo trắng","Gió nhiệt đới","Tai nghe","Lời của bướm","Gojira","Bướm tím xinh đẹp","Nón bảo hiểm","Nón cá voi","Bảo vệ tai","Nơ hồng","Kẹp bướm","Nón gấu xinh","Bùa hộ thân"},PICS={"head1","head2","head3","head4","head5","head6","head7","head8","head9","head10","head130","head154","head155","head167","head170","head169","head159","head180","head181","head158","head173","head176","head172","head174","head122","head156","head162","head161","head163","head160","head121","head119","head104","head80","head39","head34","head61"};
 static final int[] PRICES={0,130,130,130,130,130,130,130,130,130,100,60,60,150,150,150,150,60,159,150,60,159,60,60,150,150,150,150,150,150,150,150,150,150,150,150,150},DEFENSE={-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,4,2,2,8,8,8,8,2,8,8,2,8,2,2,8,8,8,8,8,8,8,8,8,8,8,8,8};
 static boolean female(int sex,int kind){return sex==1&&kind==3;}
 static boolean matched(int sex,int kind,int item){return MaleHatCatalog.matched(sex,kind,item)||female(sex,kind)&&item>=0&&item<COUNT&&DEFENSE[item]>=0;}
 static int base(int sex,int item){return sex==0?MaleHatCatalog.DEFENSE[item]:DEFENSE[item];}
 static int price(int sex,int item){return sex==0?MaleHatCatalog.PRICES[item]:PRICES[item];}
 static void grantHat(int sex,int[] female,int[] male,int item){if(sex==0)MaleHatCatalog.grant(male,item);else grant(female,item);}
 static int defense(int sex,int kind,int item,int legacy){return matched(sex,kind,item)?base(sex,item):legacy;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[item>>>5]&(1<<(item&31)))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai nón nữ");bits[item>>>5]|=1<<(item&31);}
}
