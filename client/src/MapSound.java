import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;

/** One decoder and one compressed song. All device audio I/O stays off the game loop. */
class MapSound implements Runnable {
 static final int WAIT_MS=4000,MAX_BYTES=2*1024*1024;
 private String wanted="";
 private int generation;
 private long requestedAt;
 private boolean dirty,settled=true,closed;
 private int pendingEffect;private boolean diagnosed;private volatile boolean toneFailed;
 private volatile String diagnostic="Chua khoi tao MMAPI";
 String diagnostics(){return diagnostic;}
 private int preferred=1;
 private Thread worker;
 // Only the worker owns these resources; callers never wait for the device to close them.
 private volatile int musicVolume=100,sfxVolume=65;private boolean volumeDirty;
 synchronized void levels(int music,int effects){musicVolume=Battle.clamp(music,0,100);sfxVolume=Battle.clamp(effects,0,100);if(worker!=null){volumeDirty=true;notifyAll();}}
 private void volume(){if(player!=null)try{javax.microedition.media.Control control=player.getControl("VolumeControl");if(control instanceof javax.microedition.media.control.VolumeControl)((javax.microedition.media.control.VolumeControl)control).setLevel(musicVolume);}catch(Throwable unsupported){}}
 private Player player;
 private InputStream source;
 synchronized void request(String track){
  if(closed||track.equals(wanted))return;
  wanted=track;pendingEffect=0;generation++;requestedAt=System.currentTimeMillis();settled=track.length()==0;dirty=true;
  if(worker==null){worker=new Thread(this);worker.start();}
  notifyAll();
 }
 synchronized boolean ready(String track){
  if(!track.equals(wanted))return false;
  if(!settled&&System.currentTimeMillis()-requestedAt>=WAIT_MS){
   // A missing codec or stalled driver must never hold up a battle or start late.
   generation++;settled=true;dirty=false;log("timeout "+track);
  }
  return settled;
 }
 synchronized void shutdown(){pendingEffect=0;closed=true;generation++;dirty=true;notifyAll();}
 synchronized void effect(int event){if(closed||toneFailed)return;if(event>=pendingEffect)pendingEffect=event;if(worker==null){worker=new Thread(this);worker.start();}notifyAll();}
 synchronized void clearEffect(){pendingEffect=0;}
 private void log(String message){String old=diagnostic;diagnostic=old.length()>640?old.substring(old.length()-640)+"\n"+message:old+"\n"+message;try{System.out.println("[GunnyAudio] "+message);}catch(Throwable ignored){}}
 private void diagnose(){if(diagnosed)return;diagnosed=true;try{log("platform="+System.getProperty("microedition.platform")+" MMAPI="+System.getProperty("microedition.media.version")+" mixing="+System.getProperty("supports.mixing"));String[] types=Manager.getSupportedContentTypes(null);if(types!=null)for(int i=0;i<types.length;i++)log("type="+types[i]);}catch(Throwable ex){log("capability query: "+ex);}}
 private void tone(int event){if(toneFailed||sfxVolume<=0)return;try{if(player!=null&&!"true".equalsIgnoreCase(System.getProperty("supports.mixing")))return;Manager.playTone(event==1?79:event==2?88:event==4?36:48,event==4?180:event==1?120:70,sfxVolume);}catch(Throwable ex){toneFailed=true;log("SFX failed: "+ex);}}
 private synchronized boolean current(int token){return !closed&&token==generation;}
 InputStream open(String track){return getClass().getResourceAsStream("/music-"+track+".mp3");}
 Player create(InputStream stream)throws Exception{return Manager.createPlayer(stream,"audio/mpeg");}
 Player createAlternative(InputStream stream,int mode)throws Exception{return Manager.createPlayer(stream,mode==1?"audio/mpeg":mode==2?null:mode==4?"audio/midi":"audio/mp3");}
 private InputStream read(String track,int token)throws java.io.IOException{
  int size=MapAudio.size(track);
  if(size<=0||size>MAX_BYTES)throw new java.io.IOException();
  InputStream packed=open(track);
  if(packed==null)throw new java.io.IOException();
  byte[] data;
  try{
   data=new byte[size];new DataInputStream(packed).readFully(data);
   if(packed.read()!=-1)throw new java.io.IOException();
  }finally{packed.close();}
  // Keep the allocation out of the long-lived worker frame after mute/cancellation.
  return current(token)?new ByteArrayInputStream(data):null;
 }
 private void release(){
  if(player!=null){try{player.stop();}catch(Throwable ignored){}try{player.close();}catch(Throwable ignored){}player=null;}
  if(source!=null){try{source.close();}catch(Throwable ignored){}source=null;}
 }
 private InputStream fallbackMusic(){return new ByteArrayInputStream(new byte[]{77,84,104,100,0,0,0,6,0,0,0,1,1,-32,77,84,114,107,0,0,0,-98,0,-1,81,3,9,39,-64,0,-64,10,0,-112,60,48,-127,112,-128,60,0,0,-112,67,48,-127,112,-128,67,0,0,-112,64,48,-127,112,-128,64,0,0,-112,67,48,-127,112,-128,67,0,0,-112,62,48,-127,112,-128,62,0,0,-112,69,48,-127,112,-128,69,0,0,-112,65,48,-127,112,-128,65,0,0,-112,69,48,-127,112,-128,69,0,0,-112,64,48,-127,112,-128,64,0,0,-112,71,48,-127,112,-128,71,0,0,-112,67,48,-127,112,-128,67,0,0,-112,71,48,-127,112,-128,71,0,0,-112,65,48,-127,112,-128,65,0,0,-112,69,48,-127,112,-128,69,0,0,-112,67,48,-127,112,-128,67,0,0,-112,60,48,-125,96,-128,60,0,0,-1,47,0});}
 private boolean attempt(String track,int token,int mode){
  String stage="open";
  try{
   source=mode==0?read(track,token):mode==4?fallbackMusic():open(track);
   if(source==null||!current(token)){release();return false;}
   stage="create";player=mode==0?create(source):createAlternative(source,mode);
   stage="listener";try{player.addPlayerListener(new javax.microedition.media.PlayerListener(){public void playerUpdate(Player p,String event,Object data){if("error".equals(event)||"deviceUnavailable".equals(event))log("MMAPI event "+event+": "+data);}});}catch(Throwable ignored){}
   stage="realize";if(current(token))player.realize();
   stage="prefetch";if(current(token))player.prefetch();
   stage="volume";volume();
   stage="start";if(current(token)){player.setLoopCount(track.equals(MapAudio.WIN)||track.equals(MapAudio.LOSE)?1:-1);player.start();}
   if(!current(token)){release();return false;}
   log("playing "+track+" method="+mode);return true;
  }catch(Throwable ex){log("track="+track+" method="+mode+" stage="+stage+" error="+ex);release();return false;}
 }
 public void run(){
  for(;;){
   String track;int token,event=0;boolean change,adjust;
   synchronized(this){
    while(!dirty&&!closed&&pendingEffect==0&&!volumeDirty){try{wait();}catch(InterruptedException ignored){}}
    adjust=volumeDirty;volumeDirty=false;change=dirty||closed;track=closed?"":wanted;token=generation;
    if(change)dirty=false;else{event=pendingEffect;pendingEffect=0;}
   }
   if(!change){if(adjust)volume();if(event!=0)tone(event);continue;}
   release();
   synchronized(this){if(closed)return;}
   if(track.length()==0||!current(token))continue;
   diagnose();
   boolean played=false;
   for(int i=0;i<4&&current(token);i++){
    int mode=i==0?preferred:(preferred+i)%4;
    if(attempt(track,token,mode)){preferred=mode;played=true;break;}
   }
   if(!played&&current(token)&&!track.equals(MapAudio.WIN)&&!track.equals(MapAudio.LOSE))attempt(track,token,4);
   synchronized(this){if(token==generation)settled=true;}
  }
 }
}
