import java.net.InetSocketAddress;
import java.nio.file.Path;
/** Regression checks using the actual collision terrain and authoritative tick rules. */
public final class TribalDeathTotem7923Check {
 static int checks;
 static void ok(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
 static Battle raid(GunnyServer server,int map,int encounter,int diff,int party){
  Battle b=new Battle(server.new Ground(map));b.start(true);b.configureOnlineTeam();b.explicitHumans=true;
  for(int i=0;i<6;i+=2){b.units[i].hp=i/2<party?30000:0;b.units[i].maxHp=30000;b.units[i].human=true;}
  TribalRules.setup(b,encounter,diff,false);b.tribalFx=0;b.tribalState=TribalRules.IDLE;return b;
 }
 static void safe(Battle b,int slot){Battle.Unit u=b.units[slot];ok(u.hp>0&&u.y==b.ground.surface(u.x,5)&&u.y<Battle.H-12,"NPC stands on real ground");}
 static void twins(GunnyServer server){for(int map=9;map<=10;map++)for(int diff=0;diff<3;diff++)for(int party=1;party<=3;party++){
  Battle b=raid(server,map,2,diff,party);
  int f=TribalRules.summon(b,TribalRules.FATIGUE,178),c=TribalRules.summon(b,TribalRules.CHAIN,300);
  ok(f>=6&&c>=6&&f!=c,"Two separate totems");safe(b,f);safe(b,c);
  ok(b.units[f].x<=Battle.W/2-35&&b.units[c].x>=Battle.W/2+35,"Totems on separate sides, not center/void");
  ok(TribalRules.summon(b,TribalRules.FATIGUE,0)==-1&&TribalRules.summon(b,TribalRules.CHAIN,0)==-1,"No duplicate totems");
  for(int t=0;t<4;t++){b.beginTurn(0);ok(b.units[0].energy==b.units[0].maxEnergy-TribalRules.fatigue(b),"Fatigue applies four player turns");ok(b.units[c].hp>0,"Chain remains during four player turns");}
  b.beginTurn(0);ok(b.units[f].hp==0&&b.units[c].hp==0&&b.units[0].energy==b.units[0].maxEnergy,"Totems expire and debuffs clear");
  int a=b.units[0].angle;b.adjustAngle(1);ok(b.units[0].angle==a+1,"Expired chain unlocks angle");
  b.units[3].hp=0;b.check();ok(b.units[3].dead&&TribalRules.npcVisible(b,3),"Bulan plays death pose once");
  for(int i=0;i<30;i++)b.tickVisuals();ok(!TribalRules.npcVisible(b,3),"Dead Bulan disappears after animation");
  b.tribalState=TribalRules.DEAD;ok(!TribalRules.npcVisible(b,3),"Global final state cannot resurrect dead Bulan art");b.tribalState=TribalRules.IDLE;
  for(int i=0;i<TribalRules.reviveRounds;i++)TribalRules.round(b);
  ok(b.units[3].hp>0&&!b.units[3].dead&&b.units[3].lastBuff==14&&TribalRules.npcVisible(b,3),"Real sibling revival remains and uses spawn animation");
  b.units[1].hp=b.units[3].hp=0;b.check();ok(b.tribalOutcome==0,"Both twins dead yields victory");
 }}
 static void wave(GunnyServer server){for(int diff=0;diff<3;diff++){
  Battle b=raid(server,8,1,diff,3);int killed=0;
  while(b.tribalGoal>0){int live=0;for(int i=0;i<b.unitCount;i++)if(b.units[i].npc==TribalRules.SPEAR&&b.units[i].hp>0){safe(b,i);for(int j=i+1;j<b.unitCount;j++)if(b.units[j].npc==TribalRules.SPEAR&&b.units[j].hp>0)ok(Math.abs(b.units[i].x-b.units[j].x)>=15,"No stacking freshly spawned troops");live++;b.units[i].hp=0;}
   ok(live>0,"Wave can always refill before goal");b.check();killed+=live;if(b.tribalGoal>0)TribalRules.round(b);
  }ok(killed==TribalRules.GOAL&&b.tribalOutcome==0,"Actual 20 kills, not spawns, complete stage one");
 }}
 static void sulan(GunnyServer server){for(int diff=0;diff<3;diff++){
  Battle b=raid(server,11,4,diff,3);b.beginTurn(0);b.units[1].hp=0;b.settle=80;b.check();
  for(int i=0;i<45;i++)b.tickVisuals();ok(b.units[1].flashTicks==0&&TribalRules.sulanDeathWaiting(b,1)&&TribalRules.npcVisible(b,1),"Gold stays visible after hit-flash ends while turn settles");
  ok(b.tribalFx==0&&b.tribalPhase==1,"No premature transformation while resolving shot");
  b.settle=0;b.check();ok(b.tribalFx==0&&TribalRules.sulanDeathWaiting(b,1),"Zero HP does not immediately start gold cutscene");
  b.next();ok(b.active==2&&b.tribalFx==0&&TribalRules.npcVisible(b,1),"Second player receives remaining turn while boss stays visible");
  b.next();ok(b.active==4&&b.tribalFx==0&&TribalRules.npcVisible(b,1),"Third player receives remaining turn while boss stays visible");
  b.next();ok(b.active==1&&b.tribalState==TribalRules.TRANSFORM&&b.tribalFx==SulanRules.TRANSFORM,"One death scene at Sulan's scheduled turn");
  for(int i=0;i<SulanRules.GOLD_END;i++){ok(TribalRules.npcVisible(b,1),"Gold remains visible during death animation");b.tick();}
  b.tick();ok(b.units[1].npc==TribalRules.RAGE&&b.units[1].hp>0&&b.tribalPhase==2,"Red replaces gold in same slot");
  while(b.tribalFx>0)b.tick();ok(b.units[6].npc==TribalRules.BEAN&&b.units[6].hp>0,"Pea arrives before normal turns resume");
  b.beginTurn(1);b.units[1].power=0;b.tick();safe(b,12);ok(b.units[12].npc==TribalRules.HEAL&&Math.abs(b.units[12].x-b.units[1].x)>=24,"Red heal totem avoids boss and map gaps");
  b.beginTurn(0);b.units[1].hp=0;b.settle=80;b.check();for(int i=0;i<45;i++)b.tickVisuals();ok(TribalRules.sulanDeathWaiting(b,1)&&TribalRules.npcVisible(b,1),"Red also waits visibly at zero HP");
  b.settle=0;b.check();ok(b.tribalState==TribalRules.DEAD,"Final death sequence");for(int i=0;i<SulanRules.DEATH+Battle.RESULT_DELAY_TICKS;i++)b.tick();ok(b.over&&b.winner==0,"Final death and result delay finish normally");
 }
 for(int i=-5;i<=40;i++)ok(TribalRules.npcDeathFrame(i)>=0&&TribalRules.npcDeathFrame(i)<=6,"Never sample alive reset frame 7");
 }
 static void online(GunnyServer server)throws Exception{
  for(int party=1;party<=3;party++){
   GunnyServer.Room r=HF38SulanRecoveryCheck.room(server,party,0);Battle b=r.battle;
   HF38SulanRecoveryCheck.advance(r,SulanRules.INTRO+5);HF38SulanRecoveryCheck.ack(r);
   b.units[1].hp=0;b.check();ok(b.tribalFx==0&&TribalRules.npcVisible(b,1),"Online zero HP waits for boss turn");
   for(int n=0;n<party;n++){
    ok(b.active==2*n&&b.input(),"Remaining online player can act");
    GunnyServer.Session owner=r.members[2*n];r.command(owner,owner.sequence+1,4,0);
    ok(b.pendingNext,"Online pass emits end-of-turn state");HF38SulanRecoveryCheck.ack(r);
   }
   ok(b.active==1&&b.tribalFx==SulanRules.TRANSFORM,"Server starts cutscene on boss turn after ACKs");
   HF38SulanRecoveryCheck.advance(r,SulanRules.TRANSFORM+5);
   ok(b.tribalPhase==2&&b.units[1].hp>0&&b.units[6].hp>0&&HF38SulanRecoveryCheck.frames(r,5)>=SulanRules.TRANSFORM,"All authoritative transform frames streamed");
   HF38SulanRecoveryCheck.ack(r);ok(b.active==0&&b.input(),"Online player regains control after cinematic ACK");
  }
 }
 public static void main(String[] args)throws Exception{
  try(GunnyServer server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),new CloudStore.Memory())){server.clock.shutdownNow();twins(server);wave(server);sulan(server);online(server);}
  System.out.println("PASS "+checks+" real terrain, 3 difficulties/party sizes, totem/death/transform/wave checks");
 }
}
