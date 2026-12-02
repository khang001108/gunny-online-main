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
 private Thread worker;
 // Only the worker owns these resources; callers never wait for the device to close them.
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
   generation++;settled=true;dirty=false;
  }
  return settled;
 }
 synchronized void shutdown(){closed=true;generation++;dirty=true;notifyAll();}
 private synchronized boolean current(int token){return !closed&&token==generation;}
 InputStream open(String track){return getClass().getResourceAsStream("/music-"+track+".mp3");}
 Player create(InputStream stream)throws Exception{return Manager.createPlayer(stream,"audio/mpeg");}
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
 public void run(){
  for(;;){
   String track;int token;
   synchronized(this){
    while(!dirty&&!closed){try{wait();}catch(InterruptedException ignored){}}
    if(closed){track="";token=generation;}else{track=wanted;token=generation;dirty=false;}
   }
   release();
   synchronized(this){if(closed)return;}
   if(track.length()==0||!current(token))continue;
   try{
    source=read(track,token);
    if(source==null)continue;
    player=create(source);
    if(current(token))player.realize();
    if(current(token))player.prefetch();
    if(current(token)){player.setLoopCount(track.equals(MapAudio.WIN)||track.equals(MapAudio.LOSE)?1:-1);player.start();}
    if(!current(token))release();
   }catch(Throwable ignored){release();}
   synchronized(this){if(token==generation)settled=true;}
  }
 }
}
