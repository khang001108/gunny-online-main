#include "symbian_file.h"
#ifdef __SYMBIAN32__
#include <e32std.h>
namespace {
struct FileSession {
    RFs fs;RMutex mutex;bool ready;
    FileSession():ready(false){if(mutex.CreateLocal()!=KErrNone)User::Panic(_L("GunnyFiles"),1);}
    ~FileSession(){fs.Close();mutex.Close();}
    RFs* get(){mutex.Wait();if(!ready){TInt error=fs.Connect();if(!error)error=fs.ShareAuto();if(error)fs.Close();else ready=true;}mutex.Signal();return ready?&fs:0;}
};RFs* session(){static FileSession value;return value.get();}
bool pathOk(const unsigned short* p,int n){if(!p||n<1||n>KMaxFileName)return false;for(int i=0;i<n;i++)if(!p[i])return false;return true;}
TFileName name(const unsigned short* p,int n){TFileName result(TPtrC(reinterpret_cast<const TUint16*>(p),n));for(int i=0;i<n;i++)if(result[i]=='/')result[i]='\\';return result;}
}
bool NativeFile::open(const unsigned short* p,int n,int mode,bool buffered){close();if(!pathOk(p,n)||mode<0||mode>3){error_=KErrArgument;return false;}RFs* fs=session();if(!fs){error_=KErrNotReady;return false;}
    const TUint flags=mode==0?EFileRead|EFileShareReadersOnly:EFileRead|EFileWrite|EFileShareExclusive;
    if(mode==0&&buffered){
        error_=file_.Open(*fs,name(p,n),flags|EFileReadBuffered|EFileReadAheadOff);
        if(error_==KErrNone){opened_=true;return true;}
    }
    error_=mode==2?file_.Replace(*fs,name(p,n),flags):mode==3?file_.Create(*fs,name(p,n),flags):file_.Open(*fs,name(p,n),flags);opened_=error_==KErrNone;return opened_;
}
void NativeFile::close(){if(opened_)file_.Close();opened_=false;}
int NativeFile::size()const{TInt bytes=0;return opened_&&file_.Size(bytes)==KErrNone?bytes:-1;}
bool NativeFile::resize(int bytes){if(!opened_||bytes<0)return false;error_=file_.SetSize(bytes);return error_==KErrNone;}
bool NativeFile::seek(int position){if(!opened_||position<0)return false;TInt actual=position;error_=file_.Seek(ESeekStart,actual);return error_==KErrNone&&actual==position;}
int NativeFile::read(char* data,int bytes){if(!opened_||bytes<0||(!data&&bytes))return -1;TPtr8 out(reinterpret_cast<TUint8*>(data),0,bytes);error_=file_.Read(out,bytes);return error_==KErrNone?out.Length():-1;}
int NativeFile::readAt(int position,char* data,int bytes){
    if(!opened_||position<0||bytes<0||(!data&&bytes))return -1;
    TPtr8 out(reinterpret_cast<TUint8*>(data),0,bytes);
    error_=file_.Read(position,out,bytes);
    return error_==KErrNone?out.Length():-1;
}
int NativeFile::write(const char* data,int bytes){if(!opened_||bytes<0||(!data&&bytes))return -1;TPtrC8 in(reinterpret_cast<const TUint8*>(data),bytes);error_=file_.Write(in);return error_==KErrNone?bytes:-1;}
bool NativeFile::flush(){if(!opened_)return false;error_=file_.Flush();return error_==KErrNone;}
bool NativeFile::exists(const unsigned short* p,int n){RFs* fs=session();if(!fs||!pathOk(p,n))return false;TEntry entry;return fs->Entry(name(p,n),entry)==KErrNone;}
int NativeFile::fileSize(const unsigned short* p,int n){RFs* fs=session();if(!fs||!pathOk(p,n))return -1;TEntry entry;return fs->Entry(name(p,n),entry)==KErrNone?entry.iSize:-1;}
bool NativeFile::remove(const unsigned short* p,int n){RFs* fs=session();return fs&&pathOk(p,n)&&fs->Delete(name(p,n))==KErrNone;}
bool NativeFile::rename(const unsigned short* a,int na,const unsigned short* b,int nb){RFs* fs=session();return fs&&pathOk(a,na)&&pathOk(b,nb)&&fs->Rename(name(a,na),name(b,nb))==KErrNone;}
#endif
