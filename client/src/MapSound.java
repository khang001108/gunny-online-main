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
 private int pendingEffect;private long pendingAt;private final int[] effectQueue=new int[24];private final long[] effectTimes=new long[24];private int queueSize;private boolean cancelCharge,clearSfx,sceneReset;private int sceneEpoch;private boolean diagnosed;private volatile boolean toneFailed;
 private volatile String diagnostic="Chua khoi tao MMAPI";
 String diagnostics(){return diagnostic;}
 private int preferred=1;
 private Thread worker;
 // Only the worker owns these resources; callers never wait for the device to close them.
 private volatile int musicVolume=100,sfxVolume=65;private boolean volumeDirty;
 private volatile boolean compactProfile;
 private long musicRetryAt;private int musicRetryCount;
 void compactProfile(boolean compact){compactProfile=compact;}
 private boolean expired(int event,long age){return age>=BattleAudioPolicy.maxAge(event)+(compactProfile?450:0);}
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
  for(int i=queueSize-1;i>=0;i--){
   int q=effectQueue[i];long age=now-effectTimes[i];
   if(expired(q,age)||UiSound.group(event)&&UiSound.group(q)||supersedes(event,q))removeEffect(i);
   else if(q==event&&BattleAudioPolicy.duplicate(event,age))return;
  }
  if(queueSize==effectQueue.length){
   int weakest=0;for(int i=1;i<queueSize;i++)if(priority(effectQueue[i])<priority(effectQueue[weakest]))weakest=i;
   if(priority(event)<priority(effectQueue[weakest]))return;
   removeEffect(weakest);
  }
  effectQueue[queueSize]=event;effectTimes[queueSize++]=now;
  if(worker==null){worker=new Thread(this);worker.start();}notifyAll();
 }
 private void removeEffect(int i){for(int j=i+1;j<queueSize;j++){effectQueue[j-1]=effectQueue[j];effectTimes[j-1]=effectTimes[j];}queueSize--;}
 private boolean supersedes(int incoming,int queued){
  if(!parallel())return BattleAudioPolicy.supersedes(incoming,queued);
  // Never play a not-yet-started launch after its impact. Already playing
  // voices are independent and may overlap naturally.
  return (WeaponSound.impact(incoming)||incoming==3||incoming==4)&&WeaponSound.launch(queued);
 }
 private int nextEffect(long now){int best=-1;for(int i=queueSize-1;i>=0;i--)if(expired(effectQueue[i],now-effectTimes[i]))removeEffect(i);
  for(int i=0;i<queueSize;i++)if(best<0||!parallel()&&priority(effectQueue[i])>priority(effectQueue[best]))best=i;return best;}
 private synchronized boolean obsolete(int e,long at,int epoch){if(closed||dirty||clearSfx||(!UiSound.transition(e)&&epoch!=sceneEpoch)||e==20&&cancelCharge||sfxVolume<=0||expired(e,System.currentTimeMillis()-at))return true;
  for(int i=0;i<queueSize;i++)if(effectTimes[i]>=at&&supersedes(effectQueue[i],e))return true;return false;}
 synchronized void sceneChanged(){
  sceneEpoch++;sceneReset=true;
  for(int i=queueSize-1;i>=0;i--)if(!UiSound.transition(effectQueue[i]))removeEffect(i);
  for(int i=0;i<lastCue.length;i++)if(!UiSound.transition(i))lastCue[i]=0;
  notifyAll();
 }
 synchronized void clearEffect(){pendingEffect=0;queueSize=0;for(int i=0;i<lastCue.length;i++)lastCue[i]=0;clearSfx=true;notifyAll();}
 synchronized void endCharge(){for(int i=0;i<queueSize;i++)if(effectQueue[i]==20){for(int j=i+1;j<queueSize;j++){effectQueue[j-1]=effectQueue[j];effectTimes[j-1]=effectTimes[j];}queueSize--;i--;}cancelCharge=true;notifyAll();}
 boolean originalEffects(){return true;}
 private final long[] lastCue=new long[WeaponSound.EVENT_LIMIT];
 private static int priority(int e){return BattleAudioPolicy.priority(e);}
 private static int cooldown(int e){return WeaponSound.impact(e)?65:WeaponSound.launch(e)?0:e==39?0:BattleAudioPolicy.presentation(e)?80:e==6?80:e==44?350:e==8?80:e==78?500:40;}
 private static int duration(int e){if(UiSound.original(e))return e==UiSound.PANEL?847:e==UiSound.HOUSE?830:e==UiSound.NAVIGATION?174:127;if(e>=600)return PetFullSounds.duration(e);switch(e){case 170:return 2083;case 171:return 1908;case 172:return 1908;case 173:return 2093;}if(WeaponSound.weapon(e))return WeaponSound.duration(e);switch(e){case 150:return 257;case 158:return 1354;case 21:return 1542;case 23:return 1787;case 40:return 2265;case 47:return 860;case 6:return 94;case 8:return 494;case 14:return 158;case 16:return 1337;case 19:return 646;case 20:return 3543;case 38:return 849;case 39:return 1365;case 42:return 1650;case 44:return 251;case 48:return 507;case 63:return 7925;case 64:return 8232;case 67:return 1046;case 78:return 1144;default:return 200;}}
 private Player fx;private InputStream fxSource;private long fxUntil;private int fxEvent;private boolean musicPaused;private long fxStarted;private int fxCodec;
 boolean mixing(){try{return "true".equalsIgnoreCase(System.getProperty("supports.mixing"));}catch(Throwable ex){return false;}}
 // Flash-style independent voices, bounded for small Java ME heaps. A single
 // worker owns every MMAPI player; separate voices do not require game threads.
 private static final int VOICES=3;
 private final Player[] voice=new Player[VOICES];
 private final InputStream[] voiceSource=new InputStream[VOICES];
 private final int[] voiceEvent=new int[VOICES];
 private final long[] voiceEnd=new long[VOICES],voiceStart=new long[VOICES];
 private volatile boolean parallelFailed;
 private int voiceLimit=VOICES;
 private boolean parallel(){return !parallelFailed&&mixing();}
 private long nextVoiceEnd(){long end=0;for(int i=0;i<VOICES;i++)if(voiceEnd[i]!=0&&(end==0||voiceEnd[i]<end))end=voiceEnd[i];return end;}
 private void voiceVolume(Player p){if(p!=null)try{javax.microedition.media.Control v=p.getControl("VolumeControl");if(v instanceof javax.microedition.media.control.VolumeControl)((javax.microedition.media.control.VolumeControl)v).setLevel(sfxVolume);}catch(Throwable ignored){}}
 private void closeVoice(int i){
  Player p=voice[i];voice[i]=null;voiceEvent[i]=0;voiceEnd[i]=voiceStart[i]=0;
  if(p!=null){try{p.stop();}catch(Throwable ignored){}try{p.close();}catch(Throwable ignored){}}
  if(voiceSource[i]!=null){try{voiceSource[i].close();}catch(Throwable ignored){}voiceSource[i]=null;}
 }
 private void serviceVoices(boolean clear,boolean scene,boolean stopCharge,boolean adjust){long now=System.currentTimeMillis();for(int i=0;i<VOICES;i++)if(voice[i]!=null){if(clear||sfxVolume<=0||scene&&voiceEvent[i]!=8||stopCharge&&voiceEvent[i]==20||now>=voiceEnd[i])closeVoice(i);else if(adjust)voiceVolume(voice[i]);}}
 private int family(int e){if(WeaponSound.launch(e)||e==19)return 1;if(WeaponSound.impact(e)||e==3||e==4)return 2;if(e==20||e==44||e==6)return 3;if(BattleAudioPolicy.presentation(e))return 4;return 5;}
 private int chooseVoice(int e){
  if(UiSound.group(e))for(int i=0;i<VOICES;i++)if(voice[i]!=null&&UiSound.group(voiceEvent[i]))return i;
  if(activeVoices()<voiceLimit)for(int i=0;i<VOICES;i++)if(voice[i]==null)return i;
  int best=-1;
  // Prefer an old cue from the same family or a lower-priority voice, but
  // protect the onset of all sounds when the hardware voice limit is hit.
  long now=System.currentTimeMillis();
  for(int i=0;i<VOICES;i++)if(voice[i]!=null&&now-voiceStart[i]>=90&&priority(voiceEvent[i])<=priority(e)){
   if(best<0||priority(voiceEvent[i])<priority(voiceEvent[best])||priority(voiceEvent[i])==priority(voiceEvent[best])&&(family(voiceEvent[i])==family(e)&&family(voiceEvent[best])!=family(e)||family(voiceEvent[i])==family(voiceEvent[best])&&voiceStart[i]<voiceStart[best]))best=i;
  }
  // A fresh impact must still be audible if all voices are busy.
  if(best<0&&(WeaponSound.impact(e)||e==4||e==3))for(int i=0;i<VOICES;i++)if(voice[i]!=null&&priority(voiceEvent[i])<priority(e)&&(best<0||priority(voiceEvent[i])<priority(voiceEvent[best])))best=i;
  return best;
 }
 private int activeVoices(){int n=0;for(int i=0;i<VOICES;i++)if(voice[i]!=null)n++;return n;}
 private void playParallel(int e,long at,int epoch){
  if(obsolete(e,at,epoch))return;
  if(e<6){tone(e);return;}
  int slot=chooseVoice(e);if(slot<0)return;
  closeVoice(slot);
  int cue=PetFullSounds.source(e);int resource=WeaponSound.weapon(cue)?WeaponSound.resource(cue):cue;
  if(UiSound.original(e))resource=UiSound.resource(e);
  String name=(UiSound.original(e)?"/ui-sfx-":WeaponSound.weapon(cue)?"/wfx-":"/sfx-")+(resource<10?"00":resource<100?"0":"")+resource;
  boolean failed=false;
  for(int n=0;n<2;n++){int codec=(fxCodec+n)%2;try{
   if(obsolete(e,at,epoch))return;
   voiceSource[slot]=openEffect(name+(codec==0?".dat":"-mp.dat"));if(voiceSource[slot]==null)continue;
   Player p=createEffect(voiceSource[slot],codec);voice[slot]=p;p.realize();p.prefetch();
   if(obsolete(e,at,epoch)){closeVoice(slot);return;}
   voiceVolume(p);p.setLoopCount(1);p.start();fxCodec=codec;
   int ms=duration(e);try{long us=p.getDuration();if(us>0&&us<15000000L)ms=(int)((us+999)/1000)+30;}catch(Throwable ignored){}
   voiceEvent[slot]=e;voiceStart[slot]=System.currentTimeMillis();voiceEnd[slot]=voiceStart[slot]+ms;return;
  }catch(Throwable ex){failed=true;log("voice "+e+" codec="+codec+": "+ex);closeVoice(slot);}}
  // Some firmwares advertise mixing but refuse another sampled-audio player.
  // Reduce to the old single-decoder policy for this session, rather than
  // repeatedly opening failing players or stalling the game.
  int active=activeVoices();
  if(failed&&(active>0||player!=null)&&!obsolete(e,at,epoch)){
   // If two total decoders work, retain music+one effect or two effects.
   // Learn the actual device limit rather than throwing away working mixing.
   if(active<voiceLimit&&(active>=2||active>=1&&player!=null)){
    voiceLimit=active;log("SFX voice budget reduced to "+voiceLimit);playParallel(e,at,epoch);return;
   }
   parallelFailed=true;serviceVoices(true,false,false,false);log("parallel SFX unavailable; single decoder fallback");playEffect(e,at,epoch);
  }
  else if(!obsolete(e,at,epoch)&&WeaponSound.impact(e)&&!WeaponSound.silentFallback(e))tone(4);
 }
 private void closeFx(boolean resume){
  musicRetryAt=0;
  if(fx!=null){try{fx.stop();}catch(Throwable ignored){}try{fx.close();}catch(Throwable ignored){}fx=null;}
  if(fxSource!=null){try{fxSource.close();}catch(Throwable ignored){}fxSource=null;}
  fxEvent=0;fxUntil=0;
  if(musicPaused){
   musicPaused=false;
   if(resume&&player!=null&&musicVolume>0){
    try{player.prefetch();volume();player.start();musicRetryAt=0;musicRetryCount=0;}
    catch(Throwable ex){
     log("resume music: "+ex);
     if(++musicRetryCount<=3){musicPaused=true;musicRetryAt=System.currentTimeMillis()+350;}
     else{musicRetryAt=0;musicRetryCount=0;synchronized(this){if(!closed&&wanted.length()>0){dirty=true;notifyAll();}}}
    }
   }
  }
 }
 private void fxVolume(){if(fx!=null)try{javax.microedition.media.Control v=fx.getControl("VolumeControl");if(v instanceof javax.microedition.media.control.VolumeControl)((javax.microedition.media.control.VolumeControl)v).setLevel(sfxVolume);}catch(Throwable ignored){}}
 private int actualDuration(int e){try{long us=fx.getDuration();if(us>0&&us<15000000L)return (int)((us+999)/1000)+30;}catch(Throwable ignored){}return duration(e);}
 private void playEffect(int e,long at,int epoch){
  if(obsolete(e,at,epoch))return;
  if(fx!=null&&fxEvent==40&&e!=40)return;
  if(fx!=null&&WeaponSound.weapon(fxEvent)&&!WeaponSound.weapon(e)&&e!=3&&e!=4&&e!=40){
   // Let a real next-turn prop/charge interrupt the old tail, not its onset.
   if((e!=39&&e!=20)||System.currentTimeMillis()-fxStarted<140)return;
  }
  if(e==44&&fx!=null&&fxEvent==44&&System.currentTimeMillis()<fxUntil)return;
  if(fx!=null&&!WeaponSound.weapon(e)&&e!=3&&e!=4&&e!=39&&e!=19&&e!=20&&e!=21&&e!=23&&e!=67&&priority(e)<priority(fxEvent)&&!BattleAudioPolicy.interruptPresentation(e,fxEvent,System.currentTimeMillis()-fxStarted))return;
  if(fx!=null&&fxEvent==e&&WeaponSound.impact(e)&&System.currentTimeMillis()-fxStarted<65)return;
  if(fx!=null&&fxEvent==e){try{fx.stop();fx.setMediaTime(0);fx.start();fxStarted=System.currentTimeMillis();fxUntil=fxStarted+actualDuration(e);return;}catch(Throwable ignored){}}
  // Do not interrupt music for frequent low-priority UI/angle sounds on single-decoder devices.
  if(player!=null&&!parallel()&&priority(e)<=2&&!BattleAudioPolicy.presentation(e))return;
  boolean wasPaused=musicPaused;closeFx(false);musicPaused=wasPaused;musicRetryAt=0;
  if(e<6){if(player!=null&&!parallel()&&!musicPaused)try{player.stop();musicPaused=true;player.deallocate();}catch(Throwable ignored){}tone(e);if(musicPaused){fxUntil=System.currentTimeMillis()+200;fxEvent=e;}return;} // keep existing generic explosion/message fallback
  if(player!=null&&!parallel()&&!musicPaused)try{player.stop();musicPaused=true;player.deallocate();}catch(Throwable ex){log("pause music: "+ex);closeFx(true);return;}
  int cue=PetFullSounds.source(e);int resource=WeaponSound.weapon(cue)?WeaponSound.resource(cue):cue;
  if(UiSound.original(e))resource=UiSound.resource(e);
  String name=(UiSound.original(e)?"/ui-sfx-":WeaponSound.weapon(cue)?"/wfx-":"/sfx-")+(resource<10?"00":resource<100?"0":"")+resource;
  for(int n=0;n<2;n++){int i=(fxCodec+n)%2;try{
   if(obsolete(e,at,epoch))break;
   fxSource=openEffect(name+(i==0?".dat":"-mp.dat"));
   if(fxSource==null)continue;
   fx=createEffect(fxSource,i);fx.realize();fx.prefetch();if(obsolete(e,at,epoch))break;fxVolume();fx.setLoopCount(1);fx.start();fxCodec=i;
   fxEvent=e;fxStarted=System.currentTimeMillis();fxUntil=fxStarted+actualDuration(e);return;
  }catch(Throwable ex){log("SFX "+e+" codec="+i+": "+ex);boolean paused=musicPaused;closeFx(false);musicPaused=paused;}}
  boolean fallback=!obsolete(e,at,epoch)&&WeaponSound.impact(e)&&!WeaponSound.silentFallback(e);
  boolean paused=musicPaused;closeFx(!fallback);
  if(fallback){musicPaused=paused;tone(4);if(musicPaused){fxUntil=System.currentTimeMillis()+200;fxEvent=4;}}
 }

 private void log(String message){String old=diagnostic;diagnostic=old.length()>640?old.substring(old.length()-640)+"\n"+message:old+"\n"+message;try{System.out.println("[GunnyAudio] "+message);}catch(Throwable ignored){}}
 private void diagnose(){if(diagnosed)return;diagnosed=true;try{log("platform="+System.getProperty("microedition.platform")+" MMAPI="+System.getProperty("microedition.media.version")+" mixing="+System.getProperty("supports.mixing"));String[] types=Manager.getSupportedContentTypes(null);if(types!=null)for(int i=0;i<types.length;i++)log("type="+types[i]);}catch(Throwable ex){log("capability query: "+ex);}}
 private void tone(int event){if(toneFailed||sfxVolume<=0)return;try{if(player!=null&&!musicPaused&&!parallel())return;Manager.playTone(event==1?79:event==2?88:event==4?36:48,event==4?180:event==1?120:70,sfxVolume);}catch(Throwable ex){toneFailed=true;log("SFX failed: "+ex);}}
 private synchronized boolean current(int token){return !closed&&token==generation;}
 InputStream openEffect(String path){return getClass().getResourceAsStream(path);}
 Player createEffect(InputStream stream,int codec)throws Exception{return Manager.createPlayer(stream,codec==0?"audio/x-wav":"audio/mpeg");}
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
   String track;int token,event=0,epoch;boolean change,adjust,clear,stopCharge,resetScene;long eventAt=0;
   synchronized(this){
    while(!dirty&&!closed&&queueSize==0&&!volumeDirty&&!clearSfx&&!cancelCharge&&!sceneReset){
     long end=nextVoiceEnd();if(fxUntil!=0&&(end==0||fxUntil<end))end=fxUntil;if(musicRetryAt!=0&&(end==0||musicRetryAt<end))end=musicRetryAt;long remaining=end-System.currentTimeMillis();if(end!=0&&remaining<=0)break;
     try{if(end!=0)wait(remaining);else wait();}catch(InterruptedException ignored){}
    }
    // Give the join cue a short audible onset, not its entire tail. A greeting
    // belongs to the visible chat bubble, not to a delayed playback queue.
    if(!dirty&&!closed&&!clearSfx&&!cancelCharge&&!sceneReset&&!volumeDirty&&queueSize>0&&fxEvent==158){
     long now=System.currentTimeMillis();int next=nextEffect(now);long hold=120-(now-fxStarted);
     if(next>=0&&effectQueue[next]==150&&hold>0){try{wait(hold);}catch(InterruptedException ignored){}continue;}
    }
    resetScene=sceneReset;sceneReset=false;epoch=sceneEpoch;
    clear=clearSfx;clearSfx=false;stopCharge=cancelCharge;cancelCharge=false;
    adjust=volumeDirty;volumeDirty=false;change=dirty||closed;track=closed?"":wanted;token=generation;
    if(change)dirty=false;else if(!clear&&queueSize>0){int i=nextEffect(System.currentTimeMillis());if(i>=0){event=effectQueue[i];eventAt=effectTimes[i];removeEffect(i);}}
   }
   if(!change){
    serviceVoices(clear,resetScene,stopCharge,adjust);
    if(clear||sfxVolume<=0)closeFx(true);
    else if(resetScene&&fxEvent!=8){boolean paused=musicPaused;closeFx(event==0);if(event!=0)musicPaused=paused;}
    else if(stopCharge&&fxEvent==20||fxUntil!=0&&System.currentTimeMillis()>=fxUntil){
     // Keep music paused while another cue is immediately ready on single-decoder devices.
     boolean paused=musicPaused;closeFx(event==0);if(event!=0)musicPaused=paused;
    }
    if(adjust){volume();fxVolume();}
    if(event!=0&&!clear){if(parallel())playParallel(event,eventAt,epoch);else playEffect(event,eventAt,epoch);}
    if(fx==null&&musicPaused&&fxUntil==0&&(musicRetryAt==0||System.currentTimeMillis()>=musicRetryAt))closeFx(true);
    continue;
   }
   serviceVoices(closed||clear,resetScene,stopCharge,adjust);
   closeFx(false);musicRetryAt=0;musicRetryCount=0;release();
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
