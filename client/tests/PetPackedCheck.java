/** Decode the optimized source fixture without building a handset installer. */
public final class PetPackedCheck {
 public static void main(String[] args){
  int[][][] data=PetPackedData.movie(0);if(data==null)throw new AssertionError("No packed fixture");
  int[][][] original=PetMovie0.FRAMES;int count=0;
  if(data.length!=original.length)throw new AssertionError("Action count changed");
  int omitted=0;
  for(int a=0;a<data.length;a++){
   if(args.length>0&&data[a].length==0){if(a<3||PetFullMovieData.frames(0,a)!=data[0])throw new AssertionError("Invalid omitted action fallback");omitted++;continue;}
   if(data[a].length!=original[a].length)throw new AssertionError("Timeline count changed");
   for(int f=0;f<data[a].length;f++)for(int k=3;k<7;k++){
    if(data[a][f][k]!=original[a][f][k])throw new AssertionError("Frame size/anchor changed");count++;
   }
  }
  for(int page=0;page<28;page++)for(int[] r:PetPackedData.pageFrames(0,page))if(r[0]!=page)throw new AssertionError("Wrong native crop page");
  PetPackedData.release();if(!PetPackedData.available(0))throw new AssertionError("Cannot reload after release");
  System.out.println("PASS PetPackedCheck: "+count+" original frame sizes/anchors; "+omitted+" unreachable actions omitted");
 }
}
