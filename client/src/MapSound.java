import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;

/** Music and bounded one-shot effects. All decoder I/O stays off the game loop. */
class MapSound implements Runnable {
 static final int WAIT_MS=4000,MAX_BYTES=2*1024*1024;
 private String wanted="";
 private int generation;
 private long requestedAt;
 private boolean dirty,settled=true,closed;
 private int pendingEffect;private long pendingAt;private final int[] effectQueue=new int[24];private final long[] effectTimes=new long[24];private int queueSize;private boolean cancelCharge,clearSfx;private boolean diagnosed;private volatile boolean toneFailed;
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
  wanted=track;generation++;requestedAt=System.currentTimeMillis();settled=track.length()==0;dirty=true;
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
 synchronized void shutdown(){pendingEffect=0;queueSize=0;closed=true;generation++;dirty=true;notifyAll();}
 synchronized void effect(int event){
  if(closed||sfxVolume<=0||event<=0||event>=lastCue.length)return;
  long now=System.currentTimeMillis();
  if(now-lastCue[event]<cooldown(event))return;
  lastCue[event]=now;
  if(queueSize==effectQueue.length){for(int i=1;i<queueSize;i++){effectQueue[i-1]=effectQueue[i];effectTimes[i-1]=effectTimes[i];}queueSize--;}
  effectQueue[queueSize]=event;effectTimes[queueSize++]=now;
  if(worker==null){worker=new Thread(this);worker.start();}notifyAll();
 }
 synchronized void clearEffect(){pendingEffect=0;queueSize=0;clearSfx=true;notifyAll();}
 synchronized void endCharge(){for(int i=0;i<queueSize;i++)if(effectQueue[i]==20){for(int j=i+1;j<queueSize;j++){effectQueue[j-1]=effectQueue[j];effectTimes[j-1]=effectTimes[j];}queueSize--;i--;}cancelCharge=true;notifyAll();}
 boolean originalEffects(){return true;}
 private final long[] lastCue=new long[160];
 private static int priority(int e){return e==40?10:e==158?7:e==150?5:e==21||e==23||e==47||e==67||e==39?9:e==48?8:e==19||e==42||e==63||e==64?7:e==16||e==38?6:e==39||e==4||e==3?5:e==14||e==67?4:e==20?3:e==78?2:1;}
 private static int cooldown(int e){return e==39||e==47||e==150||e==158?0:e==6?80:e==44?350:e==8?80:e==78?500:40;}
 private static int duration(int e){switch(e){case 150:return 287;case 158:return 1384;case 21:return 1662;case 23:return 1896;case 40:return 2355;case 47:return 950;case 6:return 184;case 8:return 584;case 14:return 248;case 16:return 1426;case 19:return 735;case 20:return 3673;case 38:return 938;case 39:return 1664;case 42:return 1740;case 44:return 341;case 48:return 677;case 63:return 8375;case 64:return 8352;case 67:return 1136;case 78:return 1374;default:return 200;}}
 private Player fx;private InputStream fxSource;private long fxUntil;private int fxEvent;private boolean musicPaused;private long fxStarted;
 private boolean mixing(){try{return "true".equalsIgnoreCase(System.getProperty("supports.mixing"));}catch(Throwable ex){return false;}}
 private void closeFx(boolean resume){
  if(fx!=null){try{fx.stop();}catch(Throwable ignored){}try{fx.close();}catch(Throwable ignored){}fx=null;}
  if(fxSource!=null){try{fxSource.close();}catch(Throwable ignored){}fxSource=null;}
  fxEvent=0;fxUntil=0;
  if(musicPaused){musicPaused=false;if(resume&&player!=null&&musicVolume>0)try{player.prefetch();player.start();}catch(Throwable ex){log("resume music: "+ex);}}
 }
 private void fxVolume(){if(fx!=null)try{javax.microedition.media.Control v=fx.getControl("VolumeControl");if(v instanceof javax.microedition.media.control.VolumeControl)((javax.microedition.media.control.VolumeControl)v).setLevel(sfxVolume);}catch(Throwable ignored){}}
 private void playEffect(int e){
  if(sfxVolume<=0)return;
  if(fx!=null&&fxEvent==40&&e!=40)return;
  if(fx!=null&&e!=39&&e!=19&&e!=20&&e!=21&&e!=23&&e!=67&&priority(e)<priority(fxEvent))return;
  if(fx!=null&&fxEvent==e){try{fx.stop();fx.setMediaTime(0);fx.start();fxStarted=System.currentTimeMillis();fxUntil=fxStarted+duration(e);return;}catch(Throwable ignored){}}
  // Do not interrupt music for frequent UI/angle/footstep sounds on single-decoder devices.
  if(player!=null&&!mixing()&&priority(e)<=2)return;
  boolean wasPaused=musicPaused;closeFx(false);musicPaused=wasPaused;
  if(e<6){closeFx(true);tone(e);return;} // keep existing generic explosion/message fallback
  if(player!=null&&!mixing()&&!musicPaused)try{player.stop();musicPaused=true;player.deallocate();}catch(Throwable ex){log("pause music: "+ex);closeFx(true);return;}
  String name="/sfx-"+(e<10?"00":e<100?"0":"")+e;
  for(int i=0;i<2;i++)try{
   fxSource=getClass().getResourceAsStream(name+(i==0?".dat":"-mp.dat"));
   if(fxSource==null)continue;
   fx=Manager.createPlayer(fxSource,i==0?"audio/x-wav":"audio/mpeg");fx.realize();fx.prefetch();fxVolume();fx.setLoopCount(1);fx.start();
   fxEvent=e;fxStarted=System.currentTimeMillis();fxUntil=fxStarted+duration(e);return;
  }catch(Throwable ex){log("SFX "+e+" codec="+i+": "+ex);boolean paused=musicPaused;closeFx(false);musicPaused=paused;}
  closeFx(true);
 }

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
   String track;int token,event=0;boolean change,adjust,clear,stopCharge;long eventAt=0;
   synchronized(this){
    while(!dirty&&!closed&&queueSize==0&&!volumeDirty&&!clearSfx&&!cancelCharge){
     long remaining=fxUntil-System.currentTimeMillis();if(fxUntil!=0&&remaining<=0)break;
     try{if(fxUntil!=0)wait(remaining);else wait();}catch(InterruptedException ignored){}
    }
    if(!dirty&&!closed&&!clearSfx&&!cancelCharge&&queueSize>0&&effectQueue[0]==39&&fxEvent==39&&System.currentTimeMillis()-fxStarted<150){try{wait(Math.max(1,150-(System.currentTimeMillis()-fxStarted)));}catch(InterruptedException ignored){}continue;}
    // Keep the join cue audible before a greeting from the new participant.
    if(!dirty&&!closed&&!clearSfx&&!cancelCharge&&queueSize>0&&effectQueue[0]==150&&fxEvent==158&&fxUntil>System.currentTimeMillis()){try{wait(Math.max(1,fxUntil-System.currentTimeMillis()));}catch(InterruptedException ignored){}continue;}
    clear=clearSfx;clearSfx=false;stopCharge=cancelCharge;cancelCharge=false;
    adjust=volumeDirty;volumeDirty=false;change=dirty||closed;track=closed?"":wanted;token=generation;
    if(change)dirty=false;else if(queueSize>0){event=effectQueue[0];eventAt=effectTimes[0];for(int i=1;i<queueSize;i++){effectQueue[i-1]=effectQueue[i];effectTimes[i-1]=effectTimes[i];}queueSize--;}
   }
   if(!change){
    if(clear||sfxVolume<=0||stopCharge&&fxEvent==20||fxUntil!=0&&System.currentTimeMillis()>=fxUntil)closeFx(true);
    if(adjust){volume();fxVolume();}
    if(event!=0&&System.currentTimeMillis()-eventAt<(event==39||event==40||event==47||event==150||event==158?2500:600)&&!clear)playEffect(event);
    continue;
   }
   closeFx(false);release();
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
