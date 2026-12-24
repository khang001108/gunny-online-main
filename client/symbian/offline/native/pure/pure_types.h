#ifndef GUNNY_PURE_TYPES_H
#define GUNNY_PURE_TYPES_H
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <string>
#include <vector>
#include <map>
#include <set>
#include <algorithm>
namespace Gunny {
typedef std::basic_string<unsigned short> Text;
typedef std::vector<unsigned char> Bytes;
template<class T> T minimum(T a,T b){return a<b?a:b;}
template<class T> T maximum(T a,T b){return a>b?a:b;}
template<class T> T clamp(T a,T b,T c){return a<b?b:a>c?c:a;}
struct Rect {
    int x,y,w,h;Rect(int X=0,int Y=0,int W=0,int H=0):x(X),y(Y),w(W),h(H){}
    bool empty()const{return w<=0||h<=0;}
    Rect intersect(const Rect& b)const{int64_t l=maximum<int64_t>(x,b.x),t=maximum<int64_t>(y,b.y),r=minimum<int64_t>(int64_t(x)+w,int64_t(b.x)+b.w),d=minimum<int64_t>(int64_t(y)+h,int64_t(b.y)+b.h);return Rect(int(l),int(t),int(maximum<int64_t>(0,r-l)),int(maximum<int64_t>(0,d-t)));}
    bool operator==(const Rect& b)const{return x==b.x&&y==b.y&&w==b.w&&h==b.h;}
    bool operator!=(const Rect& b)const{return !(*this==b);}
};
std::string utf8(const Text& value);Text utf16(const std::string& value);Text ascii(const char* value);
std::string percent(const std::string& value);std::string unpercent(const std::string& value);
std::string number(int value);std::string hex(const unsigned char* p,int n);
uint32_t be32(const unsigned char* p);uint64_t be64(const unsigned char* p);void put32(unsigned char* p,uint32_t n);
struct Sha1 {uint32_t h[5];uint64_t bytes;unsigned used;unsigned char buffer[64];Sha1();void add(const void* p,unsigned n);void finish(unsigned char out[20]);void block(const unsigned char* p);};
class Bitmap {
    struct Pixels {int refs;uint32_t* data;bool owned;Pixels(uint32_t* p,bool own):refs(1),data(p),owned(own){}};Pixels* pixels_;
    void drop(){if(pixels_&&!--pixels_->refs){if(pixels_->owned)free(pixels_->data);delete pixels_;}pixels_=0;}
public:
    int width,height,stride;
    Bitmap():pixels_(0),width(0),height(0),stride(0){}
    Bitmap(int w,int h):pixels_(0),width(0),height(0),stride(0){allocate(w,h);}
    Bitmap(const Bitmap& b):pixels_(b.pixels_),width(b.width),height(b.height),stride(b.stride){if(pixels_)++pixels_->refs;}
    ~Bitmap(){drop();}
    Bitmap& operator=(const Bitmap& b){if(this!=&b){drop();pixels_=b.pixels_;width=b.width;height=b.height;stride=b.stride;if(pixels_)++pixels_->refs;}return *this;}
    bool allocate(int w,int h){drop();width=height=stride=0;if(w<1||h<1||int64_t(w)*h>32*1024*1024)return false;uint32_t* p=static_cast<uint32_t*>(malloc(size_t(w)*h*4));if(!p)return false;pixels_=new Pixels(p,true);width=stride=w;height=h;return true;}
    void attach(uint32_t* p,int w,int h,int pitch,bool own){drop();pixels_=new Pixels(p,own);width=w;height=h;stride=pitch;}
    bool empty()const{return !pixels_||!pixels_->data;}int size()const{return empty()?0:stride*height*4;}
    uint32_t* row(int y){return pixels_->data+y*stride;}const uint32_t* row(int y)const{return pixels_->data+y*stride;}
    uint32_t* data(){return empty()?0:pixels_->data;}const uint32_t* data()const{return empty()?0:pixels_->data;}
    void fill(uint32_t color){if(!empty())for(int y=0;y<height;y++)std::fill(row(y),row(y)+width,color);}
    Bitmap copy(int x,int y,int w,int h,int transform=0)const;
};
uint32_t premultiply(uint32_t p);uint32_t unpremultiply(uint32_t p);uint32_t sourceOver(uint32_t src,uint32_t dst);
void blitRegion(Bitmap& dst,const Bitmap& src,const Rect& source,const Rect& clip,int x,int y,bool opaqueDestination=false);
void blit(Bitmap& dst,const Bitmap& src,const Rect& clip,int x,int y,bool opaqueDestination=false);
void fillRect(Bitmap& dst,Rect area,const Rect& clip,uint32_t color);
void line(Bitmap& dst,int x0,int y0,int x1,int y1,const Rect& clip,uint32_t color,bool dotted=false);
bool pngInfo(const unsigned char* bytes,int size,int& w,int& h);Bitmap pngDecode(const unsigned char* bytes,int size);Bytes pngEncode(const Bitmap& image);
}
#endif
