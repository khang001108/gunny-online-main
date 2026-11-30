import java.util.*;
final class PvpCardReward {
 static int[] roll(int kind,Random random){int t=PvpCardRules.type(kind,random.nextInt(100));return new int[]{t,PvpCardRules.amount(kind,t,random.nextInt(100000))};}
 static int[] claim(GunnyServer server,GunnyServer.Room r,GunnyServer.Session s,int pick,int card)throws Exception{
  String match;int kind; synchronized(r){kind=r.kind;if(kind<0||kind>2||r.phase!=2||!r.settled||r.battle==null||!r.cardsOpen()||!r.rewardEligible(s)||pick<0||pick>=DungeonRewards.picks(kind,0)||card<0||card>=DungeonRewards.cards(kind,0))throw new IllegalArgumentException("Không có quyền nhận thẻ PvP");match=r.match;}
  int[] rolled=roll(kind,server.random);int[] granted=null;
  boolean memory=server.store instanceof CloudStore.Memory;
  for(int attempt=0;attempt<8;attempt++){
   int revision=-1;String state="";
   if(rolled[0]==PvpCardRules.EXP_CARD&&!memory){
    var stored=server.quests.db.call(s.id,"load",Map.of("key","pvp-exp:"+match+":"+pick));
    QuestBook book=QuestService.decode(Json.str(stored,"state"));
    try{book.addParcel(1,1,rolled[1],rolled[1]);revision=Json.num(stored,"revision",0);state=QuestService.encode(book);}
    catch(IllegalArgumentException full){rolled[0]=0;rolled[1]=PvpCardRules.amount(kind,0,server.random.nextInt(401));}
   }
   granted=server.store.claimPvp(match,s.id,pick,card,rolled[0],rolled[1],revision,state);if(granted!=null)break;
  }
  if(granted==null)throw new IllegalStateException("Sổ quà đang bận. Hãy thử lại.");final int[] reward=granted;
  if(memory&&reward[1]==PvpCardRules.EXP_CARD)server.quests.change(s.id,"pvp-exp:"+match+":"+pick,(book,profile,config)->{book.addParcel(1,1,reward[2],reward[2]);return null;});
  s.profile=server.store.profile(s.id);synchronized(r){if(match.equals(r.match)){r.cardNames[reward[0]]=s.profile.name;r.cardTypes[reward[0]]=reward[1];r.cardCoins[reward[0]]=reward[2];r.cardPicks.merge(s.id,pick+1,Math::max);}}server.events.signal();return reward;
 }
}
