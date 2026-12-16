import nativegunny.Host;
/** Streaming native audio: no compressed whole-song byte array or Java worker. */
final class MapSound {
    private String wanted="";private boolean closed;
    void levels(int music,int effects){Host.command(62,music,effects,0,0,0,0,0,0,null);}
    void request(String track){if(!closed&&!track.equals(wanted)){wanted=track;Host.command(60,0,0,0,0,0,0,0,0,track);}}
    boolean ready(String track){return track.equals(wanted)&&Host.command(63,0,0,0,0,0,0,0,0,track)>0;}
    void shutdown(){closed=true;Host.command(60,0,0,0,0,0,0,0,0,"");}
    // V40 uses sample IDs; the native host still plays the original short tones.
    // Keep the former turn cue and generic events without treating every new
    // sample ID as a tone. Native sample playback requires a separate backend.
    void effect(int event){
        if(event==16)event=1;
        if(!closed&&event>=1&&event<=4)Host.command(61,event,0,0,0,0,0,0,0,null);
    }
    // Native does not start a looping charge sample, so nothing to cancel.
    boolean originalEffects(){return false;}
    void endCharge(){}
    // Shared GamePresentation calls this on scene transitions. Native has no Java SFX queue.
    void sceneChanged(){clearEffect();}
    void clearEffect(){}String diagnostics(){return Host.text(60,0,null);}
}
