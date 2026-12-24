#include "pure_types.h"
#include "../cpu_blit.h"
#include <stdio.h>
namespace Gunny {
Text ascii(const char* s){Text t;while(*s)t+=static_cast<unsigned char>(*s++);return t;}
std::string utf8(const Text& t){std::string out;for(size_t i=0;i<t.size();i++){unsigned c=t[i];if(c>=0xd800&&c<0xdc00&&i+1<t.size()&&t[i+1]>=0xdc00&&t[i+1]<0xe000){c=0x10000+((c-0xd800)<<10)+t[++i]-0xdc00;}if(c<128)out+=char(c);else if(c<2048){out+=char(0xc0|(c>>6));out+=char(0x80|(c&63));}else if(c<65536){out+=char(0xe0|(c>>12));out+=char(0x80|((c>>6)&63));out+=char(0x80|(c&63));}else{out+=char(0xf0|(c>>18));out+=char(0x80|((c>>12)&63));out+=char(0x80|((c>>6)&63));out+=char(0x80|(c&63));}}return out;}
Text utf16(const std::string& s){Text out;for(size_t i=0;i<s.size();){unsigned c=static_cast<unsigned char>(s[i++]),n=0,min=0;if(c<128){}else if(c>=0xc2&&c<0xe0){c&=31;n=1;min=128;}else if(c<0xf0&&c>=0xe0){c&=15;n=2;min=2048;}else if(c>=0xf0&&c<=0xf4){c&=7;n=3;min=65536;}else return Text();if(n>s.size()-i)return Text();for(unsigned j=0;j<n;j++){unsigned b=static_cast<unsigned char>(s[i++]);if((b&0xc0)!=0x80)return Text();c=(c<<6)|(b&63);}if(c<min||c>0x10ffff||(c>=0xd800&&c<=0xdfff))return Text();if(c<65536)out+=static_cast<unsigned short>(c);else{c-=65536;out+=static_cast<unsigned short>(0xd800+(c>>10));out+=static_cast<unsigned short>(0xdc00+(c&1023));}}return out;}
std::string percent(const std::string& s){static const char h[]="0123456789ABCDEF";std::string out;for(size_t i=0;i<s.size();i++){unsigned c=static_cast<unsigned char>(s[i]);if((c>='a'&&c<='z')||(c>='A'&&c<='Z')||(c>='0'&&c<='9')||c=='-'||c=='_'||c=='.'||c=='~')out+=char(c);else{out+='%';out+=h[c>>4];out+=h[c&15];}}return out;}
static int nibble(char c){return c>='0'&&c<='9'?c-'0':c>='A'&&c<='F'?c-'A'+10:c>='a'&&c<='f'?c-'a'+10:-1;}
std::string unpercent(const std::string& s){std::string out;for(size_t i=0;i<s.size();i++){if(s[i]=='%'&&i+2<s.size()&&nibble(s[i+1])>=0&&nibble(s[i+2])>=0){out+=char(nibble(s[i+1])*16+nibble(s[i+2]));i+=2;}else out+=s[i];}return out;}
std::string number(int n){char b[32];sprintf(b,"%d",n);return b;}
std::string hex(const unsigned char* p,int n){const char h[]="0123456789abcdef";std::string out;for(int i=0;i<n;i++){out+=h[p[i]>>4];out+=h[p[i]&15];}return out;}
uint32_t be32(const unsigned char* p){return uint32_t(p[0])<<24|uint32_t(p[1])<<16|uint32_t(p[2])<<8|p[3];}uint64_t be64(const unsigned char* p){return uint64_t(be32(p))<<32|be32(p+4);}void put32(unsigned char* p,uint32_t n){for(int i=3;i>=0;i--){p[i]=static_cast<unsigned char>(n);n>>=8;}}
static uint32_t rol(uint32_t n,unsigned r){return (n<<r)|(n>>(32-r));}
Sha1::Sha1():bytes(0),used(0){h[0]=0x67452301;h[1]=0xefcdab89;h[2]=0x98badcfe;h[3]=0x10325476;h[4]=0xc3d2e1f0;}
void Sha1::block(const unsigned char* p){uint32_t w[80];for(int i=0;i<16;i++)w[i]=be32(p+i*4);for(int i=16;i<80;i++)w[i]=rol(w[i-3]^w[i-8]^w[i-14]^w[i-16],1);uint32_t a=h[0],b=h[1],c=h[2],d=h[3],e=h[4];for(int i=0;i<80;i++){uint32_t f,k;if(i<20){f=(b&c)|(~b&d);k=0x5a827999;}else if(i<40){f=b^c^d;k=0x6ed9eba1;}else if(i<60){f=(b&c)|(b&d)|(c&d);k=0x8f1bbcdc;}else{f=b^c^d;k=0xca62c1d6;}uint32_t t=rol(a,5)+f+e+k+w[i];e=d;d=c;c=rol(b,30);b=a;a=t;}h[0]+=a;h[1]+=b;h[2]+=c;h[3]+=d;h[4]+=e;}
void Sha1::add(const void* p,unsigned n){const unsigned char* s=static_cast<const unsigned char*>(p);bytes+=n;while(n){unsigned take=minimum<unsigned>(n,64-used);memcpy(buffer+used,s,take);used+=take;s+=take;n-=take;if(used==64){block(buffer);used=0;}}}
void Sha1::finish(unsigned char out[20]){uint64_t bits=bytes*8;unsigned char tail[72]={128};unsigned n=used<56?56-used:120-used;add(tail,n);for(int i=7;i>=0;i--){tail[i]=static_cast<unsigned char>(bits);bits>>=8;}add(tail,8);for(int i=0;i<5;i++)put32(out+i*4,h[i]);}
Bitmap Bitmap::copy(int x,int y,int w,int h,int tr)const{
    Bitmap out(tr>=4?h:w,tr>=4?w:h);if(out.empty())return out;
    if(!empty()&&x>=0&&y>=0&&w<=width-x&&h<=height-y&&(tr==0||tr==1)){
        for(int yy=0;yy<h;yy++)memcpy(out.row(tr==1?h-1-yy:yy),row(y+yy)+x,w*4);
        return out;
    }
    out.fill(0);for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++){int dx=xx,dy=yy;switch(tr){case 1:dy=h-1-yy;break;case 2:dx=w-1-xx;break;case 3:dx=w-1-xx;dy=h-1-yy;break;case 4:dx=yy;dy=xx;break;case 5:dx=h-1-yy;dy=xx;break;case 6:dx=yy;dy=w-1-xx;break;case 7:dx=h-1-yy;dy=w-1-xx;break;}if(!empty()&&x+xx>=0&&x+xx<width&&y+yy>=0&&y+yy<height)out.row(dy)[dx]=row(y+yy)[x+xx];}return out;}
