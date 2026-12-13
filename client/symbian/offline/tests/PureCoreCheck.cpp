// The production codec/math contains no Qt. This harness uses the old decoder
// and painter only as an independent pixel reference on the build PC.
#include "pure/pure_types.h"
#include <QtGui/QImage>
#include <QtGui/QPainter>
#include <QtCore/QDir>
#include <QtCore/QFile>
#include <stdio.h>
using namespace Gunny;
int main(int argc,char** argv){
    Sha1 hash;hash.add("abc",3);unsigned char digest[20];hash.finish(digest);if(hex(digest,20)!="a9993e364706816aba3e25717850c26c9cd0d89d")return 1;
    Sha1 million;char data[1000];memset(data,'a',1000);for(int i=0;i<1000;i++)million.add(data,1000);million.finish(digest);if(hex(digest,20)!="34aa973cd4c4daa4f61eeb2bdbad27316534016f")return 2;
    const char* utf="Nguồn đồ \xe1\xbb\x93 Việt \xf0\x9f\x8e\xae";if(utf8(utf16(utf))!=utf)return 3;
    unsigned state=7;for(int i=0;i<30000;i++){state=state*1664525u+1013904223u;uint32_t s=state;state=state*1664525u+1013904223u;uint32_t d=state;QImage src(1,1,QImage::Format_ARGB32),dst(1,1,QImage::Format_ARGB32);src.setPixel(0,0,s);dst.setPixel(0,0,d);QPainter p(&dst);p.drawImage(0,0,src);p.end();uint32_t actual=sourceOver(s,d);if(dst.pixel(0,0)!=actual){fprintf(stderr,"Alpha mismatch i=%d src=%08x dst=%08x ref=%08x actual=%08x\n",i,s,d,dst.pixel(0,0),actual);return 4;}}
    unsigned files=0;uint64_t pixels=0;
    if(argc>1){QDir root(QString::fromLocal8Bit(argv[1]));QStringList names=root.entryList(QStringList()<<"*.png",QDir::Files);for(int f=0;f<names.size();f++){QString file=root.absoluteFilePath(names[f]);QFile input(file);if(!input.open(QIODevice::ReadOnly))return 5;QByteArray bytes=input.readAll();Bitmap actual=pngDecode(reinterpret_cast<const unsigned char*>(bytes.constData()),bytes.size());QImage expected=QImage::fromData(bytes,"PNG").convertToFormat(QImage::Format_ARGB32);if(actual.empty()||actual.width!=expected.width()||actual.height!=expected.height())return 6;for(int y=0;y<actual.height;y++)for(int x=0;x<actual.width;x++,pixels++)if(actual.row(y)[x]!=expected.pixel(x,y)){fprintf(stderr,"PNG mismatch %s x=%d y=%d ref=%08x actual=%08x\n",names[f].toLocal8Bit().constData(),x,y,expected.pixel(x,y),actual.row(y)[x]);return 7;}if(f%100==0)printf("PNG %d/%d\n",f,names.size());++files;}}
    Bitmap sample(31,27);for(int y=0;y<27;y++)for(int x=0;x<31;x++)sample.row(y)[x]=0xff000000u|(x*12345+y*4731);Bytes png=pngEncode(sample);Bitmap decoded=pngDecode(&png[0],png.size());if(decoded.empty()||memcmp(sample.data(),decoded.data(),sample.size()))return 8;
    printf("PASS PureCoreCheck: SHA1, UTF8, 30000 legacy alpha cases, %u PNG files, %llu original RGBA pixels, PNG roundtrip\n",files,(unsigned long long)pixels);
}
