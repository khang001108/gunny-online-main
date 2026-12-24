import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.microedition.media.Player;
/** Simulated device stall: a stale launch must not start after the impact arrived. */
public final class CombatAudioWorkerCheck {
 static class Fake extends MapSound {
  final CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
  final List<String> starts=Collections.synchronizedList(new ArrayList<String>());
  String opening;volatile boolean block=true;
  InputStream openEffect(String path){opening=path;return new ByteArrayInputStream(new byte[1]);}
  Player createEffect(InputStream stream,int codec){
   final String name=opening;
   return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(p,m,a)->{
    if(m.getName().equals("prefetch")&&block){entered.countDown();release.await();}
    if(m.getName().equals("start"))starts.add(name);
    Class<?> t=m.getReturnType();if(t==long.class)return 1000000L;if(t==int.class)return 0;if(t==boolean.class)return false;return null;
   });
  }
 }
 static void ok(boolean v,String why){if(!v)throw new AssertionError(why);}
 static void waitFor(Fake f,int n)throws Exception{long until=System.currentTimeMillis()+2000;while(f.starts.size()<n&&System.currentTimeMillis()<until)Thread.sleep(5);ok(f.starts.size()>=n,"worker starts current cue");}
 public static void main(String[] args)throws Exception{
  Fake f=new Fake();try{
   f.effect(WeaponSound.shoot(0,false));ok(f.entered.await(2,TimeUnit.SECONDS),"launch inside device prefetch");
   f.effect(WeaponSound.bomb(0,false));f.block=false;f.release.countDown();waitFor(f,1);
   ok(f.starts.get(0).equals("/wfx-087.dat"),"stale launch skipped; impact starts first");
   f.effect(WeaponSound.shoot(1,true));waitFor(f,2);ok(f.starts.get(1).equals("/wfx-083.dat"),"next volley can interrupt old impact tail");
   f.clearEffect();f.effect(WeaponSound.PLANE_LAND);waitFor(f,3);ok(f.starts.get(2).equals("/wfx-096.dat"),"new cue survives clearing previous scene");
  }finally{f.release.countDown();f.shutdown();}
  Fake compact=new Fake();compact.compactProfile(true);try{
   compact.effect(UiSound.PANEL);ok(compact.entered.await(2,TimeUnit.SECONDS),"compact UI cue enters device decoder");Thread.sleep(410);compact.block=false;compact.release.countDown();waitFor(compact,1);ok(compact.starts.get(0).equals("/ui-sfx-003.dat"),"slow compact decoder retains current cue");
  }finally{compact.release.countDown();compact.shutdown();}
  System.out.println("PASS CombatAudioWorkerCheck: stale launch, next volley, scene reset");
 }
}
