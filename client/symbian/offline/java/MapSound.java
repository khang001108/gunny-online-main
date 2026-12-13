import nativegunny.Host;
/** Streaming native audio: no compressed whole-song byte array or Java worker. */
final class MapSound {
    private String wanted="";private boolean closed;
    void levels(int music,int effects){Host.command(62,music,effects,0,0,0,0,0,0,null);}
    void request(String track){if(!closed&&!track.equals(wanted)){wanted=track;Host.command(60,0,0,0,0,0,0,0,0,track);}}
    boolean ready(String track){return track.equals(wanted)&&Host.command(63,0,0,0,0,0,0,0,0,track)>0;}
    void shutdown(){closed=true;Host.command(60,0,0,0,0,0,0,0,0,"");}
    void effect(int event){if(!closed)Host.command(61,event,0,0,0,0,0,0,0,null);}
    void clearEffect(){}String diagnostics(){return Host.text(60,0,null);}
}
