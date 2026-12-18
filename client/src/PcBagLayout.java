/** Compact layout composed of separate Gunny PC components at logical resolution. */
final class PcBagLayout {
 final boolean wide;
 PcBagLayout(boolean wide){this.wide=wide;}
 int[] slot(int id){return slot(id,0);}
 int[] slot(int id,int tab){
  int y=wide?38:57,step=wide?23:27,w=wide?22:25,h=wide?22:25;
  if(id>=31&&id<=34)return new int[]{16,y+(id-31)*step,w,h};
  if(tab==1&&(id==41||id==42))return new int[]{111,y+(id==41?2:3)*step,w,h};
  if(id==35||id==36||id==42||id==37){int row=id==35?0:id==36?1:id==42?2:3;return new int[]{111,y+row*step,w,h};}
  if(id==41)return new int[]{44,wide?111:151,w,h};
  if(id==43)return new int[]{72,wide?116:155,38,16};
  return null;
 }
 // Source rectangle and destination height (logical pixels).
 static int[] gridPanelExtension(){return new int[]{145,30,144,160,169};}
 static int[] closeBox(boolean wide,boolean ranking){return new int[]{287,ranking?9:wide?7:14,18,18};}
}
