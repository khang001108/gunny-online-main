import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.microedition.media.Player;
/** Desktop MMAPI mock: short join onset, fresh chat, and stale scene cancellation. */
public final class PresentationAudioWorkerCheck {
 static class Fake extends MapSound {
  final CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
  final List<String> starts=Collections.synchronizedList(new ArrayList<String>());
  final List<Long> times=Collections.synchronizedList(new ArrayList<Long>());
  String opening;volatile boolean block;
  InputStream openEffect(String path){opening=path;return new ByteArrayInputStream(new byte[1]);}
  Player createEffect(InputStream stream,int codec){final String name=opening;
   return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(p,m,a)->{
    if(m.getName().equals("prefetch")&&block){entered.countDown();release.await();}
    if(m.getName().equals("start")){times.add(System.currentTimeMillis());starts.add(name);}
    Class<?> t=m.getReturnType();if(t==long.class)return 1300000L;if(t==int.class)return 0;if(t==boolean.class)return false;return null;
   });}
 }
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);}
 static void waitFor(Fake f,int n)throws Exception{long until=System.currentTimeMillis()+2000;while(f.starts.size()<n&&System.currentTimeMillis()<until)Thread.sleep(5);ok(f.starts.size()>=n,"current cue starts");}
 public static void main(String[] args)throws Exception{
  Fake f=new Fake();try{
   f.effect(158);waitFor(f,1);f.effect(150);waitFor(f,2);
   ok(f.starts.get(0).equals("/sfx-158.dat")&&f.starts.get(1).equals("/sfx-150.dat"),"join then greeting");
   long dt=f.times.get(1)-f.times.get(0);ok(dt>=110&&dt<450,"greeting not delayed by full join tail: "+dt);
   f.sceneChanged();f.effect(48);waitFor(f,3);ok(f.starts.get(2).equals("/sfx-048.dat"),"new scene reward survives");
  }finally{f.shutdown();}
  Fake slow=new Fake();slow.block=true;try{
   slow.effect(150);ok(slow.entered.await(2,TimeUnit.SECONDS),"chat in prefetch");
   slow.sceneChanged();slow.effect(8);slow.block=false;slow.release.countDown();waitFor(slow,1);
   ok(slow.starts.get(0).equals("/sfx-008.dat"),"old notification cancelled, current UI audible");
  }finally{slow.release.countDown();slow.shutdown();}
  ok(BattleAudioPolicy.expired(8,300)&&BattleAudioPolicy.expired(48,300)&&BattleAudioPolicy.expired(150,450),"presentation cue expiration");
  System.out.println("PASS PresentationAudioWorkerCheck");
 }
}
