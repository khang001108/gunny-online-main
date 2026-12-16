import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import javax.microedition.media.Player;
/** Desktop MMAPI mock: independent effects, selective stop, bounded voices and fallback. */
public final class ParallelAudioWorkerCheck {
 static class Fake extends MapSound {
  final List<String> starts=Collections.synchronizedList(new ArrayList<String>());
  final List<String> active=Collections.synchronizedList(new ArrayList<String>());
  String opening;volatile boolean rejectOverlap;volatile int peak;
  boolean mixing(){return true;}
  InputStream openEffect(String path){opening=path;return new ByteArrayInputStream(new byte[1]);}
  Player createEffect(InputStream stream,int codec){final String name=opening;
   return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(p,m,a)->{
    String method=m.getName();if(method.equals("start")){if(rejectOverlap&&!active.isEmpty())throw new RuntimeException("decoder busy");active.add(name);starts.add(name);peak=Math.max(peak,active.size());}
    if(method.equals("stop"))active.remove(name);
    Class<?> t=m.getReturnType();if(t==long.class)return 3000000L;if(t==int.class)return 0;if(t==boolean.class)return false;return null;
   });}
 }
 static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);}
 static void waitFor(Fake f,int n)throws Exception{long t=System.currentTimeMillis()+2000;while(f.starts.size()<n&&System.currentTimeMillis()<t)Thread.sleep(5);ok(f.starts.size()>=n,"expected "+n+" starts: "+f.starts);}
 static void awaitEmpty(Fake f)throws Exception{long t=System.currentTimeMillis()+2000;while(!f.active.isEmpty()&&System.currentTimeMillis()<t)Thread.sleep(5);ok(f.active.isEmpty(),"all stopped: "+f.active);}
 public static void main(String[] args)throws Exception{
  Fake f=new Fake();try{
   f.effect(20);waitFor(f,1);f.effect(39);waitFor(f,2);f.effect(WeaponSound.shoot(0,false));waitFor(f,3);
   ok(f.active.size()==3,"charge, prop and launch play together");
   f.endCharge();long t=System.currentTimeMillis()+1500;while(f.active.contains("/sfx-020.dat")&&System.currentTimeMillis()<t)Thread.sleep(5);
   ok(f.active.size()==2&&!f.active.contains("/sfx-020.dat"),"stop charge only");
   f.effect(WeaponSound.bomb(0,false));waitFor(f,4);ok(f.active.contains("/wfx-023.dat")&&f.active.contains("/wfx-087.dat"),"launch and impact overlap");
   ok(f.peak==3,"bounded voice count");f.sceneChanged();awaitEmpty(f);
   f.effect(158);waitFor(f,5);f.effect(150);waitFor(f,6);ok(f.active.size()==2,"join and notification overlap");
   f.clearEffect();awaitEmpty(f);
  }finally{f.shutdown();}
  Fake slow=new Fake();slow.rejectOverlap=true;try{slow.effect(39);waitFor(slow,1);slow.effect(WeaponSound.bomb(0,false));waitFor(slow,2);ok(slow.active.size()==1&&slow.diagnostics().indexOf("single decoder fallback")>=0,"fallback when hardware refuses concurrency");}finally{slow.shutdown();}
  System.out.println("PASS ParallelAudioWorkerCheck: independent voices, selective stop, scene cleanup, bounded pool, fallback");
 }
}
