import nativegunny.Host;
/** Streaming native audio: no compressed whole-song byte array or Java worker. */
final class MapSound {
    private String wanted="";private boolean closed;
    void compactProfile(boolean compact){}
    void levels(int music,int effects){Host.command(62,music,effects,0,0,0,0,0,0,null);}
    void request(String track){if(!closed&&!track.equals(wanted)){wanted=track;Host.command(60,0,0,0,0,0,0,0,0,track);}}
    boolean ready(String track){return track.equals(wanted)&&Host.command(63,0,0,0,0,0,0,0,0,track)>0;}
    void shutdown(){closed=true;Host.command(60,0,0,0,0,0,0,0,0,"");}
    private final long[] lastCue=new long[WeaponSound.EVENT_LIMIT];
    void effect(int event){
        if(closed||event<=0||event>=lastCue.length)return;
        long now=System.currentTimeMillis();
        if(now-lastCue[event]<65)return;
        lastCue[event]=now;
        if(event<6){Host.command(61,event,0,0,0,0,0,0,0,null);return;}
        int cue=PetFullSounds.source(event);int resource=WeaponSound.weapon(cue)?WeaponSound.resource(cue):cue;
        if(UiSound.original(event))resource=UiSound.resource(event);
        String name=(UiSound.original(event)?"ui-sfx-":WeaponSound.weapon(cue)?"wfx-":"sfx-")+(resource<10?"00":resource<100?"0":"")+resource+".dat";
        Host.command(67,event,0,0,0,0,0,0,0,name);
    }
    // Native does not start a looping charge sample, so nothing to cancel.
    boolean originalEffects(){return true;}
    void endCharge(){}
    // Shared GamePresentation calls this on scene transitions. Native has no Java SFX queue.
    void sceneChanged(){clearEffect();}
    void clearEffect(){Host.command(66,0,0,0,0,0,0,0,0,null);}String diagnostics(){return Host.text(60,0,null);}
}
