#ifndef GUNNY_BATTLE_CORE_H
#define GUNNY_BATTLE_CORE_H
#include "native_core.h"
#include "battle_tables.h"
#include <algorithm>
#include <cstdlib>

namespace gunny {
inline int clamp(int n,int lo,int hi) {return std::max(lo,std::min(hi,n));}
inline bool validWeapon(int w) {return w>=0 && w<20 && w!=6;}
inline bool thrown(int w) {return w==1||w==2||w==3||w==4||w==5||w==7||w==8||w==10||w==13||w==14||w==15||w==16||w==18||w==19;}
inline int minAngle(int w) {return w==5?0:w==4?15:w==2?20:w==7?10:w==1?15:w==3?10:w==9?15:20;}
inline int maxAngle(int w) {return w==3||w==5||w==8||w==9?90:w==4?70:w==2?75:w==7?80:w==1?60:65;}
inline int sine(int a) {a%=360;if(a<0)a+=360;return a<=90?SIN[a]:a<=180?SIN[180-a]:a<=270?-SIN[a-180]:-SIN[360-a];}
inline int cosine(int a) {return sine(90+a);}
inline int gravity(int w) {return w==4?14:w==2?10:w==7?12:11;}
inline int radius(int w,bool pow) {int r=w==0?15:w==1||w==2?10:w==4?17:w==7?14:12;return pow?std::max(20,r+5):r;}
inline int speed(int power,int g) {int v=PC_SPEED[clamp(power,0,100)];return g==10?v*976/1024:g==12?v*1070/1024:g==14?v*1155/1024:v;}
struct Actor {
    int x,y,face,slope,weapon,angle,power,angel;
    bool flightAim;
    Actor():x(100),y(200),face(1),slope(0),weapon(0),angle(45),power(60),angel(0),flightAim(false) {}
};
struct Ball {
    int x,y,vx,vy,age,weapon,radius,angel;
    bool powered,freeze,fly;
    Ball():x(0),y(0),vx(0),vy(0),age(0),weapon(0),radius(15),angel(0),powered(false),freeze(false),fly(false) {}
};
inline int craterRadius(const Ball& b) {return std::max(1,b.radius*9/10);}
inline Ball launch(const Actor& u,int angle,int power,bool powered=false,bool freeze=false,bool fly=false,int angel=0,int ray=0) {
    const int lo=u.flightAim||u.angel?0:minAngle(u.weapon),hi=u.flightAim||u.angel?90:maxAngle(u.weapon);
    angle=clamp(angle,lo,hi)+u.slope*u.face+ray;
    int cs=cosine(angle)*u.face,sn=sine(angle);
    Ball b;b.weapon=u.weapon;b.powered=powered;b.freeze=freeze;b.fly=fly;b.angel=angel;
    int base=u.y-(u.angel?14:thrown(u.weapon)?(u.weapon==3?11:6):14);
    b.x=u.x*256+cs*4;b.y=base*256-sn*4;
    if(angel||freeze||thrown(u.weapon)) {b.x=u.x*256;b.y=base*256;}
    int velocity=speed(power,gravity(b.weapon));b.vx=cs*velocity/1024;b.vy=-sn*velocity/1024;
    b.radius=angel?32:radius(u.weapon,powered);return b;
}
inline void advance(Ball& b,int wind) {
    ++b.age;int rate=gravity(b.weapon)*wind*35;
    b.vx+=b.age*rate/10000-(b.age-1)*rate/10000;
    b.vy+=gravity(b.weapon);b.x+=b.vx/4;b.y+=b.vy/4;
}
inline bool directional(int w,bool pow) {return w==11||w==12||w==16||w==17||(w==19&&pow)||w==9||w==2||(w==8&&!pow)||(pow&&w==0);}
inline int projectileFrame(const Ball& b,int rows) {
    int direction=0;
    if(!b.angel && !directional(b.weapon,b.powered)) {
        int spin=b.weapon==1||b.weapon==7||b.weapon==13||b.weapon==14||b.weapon==15||
            (b.powered&&(b.weapon==3||b.weapon==4||b.weapon==8))?10:2;
        direction=b.age/spin%16;if(b.vx<0) direction=(16-direction)%16;
    } else {
        int64_t best=-(int64_t(1)<<62);
        for(int i=0;i<16;++i) {int a=i*360/16;int64_t dot=int64_t(b.vx)*cosine(a)-int64_t(b.vy)*sine(a);if(dot>best){best=dot;direction=i;}}
    }
    if(b.weapon==2&&!b.powered) direction=(direction+11)%16;
    int row=b.weapon==2&&b.powered?0:b.age/2%std::max(1,rows);
    if(!directional(b.weapon,b.powered)) direction=(16-direction)%16;
    return direction+row*16;
}
class Random {
    uint32_t seed_;
public:
    explicit Random(uint32_t seed):seed_(seed) {}
    int next(int n) {if(n<=0)throw std::invalid_argument("RNG bound");seed_=seed_*1103515245u+12345u;return (seed_>>1)%n;}
};
class Terrain {
public:
    enum {W=600,H=330,BYTES=(W*H+7)/8};
    Bytes collision,hard;int map;
    Terrain():map(0) {}
    void load(const Bytes& ground,const Bytes& mask,int id) {
        if(ground.size()!=BYTES || mask.size()!=BYTES)throw std::length_error("Terrain mask");
        collision=ground;hard=mask;map=id;
    }
    bool solid(int x,int y) const {if(x<0||x>=W||y<0||y>=H)return false;int bit=y*W+x;return (collision[bit>>3]&(1<<(bit&7)))!=0;}
    bool diggable(int x,int y) const {if(x<0||x>=W||y<0||y>=H)return false;int bit=y*W+x;return (hard[bit>>3]&(1<<(bit&7)))==0;}
    int surface(int x,int from) const {if(x<3||x>=W-3)return H+30;for(int y=std::max(0,from);y<H;++y)if(solid(x-2,y)||solid(x+2,y))return y;return H+30;}
    void crater(int x,int y,int r) {
        if(map>=8&&map<=11)return;
        for(int py=std::max(0,y-r);py<=std::min(H-1,y+r);++py)
            for(int px=std::max(0,x-r);px<=std::min(W-1,x+r);++px)
                if((px-x)*(px-x)+(py-y)*(py-y)<=r*r&&diggable(px,py)) {
                    int bit=py*W+px;collision[bit>>3]&=static_cast<unsigned char>(~(1<<(bit&7)));
                }
    }
    // Same physical-pixel crater/rim operation as PhoneCanvas.crater at scale 2.
    // originX permits the original 10 terrain strips without a second full image.
    void craterPixels(uint32_t* pixels,int width,int height,int originX,int x,int y,int r) const {
        if(map>=8&&map<=11)return;
        int cx=x*2,cy=y*2,rr=r*2,outer=rr+4;
        for(int py=std::max(0,cy-outer);py<std::min(height,cy+outer+1);++py)
            for(int px=std::max(originX,cx-outer);px<=std::min(originX+width-1,cx+outer);++px) {
                if(!diggable(px/2,py/2))continue;
                int dx=px-cx,dy=py-cy,d=dx*dx+dy*dy;uint32_t& p=pixels[py*width+px-originX];
                if(d<=rr*rr)p=0;
                else if(d<=outer*outer)p=(p&0xff000000u)|((p&0x00fefefeu)>>1);
            }
    }
};
}
#endif
