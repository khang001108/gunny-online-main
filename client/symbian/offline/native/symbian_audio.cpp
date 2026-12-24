#include "symbian_audio.h"
#ifdef __SYMBIAN32__
#include <mdaaudiosampleplayer.h>
#include <e32base.h>
#include <f32file.h>
namespace {
void restoreMusicVolume();
void drainEffects();
class NativeMusic:public MMdaAudioPlayerCallback {
    CMdaAudioPlayerUtility* player_;int volume_;bool ready_,playing_,loop_,effect_;TInt error_;TFileName path_;
public:
    NativeMusic(bool effect=false):player_(0),volume_(100),ready_(true),playing_(false),loop_(false),effect_(effect),error_(0){}
    ~NativeMusic(){delete player_;}
    void close(){if(player_){player_->Stop();player_->Close();}path_.Zero();ready_=true;playing_=false;error_=0;}
    int open(const TDesC& path,int level,bool loop){
        TFileName nativePath(path);
        for(TInt i=0;i<nativePath.Length();++i)if(nativePath[i]=='/')nativePath[i]='\\';
        // Repeated launch/impact samples reuse one of three already-open players.
        if(player_&&ready_&&!error_&&path_==nativePath){player_->Stop();volume(level);loop_=loop;player_->SetRepeats(loop_?-1:0,TTimeIntervalMicroSeconds(0));playing_=true;player_->Play();if(effect_)restoreMusicVolume();return 0;}
        close();volume_=level;loop_=loop;ready_=false;path_=nativePath;
        TRAPD(error,if(!player_)player_=CMdaAudioPlayerUtility::NewL(*this);player_->OpenFileL(nativePath));
        if(error){ready_=true;error_=error;}return error;
    }
    void volume(int level){volume_=level<0?0:level>100?100:level;if(player_&&ready_)player_->SetVolume(player_->MaxVolume()*volume_/100);}
    void restoreVolume(){volume(volume_);}
    void MapcInitComplete(TInt error,const TTimeIntervalMicroSeconds&){ready_=true;error_=error;if(!error&&player_){volume(volume_);player_->SetRepeats(loop_?-1:0,TTimeIntervalMicroSeconds(0));playing_=true;player_->Play();}if(effect_){restoreMusicVolume();if(error)drainEffects();}}
    void MapcPlayComplete(TInt error){playing_=false;error_=error;if(effect_){restoreMusicVolume();drainEffects();}}
    bool ready()const{return ready_;}bool playing()const{return playing_;}int error()const{return error_;}
};NativeMusic* music=0;
void restoreMusicVolume(){if(music)music->restoreVolume();}
// Separate bounded MMF players let launch/impact cues coexist with map music.
const int EffectCount=3;
NativeMusic* effects[EffectCount]={0,0,0};int nextEffect=0;
const int PendingCount=6;
struct PendingEffect {TFileName path;TInt volume;TTime queued;};
PendingEffect pending[PendingCount];int pendingCount=0;
int freeEffect(){
    for(int i=0;i<EffectCount;i++){
        int slot=(nextEffect+i)%EffectCount;
        if(!effects[slot]||(effects[slot]->ready()&&!effects[slot]->playing())){nextEffect=(slot+1)%EffectCount;return slot;}
    }
    return -1;
}
int startEffect(int slot,const TDesC& path,int volume){
    if(!effects[slot])effects[slot]=new NativeMusic(true);
    if(!effects[slot])return KErrNoMemory;
    return effects[slot]->open(path,volume,false);
}
void removePending(){for(int i=1;i<pendingCount;i++)pending[i-1]=pending[i];--pendingCount;}
void drainEffects(){
    while(pendingCount>0){
        TTime now;now.UniversalTime();
        if(now.MicroSecondsFrom(pending[0].queued).Int64()>1000000){removePending();continue;}
        int slot=freeEffect();if(slot<0)return;
        PendingEffect cue=pending[0];removePending();startEffect(slot,cue.path,cue.volume);
    }
}
}
int gunnyEffectOpen(const unsigned short* path,int length,int volume){
    if(!path||length<1||length>KMaxFileName)return KErrArgument;
    drainEffects();int slot=freeEffect();TPtrC name(reinterpret_cast<const TUint16*>(path),length);
    if(slot>=0)return startEffect(slot,name,volume);
    // All MMF players may still be opening files on slower phones. Keep a
    // short bounded queue instead of cancelling those asynchronous opens.
    if(pendingCount==PendingCount)removePending();
    PendingEffect& cue=pending[pendingCount++];cue.path.Copy(name);cue.volume=volume;cue.queued.UniversalTime();return 0;
}
void gunnyEffectsClose(){pendingCount=0;for(int i=0;i<EffectCount;i++){delete effects[i];effects[i]=0;}nextEffect=0;}
void gunnyEffectsVolume(int volume){if(volume<=0)pendingCount=0;else for(int i=0;i<pendingCount;i++)pending[i].volume=volume;for(int i=0;i<EffectCount;i++)if(effects[i])effects[i]->volume(volume);restoreMusicVolume();}
int gunnyEffectsError(){for(int i=0;i<EffectCount;i++)if(effects[i]&&effects[i]->error())return effects[i]->error();return 0;}
int gunnyMusicOpen(const unsigned short* path,int length,int volume,bool loop){if(!path||length<1||length>KMaxFileName)return KErrArgument;if(!music)music=new NativeMusic();return music->open(TPtrC(reinterpret_cast<const TUint16*>(path),length),volume,loop);}
void gunnyMusicVolume(int v){if(music)music->volume(v);}void gunnyMusicClose(){delete music;music=0;}
bool gunnyMusicReady(){return !music||music->ready();}bool gunnyMusicPlaying(){return music&&music->playing();}int gunnyMusicError(){return music?music->error():0;}
#else
int gunnyEffectOpen(const unsigned short*,int,int){return -5;}void gunnyEffectsClose(){}void gunnyEffectsVolume(int){}int gunnyEffectsError(){return -5;}
int gunnyMusicOpen(const unsigned short*,int,int,bool){return -5;}void gunnyMusicVolume(int){}void gunnyMusicClose(){}bool gunnyMusicReady(){return true;}bool gunnyMusicPlaying(){return false;}int gunnyMusicError(){return -5;}
#endif
