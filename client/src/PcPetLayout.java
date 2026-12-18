/** Coordinates from petsbag.swf bitmap 457, scaled into the left mobile inventory pane. */
final class PcPetLayout {
 final int x,y,w,h; final boolean wide;
 PcPetLayout(boolean wide){this.wide=wide;x=wide?8:10;y=wide?25:40;w=wide?140:138;h=wide?148:187;}
 int x(int p){return x+p*w/438;} int y(int p){return y+p*h/445;}
 int[] cell(int i){return new int[]{x+3+i*26,y+1,24,wide?22:28};}
 int[] button(int n){if(n==1)return new int[]{x+94,y(287),39,13};if(n==2)return new int[]{x+94,y(245),39,13};if(n==3)return new int[]{x+2,y(329),82,wide?32:45};return new int[]{x+96,y(74),39,13};}
 int[] wheel(int i){int[] xx={300,392,300,392},yy={356,356,409,409};return new int[]{x(xx[i])-7,y(yy[i])-7,15,15};}
 boolean hit(int[] b,int px,int py){return px>=b[0]&&px<b[0]+b[2]&&py>=b[1]&&py<b[1]+b[3];}
}
