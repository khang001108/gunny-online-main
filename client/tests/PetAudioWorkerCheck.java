import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import javax.microedition.media.Player;
public final class PetAudioWorkerCheck {
 static class Fake extends MapSound {
  final List<String> starts=Collections.synchronizedList(new ArrayList<String>());
  String opening;final boolean mix;
  Fake(boolean mixing){mix=mixing;}
  boolean mixing(){return mix;}
  InputStream openEffect(String path){opening=path;return new ByteArrayInputStream(new byte[1]);}
  Player createEffect(InputStream stream,int codec){final String name=opening;
   return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(p,m,a)->{
    if(m.getName().equals("start"))starts.add(name);
    Class<?> t=m.getReturnType();if(t==long.class)return 1000L;if(t==int.class)return 0;if(t==boolean.class)return false;return null;
   });
  }
 }
 public static void main(String[] args)throws Exception{
  for(boolean mixing:new boolean[]{false,true}){
   Fake f=new Fake(mixing);try{
    for(int pet=0;pet<27;pet++){
     int event=PetFullSounds.event(pet,1),source=PetFullSounds.source(event);
     int resource=WeaponSound.weapon(source)?WeaponSound.resource(source):source;
     String expected=(WeaponSound.weapon(source)?"/wfx-":"/sfx-")+String.format("%03d",resource)+".dat";
     int before=f.starts.size();f.effect(event);
     long until=System.currentTimeMillis()+2500;
     while(f.starts.size()==before&&System.currentTimeMillis()<until)Thread.sleep(5);
     if(f.starts.size()!=before+1||!f.starts.get(before).equals(expected))throw new AssertionError("Wrong pet sample "+pet+" mix="+mixing+" "+f.starts);
     f.clearEffect();Thread.sleep(25);
    }
   }finally{f.shutdown();}
  }
  System.out.println("PASS PetAudioWorkerCheck: 27 pets through single decoder and bounded mixer");
 }
}
