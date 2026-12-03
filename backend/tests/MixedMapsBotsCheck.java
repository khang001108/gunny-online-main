import java.net.*;
import java.nio.file.*;
import java.util.*;

/** Real hard/soft craters, stable room identities and legal varied bot tactics. */
public final class MixedMapsBotsCheck {
 static int checks;
 static void ok(boolean yes,String why){if(!yes)throw new AssertionError(why);checks++;}
 static final class Flat implements Battle.Ground {
  public boolean solid(int x,int y){return x>=0&&x<600&&y>=270&&y<330;}
  public int surface(int x,int y){return 270;}
  public void crater(int x,int y,int r){}
 }
 static Battle fixture(int bot){
  Battle b=new Battle(new Flat());b.start(false);b.active=1;b.botActing=true;
  var u=b.units[1];u.x=150;u.y=270;u.hp=u.maxHp=10000;u.experience=Progression.botExperience(bot);u.botStyle=BotRoster.style(bot);u.energy=240;u.rage=0;
  b.units[0].x=450;b.units[0].y=270;b.units[0].hp=b.units[0].maxHp=10000;
  Battle.botKit(u,bot);return b;
 }
 public static void main(String[] args)throws Exception {
  ok(Files.readString(Path.of("client/src/BotRoster.java")).equals(Files.readString(Path.of("backend/src/BotRoster.java"))),"Shared bot roster");
  ok(BotRoster.COUNT==24,"Four male bots appended without renumbering existing bots");
  int itemMask=0,propMask=0,stealthUses=0,turns=0;Set<String> outfits=new HashSet<>();
  for(int bot=0;bot<BotRoster.COUNT;bot++){
   Battle initial=fixture(bot);ok(Battle.validKit(initial.units[1].kit),"Unique valid kit "+bot);
   ok(BotRoster.look(bot).length==6,"Every bot sends all six appearance fields");
   for(int rage:new int[]{0,100}){
    Battle live=fixture(bot);live.botActing=false;live.units[1].weapon=BotRoster.WEAPON[bot];live.units[1].rage=rage;
    for(int tick=0;tick<500&&live.bursts==0&&!live.pendingNext;tick++)live.botTurn();
    ok(live.bursts>0||live.pendingNext,"Bot completes an actual normal/POW turn "+bot);
    ok(live.units[1].energy>=0,"Live turn respects energy");
   }
   if(bot>=14){ok(WeaponCatalog.valid(BotRoster.WEAPON[bot])&&BotRoster.WEAPON[bot]>=10,"New bot uses new weapon");ok(outfits.add(Arrays.toString(BotRoster.look(bot))),"Each modular outfit is unique");ok(BotRoster.SEX[bot]==(bot<20?1:0)&&BotRoster.custom(bot)&&(BotRoster.mask(bot)&2)==0,"New bot uses separate clothing and correct gender");if(bot>14&&bot<20)ok(BotRoster.LEVEL[bot]>BotRoster.LEVEL[bot-1],"Original six bots keep their progression");}
   for(int turn=1;turn<=24;turn++)for(int scenario=0;scenario<7;scenario++){
    Battle b=fixture(bot);var u=b.units[1];b.turn=turn;b.teams=scenario==3||scenario==6;u.team=0;b.units[0].team=1;
    if(scenario==1||scenario==3)u.hp=3500;
    if(scenario==2)u.rage=60;
    if(scenario==4)u.rage=100;
    if(scenario>=5)b.units[0].x=230;
    b.botSupport();b.botAttackItems();turns++;
    ok(u.energy>=0&&u.energy<=240,"AI obeys player energy limits");
    for(int k=0;k<3;k++)if((u.itemUsed&(1<<k))!=0){itemMask|=1<<u.kit[k];if(u.kit[k]==0||u.kit[k]==3)stealthUses++;}
    propMask|=b.usedProps&63;
    if(scenario==0)ok(u.invisible==0,"Healthy distant bots do not spam stealth");
   }
  }
  ok(itemMask==63,"All six equipped item effects exercised, got "+itemMask);
  ok((propMask&39)==39,"Extra, triple, boost and POW tactics exercised");
  ok(stealthUses<turns/4,"Stealth is situational");
  String[] maleNames={"Huấn Hoa Hồng","Phú Lê","Trường Con","Khá Bảnh"};int[] maleLevels={70,67,63,60},maleWeapons={19,10,11,13};
  for(int i=0;i<4;i++){int id=20+i;ok(BotRoster.NAMES[id].equals(maleNames[i])&&BotRoster.LEVEL[id]==maleLevels[i]&&BotRoster.WEAPON[id]==maleWeapons[i],"Reference identity, level and distinct weapon "+id);}
  ok((BotRoster.mask(21)&16)==0,"Phu Le does not equip hair");
  var store=new CloudStore.Memory();var host=Expansion780Check.session(store,"Bot fixtures",77);host.actors=true;
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();Set<Integer> randomBots=new HashSet<>();
   for(int r=0;r<80;r++){var room=server.new Room(host,0,0,-1);int id=room.avatars[1].botId;randomBots.add(id);for(int poll=0;poll<5;poll++){room.refreshWaiting();ok(room.avatars[1].botId==id,"Bot identity stable during room polls");ok(room.avatars[1].look.length==6,"Waiting-room appearance keeps the complete wire shape");}room.start();ok(room.battle.units[1].weapon==BotRoster.WEAPON[id],"Waiting weapon matches battle");ok(room.battle.units[1].experience==Progression.botExperience(id),"Difficulty follows bot level");}
   ok(randomBots.size()>=10,"New rooms randomize across the roster");
   for(int map:new int[]{4,39,40,41,42,43,44}){
    var g=server.new Ground(map);boolean[] before=g.solid.clone();g.crater(300,165,1000);int hard=0,removed=0;
    for(int bit=0;bit<before.length;bit++){boolean immutable=(g.hard[bit>>3]&(1<<(bit&7)))!=0;ok(g.solid[bit]==(before[bit]&&immutable),"Hard/soft PC crater mask "+map);if(g.solid[bit])hard++;if(before[bit]&&!g.solid[bit])removed++;}
    ok(hard>0,"Immutable PC terrain present");ok(map==39?removed==0:removed>0,"Requested destruction class "+map);
   }
  }
  ok(!GameRelease.accepts(0x474e5968),"Old clients cannot receive unknown new bot and map IDs");
  System.out.println("PASS MixedMapsBotsCheck: "+checks+" checks; item effects="+itemMask+", stealth="+stealthUses+"/"+turns);
 }
}
