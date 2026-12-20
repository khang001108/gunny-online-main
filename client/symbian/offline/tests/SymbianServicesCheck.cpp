// Standalone ARM probe: intentionally no Qt includes, symbols or DLL imports.
// Writes only under data/GunnyPlatformProbe; never opens player profiles.
#include "symbian_file.h"
#include "symbian_clock.h"
#include "symbian_timer.h"
#include "symbian_tcp.h"
#include "symbian_audio.h"
#include "native_keyboard.h"
#include <e32base.h>
namespace {
NativeFile logFile;NativeFile* report=&logFile;
void line(const char* text){int n=0;while(text[n])++n;report->write(text,n);report->write("\n",1);report->flush();}
void require(bool ok,TInt code){if(!ok)User::Leave(code);}
const unsigned short* ptr(const TDesC& value){return reinterpret_cast<const unsigned short*>(value.Ptr());}
void fileChecksL(const TDesC& root){
    TFileName a(root),b(root);a.Append(_L("file.tmp"));b.Append(_L("file.bin"));NativeFile::remove(ptr(a),a.Length());NativeFile::remove(ptr(b),b.Length());
    NativeFile f;require(f.open(ptr(a),a.Length(),3),-101);char bytes[4096];for(int i=0;i<4096;i++)bytes[i]=char(i*193+7);
    require(f.write(bytes,4096)==4096&&f.flush()&&f.size()==4096,-102);require(f.seek(507),-103);char part[77];require(f.read(part,77)==77,-104);
    for(int i=0;i<77;i++)require(part[i]==bytes[507+i],-105);require(f.resize(2051)&&f.size()==2051,-106);f.close();
    require(NativeFile::rename(ptr(a),a.Length(),ptr(b),b.Length()),-107);require(NativeFile::exists(ptr(b),b.Length()),-108);
    require(f.open(ptr(b),b.Length(),0)&&f.size()==2051,-109);require(f.seek(2048)&&f.read(part,77)==3,-110);f.close();require(NativeFile::remove(ptr(b),b.Length()),-111);
    line("PASS RFs/RFile create/read/seek/resize/flush/rename/delete");
}
struct TimerTest {int calls;NativeFrameTimer timer;TimerTest():calls(0){timer.callback(callback,this);}static void callback(void* p){TimerTest* t=static_cast<TimerTest*>(p);if(++t->calls==3)CActiveScheduler::Stop();else t->timer.start(2);}};
void timerChecksL(){NativeClock clock;clock.start();TimerTest test;test.timer.start(20);CActiveScheduler::Start();require(test.calls==3&&clock.elapsed()>=0&&clock.elapsed()<5000,-120);line("PASS RTimer active scheduler and monotonic clock");}
struct AudioTest {int calls;NativeFrameTimer timer;AudioTest():calls(0){timer.callback(callback,this);}static void callback(void* p){AudioTest* t=static_cast<AudioTest*>(p);if(gunnyMusicReady()||++t->calls>=250)CActiveScheduler::Stop();else t->timer.start(20);}};
void audioChecksL(const TDesC& root){
    TFileName path(root);path.Append(_L("silence.wav"));NativeFile f;require(f.open(ptr(path),path.Length(),2),-121);
    // 100 ms, 8-bit mono PCM silence. No downloaded/test media or UI framework.
    const unsigned char header[]={82,73,70,70,68,3,0,0,87,65,86,69,102,109,116,32,16,0,0,0,1,0,1,0,64,31,0,0,64,31,0,0,1,0,8,0,100,97,116,97,32,3,0,0};
    char silence[800];for(int i=0;i<800;i++)silence[i]=char(128);require(f.write(reinterpret_cast<const char*>(header),44)==44&&f.write(silence,800)==800&&f.flush(),-122);f.close();
    for(TInt i=0;i<path.Length();++i)if(path[i]=='\\')path[i]='/';
    require(gunnyMusicOpen(ptr(path),path.Length(),0,false)==0,-123);AudioTest test;test.timer.start(20);CActiveScheduler::Start();require(gunnyMusicReady()&&gunnyMusicError()==0,-124);gunnyMusicVolume(20);gunnyMusicVolume(0);gunnyMusicClose();line("PASS native MMF open/decode/volume/close (PCM silence)");
    path=root;path.Append(_L("music.mp3"));require(gunnyMusicOpen(ptr(path),path.Length(),0,false)==0,-126);AudioTest mp3;mp3.timer.start(20);CActiveScheduler::Start();require(gunnyMusicReady()&&gunnyMusicError()==0,-127);TFileName sample(root);sample.Append(_L("effects.wav"));require(gunnyEffectOpen(ptr(sample),sample.Length(),0)==0,-128);
    for(int i=0;i<12;i++){AudioTest tick;tick.timer.start(20);CActiveScheduler::Start();}
    require(gunnyMusicError()==0&&gunnyEffectsError()==0,-129);gunnyEffectsVolume(0);gunnyEffectsClose();gunnyMusicClose();require(NativeFile::remove(ptr(sample),sample.Length()),-125);sample=root;sample.Append(_L("silence.wav"));require(NativeFile::remove(ptr(sample),sample.Length()),-125);line("PASS native MMF original MP3 plus independent PCM sample, normalized paths and volume (muted)");
}
struct Reader {int handle,count,error;unsigned char data[4096];bool cancel;Reader():handle(-1),count(0),error(0),cancel(false){}
    static TInt run(TAny* p){Reader& r=*static_cast<Reader*>(p);do{int a[]={r.handle,r.count,4096-r.count};int n=gunnyTcpCall(71,a,3,reinterpret_cast<signed char*>(r.data),4096);if(n<0){r.error=gunnyTcpError();return r.cancel&&n==-2?0:-131;}r.count+=n;}while(r.count<4096);return 0;}
};
void tcpChecksL(const TDesC& root){
    TFileName input(root);input.Append(_L("port.txt"));NativeFile f;require(f.open(ptr(input),input.Length(),0),-130);char value[16];int n=f.read(value,15);f.close();require(n>0,-131);TPtrC8 text(reinterpret_cast<TUint8*>(value),n);TInt port;TLex8 lexer(text);require(lexer.Val(port)==KErrNone&&port>0,-132);
    _LIT(host,"localhost");int id=gunnyTcpOpen(ptr(host),host().Length(),port,2000);require(id>0,-133);line("STEP TCP connected");
    int option[]={id,0,0};require(gunnyTcpCall(74,option,3,0,0)==0,-134);line("STEP TCP option set");
    Reader r;r.handle=id;RThread reader;require(reader.Create(_L("GunnyTcpReader"),&Reader::run,65536,65536,1048576,&r)==KErrNone,-135);
    TRequestStatus done;reader.Logon(done);reader.Resume();line("STEP TCP reader resumed");
    signed char payload[4096];for(int i=0;i<4096;i++)payload[i]=char(i*193+7);int write[]={id,0,4096};require(gunnyTcpCall(72,write,3,payload,4096)==4096,-136);line("STEP TCP write complete");User::WaitForRequest(done);require(done.Int()==0&&r.count==4096,-137);
    reader.Close();for(int i=0;i<4096;i++)require(r.data[i]==static_cast<unsigned char>(payload[i]),-138);line("PASS RSocket DNS, cross-thread read/write, fragmented 4096-byte echo");
    Reader cancelled;cancelled.handle=id;cancelled.cancel=true;RThread blocked;require(blocked.Create(_L("GunnyTcpCancel"),&Reader::run,65536,65536,1048576,&cancelled)==KErrNone,-139);blocked.Logon(done);blocked.Resume();User::After(100000);int close[]={id};gunnyTcpCall(73,close,1,0,0);User::WaitForRequest(done);require(done.Int()==0&&cancelled.error==KErrCancel,-140);blocked.Close();
    require(gunnyTcpCall(73,close,1,0,0)==0&&gunnyTcpCall(75,close,1,0,0)==-2,-141);line("PASS RSocket cancel blocked read, close, stale handle");gunnyTcpCloseAll();
}
void runL(){
    const TFileName executable=RProcess().FileName();TFileName root(executable.Left(2));root.Append(_L("/data/GunnyPlatformProbe/"));RFs fs;User::LeaveIfError(fs.Connect());TInt e=fs.MkDirAll(root);fs.Close();require(e==KErrNone||e==KErrAlreadyExists,-100);
    TFileName output(root);output.Append(_L("report.txt"));require(logFile.open(ptr(output),output.Length(),2),-100);
    fileChecksL(root);timerChecksL();audioChecksL(root);require(NativeKeyboard::physical('R')=='r'&&NativeKeyboard::translated('1')=='1'&&NativeKeyboard::fallback('R',0x800)==0,-150);line("PASS native QWERTY/Fn SDK constants");tcpChecksL(root);line("PASS ALL NATIVE SERVICES (NO QT)");
}
}
GLDEF_C TInt E32Main(){CTrapCleanup* cleanup=CTrapCleanup::New();if(!cleanup)return KErrNoMemory;CActiveScheduler* scheduler=new CActiveScheduler;CActiveScheduler::Install(scheduler);TRAPD(error,runL());if(error){TBuf8<64> failure;failure.Format(_L8("FAIL code=%d tcp=%d\n"),error,gunnyTcpError());logFile.write(reinterpret_cast<const char*>(failure.Ptr()),failure.Length());logFile.flush();}logFile.close();delete scheduler;delete cleanup;return error;}
