#include "symbian_audio.h"
#ifdef __SYMBIAN32__
#include <mdaaudiosampleplayer.h>
#include <e32base.h>
#include <f32file.h>
namespace {
void restoreMusicVolume();
class NativeMusic:public MMdaAudioPlayerCallback {
    CMdaAudioPlayerUtility* player_;int volume_;bool ready_,playing_,loop_,effect_;TInt error_;TFileName path_;
public:
    NativeMusic(bool effect=false):player_(0),volume_(100),ready_(true),playing_(false),loop_(false),effect_(effect),error_(0){}
    ~NativeMusic(){delete player_;}
    void close(){if(player_){player_->Stop();player_->Close();}path_.Zero();ready_=true;playing_=false;error_=0;}
    int open(const TDesC& path,int level,bool loop){
        TFileName nativePath(path);
        for(TInt i=0;i<nativePath.Length();++i)if(nativePath[i]=='/')nativePath[i]='\\';
        // Repeated launch/impact samples reuse one of two already-open players.
        if(player_&&ready_&&!error_&&path_==nativePath){player_->Stop();volume(level);loop_=loop;player_->SetRepeats(loop_?-1:0,TTimeIntervalMicroSeconds(0));playing_=true;player_->Play();if(effect_)restoreMusicVolume();return 0;}
        close();volume_=level;loop_=loop;ready_=false;path_=nativePath;
        TRAPD(error,if(!player_)player_=CMdaAudioPlayerUtility::NewL(*this);player_->OpenFileL(nativePath));
        if(error){ready_=true;error_=error;}return error;
    }
    void volume(int level){volume_=level<0?0:level>100?100:level;if(player_&&ready_)player_->SetVolume(player_->MaxVolume()*volume_/100);}
    void restoreVolume(){volume(volume_);}
    void MapcInitComplete(TInt error,const TTimeIntervalMicroSeconds&){ready_=true;error_=error;if(!error&&player_){volume(volume_);player_->SetRepeats(loop_?-1:0,TTimeIntervalMicroSeconds(0));playing_=true;player_->Play();}if(effect_)restoreMusicVolume();}
    void MapcPlayComplete(TInt error){playing_=false;error_=error;if(effect_)restoreMusicVolume();}
    bool ready()const{return ready_;}bool playing()const{return playing_;}int error()const{return error_;}
};NativeMusic* music=0;
void restoreMusicVolume(){if(music)music->restoreVolume();}
// Separate bounded MMF players let launch/impact cues coexist with map music.
NativeMusic* effects[2]={0,0};int nextEffect=0;
}
int gunnyEffectOpen(const unsigned short* path,int length,int volume){if(!path||length<1||length>KMaxFileName)return KErrArgument;int slot=nextEffect++%2;if(!effects[slot])effects[slot]=new NativeMusic(true);return effects[slot]->open(TPtrC(reinterpret_cast<const TUint16*>(path),length),volume,false);}
void gunnyEffectsClose(){for(int i=0;i<2;i++){delete effects[i];effects[i]=0;}nextEffect=0;}
void gunnyEffectsVolume(int volume){for(int i=0;i<2;i++)if(effects[i])effects[i]->volume(volume);restoreMusicVolume();}
int gunnyEffectsError(){for(int i=0;i<2;i++)if(effects[i]&&effects[i]->error())return effects[i]->error();return 0;}
int gunnyMusicOpen(const unsigned short* path,int length,int volume,bool loop){if(!path||length<1||length>KMaxFileName)return KErrArgument;if(!music)music=new NativeMusic();return music->open(TPtrC(reinterpret_cast<const TUint16*>(path),length),volume,loop);}
void gunnyMusicVolume(int v){if(music)music->volume(v);}void gunnyMusicClose(){delete music;music=0;}
bool gunnyMusicReady(){return !music||music->ready();}bool gunnyMusicPlaying(){return music&&music->playing();}int gunnyMusicError(){return music?music->error():0;}
#else
int gunnyEffectOpen(const unsigned short*,int,int){return -5;}void gunnyEffectsClose(){}void gunnyEffectsVolume(int){}int gunnyEffectsError(){return -5;}
int gunnyMusicOpen(const unsigned short*,int,int,bool){return -5;}void gunnyMusicVolume(int){}void gunnyMusicClose(){}bool gunnyMusicReady(){return true;}bool gunnyMusicPlaying(){return false;}int gunnyMusicError(){return -5;}
#endif
