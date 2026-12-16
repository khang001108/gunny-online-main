/** Touch gesture independent of hitbox remapping. One bounded page per swipe. */
final class ListSwipe {
 static int page(int page,int delta,int count,int rows){return Math.max(0,Math.min(Math.max(0,(count-1)/rows),page+delta));}
 static int track(int y,int top,int bottom,int count,int rows){int max=Math.max(0,(count-1)/rows);int range=Math.max(1,bottom-top);return Math.max(0,Math.min(max,((y-top)*max+range/2)/range));}
 static boolean swipe(int dx,int dy,int threshold){return Math.abs(dy)>=threshold&&Math.abs(dy)>=Math.abs(dx);}
}
