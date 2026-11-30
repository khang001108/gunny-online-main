import java.util.*;
public class ExpeditionHF51Check {
 static int checks; static void ok(boolean v){if(!v)throw new AssertionError("check "+checks);checks++;}
 static int[] inventory(CloudStore.Profile p){return new int[]{p.stones,p.craftStones[0],p.craftStones[1],p.craftStones[2],p.craftStones[3],p.luckyCharms,p.protectionCharms};}
 static Map<String,Object> only(int item){var r=new HashMap<>(RewardSettings.row(false,3));for(int i=0;i<7;i++){r.put(RewardSettings.weightKey(i),i==item?100:0);r.put(RewardSettings.cardKey(i)+"Min",2);r.put(RewardSettings.cardKey(i)+"Max",2);}return r;}
 public static void main(String[] args)throws Exception{
  ok(RewardSettings.validate(RewardSettings.defaults()).equals(RewardSettings.defaults()));
  Random rng=new Random(51);for(int f=0;f<2;f++)for(int d=0;d<4;d++){int row=ExpeditionCards.row(f==1,d);var r=RewardSettings.row(f==1,d);int[] counts=new int[7];for(int n=0;n<100;n++){int i=ExpeditionCards.item(ExpeditionCards.WEIGHTS[row],n);counts[i]++;int[] x=ExpeditionCards.roll(f==1,d,n,0);ok(x[0]==ExpeditionCards.type(i)&&x[1]==ExpeditionCards.MIN[row][i]);x=ExpeditionCards.roll(f==1,d,n,ExpeditionCards.MAX[row][i]-ExpeditionCards.MIN[row][i]);ok(x[1]==ExpeditionCards.MAX[row][i]);}ok(Arrays.equals(counts,ExpeditionCards.WEIGHTS[row]));for(int n=0;n<1000;n++){int[] x=DeckReveal.dungeonCard(r,0,rng);int i=0;while(ExpeditionCards.type(i)!=x[0])i++;ok(counts[i]>0&&x[1]>=ExpeditionCards.MIN[row][i]&&x[1]<=ExpeditionCards.MAX[row][i]);}}
  var store=new CloudStore.Memory();var u=Expansion780Check.session(store,"Reward51",70);u.profile.dungeonClear=true;var players=List.<Map<String,Object>>of(Map.of("id",u.id,"team",0));
  for(int i=0;i<7;i++){var cfg=only(i);String match=UUID.randomUUID().toString();store.finishDungeon780(match,0,players,2);int[] before=inventory(u.profile);int[] result=store.claimExpedition(match,u.id,0,0,3,cfg);ok(result[1]==ExpeditionCards.type(i)&&result[2]==2);int[] after=inventory(u.profile);for(int j=0;j<7;j++)ok(after[j]-before[j]==(j==i?2:0));ok(Arrays.equals(result,store.claimExpedition(match,u.id,0,0,3,cfg)));ok(Arrays.equals(after,inventory(u.profile)));try{store.claimExpedition(match,u.id,0,1,3,cfg);throw new AssertionError("duplicate pick");}catch(IllegalArgumentException expected){checks++;}
   String tribal=UUID.randomUUID().toString();store.tribal("finish",Map.of("match",tribal,"run",UUID.randomUUID().toString(),"stage",4,"difficulty",2,"winner",0,"players",players,"config",cfg,"min",2,"max",2));before=inventory(u.profile);var tr=store.tribal("claim",Map.of("match",tribal,"user",u.id,"pick",0,"card",0));ok(Json.num(tr,"type",0)==ExpeditionCards.type(i)&&Json.num(tr,"amount",0)==2);after=inventory(u.profile);for(int j=0;j<7;j++)ok(after[j]-before[j]==(i==j?2:0));ok(tr.equals(store.tribal("claim",Map.of("match",tribal,"user",u.id,"pick",0,"card",0))));ok(Arrays.equals(after,inventory(u.profile)));
  }
  System.out.println("HF51 expedition checks passed: "+checks);
 }
}
