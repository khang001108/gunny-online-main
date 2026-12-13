#include "cpu_blit.h"
#include <QtGui/QImage>
#include <QtGui/QPainter>
#include <stdio.h>
#include <stdlib.h>
static unsigned state=17;
static unsigned randomValue(){state=state*1664525u+1013904223u;return state;}
int main(){
    const int width=71,height=57;unsigned long checked=0;
    for(int round=0;round<1500;round++){
        QImage source(63,49,QImage::Format_ARGB32),ref(width,height,QImage::Format_RGB32);
        for(int y=0;y<source.height();y++)for(int x=0;x<source.width();x++){
            unsigned p=randomValue();if(round%3==0)p|=0xff000000u;else if(round%3==1)p&=0xffffffu;source.setPixel(x,y,p);
        }
        source=source.convertToFormat(QImage::Format_ARGB32_Premultiplied);
        for(int y=0;y<height;y++)for(int x=0;x<width;x++)ref.setPixel(x,y,randomValue()|0xff000000u);
        QImage result=ref.copy(),before=ref.copy();
        int sx=int(randomValue()%81)-15,sy=int(randomValue()%63)-12,w=int(randomValue()%80),h=int(randomValue()%70);
        int dx=int(randomValue()%91)-22,dy=int(randomValue()%79)-19;
        QRect clip(int(randomValue()%31)-6,int(randomValue()%27)-7,int(randomValue()%80),int(randomValue()%70));
        QPainter painter(&ref);painter.setClipRect(clip);painter.drawImage(QPoint(dx,dy),source,QRect(sx,sy,w,h));painter.end();
        CpuBlit::draw(reinterpret_cast<uint32_t*>(result.bits()),width,height,result.bytesPerLine()/4,reinterpret_cast<const uint32_t*>(source.constBits()),source.width(),source.height(),source.bytesPerLine()/4,sx,sy,w,h,dx,dy,clip.x(),clip.y(),clip.x()+clip.width(),clip.y()+clip.height());
        for(int y=0;y<height;y++)for(int x=0;x<width;x++,checked++)if(result.pixel(x,y)!=ref.pixel(x,y)){
            fprintf(stderr,"CPU raster mismatch round=%d x=%d y=%d actual=%08x reference=%08x source=%d,%d,%d,%d destination=%d,%d\n",round,x,y,result.pixel(x,y),ref.pixel(x,y),sx,sy,w,h,dx,dy);fprintf(stderr,"src=%08x dst=%08x\n",source.pixel(sx+x-dx,sy+y-dy),before.pixel(x,y));return 1;
        }
    }
    // Invalid/overflowed geometry must not touch the destination.
    uint32_t pixel=0xff010203u,src=0xffffffffu;
    CpuBlit::draw(&pixel,1,1,1,&src,1,1,1,0,0,1,1,(-2147483647-1),0,0,0,1,1);
    if(pixel!=0xff010203u)return 2;
    printf("PASS CpuBlitCheck: %lu reference pixels, transparent/opaque/mixed sprites and clipping\n",checked);
}
