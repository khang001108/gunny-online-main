#ifndef _WIN32_WINNT
#define _WIN32_WINNT 0x0501
#endif
#include <QtCore/QtGlobal>
#ifdef Q_OS_SYMBIAN
#include "native_network.h"
#include "symbian_tcp.h"
#include <QtCore/QUrl>
QString gunnyNetworkError(){int e=gunnyTcpError();return e?QString("Symbian TCP error %1").arg(e):QString();}
int gunnyNetwork(int op,const int* args,int count,signed char* bytes,int size,const QString& endpoint){
    if(op==70){QUrl url(endpoint);if(url.scheme()!="socket"||url.host().isEmpty()||url.port()<1||url.port()>65535||(!url.path().isEmpty()&&url.path()!="/"))return gunnyTcpOpen(0,0,0,0);
        QString name=url.host();return gunnyTcpOpen(name.utf16(),name.size(),url.port(),count>0?qBound(1000,args[0],120000):30000);}
    return gunnyTcpCall(op,args,count,bytes,size);
}
void gunnyNetworkCloseAll(){gunnyTcpCloseAll();}
#else
#include <cstring>
#ifdef Q_OS_WIN
#include <winsock2.h>
#include <ws2tcpip.h>
#else
#include <sys/socket.h>
#include <sys/select.h>
#include <netdb.h>
#include <netinet/in.h>
#ifndef Q_OS_SYMBIAN
#include <netinet/tcp.h>
#endif
#include <fcntl.h>
#include <unistd.h>
#include <errno.h>
#endif
#include "native_network.h"
#include <QtCore/QHash>
#include <QtCore/QMutex>
#include <QtCore/QMutexLocker>
#include <QtCore/QSharedPointer>
#include <QtCore/QThread>
#include <QtCore/QTime>
#include <QtCore/QUrl>
#ifdef Q_OS_WIN
typedef SOCKET Socket;
static const Socket INVALID_FD=INVALID_SOCKET;
static int socketError(){return WSAGetLastError();}
static void closeSocket(Socket s){closesocket(s);}
static bool wouldBlock(int e){return e==WSAEWOULDBLOCK||e==WSAEINPROGRESS||e==WSAEINTR;}
static bool nonblocking(Socket s){u_long one=1;return ioctlsocket(s,FIONBIO,&one)==0;}
#else
typedef int Socket;
static const Socket INVALID_FD=-1;
static int socketError(){return errno;}
static void closeSocket(Socket s){::close(s);}
static bool wouldBlock(int e){return e==EAGAIN||e==EWOULDBLOCK||e==EINPROGRESS||e==EINTR;}
static bool nonblocking(Socket s){int f=fcntl(s,F_GETFL,0);return f>=0&&fcntl(s,F_SETFL,f|O_NONBLOCK)==0;}
#endif
namespace {
struct Channel {
    Socket fd;QMutex mutex;bool cancelled;
    Channel(Socket value):fd(value),cancelled(false){}
    ~Channel(){closeSocket(fd);}
    bool closed(){QMutexLocker lock(&mutex);return cancelled;}
    void cancel(){QMutexLocker lock(&mutex);if(!cancelled){cancelled=true;::shutdown(fd,2);}}
};
QMutex registryMutex;QHash<int,QSharedPointer<Channel> > channels;QHash<Qt::HANDLE,QString> errors;int nextHandle=1;
void fail(const QString& s){QMutexLocker lock(&registryMutex);errors[QThread::currentThreadId()]=s;}
QSharedPointer<Channel> channel(int id){QMutexLocker lock(&registryMutex);return channels.value(id);}
bool waitReady(const QSharedPointer<Channel>& ch,bool write,QTime& clock,int timeout){
    while(!ch->closed()){
        int left=timeout-clock.elapsed();if(left<=0){fail("TCP timed out");return false;}
        fd_set set;FD_ZERO(&set);FD_SET(ch->fd,&set);timeval pause;pause.tv_sec=0;pause.tv_usec=qMin(100,left)*1000;
        int n=select(int(ch->fd+1),write?0:&set,write?&set:0,0,&pause);
        if(n>0&&!ch->closed())return true;if(n<0&&!wouldBlock(socketError())){fail(QString("TCP select failed (%1)").arg(socketError()));return false;}
    }
    fail("TCP connection closed");return false;
}
int openChannel(const QString& endpoint,int timeout){
    QUrl url(endpoint);if(url.scheme()!="socket"||url.host().isEmpty()||url.port()<1||url.port()>65535||(!url.path().isEmpty()&&url.path()!="/")){fail("Expected socket://host:port");return -1;}
#ifdef Q_OS_WIN
    {QMutexLocker lock(&registryMutex);static bool ready=false;if(!ready){WSADATA data;if(WSAStartup(MAKEWORD(2,2),&data)){errors[QThread::currentThreadId()]="Winsock initialization failed";return -1;}ready=true;}}
#endif
    QByteArray name=url.host().toLatin1(),port=QByteArray::number(url.port());addrinfo hints;memset(&hints,0,sizeof(hints));hints.ai_family=AF_INET;hints.ai_socktype=SOCK_STREAM;addrinfo* list=0;
    int lookup=getaddrinfo(name.constData(),port.constData(),&hints,&list);if(lookup){fail(QString("DNS lookup failed (%1)").arg(lookup));return -1;}
    QTime clock;clock.start();QSharedPointer<Channel> connected;
    for(addrinfo* address=list;address;address=address->ai_next){
        Socket fd=::socket(address->ai_family,address->ai_socktype,address->ai_protocol);if(fd==INVALID_FD)continue;
        QSharedPointer<Channel> ch(new Channel(fd));if(!nonblocking(fd))continue;
        int result=::connect(fd,address->ai_addr,int(address->ai_addrlen));
        if(result!=0){if(!wouldBlock(socketError())||!waitReady(ch,true,clock,timeout))continue;int error=0;
#ifdef Q_OS_WIN
            int size=sizeof(error);
#else
            socklen_t size=sizeof(error);
#endif
            if(getsockopt(fd,SOL_SOCKET,SO_ERROR,(char*)&error,&size)||error)continue;
        }
        connected=ch;break;
    }
    freeaddrinfo(list);if(connected.isNull()){fail("Cannot connect to TCP server");return -1;}
    QMutexLocker lock(&registryMutex);int id=nextHandle++;channels.insert(id,connected);errors.remove(QThread::currentThreadId());return id;
}
}
QString gunnyNetworkError(){QMutexLocker lock(&registryMutex);return errors.value(QThread::currentThreadId());}
int gunnyNetwork(int op,const int* a,int count,signed char* bytes,int size,const QString& endpoint){
    if(op==70)return openChannel(endpoint,count>0?qBound(1000,a[0],120000):30000);
    if(count<1)return -2;
    QSharedPointer<Channel> ch=channel(a[0]);if(ch.isNull()){if(op==73)return 0;fail("TCP handle is closed");return -2;}
    if(op==73){ch->cancel();QMutexLocker lock(&registryMutex);channels.remove(a[0]);return 0;}
    if(ch->closed()){fail("TCP connection closed");return -2;}
    if(op==71||op==72){
        if(count<3||a[1]<0||a[2]<0||a[1]>size-a[2]){fail("Invalid TCP buffer range");return -2;}if(a[2]==0)return 0;
        QTime clock;clock.start();int sent=0;
        do{if(!waitReady(ch,op==72,clock,60000))return -2;
            int n=op==71?recv(ch->fd,(char*)bytes+a[1],a[2],0):send(ch->fd,(char*)bytes+a[1]+sent,a[2]-sent,0);
            if(n>0){if(op==71)return n;sent+=n;continue;}if(n==0){if(op==71)return -1;fail("TCP peer closed during write");return -2;}
            if(!wouldBlock(socketError())){fail(QString("TCP I/O failed (%1)").arg(socketError()));return -2;}
        }while(sent<a[2]);return sent;
    }
    if(op==74){
        if(count<3)return -2;int level=SOL_SOCKET,option=0,value=a[2];
        if(a[1]==0){level=IPPROTO_TCP;option=TCP_NODELAY;value=value==0?1:0;}else if(a[1]==2)option=SO_KEEPALIVE;else if(a[1]==3)option=SO_RCVBUF;else if(a[1]==4)option=SO_SNDBUF;else{fail("Unsupported TCP option");return -2;}
        if(setsockopt(ch->fd,level,option,(const char*)&value,sizeof(value))){fail("TCP option failed");return -2;}return 0;
    }
    if(op==75)return 0; // conservative InputStream.available; reads remain blocking
    fail("Unknown TCP operation");return -2;
}
void gunnyNetworkCloseAll(){QHash<int,QSharedPointer<Channel> > old;{QMutexLocker lock(&registryMutex);old=channels;channels.clear();}for(QHash<int,QSharedPointer<Channel> >::iterator i=old.begin();i!=old.end();++i)i.value()->cancel();}

#endif
