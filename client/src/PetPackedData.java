import java.io.*;
/** Bounded lazy frame-index cache for the lossless cross-action pet atlases. */
final class PetPackedData {
 static final int[] movies={-1,-1,-1,-1,-1,-1};
 static final int[][][][] cache=new int[6][][][];
 static final boolean[] missing=new boolean[65];
 static int next;
 static int[][][] movie(int movie){
  if(movie<0||movie>=65||missing[movie])return null;
  for(int i=0;i<movies.length;i++)if(movies[i]==movie)return cache[i];
  String name=""+(movie+1);while(name.length()<3)name="0"+name;
  InputStream stream=PetPackedData.class.getResourceAsStream("/petpacked-pet"+name+".dat");
  if(stream==null){missing[movie]=true;return null;}
  try{
   DataInputStream in=new DataInputStream(stream);
   if(in.readInt()!=0x50505431)throw new IOException("Pet packed index header");
   int actions=in.readUnsignedShort();if(actions<1||actions>24||actions!=PetFullMovieData.DURATION[movie].length)throw new IOException("Pet packed actions");
   int[][][] frames=new int[actions][][];
   for(int a=0;a<actions;a++){
    int count=in.readUnsignedShort(),length=in.readUnsignedShort();
    if(count>length||(count==0)!=(length==0))throw new IOException("Pet packed frame count");
    int[][] unique=new int[count][7];
    for(int f=0;f<count;f++){
     for(int k=0;k<7;k++)unique[f][k]=in.readShort();
     int[] r=unique[f];if(r[0]<0||r[1]<0||r[2]<0||r[3]<1||r[4]<1||r[1]+r[3]>256||r[2]+r[4]>256)throw new IOException("Pet packed bounds");
    }
    frames[a]=new int[length][];
    for(int f=0;f<length;f++){int id=in.readUnsignedShort();if(id>=count)throw new IOException("Pet packed reference");frames[a][f]=unique[id];}
   }
   if(in.read()!=-1)throw new IOException("Pet packed trailing data");
   int slot=next;next=(next+1)%movies.length;movies[slot]=movie;cache[slot]=frames;return frames;
  }catch(IOException e){throw new IllegalStateException(e.toString());}
  finally{try{stream.close();}catch(IOException ignored){}}
 }
 static int[][] frames(int movie,int action){int[][][] data=movie(movie);return data==null?null:data[action].length==0?data[0]:data[action];}
 static boolean available(int movie){return movie(movie)!=null;}
 static int[][] pageFrames(int movie,int page){
  int[][][] data=movie(movie);if(data==null)return new int[0][];
  int[][] found=new int[512][];int count=0;
  for(int a=0;a<data.length;a++)for(int f=0;f<data[a].length;f++){
   int[] r=data[a][f];if(r[0]!=page)continue;boolean duplicate=false;
   for(int i=0;i<count;i++)if(found[i][1]==r[1]&&found[i][2]==r[2]&&found[i][3]==r[3]&&found[i][4]==r[4]){duplicate=true;break;}
   if(!duplicate){if(count==found.length)return new int[0][];found[count++]=r;}
  }
  int[][] result=new int[count][];System.arraycopy(found,0,result,0,count);return result;
 }
 static void release(){for(int i=0;i<movies.length;i++){movies[i]=-1;cache[i]=null;}next=0;}
}
