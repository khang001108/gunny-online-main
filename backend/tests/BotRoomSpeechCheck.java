import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

public final class BotRoomSpeechCheck {
 static int passed;
 static void ok(boolean x,String label){if(!x)throw new AssertionError(label);passed++;System.out.println("PASS: "+label);}
 static DataInputStream poll(GunnyServer server,GunnyServer.Session s,int phase)throws Exception{
  var buf=new ByteArrayOutputStream();var w=new DataOutputStream(buf);w.writeInt(s.room);w.writeByte(phase);
  var out=new ByteArrayOutputStream();server.chat.handle("chatroom",s,new DataInputStream(new ByteArrayInputStream(buf.toByteArray())),new DataOutputStream(out));return new DataInputStream(new ByteArrayInputStream(out.toByteArray()));
 }
 static GunnyServer.Session player(){var s=new GunnyServer.Session();s.profile=new CloudStore.Profile("tester","Tester");s.profile.id=s.id="tester";s.profile.name="Tester";s.lastSeen=System.currentTimeMillis();return s;}
 static int bubble(GunnyServer.Room r,long t){for(int i=0;i<r.count;i++)if(r.botSpeech.visible(r,i,r.phase,t)!=null)return i;return -1;}
 public static void main(String[] args)throws Exception{
  try(var server=new GunnyServer(new InetSocketAddress("127.0.0.1",0),Path.of("backend/assets"),new CloudStore.Memory())){
   server.clock.shutdownNow();
   var s=player();var r=server.new Room(s,1,1,-1,true);r.kind=2;r.strict=false;s.room=r.id;server.rooms.put(r.id,r);
   long now=System.currentTimeMillis();r.botSpeech.update(r,now-3000);r.botSpeech.update(r,now);ok(bubble(r,now)==-1,"Empty seats cannot speak");
   for(int i=1;i<6;i++)r.selectedBots[i]=i+13;r.refreshWaiting();
   r.botSpeech.update(r,now+1000);r.botSpeech.update(r,now+3000);Set<Integer> seats=new HashSet<>();
   for(int k=0;k<12;k++){long t=now+3000+k*8000;r.botSpeech.update(r,t);int a=bubble(r,t);if(a>=0)seats.add(a);}
   ok(seats.size()==5,"All five roster bots rotate in waiting room");
   int a=bubble(r,now+91000); // expiry independently of subsequent updates
   ok(a<0||r.botSpeech.visible(r,a,1,now+91000)==null,"Wrong phase never exposes a bubble");
   r.botSpeech.phase=-1;r.botSpeech.update(r,now-2000);r.botSpeech.update(r,now);a=bubble(r,now);ok(a>0,"Waiting greeting generated");
   var in=poll(server,s,0);ok(in.readInt()==r.id&&in.readUnsignedByte()==0&&in.readUnsignedByte()==1,"Existing room protocol contains one bot bubble");
   ok(in.readUnsignedByte()==a&&in.readUnsignedShort()>0&&!in.readUTF().isEmpty()&&in.readByte()==-1&&in.available()==0,"Bot seat, text, TTL and wire layout correct");
   ok(r.botSpeech.visible(r,a,0,now+4000)==null,"Bubble expires");
   int old=r.selectedBots[a];r.selectedBots[a]=-1;r.refreshWaiting();ok(r.botSpeech.visible(r,a,0,now)==null,"Removed bot bubble hidden");r.selectedBots[a]=old;r.refreshWaiting();
   r.start();r.phase=1;long base=System.currentTimeMillis();r.botSpeech.update(r,base);r.botSpeech.update(r,base+2000);ok(bubble(r,base+2000)>0,"Battle opening dialogue");
   var b=r.battle;var tr=r.fightTitles;long t=base+11000;
   b.active=0;b.units[1].hp=Math.max(1,b.units[1].hp-30);tr.critHits[0]++;r.botSpeech.update(r,t);ok(bubble(r,t)>0,"Battle damage / critical reaction");
   r.botSpeech.update(r,t+1000);ok(r.botSpeech.nextAt>t+1000,"Room-level anti-spam cooldown");
   r.phase=2;r.botSpeech.update(r,t+9000);ok(bubble(r,t+9000)==-1,"No dialogue outside waiting or battle");
   r.phase=1;b.units[1].npc=1;ok(!BotRoomSpeech.eligible(r,1),"Dungeon monsters retain scripted dialogue");
   for(int id=0;id<BotRoster.COUNT;id++)for(int event=0;event<BotDialogue.CONTEXT.length;event++)ok(!r.botSpeech.dialogue.variant(id,event).isBlank(),"Roster "+id+" event "+event);
  }
  System.out.println("PASS "+passed+" checks");
 }
}
