/** Ball and impact links from original BallList.xml and petskillinfo.xml. */
final class PetProjectileData {
 static int ball(int skill){if(skill>=100)return PetFullProjectileData.ball(skill);switch(skill){
 case 25:
 case 26:
 case 27:
 return 10005;
 case 34:
 case 35:
 case 36:
 return 10006;
 case 28:
 case 29:
 case 30:
 return 10007;
 case 31:
 case 32:
 case 33:
 return 10008;
 case 91:
 case 92:
 return 10009;
 default:return -1;}}
 static int impact(int skill){switch(ball(skill)){case 10006:return 0;case 10007:case 10009:return 1;case 10008:return 2;case 10005:return 3;default:return -1;}}
 static final int[] COUNT={49,47,20,50}, FPS={24,24,25,24};
 static int lifetime(int skill){if(skill>=100){int i=PetFullProjectileData.index(skill);if(i<0)return 24;int id=PetFullProjectileData.BLAST[i];return id<0?24:(PetFullProjectileData.count(id,true)*30+PetFullProjectileData.fps(id,true)-1)/PetFullProjectileData.fps(id,true);}int i=impact(skill);return i<0?24:(COUNT[i]*30+FPS[i]-1)/FPS[i];}
}
