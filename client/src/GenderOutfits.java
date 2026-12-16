/** Keep two outfits; weapon and other account-wide equipment are not gender-specific. */
final class GenderOutfits {
    static final int WIDTH=8, LENGTH=16;
    interface Owned { boolean owns(int kind,int id); }
    static int[] empty(){int[] a=new int[LENGTH];for(int i=0;i<a.length;i++)a[i]=-1;return a;}
    static void capture(int[] a,int sex,int skin,int mask,int[] look){capture(a,sex,skin,mask,look,(mask&2)==0);}
    static void capture(int[] a,int sex,int skin,int mask,int[] look,boolean custom){int at=sex*WIDTH;a[at]=skin;a[at+1]=(mask&254)|(((mask&2)!=0&&custom)?1:0);System.arraycopy(look,0,a,at+2,6);}
    static int[] restore(int[] a,int sex,int skin,int mask,int[] look,Owned owned){return restore(a,sex,skin,mask,look,(mask&2)==0,owned);}
    static int[] restore(int[] a,int sex,int skin,int mask,int[] look,boolean custom,Owned owned){
        int at=sex*WIDTH;int[] out=new int[WIDTH+1];
        // First visit: keep any compatible, owned item IDs, otherwise use base appearance.
        boolean saved=a[at]>=0&&ItemRules.validMask(a[at+1]);
        int desired=saved?a[at+1]:mask&254;
        out[0]=saved?a[at]:skin;out[1]=(mask&1)|(desired&254);
        if(!owned.owns(1,out[0])){out[0]=0;if(!owned.owns(1,0))out[1]&=~2;}
        for(int k=0;k<6;k++){
            int id=saved?a[at+2+k]:look[k];
            if(!owned.owns(k+2,id)){id=0;if(!owned.owns(k+2,0))out[1]&=~(1<<(k+2));}
            out[2+k]=id;
        }
        if(out[7]==0)out[1]&=~128;
        out[8]=((out[1]&2)==0||(saved?(desired&1)!=0:custom))?1:0;
        return out;
    }
}
