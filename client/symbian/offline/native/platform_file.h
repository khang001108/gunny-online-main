#ifndef GUNNY_PLATFORM_FILE_H
#define GUNNY_PLATFORM_FILE_H
// Transitional QIODevice adapter for the existing PNG decoder. All phone disk
// reads/writes/seeks/flushes/renames underneath this adapter use RFs/RFile.
#include <QtCore/QtGlobal>
#ifdef Q_OS_SYMBIAN
#include <QtCore/QIODevice>
#include <QtCore/QString>
#include <e32std.h>
#include "symbian_file.h"
class PlatformFile:public QIODevice {
    NativeFile file_;QString name_;
protected:
    qint64 readData(char* p,qint64 n){return file_.read(p,int(qMin<qint64>(n,0x7fffffff)));}
    qint64 writeData(const char* p,qint64 n){return file_.write(p,int(qMin<qint64>(n,0x7fffffff)));}
    bool openNative(OpenMode mode,int nativeMode){if(!file_.open(name_.utf16(),name_.length(),nativeMode))return false;QIODevice::open(mode);return true;}
public:
    explicit PlatformFile(const QString& name=QString()):name_(name){}
    ~PlatformFile(){close();}
    void setFileName(const QString& name){close();name_=name;}QString fileName()const{return name_;}
    bool open(OpenMode mode){int m=(mode&WriteOnly)?((mode&Truncate)||!(mode&(Append|ReadOnly))?2:1):0;bool ok=openNative(mode,m);if(!ok&&m==1&&!exists(name_))ok=openNative(mode,3);if(ok&&(mode&Append))ok=seek(size());return ok;}
    void close(){file_.close();QIODevice::close();}
    bool seek(qint64 at){return at>=0&&at<=0x7fffffff&&file_.seek(int(at))&&QIODevice::seek(at);}
    qint64 size()const{return file_.isOpen()?file_.size():NativeFile::fileSize(name_.utf16(),name_.size());}bool isSequential()const{return false;}
    bool resize(qint64 n){return n>=0&&n<=0x7fffffff&&file_.resize(int(n));}bool flush(){return file_.flush();}
    QString errorString()const{return QString("RFs/RFile error %1").arg(file_.error());}
    static bool exists(const QString& n){return NativeFile::exists(n.utf16(),n.size());}
    static bool remove(const QString& n){return NativeFile::remove(n.utf16(),n.size());}
    static bool rename(const QString& a,const QString& b){return NativeFile::rename(a.utf16(),a.size(),b.utf16(),b.size());}
};
class PlatformTempFile:public PlatformFile {
    QString pattern_;
public:
    ~PlatformTempFile(){QString n=fileName();close();if(!n.isEmpty())remove(n);}
    void setFileTemplate(const QString& n){pattern_=n;}
    bool open(){static unsigned sequence=0;for(int i=0;i<64;i++){QString n=pattern_;const unsigned token=(User::FastCounter()+(++sequence)*2654435761u)&0xffffff;n.replace("XXXXXX",QString::number(token,16).rightJustified(6,'0'));setFileName(n);if(openNative(ReadWrite,3))return true;}return false;}
};
#else
#include <QtCore/QFile>
#include <QtCore/QTemporaryFile>
typedef QFile PlatformFile;typedef QTemporaryFile PlatformTempFile;
#endif
#endif
