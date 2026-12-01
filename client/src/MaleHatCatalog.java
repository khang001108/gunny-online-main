/** Native male hats. Original IDs/art stay stable; price affects defense only. */
final class MaleHatCatalog {
 static final int COUNT=37,WORDS=(COUNT+31)/32,FORGE_BASE=MaleGarmentCatalog.FORGE_BASE+MaleGarmentCatalog.COUNT-10;
 static final String[] NAMES={"Hip hop Tím","Nón lông cừu","Siberia","Nón truyền thống","Phù thuỷ teen","Nón hồng tâm","Nón len","Vòng thiên sứ","Nón 9","Nón 10","Thỏ hồng xinh","Mạo hiểm","Thỏ hồng","Thủy thủ (nam)","Mát lạnh","Nón chiến binh","Tia nắng hè","Bạch tuộc xúc tu","Nón Oa Oa","Nón tai cún","Cá khủng long","Gấu tai hồng","Lưỡi vịt xanh thẳm","Mèo phù thủy","Chim gõ kiến","Bắp cải xanh","Tai nghe","Nón tai mèo","Gojira","Nón bảo hiểm","Nón cá voi","Nón bảo hiểm","Nón quý tộc","Nón phớt","Cao bồi Texas","Bùa hộ thân","Nón gấu xinh"},PICS={"head1","head2","head3","head4","head5","head6","head7","head8","head9","head10","head130","head155","head172","head168","head165","head123","head166","head180","head181","head158","head173","head176","head153","head174","head136","head142","head162","head122","head163","head121","head119","head99","head30","head25","head17","head61","head34"};
 static final int[] PRICES={0,130,130,130,130,130,130,130,130,130,100,60,60,150,150,150,150,60,159,150,60,159,150,60,150,150,150,150,150,150,150,150,150,150,150,150,150},DEFENSE={-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,4,2,2,8,8,8,8,2,8,8,2,8,8,2,8,8,8,8,8,8,8,8,8,8,8,8,8};
 static boolean male(int sex,int kind){return sex==0&&kind==3;}
 static boolean matched(int sex,int kind,int item){return male(sex,kind)&&item>=0&&item<COUNT&&DEFENSE[item]>=0;}
 static boolean owns(int[] bits,int item){return bits!=null&&item>=10&&item<COUNT&&(bits[item>>>5]&(1<<(item&31)))!=0;}
 static void grant(int[] bits,int item){if(item<10||item>=COUNT)throw new IllegalArgumentException("Sai nón nam");bits[item>>>5]|=1<<(item&31);}
}
