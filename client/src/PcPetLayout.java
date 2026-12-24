/** Coordinates from petsbag.swf bitmap 457, scaled into the left mobile inventory pane. */
final class PcPetLayout {
 final int x,y,w,h; final boolean wide;
 PcPetLayout(boolean wide){this.wide=wide;x=wide?8:10;y=wide?21:36;w=wide?174:170;h=wide?148:187;}
 int extra(){return wide?18:16;}
 int x(int p){return x+p*w/438;} int y(int p){return y+p*h/445;}
 int[] cell(int i){return new int[]{x+(w-114)/2+i*30,y+1,24,wide?22:28};}
 int[] petArrow(boolean next){return new int[]{next?x+w-23:x+3,y+1,20,wide?22:28};}
 int[] button(int n){if(n==1)return new int[]{x+w-43,y(287)-5,39,13};if(n==2)return new int[]{x+w-43,y(245),39,13};if(n==3)return new int[]{x+2,y(329),82+extra()/2,wide?32:45};return new int[]{x+96+extra(),y(74),39,13};}
 int[] wheelPanel(){int left=w*266/438,space=w-left-2,top=y(333),width=Math.min(space,(y+h-2-top)*168/108);return new int[]{x+left+(space-width)/2,top,width,width*108/168};}
 int[] wheel(int i){int[] panel=wheelPanel();int[] xx={298,393,298,393,347},yy={355,355,409,409,383};int side=44*panel[2]/168,cx=panel[0]+(xx[i]-266)*panel[2]/168,cy=panel[1]+(yy[i]-332)*panel[2]/168;return new int[]{cx-side/2,cy-side/2,side,side};}
 boolean hit(int[] b,int px,int py){return px>=b[0]&&px<b[0]+b[2]&&py>=b[1]&&py<b[1]+b[3];}
}
