/** Offline routing mirrors Online leave/returnroom/retreat without a socket. */
final class OfflineReturn {
 static final int PVP_LIST=0,PARTY_ROOM=1,DUNGEON_ROOM=2,DUNGEON_LIST=3;
 static int destination(boolean expedition,boolean party,boolean dungeonRoom){
  if(expedition)return dungeonRoom?DUNGEON_ROOM:DUNGEON_LIST;
  return party?PARTY_ROOM:PVP_LIST;
 }
 static int dungeonStage(int stage,boolean completed,boolean won){
  if(!completed)return Math.max(1,stage); // retreat preserves the stage, as Online waitingCopy does
  if(won&&stage==1)return 2;
  if(won&&stage>=3&&stage<6)return DungeonRewards.nextTribal(stage);
  return stage>=3?3:1;
 }
}
