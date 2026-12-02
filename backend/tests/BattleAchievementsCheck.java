import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/** Old saves, new level gates, account isolation and receipt-safe title totals. */
public final class BattleAchievementsCheck {
 static int checks;
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static byte[] legacy6(QuestBook b)throws Exception{
  var bytes=new ByteArrayOutputStream();var o=new DataOutputStream(bytes);
  o.writeInt(0x51535431);o.writeByte(6);o.writeByte(b.scope);o.writeInt(b.day);o.writeInt(b.week);o.writeInt(b.cycleClaims);o.writeInt(b.weaponMask);o.writeInt(b.mapMask);o.writeLong(b.storySeen);o.writeLong(b.storyAvailable);o.writeByte(b.tutorialStep);
  for(int n:b.totals)o.writeInt(n);for(int n:b.wallet)o.writeInt(n);
  for(int i=0;i<104;i++){o.writeBoolean(b.rows[i]!=null);if(b.rows[i]!=null)b.rows[i].write(o);}
  o.writeInt(b.nextParcel);o.writeByte(b.parcelCount());for(var p:b.parcels)if(p!=null)p.write(o);
  o.writeInt(b.payoutId);o.writeInt(b.payoutSerial);for(int n:b.pendingPayout)o.writeInt(n);o.writeUTF(b.lastOpenKey);for(int n:b.lastGrant)o.writeInt(n);return bytes.toByteArray();
 }
 static void migration()throws Exception{
  var old=new QuestBook(0);old.refresh(1000000000000L,70,5,QuestBook.defaults(),QuestData.TIERS);
  old.rows[99].claimed=true;old.wallet[0]=12345;old.totals[QuestData.PRECISION]=13;old.totals[QuestData.NUCLEAR]=7;old.addParcel(0,7,2000,4000);
  var next=QuestBook.read(new DataInputStream(new ByteArrayInputStream(legacy6(old))));
  ok(next.rows[99].claimed&&next.wallet[0]==12345&&next.parcelCount()==1,"Old rewards, claims and parcels survive upgrade");
  ok(next.combatTitles[1]==13&&next.combatTitles[3]==7&&next.combatTitles[0]==0,"Only exactly known historical title counters migrate");
  next.refresh(1000000000000L,70,5,QuestBook.defaults(),QuestData.TIERS);int n=0;
  for(int id=QuestData.LEVEL_START;id<QuestBook.DEFS;id++){var row=next.rows[id+12];ok(row!=null&&row.progress==0,"Level goals start after unlock, not from old totals");ok(row.level==QuestData.levelMin(id),"Rewards use milestone level");n++;}
  ok(n==84&&next.copy().rows.length==188,"All level quests persist in v7");
  for(int scope=0;scope<=1;scope++){
   var b=new QuestBook(scope);for(int level=1;level<=70;level++){
    b.refresh(1000000000000L,level,3,QuestBook.defaults(),QuestData.TIERS);int count=0;
    for(int id=QuestData.LEVEL_START;id<QuestBook.DEFS;id++){boolean present=b.rows[id+12]!=null;ok(present==(QuestData.levelMin(id)<=level),"Unlock only at the required level");if(QuestData.levelMin(id)==70)ok(QuestData.levelMetric(id)!=QuestData.HIGHER_KILL,"No level-70 goal requires an enemy beyond the level cap");if(present)count++;}
    ok(count==(level/5)*6,"Six new missions every five levels in both scopes");
   }
  }
  var definitions=QuestBook.defaults();for(int id=0;id<QuestData.EXTRA;id++){var d=definitions[id];d.enabled=true;d.minLevel=1;d.name="漢".repeat(60);d.description="漢".repeat(180);}
  var largest=new QuestBook(1);largest.refresh(1000000000000L,70,8,definitions,QuestData.TIERS);String encoded=QuestService.encode(largest);
  ok(Base64.getDecoder().decode(encoded).length<=100000&&encoded.length()<=140000,"Expanded catalog fits existing server/SQL ledger bounds even with maximum admin text");
 }
 public static void main(String[] args)throws Exception{
  migration();var store=new CloudStore.Memory();var host=Expansion780Check.session(store,"Achievement fixture",119);host.profile.experience=Progression.experienceForLevel(70);
  var other=Expansion780Check.session(store,"Other achievements",120);
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),store)){
   server.clock.shutdownNow();var r=server.new Room(host,0,0,-1);r.start();r.battle.winner=0;r.battle.over=true;
   int[] counts={2,3,4,5,6,7};System.arraycopy(counts,0,r.fightTitles.titleCounts[0],0,6);Arrays.fill(r.fightTitles.titleCounts[1],99);
   var events=server.quests.capture(r);server.quests.matches(events);server.quests.matches(events);
   var saved=server.quests.db.call(host.id,"load",Map.of());var book=QuestService.decode(Json.str(saved,"state"));
   ok(Arrays.equals(counts,book.combatTitles),"Only this human's server awards are saved exactly once");
   ok(book.totals[QuestData.PRECISION]==3&&book.totals[QuestData.NUCLEAR]==5,"Online title quests receive authoritative events");
   ok(Json.write(saved.get("combat_titles")).equals("[2,3,4,5,6,7]"),"Structured database counters accompany the ledger");
   var bytes=new ByteArrayOutputStream();server.quests.handle("battleachievements",host,new DataInputStream(new ByteArrayInputStream(new byte[24])),new DataOutputStream(bytes));
   var in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));ok(in.readUnsignedByte()==1,"Achievement read response version");for(int n:counts)ok(in.readInt()==n,"Client receives server counts, not submitted payload");ok(in.available()==0,"Bounded six-counter response");
   var fresh=server.quests.change(other.id,"view:test",(b,p,c)->null);ok(Arrays.equals(fresh.combatTitles,new int[6]),"Accounts are isolated");
   var oldRevision=Json.num(saved,"revision",0);var conflict=server.quests.db.call(host.id,"commit",Map.of("key","stale-title","revision",oldRevision,"state","bad","combat_titles",List.of(999,999,999,999,999,999)));ok(Boolean.TRUE.equals(conflict.get("conflict")),"Stale writes cannot overwrite counters");
   String email="achievements@tcp.test";store.register(email,"test-password-123","TCP medals");String account=store.login(email,"test-password-123").userId;
   server.quests.event(account,"match:tcp-medals",new int[QuestData.COUNT],0,counts);server.startTcp("127.0.0.1",0,8);
   try(var player=new TribalTcpCheck.Player(server.tcpPort(),email)){var reply=player.call("battleachievements",null);ok(reply.readUnsignedByte()==1,"Actual TCP endpoint routes the new read operation");for(int n:counts)ok(reply.readInt()==n,"TCP returns durable account counters");}
  }
  System.out.println("PASS BattleAchievementsCheck: "+checks+" checks");
 }
}
