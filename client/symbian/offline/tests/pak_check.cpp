#include "asset_store.h"
#include <QtCore/QCoreApplication>
#include <QtCore/QCryptographicHash>
#include <QtCore/QDir>
#include <QtCore/QTextStream>
#include <QtCore/QDebug>
#include <cstdlib>
static int checks=0;
static void check(bool ok,const char* message){if(!ok){qFatal("Indexed PAK check failed: %s",message);}++checks;}
static QByteArray readAll(AssetStore& store,const QString& name){AssetStream* s=store.stream(name);check(s!=0,"entry exists");QByteArray result=s->readAll();delete s;return result;}
int main(int argc,char** argv){
    QCoreApplication app(argc,argv);check(argc==4,"arguments");QString root=QString::fromLocal8Bit(argv[1]);AssetStore store;QString error;
    check(store.open(root+"/fixture.pak",&error),"valid fixture opens");
    QByteArray original;for(int i=0;i<2048;i++)original.append(char(i&255));
    check(readAll(store,"alpha.dat")==original,"exact stored bytes");
    AssetStream* a=store.stream("alpha.dat");AssetStream* b=store.stream("zeta.dat");
    check(a->read(1)==original.left(1)&&a->pos()==1,"buffered position");check(b->read(7)==QByteArray("second-"),"independent entry position");
    check(a->seek(2045)&&a->read(100)==original.right(3)&&a->atEnd(),"no cross-entry read");check(a->read(100).isEmpty(),"EOF stays bounded");
    check(!a->seek(-1)&&!a->seek(2049),"out of range seek rejected");check(a->seek(17)&&a->read(13)==original.mid(17,13),"backwards seek clears buffer");delete a;delete b;
    a=store.stream("alpha.dat",2037);check(a&&a->size()==11&&a->pos()==0&&a->readAll()==original.right(11),"bounded substream for packed PNG");delete a;
    check(!store.stream("alpha.dat",2049)&&!store.stream("../alpha.dat")&&!store.stream("C:/alpha.dat"),"invalid slice/path rejected");
    check(readAll(store,QString::fromUtf8("việt.dat"))==QByteArray("unicode"),"UTF8 indexed name");
    QStringList invalid=QDir(root).entryList(QStringList()<<"bad-*.pak",QDir::Files);check(invalid.size()>=6,"negative fixtures present");
    for(int i=0;i<invalid.size();i++){AssetStore broken;check(!broken.open(root+'/'+invalid[i],&error),"malformed index rejected");check(!broken.stream("alpha.dat"),"failed store cannot expose data");}
    QString cache=root+"/audio-cache";
    for(int i=0;i<3;i++){QString name=QString("music-%1.mp3").arg(i);QString file=store.audioFile(name,cache,&error);check(!file.isEmpty(),"audio materialized lazily");QFile f(file);check(f.open(QIODevice::ReadOnly)&&f.readAll()==readAll(store,name),"audio bytes unchanged");}
    check(QDir(cache).entryList(QStringList()<<"*.mp3",QDir::Files).size()<=2,"audio cache bounded");
    QString audio=store.audioFile("music-2.mp3",cache,&error);QFile corrupt(audio);check(corrupt.open(QIODevice::WriteOnly|QIODevice::Truncate),"cache corruption fixture");corrupt.write(QByteArray(1002,'?'));corrupt.close();
    audio=store.audioFile("music-2.mp3",cache,&error);QFile repaired(audio);check(repaired.open(QIODevice::ReadOnly)&&repaired.readAll()==readAll(store,"music-2.mp3"),"corrupt cache repaired");
    AssetStore full;check(full.open(QString::fromLocal8Bit(argv[2]),&error)&&full.count()==3330,"full installed PAK opens");
    QFile expected(QString::fromLocal8Bit(argv[3]));check(expected.open(QIODevice::ReadOnly),"full hash list");QTextStream lines(&expected);int count=0;
    while(!lines.atEnd()){QStringList row=lines.readLine().split('\t');check(row.size()==3,"hash row");AssetStream* s=full.stream(row[0]);check(s&&s->size()==row[1].toLongLong(),"indexed length");QCryptographicHash hash(QCryptographicHash::Sha1);while(!s->atEnd()){QByteArray data=s->read(65536);check(!data.isEmpty(),"bounded stream progress");hash.addData(data);}delete s;check(hash.result().toHex()==row[2].toLatin1(),"full entry hash");++count;}
    check(count==3330,"all original entries covered");qDebug()<<"NATIVE_INDEXED_PAK_CHECK"<<checks<<"passed; 3330 assets verified";return 0;
}
