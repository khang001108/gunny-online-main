/** Exact threshold, growth and migration checks, also runnable against client Progression. */
public final class ProgressionHF50Check {
 static int checks;static void check(boolean value){if(!value)throw new AssertionError("check "+checks);checks++;}
 public static void main(String[] args){
  int[] levels={1,5,10,15,20,25,30,40,50,60,65,70},xp={0,900,3150,6650,12650,21150,32150,66150,120150,205400,275400,370400};
  for(int i=0;i<levels.length;i++)check(Progression.experienceForLevel(levels[i])==xp[i]);
  int last=0;for(int lv=1;lv<=70;lv++){int threshold=Progression.experienceForLevel(lv);check(Progression.level(threshold)==lv);check(Progression.baseHp(threshold)==4650+150*(lv-1));check(Progression.growth(threshold,0)==5*(lv-1)&&Progression.growth(threshold,1)==8*(lv-1)&&Progression.growth(threshold,2)==3*(lv-1));check(Progression.within(threshold)==0);if(lv<70){int delta=Progression.limit(threshold);check(delta>last);last=delta;check(Progression.level(threshold+delta-1)==lv);}}
  int oldLevel=1;int previous=-1;for(int old=0;old<=120750;old++){if(oldLevel<70&&old>=25*oldLevel*(oldLevel+1))oldLevel++;int converted=Progression.migrateLegacy(old);check(Progression.level(converted)==oldLevel);check(converted>=previous);previous=converted;if(oldLevel<70){int start=25*(oldLevel-1)*oldLevel,oldWidth=50*oldLevel,newWidth=Progression.limit(converted);check((long)(old-start)*newWidth/(oldWidth)==Progression.within(converted));}}
  check(Progression.migrateLegacy(120751)==370401);check(Progression.migrateLegacy(Integer.MAX_VALUE)==Integer.MAX_VALUE);check(Progression.migrateLegacy(-1)==0);check(Progression.baseHp(370400)==15000);
  for(int b=0;b<BotRoster.COUNT;b++)check(Progression.level(Progression.botExperience(b))==BotRoster.LEVEL[b]);
  System.out.println("HF50 PASS "+checks+" checks");
 }
}
