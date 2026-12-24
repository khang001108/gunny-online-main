/** HF51 default expedition card table. Index 0..4 stones, 5 lucky, 6 protection. */
final class ExpeditionCards {
 static final int LUCKY=2, PROTECT=10;
 static final int[][] WEIGHTS={{55,30,10,0,0,5,0},{45,30,15,0,0,8,2},{30,25,25,10,0,7,3},{15,20,25,15,10,10,5},{55,30,10,0,0,5,0},{40,30,15,5,0,8,2},{25,25,25,10,5,7,3},{15,20,25,15,10,10,5}};
 static final int[][] MIN={{1,1,1,0,0,1,0},{1,1,1,0,0,1,1},{2,1,1,1,0,2,1},{2,2,1,1,1,3,1},{2,1,1,1,0,1,1},{2,2,1,1,1,2,1},{2,2,2,1,1,3,1},{3,3,2,2,1,5,2}};
 static final int[][] MAX={{2,1,1,0,0,1,0},{2,2,1,0,0,2,1},{3,3,2,1,0,3,1},{4,3,2,1,1,5,2},{2,2,1,1,0,3,1},{3,3,2,1,1,4,1},{4,4,3,2,1,5,2},{5,5,4,2,2,8,3}};
 static int row(boolean tribal,int d){return (tribal?4:0)+Math.max(0,Math.min(3,d));}
 static int item(int[] weights,int roll){int sum=0;for(int i=0;i<7;i++){sum+=weights[i];if(roll<sum)return i;}throw new IllegalArgumentException("Invalid card weights");}
 static int type(int i){return i==5?LUCKY:i==6?PROTECT:StoneDrops.type(i+1);}
 static int amount(int min,int max,int roll){return min+roll%(max-min+1);}
 static int[] roll(boolean tribal,int d,int chance,int quantity){int r=row(tribal,d),i=item(WEIGHTS[r],chance);return new int[]{type(i),amount(MIN[r][i],MAX[r][i],quantity)};}
}
