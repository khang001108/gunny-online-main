#include "asset_store.h"
#include <QtCore/QDir>
#include <QtCore/QFileInfo>
#include <QtCore/QDataStream>
#include <QtCore/QBuffer>
#include <QtCore/QCryptographicHash>

AssetStream::AssetStream(const QString& file,const QString& name,qint64 base,qint64 length):file_(file),name_(name),base_(base),length_(length),cursor_(0){
    if(base<0||length<0||!file_.open(QIODevice::ReadOnly)||base>file_.size()||length>file_.size()-base||!file_.seek(base))return;
    QIODevice::open(QIODevice::ReadOnly);
}
bool AssetStream::seek(qint64 position){
    if(position<0||position>length_||!file_.seek(base_+position)||!QIODevice::seek(position))return false;
    cursor_=position;return true;
}
qint64 AssetStream::readData(char* data,qint64 maxlen){
    qint64 remaining=length_-cursor_;if(remaining<=0)return 0;
    qint64 n=file_.read(data,qMin(maxlen,remaining));if(n>0)cursor_+=n;return n;
}
bool AssetStore::validName(const QString& name){
    if(name.isEmpty()||name.startsWith('/')||name.contains('\\')||name.contains(':')||name.contains(QChar(0)))return false;
    QStringList parts=name.split('/');for(int i=0;i<parts.size();i++)if(parts[i].isEmpty()||parts[i]=="."||parts[i]=="..")return false;return true;
}
bool AssetStore::open(const QString& path,QString* error){
    entries_.clear();root_.clear();packed_=false;
    if(QFileInfo(path).isDir()){root_=QDir(path).absolutePath();return true;}
    PlatformFile f(path);if(!f.open(QIODevice::ReadOnly)){if(error)*error="Cannot open Indexed PAK: "+path;return false;}
    QByteArray header=f.read(64);if(header.size()!=64){if(error)*error="Truncated PAK header";return false;}
    QDataStream h(header);quint32 version,count;quint64 offset,size;char magic[8],hash[20],reserved[12];
    h.readRawData(magic,8);h>>version>>count>>offset>>size;h.readRawData(hash,20);h.readRawData(reserved,12);
    bool invalid=QByteArray(magic,8)!=QByteArray("GNPAK1\0\0",8)||version!=1||count<1||count>10000||offset<64||size>2*1024*1024||offset>quint64(f.size())||size!=quint64(f.size())-offset||f.size()>0x7fffffff||QByteArray(reserved,12)!=QByteArray(12,'\0');
    if(invalid||!f.seek(qint64(offset))){if(error)*error="Invalid PAK header/range";return false;}
    QByteArray index=f.read(qint64(size));if(quint64(index.size())!=size||QCryptographicHash::hash(index,QCryptographicHash::Sha1)!=QByteArray(hash,20)){if(error)*error="PAK index checksum mismatch";return false;}
    QBuffer buffer(&index);buffer.open(QIODevice::ReadOnly);QDataStream in(&buffer);quint64 previousEnd=64;QByteArray previous;
    for(quint32 i=0;i<count;i++){
        quint16 length,flags;quint64 start,bytes;char sha[20];in>>length>>flags>>start>>bytes;in.readRawData(sha,20);
        if(in.status()!=QDataStream::Ok||length<1||length>1024||length>buffer.bytesAvailable()){if(error)*error="Truncated PAK entry";return false;}
        QByteArray encoded=buffer.read(length);QString name=QString::fromUtf8(encoded.constData(),encoded.size());
        if(flags||!validName(name)||name.toUtf8()!=encoded||encoded<=previous||start<previousEnd||start>offset||bytes>offset-start){if(error)*error="Invalid PAK name/range";return false;}
        PakEntry e;e.offset=qint64(start);e.length=qint64(bytes);e.sha1=QByteArray(sha,20);entries_.insert(name,e);previous=encoded;previousEnd=start+bytes;
    }
    if(!buffer.atEnd()){if(error)*error="Trailing PAK index bytes";entries_.clear();return false;}
    root_=QFileInfo(path).absoluteFilePath();packed_=true;return true;
}
AssetStream* AssetStore::stream(const QString& requested,qint64 offset)const{
    QString name=requested;while(name.startsWith('/'))name.remove(0,1);
    if(root_.isEmpty()||!validName(name)||offset<0)return 0;
    qint64 base=0,length;QString file;
    if(packed_){if(!entries_.contains(name))return 0;const PakEntry& e=entries_[name];base=e.offset;length=e.length;file=root_;}
    else{file=root_+'/'+name;QFileInfo info(file);if(!info.isFile())return 0;length=info.size();}
    if(offset>length)return 0;
    AssetStream* result=new AssetStream(file,name,base+offset,length-offset);if(!result->valid()){delete result;return 0;}return result;
}
QString AssetStore::audioFile(const QString& name,const QString& cache,QString* error)const{
    if(!validName(name))return QString();if(!packed_)return root_+'/'+name;
    if(!entries_.contains(name)||!name.endsWith(".mp3")){if(error)*error="Missing PAK audio: "+name;return QString();}
    const PakEntry& entry=entries_[name];if(entry.length>2*1024*1024||!QDir().mkpath(cache)){if(error)*error="Audio cache unavailable";return QString();}
    QString target=cache+'/'+QString::fromLatin1(entry.sha1.toHex())+".mp3";
    if(QFileInfo(target).size()==entry.length){PlatformFile cached(target);QCryptographicHash digest(QCryptographicHash::Sha1);bool ok=true;if(cached.open(QIODevice::ReadOnly)){while(!cached.atEnd()){QByteArray bytes=cached.read(65536);if(bytes.isEmpty()){ok=false;break;}digest.addData(bytes);}if(ok&&digest.result()==entry.sha1)return target;}}
    AssetStream* source=stream(name);if(!source)return QString();PlatformFile output(target+".tmp");
    if(!output.open(QIODevice::WriteOnly|QIODevice::Truncate)){delete source;return QString();}
    QCryptographicHash hash(QCryptographicHash::Sha1);bool ok=true;
    while(!source->atEnd()){QByteArray chunk=source->read(65536);if(chunk.isEmpty()||output.write(chunk)!=chunk.size()){ok=false;break;}hash.addData(chunk);}
    delete source;ok=ok&&output.flush()&&output.size()==entry.length&&hash.result()==entry.sha1;output.close();
    if(!ok){PlatformFile::remove(output.fileName());if(error)*error="PAK audio checksum/write failure";return QString();}
    PlatformFile::remove(target);if(!PlatformFile::rename(output.fileName(),target))return QString();
    QStringList old=QDir(cache).entryList(QStringList()<<"*.mp3",QDir::Files,QDir::Time);int remaining=old.size();
    for(int i=old.size()-1;i>=0&&remaining>2;i--)if(cache+'/'+old[i]!=target&&PlatformFile::remove(cache+'/'+old[i]))--remaining;
    return target;
}
