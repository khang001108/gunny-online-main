#include "native_sound.h"
#ifndef __SYMBIAN32__
#include <QtCore/QtGlobal>
#endif
#include <cmath>
#if defined(Q_OS_SYMBIAN) || defined(__SYMBIAN32__)
#include <mdaaudiotoneplayer.h>
class NativeTone:public MMdaAudioToneObserver {
    CMdaAudioToneUtility* player_;
public:
    NativeTone():player_(0){TRAPD(error,player_=CMdaAudioToneUtility::NewL(*this));if(error)player_=0;}
    ~NativeTone(){delete player_;}
    void play(int hz,int ms,int level){if(!player_)return;player_->CancelPlay();player_->CancelPrepare();player_->SetVolume(player_->MaxVolume()*level/100);player_->PrepareToPlayTone(hz,TTimeIntervalMicroSeconds(ms*1000));}
    void stop(){if(player_){player_->CancelPlay();player_->CancelPrepare();}}
    void MatoPrepareComplete(TInt error){if(!error&&player_)player_->Play();}
    void MatoPlayComplete(TInt){}
};
static NativeTone* tone=0;
void gunnyPrepareTone(){if(!tone)tone=new NativeTone();}
void gunnyTone(int event,int level){if(level<=0)return;gunnyPrepareTone();int note=event==1?79:event==2?88:event==4?36:48;int duration=event==4?180:event==1?120:70;tone->play(int(440*std::pow(2.0,(note-69)/12.0)),duration,level);}
void gunnyStopTone(){if(tone){tone->stop();delete tone;tone=0;}}
#elif defined(Q_OS_WIN)
#include <QtCore/QByteArray>
#include <windows.h>
#include <mmsystem.h>
static QByteArray wave;
void gunnyPrepareTone(){}
static void u16(int pos,unsigned value){wave[pos]=char(value);wave[pos+1]=char(value>>8);}
static void u32(int pos,unsigned value){u16(pos,value);u16(pos+2,value>>16);}
void gunnyStopTone(){PlaySoundA(0,0,0);wave.clear();}
void gunnyTone(int event,int level){if(level<=0)return;gunnyStopTone();int note=event==1?79:event==2?88:event==4?36:48,ms=event==4?180:event==1?120:70,count=11025*ms/1000;double hz=440*std::pow(2.0,(note-69)/12.0);wave.resize(44+count*2);wave.fill(0);wave.replace(0,4,"RIFF",4);u32(4,wave.size()-8);wave.replace(8,8,"WAVEfmt ",8);u32(16,16);u16(20,1);u16(22,1);u32(24,11025);u32(28,22050);u16(32,2);u16(34,16);wave.replace(36,4,"data",4);u32(40,count*2);for(int i=0;i<count;i++){double edge=qMin(1.0,qMin(i/40.0,(count-i)/80.0));short sample=short(std::sin(i*hz*6.283185307179586/11025.0)*21000*edge*level/100);u16(44+i*2,unsigned(sample));}PlaySoundA(wave.constData(),0,SND_MEMORY|SND_ASYNC|SND_NODEFAULT);}
#else
void gunnyPrepareTone(){}void gunnyTone(int,int){}void gunnyStopTone(){}
#endif
