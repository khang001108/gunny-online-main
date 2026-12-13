#include "symbian_audio.h"
#ifdef __SYMBIAN32__
#include <mdaaudiosampleplayer.h>
#include <e32base.h>
#include <f32file.h>
namespace {
class NativeMusic:public MMdaAudioPlayerCallback {
    CMdaAudioPlayerUtility* player_;int volume_;bool ready_,playing_,loop_;TInt error_;
public:
    NativeMusic():player_(0),volume_(100),ready_(true),playing_(false),loop_(false),error_(0){}
    ~NativeMusic(){delete player_;}
    void close(){if(player_){player_->Stop();player_->Close();}ready_=true;playing_=false;error_=0;}
    int open(const TDesC& path,int level,bool loop){close();volume_=level;loop_=loop;ready_=false;
        TRAPD(error,if(!player_)player_=CMdaAudioPlayerUtility::NewL(*this);player_->OpenFileL(path));
        if(error){ready_=true;error_=error;}return error;
    }
    void volume(int level){volume_=level<0?0:level>100?100:level;if(player_&&ready_)player_->SetVolume(player_->MaxVolume()*volume_/100);}
    void MapcInitComplete(TInt error,const TTimeIntervalMicroSeconds&){ready_=true;error_=error;if(!error&&player_){volume(volume_);player_->SetRepeats(loop_?-1:0,TTimeIntervalMicroSeconds(0));playing_=true;player_->Play();}}
    void MapcPlayComplete(TInt error){playing_=false;error_=error;}
    bool ready()const{return ready_;}bool playing()const{return playing_;}int error()const{return error_;}
};NativeMusic* music=0;
}
int gunnyMusicOpen(const unsigned short* path,int length,int volume,bool loop){if(!path||length<1||length>KMaxFileName)return KErrArgument;if(!music)music=new NativeMusic();return music->open(TPtrC(reinterpret_cast<const TUint16*>(path),length),volume,loop);}
void gunnyMusicVolume(int v){if(music)music->volume(v);}void gunnyMusicClose(){delete music;music=0;}
bool gunnyMusicReady(){return !music||music->ready();}bool gunnyMusicPlaying(){return music&&music->playing();}int gunnyMusicError(){return music?music->error():0;}
#else
int gunnyMusicOpen(const unsigned short*,int,int,bool){return -5;}void gunnyMusicVolume(int){}void gunnyMusicClose(){}bool gunnyMusicReady(){return true;}bool gunnyMusicPlaying(){return false;}int gunnyMusicError(){return -5;}
#endif
