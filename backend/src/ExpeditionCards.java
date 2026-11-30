/** HF51 default expedition card table. Index 0..4 stones, 5 lucky, 6 protection. */
final class ExpeditionCards {
 static final int LUCKY=2, PROTECT=10;
 static final int[][] WEIGHTS={{55,30,10,0,0,5,0},{45,30,15,0,0,8,2},{30,25,25,10,0,7,3},{15,20,25,15,10,10,5},{55,30,10,0,0,5,0},{40,30,15,5,0,8,2},{25,25,25,10,5,7,3},{15,20,25,15,10,10,5}};
 static final int[][] MIN={{2,1,1,0,0,1,0},{3,2,1,0,0,1,1},{5,2,1,1,0,2,1},{8,3,2,1,1,3,1},{5,2,1,1,0,1,1},{6,3,2,1,1,2,1},{8,4,3,2,1,3,1},{10,5,4,3,2,5,2}};
 static final int[][] MAX={{5,2,1,0,0,1,0},{7,3,2,0,0,2,1},{10,5,3,1,0,3,1},{15,6,4,2,1,5,2},{8,4,2,1,0,3,1},{10,5,3,2,1,4,1},{15,7,5,3,2,5,2},{20,10,7,4,3,8,3}};
 static int row(boolean tribal,int d){return (tribal?4:0)+Math.max(0,Math.min(3,d));}
 static int item(int[] weights,int roll){int sum=0;for(int i=0;i<7;i++){sum+=weights[i];if(roll<sum)return i;}throw new IllegalArgumentException("Invalid card weights");}
 static int type(int i){return i==5?LUCKY:i==6?PROTECT:StoneDrops.type(i+1);}
 static int amount(int min,int max,int roll){return min+roll%(max-min+1);}
 static int[] roll(boolean tribal,int d,int chance,int quantity){int r=row(tribal,d),i=item(WEIGHTS[r],chance);return new int[]{type(i),amount(MIN[r][i],MAX[r][i],quantity)};}
}
