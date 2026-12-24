#ifndef GUNNY_CPU_BLIT_H
#define GUNNY_CPU_BLIT_H
#include <stdint.h>
#include <string.h>
// Integer source-over for premultiplied ARGB sprites onto an opaque RGB32
// framebuffer. Same /255 rounding as the reference rasterizer; no resampling.
namespace CpuBlit {
inline uint32_t multiply(uint32_t p,unsigned a){
    uint32_t rb=(p&0x00ff00ffu)*a;
    uint32_t ag=((p>>8)&0x00ff00ffu)*a;
    rb=((rb+((rb>>8)&0x00ff00ffu)+0x00800080u)>>8)&0x00ff00ffu;
    ag=((ag+((ag>>8)&0x00ff00ffu)+0x00800080u)>>8)&0x00ff00ffu;
    return rb|(ag<<8);
}
inline uint32_t over(uint32_t source,uint32_t destination){unsigned alpha=source>>24;return alpha==255?source:alpha==0?destination:source+multiply(destination,255-alpha);}
inline int64_t maximum(int64_t a,int64_t b){return a>b?a:b;}
inline int64_t minimum(int64_t a,int64_t b){return a<b?a:b;}
inline void draw(uint32_t* dst,int dw,int dh,int dstStride,const uint32_t* src,int sw,int sh,int srcStride,int sx,int sy,int w,int h,int dx,int dy,int clipLeft,int clipTop,int clipRight,int clipBottom,bool fullyOpaque=false){
    if(!dst||!src||dw<1||dh<1||sw<1||sh<1||dstStride<dw||srcStride<sw||w<1||h<1)return;
    const int64_t left=maximum(maximum(0,-int64_t(sx)),maximum(-int64_t(dx),int64_t(clipLeft)-dx));
    const int64_t top=maximum(maximum(0,-int64_t(sy)),maximum(-int64_t(dy),int64_t(clipTop)-dy));
    const int64_t right=minimum(minimum(w,int64_t(sw)-sx),minimum(int64_t(dw)-dx,int64_t(clipRight)-dx));
    const int64_t bottom=minimum(minimum(h,int64_t(sh)-sy),minimum(int64_t(dh)-dy,int64_t(clipBottom)-dy));
    if(left>=right||top>=bottom)return;
    const int count=int(right-left),rows=int(bottom-top);
    dst+=(dy+int(top))*dstStride+dx+int(left);src+=(sy+int(top))*srcStride+sx+int(left);
    if(fullyOpaque){
        for(int y=0;y<rows;y++,dst+=dstStride,src+=srcStride)
            memcpy(dst,src,count*sizeof(uint32_t));
        return;
    }
    for(int y=0;y<rows;y++,dst+=dstStride,src+=srcStride){int x=0;
        for(;x+4<=count;x+=4){const uint32_t a=src[x],b=src[x+1],c=src[x+2],d=src[x+3];
            if(((a&b&c&d)>>24)==255){memcpy(dst+x,src+x,16);continue;}
            if(((a|b|c|d)>>24)==0)continue;
            dst[x]=over(a,dst[x]);dst[x+1]=over(b,dst[x+1]);dst[x+2]=over(c,dst[x+2]);dst[x+3]=over(d,dst[x+3]);
        }
        for(;x<count;x++)dst[x]=over(src[x],dst[x]);
    }
}
}
#endif
