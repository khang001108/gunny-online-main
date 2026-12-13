#ifndef GUNNY_INDEXED_ASSET_STORE_H
#define GUNNY_INDEXED_ASSET_STORE_H
#include <QtCore/QIODevice>
#include "platform_file.h"
#include <QtCore/QHash>
#include <QtCore/QString>

/** A bounded seekable view. PNG/DAT readers cannot read the next PAK entry. */
class AssetStream:public QIODevice {
public:
    AssetStream(const QString& file,const QString& name,qint64 base,qint64 length);
    bool valid()const{return file_.isOpen()&&isOpen();}
    QString name()const{return name_;}
    bool isSequential()const{return false;}
    qint64 size()const{return length_;}
    bool seek(qint64 position);
    bool atEnd()const{return pos()>=length_;}
protected:
    qint64 readData(char* data,qint64 maxlen);
    qint64 writeData(const char*,qint64){return -1;}
private:
    PlatformFile file_;QString name_;qint64 base_,length_,cursor_;
};
struct PakEntry {qint64 offset,length;QByteArray sha1;};
class AssetStore {
public:
    AssetStore():packed_(false){}
    bool open(const QString& path,QString* error=0);
    AssetStream* stream(const QString& name,qint64 offset=0)const;
    QString audioFile(const QString& name,const QString& cache,QString* error=0)const;
    QString location()const{return root_;}bool packed()const{return packed_;}int count()const{return entries_.size();}
private:
    QString root_;bool packed_;QHash<QString,PakEntry> entries_;
    static bool validName(const QString& name);
};
#endif
