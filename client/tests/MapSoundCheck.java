import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.microedition.media.Player;

/** Device delays, scene cancellation, bounded ownership and loading readiness. */
public final class MapSoundCheck {
 static int checks;
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
 static void waitFor(java.util.function.BooleanSupplier done)throws Exception{
  long end=System.currentTimeMillis()+3000;while(!done.getAsBoolean()&&System.currentTimeMillis()<end)Thread.sleep(5);
  ok(done.getAsBoolean(),"worker completes without blocking caller");
 }
 static class Fake extends MapSound {
  volatile int reads,packedClosed,players,closedPlayers,live,peak,starts;
  volatile boolean fail,block;volatile int failResumes;
  final CountDownLatch prefetched=new CountDownLatch(1),resume=new CountDownLatch(1);
  final List<Thread> threads=Collections.synchronizedList(new ArrayList<>());
  final List<String> played=Collections.synchronizedList(new ArrayList<>());
  final List<java.lang.ref.WeakReference<InputStream>> buffers=Collections.synchronizedList(new ArrayList<>());
  String opening;
  InputStream open(String track){
   threads.add(Thread.currentThread());reads++;opening=track;
   return new ByteArrayInputStream(new byte[MapAudio.size(track)]){boolean done;public void close(){if(!done){done=true;packedClosed++;}}};
  }
  Player createAlternative(InputStream in,int mode)throws Exception{return create(in);}
  Player create(InputStream in)throws Exception{
   buffers.add(new java.lang.ref.WeakReference<>(in));
   if(fail)throw new IOException("codec unavailable");
   players++;live++;peak=Math.max(peak,live);final String track=opening;final boolean[] closed={false};
   return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(p,m,a)->{
    switch(m.getName()){
     case "prefetch":if(block){prefetched.countDown();resume.await();}break;
     case "start":if(starts>0&&failResumes>0){failResumes--;throw new IOException("temporary resume failure");}starts++;played.add(track);break;
     case "close":if(!closed[0]){closed[0]=true;closedPlayers++;live--;in.close();}break;
    }
    Class<?> type=m.getReturnType();if(type==int.class)return 0;if(type==long.class)return 0L;if(type==boolean.class)return false;return null;
   });
  }
 }
 public static void main(String[] args)throws Exception{
  ok(MapAudio.MAPS.length==45,"all maps have a soundtrack");
  ok(MapAudio.map(32).equals("1061")&&MapAudio.map(33).equals("1061"),"Ben Thanh deliberately shares 1061");
  ok(MapAudio.map(17).equals(MapAudio.map(28)),"both U tich variants share one resource");
  Fake f=new Fake();
  try{
   f.request(MapAudio.map(12));waitFor(()->f.ready(MapAudio.map(12)));
   for(int i=0;i<10000;i++){f.request(MapAudio.map(12));ok(f.ready(MapAudio.map(12)),"active frame never reads/decode again");}
   ok(f.reads==1&&f.players==1&&f.starts==1,"one preparation across active frames");
   for(int id=13;id<45;id++){final String t=MapAudio.map(id);f.request(t);waitFor(()->f.ready(t));}
   ok(f.peak==1&&f.live==1,"map changes own at most one decoder");
   ok(f.reads==f.packedClosed+1,"only active streaming input remains open");
   ok(new HashSet<>(f.threads).size()==1&&!f.threads.contains(Thread.currentThread()),"one audio worker, no main-thread resource reads");
   int reads=f.reads;f.request("");waitFor(()->f.live==0);ok(f.reads==reads,"mute releases instead of reading another song");
   System.gc();Thread.sleep(30);ok(f.buffers.stream().allMatch(b->b.get()==null),"mute allows every old compressed song buffer to be collected");
   f.fail=true;f.request(MapAudio.MENU);waitFor(()->f.ready(MapAudio.MENU));
   for(int i=0;i<100;i++)f.request(MapAudio.MENU);
   ok(f.reads==reads+4&&f.live==0,"codec failure tries bounded alternatives without per-frame retries");
  }finally{f.shutdown();}
  Fake slow=new Fake();slow.block=true;
  try{
   slow.request(MapAudio.map(12));ok(slow.prefetched.await(2,TimeUnit.SECONDS),"driver is waiting inside prefetch");
   long now=System.nanoTime();ok(!slow.ready(MapAudio.map(12)),"loading waits for prefetch");slow.request(MapAudio.map(13));
   ok((System.nanoTime()-now)<100_000_000L,"scene change stays responsive while driver is blocked");
   slow.block=false;slow.resume.countDown();waitFor(()->slow.ready(MapAudio.map(13)));
   ok(slow.played.equals(List.of(MapAudio.map(13))),"cancelled prefetch never starts obsolete song");
  }finally{slow.resume.countDown();slow.shutdown();}
  Fake timeout=new Fake();timeout.block=true;
  try{
   timeout.request(MapAudio.map(14));ok(timeout.prefetched.await(2,TimeUnit.SECONDS),"timeout fixture reached driver");
   Thread.sleep(MapSound.WAIT_MS+30);ok(timeout.ready(MapAudio.map(14)),"failed driver cannot hold battle loading forever");
   timeout.resume.countDown();waitFor(()->timeout.live==0);ok(timeout.starts==0,"timed-out song cannot start during combat");
  }finally{timeout.resume.countDown();timeout.shutdown();}
  Fake recover=new Fake(){
   boolean mixing(){return false;}
   InputStream openEffect(String path){return new ByteArrayInputStream(new byte[1]);}
   Player createEffect(InputStream input,int codec){return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(p,m,a)->{Class<?> type=m.getReturnType();if(type==long.class)return 100000L;if(type==int.class)return 0;if(type==boolean.class)return false;return null;});}
  };try{recover.compactProfile(true);recover.request(MapAudio.MENU);waitFor(()->recover.ready(MapAudio.MENU));recover.failResumes=1;recover.effect(UiSound.PANEL);waitFor(()->recover.starts==2);ok(recover.diagnostics().contains("resume music:"),"Transient MMAPI resume failure recovered without another input");}finally{recover.shutdown();}
  System.out.println("PASS MapSoundCheck: "+checks+" checks");
 }
}
