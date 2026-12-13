#include "symbian_tcp.h"
#ifdef __SYMBIAN32__
#include <e32base.h>
#include <es_sock.h>
#include <in_sock.h>

namespace {
struct Lock {RMutex& mutex;Lock(RMutex& m):mutex(m){mutex.Wait();}~Lock(){mutex.Signal();}};
struct Channel {
    RSocket socket;RMutex readMutex,writeMutex,stateMutex;bool cancelled;int refs,handle;
    Channel():cancelled(false),refs(0),handle(0){}
    TInt initialize(){cancelled=false;TInt e=readMutex.CreateLocal();if(!e)e=writeMutex.CreateLocal();if(!e)e=stateMutex.CreateLocal();return e;}
    void dispose(){socket.Close();readMutex.Close();writeMutex.Close();stateMutex.Close();handle=0;}
    bool closed(){Lock lock(stateMutex);return cancelled;}
    void cancel(){Lock lock(stateMutex);if(!cancelled){cancelled=true;socket.CancelAll();}}
};
// Bounded slots avoid STL/Open-C allocator ownership across Symbian threads.
// At most 64 simultaneous channels; handles are generations, not slot indexes.
struct Registry {
    struct Error {TUint thread;TInt code;Error():thread(0),code(0){}};
    RSocketServ server;RMutex mutex;Channel channels[64];Error errors[32];int next;bool ready;
    Registry():next(1),ready(false){if(mutex.CreateLocal()!=KErrNone)User::Panic(_L("GunnyTCP"),1);}
    ~Registry(){for(int i=0;i<64;i++)if(channels[i].refs)channels[i].dispose();server.Close();mutex.Close();}
    TInt connect(){Lock lock(mutex);if(ready)return KErrNone;TInt e=server.Connect();if(!e)e=server.ShareAuto();if(e)server.Close();else ready=true;return e;}
    void error(TInt e){TUint thread=TUint(RThread().Id());int free=-1;for(int i=0;i<32;i++){if(errors[i].thread==thread){errors[i].code=e;if(!e)errors[i].thread=0;return;}if(!errors[i].thread)free=i;}if(e&&free>=0){errors[free].thread=thread;errors[free].code=e;}}
    Channel* find(int id){if(id<=0)return 0;for(int i=0;i<64;i++)if(channels[i].handle==id&&channels[i].refs)return &channels[i];return 0;}
};
Registry& registry(){static Registry value;return value;}
void fail(TInt e){Registry& r=registry();Lock lock(r.mutex);r.error(e);}
Channel* acquire(int id){Registry& r=registry();Lock lock(r.mutex);Channel* c=r.find(id);if(c)++c->refs;return c;}
void release(Channel* c){if(!c)return;Lock lock(registry().mutex);if(--c->refs==0)c->dispose();}
struct Reference {Channel* value;Reference(int id):value(acquire(id)){}~Reference(){release(value);}};
enum CancelKind {CancelConnect,CancelRead,CancelWrite,CancelLookup};
void cancelRequest(RSocket* socket,RHostResolver* resolver,CancelKind kind){
    if(kind==CancelLookup)resolver->Cancel();else if(kind==CancelConnect)socket->CancelConnect();else if(kind==CancelRead)socket->CancelRecv();else socket->CancelWrite();
}
TInt wait(TRequestStatus& status,int timeout,RSocket* socket,RHostResolver* resolver,CancelKind kind){
    RTimer timer;TInt e=timer.CreateLocal();if(e){cancelRequest(socket,resolver,kind);User::WaitForRequest(status);return e;}
    TRequestStatus deadline;timer.After(deadline,TTimeIntervalMicroSeconds32(timeout>0?timeout*1000:1));User::WaitForRequest(status,deadline);
    const bool expired=status==KRequestPending;
    if(expired){cancelRequest(socket,resolver,kind);User::WaitForRequest(status);}
    if(deadline==KRequestPending){timer.Cancel();User::WaitForRequest(deadline);}timer.Close();
    return expired?KErrTimedOut:status.Int();
}
void closeId(int id){Registry& r=registry();Channel* c;{Lock lock(r.mutex);c=r.find(id);if(c)c->handle=0;}if(c){c->cancel();release(c);}}
}
int gunnyTcpError(){Registry& r=registry();Lock lock(r.mutex);TUint thread=TUint(RThread().Id());for(int i=0;i<32;i++)if(r.errors[i].thread==thread)return r.errors[i].code;return 0;}
int gunnyTcpOpen(const unsigned short* host,int length,int port,int timeout){
    if(!host||length<1||length>255||port<1||port>65535||timeout<1||timeout>120000){fail(KErrArgument);return -1;}
    Registry& r=registry();TInt error=r.connect();if(error){fail(error);return -1;}
    TPtrC name(reinterpret_cast<const TUint16*>(host),length);TInetAddr address;
    if(address.Input(name)!=KErrNone){RHostResolver resolver;error=resolver.Open(r.server,KAfInet,KProtocolInetTcp);if(error){fail(error);return -1;}
        TNameEntry entry;TRequestStatus request;resolver.GetByName(name,entry,request);error=wait(request,timeout,0,&resolver,CancelLookup);
        if(!error)address=TInetAddr::Cast(entry().iAddr);resolver.Close();if(error){fail(error);return -1;}
    }
    address.SetPort(port);Channel* c=0;{Lock lock(r.mutex);for(int i=0;i<64;i++)if(!r.channels[i].refs){c=&r.channels[i];c->refs=1;break;}}if(!c){fail(KErrServerBusy);return -1;}error=c->initialize();if(!error)error=c->socket.Open(r.server,KAfInet,KSockStream,KProtocolInetTcp);
    if(!error){TRequestStatus request;c->socket.Connect(address,request);error=wait(request,timeout,&c->socket,0,CancelConnect);}
    if(error){release(c);fail(error);return -1;}
    int id;{Lock lock(r.mutex);while(r.next>=0x7fffffff||r.find(r.next)){if(r.next>=0x7fffffff)r.next=1;else ++r.next;}id=r.next++;c->handle=id;r.error(KErrNone);}return id;
}
int gunnyTcpCall(int op,const int* a,int count,signed char* bytes,int size){
    if(count<1||!a){fail(KErrArgument);return -2;}if(op==73){closeId(a[0]);return 0;}
    Reference ref(a[0]);Channel* c=ref.value;if(!c){fail(KErrBadHandle);return -2;}
    if(c->closed()){fail(KErrCancel);return -2;}
    if(op==71||op==72){
        if(count<3||a[1]<0||a[2]<0||a[1]>size-a[2]||(!bytes&&a[2])){fail(KErrArgument);return -2;}if(!a[2])return 0;
        Lock direction(op==71?c->readMutex:c->writeMutex);if(c->closed()){fail(KErrCancel);return -2;}
        TRequestStatus request;TSockXfrLength actual;TPtr8 out(reinterpret_cast<TUint8*>(bytes+a[1]),0,a[2]);TPtrC8 input(out.Ptr(),a[2]);
        // Serialize request submission against cancellation. Never wait while
        // holding this lock: UI close must be able to cancel a blocked reader.
        {Lock state(c->stateMutex);if(c->cancelled){fail(KErrCancel);return -2;}
            if(op==71)c->socket.RecvOneOrMore(out,0,request,actual);else c->socket.Write(input,request);
        }
        TInt error=wait(request,60000,&c->socket,0,op==71?CancelRead:CancelWrite);
        if(op==71&&error==KErrEof)return -1;if(error){fail(error);return -2;}fail(KErrNone);return op==71?(out.Length()?out.Length():-1):a[2];
    }
    if(op==74){
        if(count<3){fail(KErrArgument);return -2;}TUint level=KSOLSocket,option=0;TInt value=a[2];
        if(a[1]==0){level=KSolInetTcp;option=KSoTcpNoDelay;value=value==0?1:0;}
        else if(a[1]==2){level=KSolInetTcp;option=KSoTcpKeepAlive;}
        else if(a[1]==3)option=KSORecvBuf;else if(a[1]==4)option=KSOSendBuf;else{fail(KErrNotSupported);return -2;}
        TInt error=c->socket.SetOpt(option,level,value);if(error){fail(error);return -2;}return 0;
    }
    if(op==75)return 0;
    fail(KErrNotSupported);return -2;
}
void gunnyTcpCloseAll(){Registry& r=registry();for(int i=0;i<64;i++){Channel* c=0;{Lock lock(r.mutex);if(r.channels[i].handle){c=&r.channels[i];c->handle=0;}}if(c){c->cancel();release(c);}}}
#endif
