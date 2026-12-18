/** Compact read-only player inspection layout; logical coordinates at both aspect ratios. */
final class FriendProfileLayout {
 final boolean wide;
 static final int FACE=10,WING=7,FIRST_RESERVED=11,LAST_RESERVED=17;
 FriendProfileLayout(boolean wide){this.wide=wide;}
 int[] frame(){return new int[]{27,wide?2:8,266,wide?176:224};}
 int[] close(){return new int[]{266,wide?7:14,18,18};}
 int[] toggle(){return new int[]{216,wide?7:14,43,18};}
 int[] portrait(){return new int[]{105,wide?40:55,110,wide?89:115};}
 int nameY(){return wide?27:37;}
 int statsY(){return wide?132:177;}
 int statsStep(){return wide?13:15;}
 int[] slot(int n){
  int top=wide?38:53,step=wide?23:30,side=wide?22:27;
  if(n>=0&&n<4)return new int[]{39,top+n*step,side,side};
  if(n==4||n==5||n==FACE||n==WING){int row=n==4?0:n==5?1:n==FACE?2:3;return new int[]{70,top+row*step,side,side};}
  // A real weapon plus accessory positions: unsupported slots show labels only.
  if(n==6)return new int[]{222,top+3*step,side,side};
  if(n>=11&&n<=13)return new int[]{222,top+(n-11)*step,side,side};
  if(n>=14&&n<=17)return new int[]{253,top+(n-14)*step,side,side};
  return new int[]{0,0,0,0};
 }
 static String reservedName(int n){switch(n){case 11:return "Nhẫn 1";case 12:return "Nhẫn 2";case 13:return "Dây";case 14:return "Vòng 1";case 15:return "Vòng 2";case 16:return "Trợ thủ";case 17:return "VK phụ";default:return "";}}
}