uint32_t premultiply(uint32_t p){unsigned a=p>>24;if(a==255)return p;if(!a)return 0;return (p&0xff000000u)|(CpuBlit::multiply(p,a)&0xffffff);}
uint32_t unpremultiply(uint32_t p){unsigned a=p>>24;if(a==255)return p;if(!a)return 0;uint32_t out=a<<24;for(int k=0;k<3;k++){unsigned v=(p>>(k*8))&255;out|=minimum<unsigned>(255,(v*(0xff0000u/a))>>16)<<(k*8);}return out;}
uint32_t sourceOver(uint32_t s,uint32_t d){unsigned a=s>>24;if(a==255)return s;return unpremultiply(premultiply(s)+CpuBlit::multiply(premultiply(d),255-a));}
void blitRegion(Bitmap& d,const Bitmap& s,const Rect& source,const Rect& clip,int x,int y,bool opaque){
    if(d.empty()||s.empty())return;
    Rect r=Rect(x,y,source.w,source.h).intersect(clip).intersect(Rect(0,0,d.width,d.height));
    for(int yy=r.y;yy<r.y+r.h;yy++){
        uint32_t* dest=d.row(yy)+r.x;
        const uint32_t* src=s.row(source.y+yy-y)+source.x+r.x-x;
        int xx=0;
        for(;xx+4<=r.w;xx+=4){
            if(((src[xx]&src[xx+1]&src[xx+2]&src[xx+3])>>24)==255){memcpy(dest+xx,src+xx,16);continue;}
            for(int k=xx;k<xx+4;k++){
                uint32_t pixel=src[k];if(!(pixel>>24)&&(opaque||(dest[k]>>24)==255))continue;
                dest[k]=opaque?CpuBlit::over(premultiply(pixel),dest[k]):sourceOver(pixel,dest[k]);
            }
        }
        for(;xx<r.w;xx++){
            uint32_t pixel=src[xx];if(!(pixel>>24)&&(opaque||(dest[xx]>>24)==255))continue;
            dest[xx]=opaque?CpuBlit::over(premultiply(pixel),dest[xx]):sourceOver(pixel,dest[xx]);
        }
    }
}
void blit(Bitmap& d,const Bitmap& s,const Rect& clip,int x,int y,bool opaque){
    blitRegion(d,s,Rect(0,0,s.width,s.height),clip,x,y,opaque);
}
void fillRect(Bitmap& dst,Rect area,const Rect& clip,uint32_t color){if(dst.empty())return;Rect r=area.intersect(clip).intersect(Rect(0,0,dst.width,dst.height));for(int y=r.y;y<r.y+r.h;y++)std::fill(dst.row(y)+r.x,dst.row(y)+r.x+r.w,color);}
void line(Bitmap& dst,int x,int y,int x1,int y1,const Rect& clip,uint32_t color,bool dotted){int dx=abs(x1-x),dy=abs(y1-y),sx=x<x1?1:-1,sy=y<y1?1:-1,error=dx-dy,step=0;for(;;){if(!dotted||!(step++&1))fillRect(dst,Rect(x,y,1,1),clip,color);if(x==x1&&y==y1)break;int e=error*2;if(e>-dy){error-=dy;x+=sx;}if(e<dx){error+=dx;y+=sy;}}}
}
