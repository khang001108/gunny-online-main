import java.util.*;
public final class PvpCardsHF49Check {
 static int checks; static void check(boolean v){if(!v)throw new AssertionError("check "+checks);checks++;}
 static void reject(Runnable fn){try{fn.run();throw new AssertionError("accepted invalid claim");}catch(IllegalArgumentException expected){checks++;}}
 public static void main(String[] args)throws Exception{
  for(int k=0;k<3;k++)for(int r=0;r<100;r++)for(int i=0;i<1000;i++){int t=PvpCardRules.type(k,r),a=PvpCardRules.amount(k,t,i);check(PvpCardRules.valid(k,t,a));check(k==2||t==0);}
  for(int k=0;k<3;k++){check(DungeonRewards.cards(k,0)==(k==2?18:9));check(DungeonRewards.picks(k,0)==(k==2?2:1));}
  for(int t:new int[]{0,1,4,5,8,9}){int count=0;for(int r=0;r<100;r++)if(PvpCardRules.type(2,r)==t)count++;check(count>0);}
  check(!PvpCardRules.valid(0,0,801));check(!PvpCardRules.valid(1,0,501));check(!PvpCardRules.valid(2,1,6));check(!PvpCardRules.valid(2,4,4));check(!PvpCardRules.valid(2,8,150));
  var store=new CloudStore.Memory();store.register("a@test.local","password123","TestA");store.register("b@test.local","password123","TestB");var a=store.login("a@test.local","password123").userId;var b=store.login("b@test.local","password123").userId;var pa=store.profile(a);var pb=store.profile(b);
  var players=List.of(Map.<String,Object>of("id",a,"team",0,"damage",100),Map.<String,Object>of("id",b,"team",1,"damage",100));
  int start=pa.coins;store.settle("solo",0,players,1);check(pa.coins==start);check(pa.experience==300);check(pb.experience==100);
  store.claimPvp("solo",a,0,0,0,500,-1,"");check(pa.coins==start+500);
  check(Arrays.equals(store.claimPvp("solo",a,0,1,0,100,-1,""),new int[]{0,0,500}));check(pa.coins==start+500);
  reject(()->store.claimPvp("solo",a,1,1,0,100,-1,""));reject(()->store.claimPvp("solo",b,0,0,0,100,-1,""));reject(()->store.claimPvp("solo",b,0,9,0,100,-1,""));
  store.settle("private",0,players,0);store.claimPvp("private",a,0,8,0,800,-1,"");check(pa.coins==start+1300);reject(()->store.claimPvp("private",b,0,0,0,100,-1,""));
  store.settle("team",0,players,2);reject(()->store.claimPvp("team",a,1,17,9,1,-1,""));store.claimPvp("team",a,0,17,4,3,-1,"");store.claimPvp("team",a,1,16,9,1,-1,"");check(pa.craftStones[0]==3);check(pa.vipCards[0]==1);store.claimPvp("team",a,1,15,9,1,-1,"");check(pa.vipCards[0]==1);reject(()->store.claimPvp("team",b,0,16,5,3,-1,""));store.claimPvp("team",b,0,14,5,3,-1,"");check(pb.craftStones[1]==3);store.claimPvp("team",b,1,13,1,5,-1,"");check(pb.stones==5);
  QuestBook book=new QuestBook(1);int exp=pa.experience;book.addParcel(1,1,100,100);book.addParcel(1,1,200,200);book.addParcel(1,1,100,100);check(book.parcelCount()==2);check(pa.experience==exp);QuestBook decoded=QuestService.decode(QuestService.encode(book));check(decoded.parcels[0].quantity==2);check(decoded.openParcel(decoded.parcels[0].id,2)[1]==200);
  for(int stage=1;stage<=6;stage++){check(DungeonRewards.cards(3,stage)==(DungeonRewards.crossing(3,stage)?9:18));check(DungeonRewards.picks(3,stage)==(DungeonRewards.crossing(3,stage)?1:2));}
  System.out.println("HF49 PASS: "+checks+" checks");
 }
}
