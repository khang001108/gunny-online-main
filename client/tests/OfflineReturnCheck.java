/** Pure Java routing regression checks; no emulator or network needed. */
public final class OfflineReturnCheck {
 static int checks;
 static void check(boolean b,String message){if(!b)throw new AssertionError(message);checks++;}
 public static void main(String[] args){
  check(OfflineReturn.destination(false,false,false)==OfflineReturn.PVP_LIST,"solo or no room");
  check(OfflineReturn.destination(false,true,false)==OfflineReturn.PARTY_ROOM,"private and team");
  check(OfflineReturn.destination(true,false,true)==OfflineReturn.DUNGEON_ROOM,"dungeon room exists");
  check(OfflineReturn.destination(true,false,false)==OfflineReturn.DUNGEON_LIST,"dungeon room missing");
  for(int i=1;i<=6;i++){
   check(OfflineReturn.dungeonStage(i,false,false)==i,"retreat keeps stage "+i);
   check(OfflineReturn.dungeonStage(i,true,false)==(i>=3?3:1),"loss resets campaign "+i);
  }
  int[] next={2,1,4,6,6,3};
  for(int i=1;i<=6;i++)check(OfflineReturn.dungeonStage(i,true,true)==next[i-1],"win advances or resets "+i);
  System.out.println("PASS: "+checks+" offline return policy checks");
 }
}
