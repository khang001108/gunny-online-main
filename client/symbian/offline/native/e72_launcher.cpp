// S60 entry point deliberately using only Symbian OS APIs. The AOT
// engine runs in a child so loader failures are visible even before E32Main.
#include <e32base.h>
#include <e32std.h>
#include <f32file.h>

namespace {
void logLine(RFile& log,const TDesC& text){
    if(!log.SubSessionHandle())return;
    TBuf8<256> line;
    line.Copy(text.Left(line.MaxLength()-2));line.Append(_L8("\r\n"));
    log.Write(line);log.Flush();
}

void showError(const TDesC& detail){
    RNotifier notifier;
    if(notifier.Connect()==KErrNone){
        TInt button=0;TRequestStatus complete;
        notifier.Notify(_L("Gunny E72 cannot start"),detail,_L("OK"),KNullDesC,button,complete);
        User::WaitForRequest(complete);notifier.Close();
    }else User::InfoPrint(detail);
}

TInt probe(RFile& log,const TDesC& name){
    RLibrary library;TInt error=library.Load(name);
    TBuf<128> line;line.Copy(name);line.Append(_L(": "));line.AppendNum(error);
    logLine(log,line);
    if(error==KErrNone)library.Close();
    return error;
}
}

GLDEF_C TInt E32Main(){
    TFileName self=RProcess().FileName();
    TFileName engine;
    engine.Copy(self.Left(2));engine.Append(_L("\\sys\\bin\\GunnyE72.exe"));

    RFs fs;RFile log;
    TInt fsError=fs.Connect();
    if(fsError==KErrNone){
        TFileName directory;
        directory.Copy(self.Left(2));directory.Append(_L("\\data\\GunnyOfflineE72\\"));
        fs.MkDirAll(directory);
        TFileName path=directory;path.Append(_L("launcher.log"));
        log.Replace(fs,path,EFileWrite|EFileShareReadersOnly);
    }
    logLine(log,_L("Gunny E72 launcher entered"));
    logLine(log,engine);

    RProcess child;
    TBuf<1024> command;
    command.Copy(_L("--launcher "));
    if(User::CommandLineLength()<=command.MaxLength()-command.Length()){
        TBuf<1024> original;User::CommandLine(original);
        if(original.Length()>=2&&original.Left(2)==_L("--"))command.Append(original);
    }
    TInt result=child.Create(engine,command);
    TBuf<128> detail;
    detail.Copy(_L("Loader error "));detail.AppendNum(result);logLine(log,detail);
    if(result!=KErrNone){
        // Probe the actual dependencies only after a failed load. Stock
        // firmware may already provide them, and no library is replaced.
        const TInt c=probe(log,_L("libc.dll"));
        const TInt m=probe(log,_L("libm.dll"));
        const TInt threads=probe(log,_L("libpthread.dll"));
        const TInt cpp=probe(log,_L("libstdcpp.dll"));
        if(result==KErrTooBig){
            detail.Append(_L(" - executable limits"));
        }else if(c!=KErrNone||m!=KErrNone||threads!=KErrNone){
            detail.Append(_L(" - PIPS load error"));
        }else if(cpp!=KErrNone){
            detail.Append(_L(" - Standard C++ load error"));
        }else{
            detail.Append(_L(" - see launcher.log"));
        }
        showError(detail);
    }else{
        TRequestStatus finished;
        child.Logon(finished);
        RTimer timer;
        if(timer.CreateLocal()==KErrNone){
            TRequestStatus started,deadline;
            child.Rendezvous(started);
            timer.After(deadline,30000000);
            child.Resume();
            User::WaitForRequest(started,deadline);
            if(started==KRequestPending){
                child.RendezvousCancel(started);User::WaitForRequest(started);
                logLine(log,_L("Engine has not reached the first screen after 30 seconds"));
                showError(_L("Startup timeout - see launcher.log"));
            }else{
                if(deadline==KRequestPending){timer.Cancel();User::WaitForRequest(deadline);}
                detail.Copy(_L("Engine startup status "));detail.AppendNum(started.Int());logLine(log,detail);
            }
            timer.Close();
        }else child.Resume();
        if(finished==KRequestPending)User::WaitForRequest(finished);
        TExitType type=child.ExitType();result=child.ExitReason();
        detail.Copy(_L("Engine exit "));detail.AppendNum(result);
        detail.Append(_L(" type "));detail.AppendNum(type);
        detail.Append(_L(" "));detail.Append(child.ExitCategory());
        logLine(log,detail);
        child.Close();
        // A cancelled first-run file picker and a normal exit are expected.
        if(type==EExitPanic||(result!=KErrNone&&result!=KErrCancel))showError(detail);
    }
    log.Close();fs.Close();
    return result;
}
