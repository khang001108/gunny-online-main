/** Shared bonus distribution. No random combat state is consumed. */
final class DailyRewards {
 static int roll(int n){n^=n>>>16;n*=0x45d9f3b;n^=n>>>16;return (n&0x7fffffff)%100;}
 static int mission(int cat,int seed){int r=roll(seed);switch(cat){case 0:return r<25?2:-1;case 1:return r<35?0:-1;case 2:return r<75?1:3;case 3:return r<10?0:r<20?2:-1;case 4:return 3;default:return -1;}}
 static int pvp(int kind,int seed){int r=roll(seed);if(kind==1)return r<5?2:-1;if(kind==0)return r<4?0:r<8?2:-1;if(kind==2)return r<5?0:r<8?1:r<11?2:r<12?3:-1;return -1;}
 static boolean due(QuestBook b,int day){return day>b.attendanceDay;}
 static boolean seventh(QuestBook b){return b.attendanceCount==6;}
 static void checkIn(QuestBook b,int day,int level){if(!due(b,day))throw new IllegalArgumentException("Hôm nay đã điểm danh.");b.addParcel(0,QuestGifts.icon(0,level),500,1000);int grade=QuestGifts.band(level);b.addParcel(2+grade,QuestGifts.icon(2+grade,level),5,15);b.attendanceDay=day;b.attendanceCount=(b.attendanceCount+1)%7;}
}
