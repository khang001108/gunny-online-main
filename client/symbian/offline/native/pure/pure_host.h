#ifndef GUNNY_PURE_HOST_H
#define GUNNY_PURE_HOST_H
#include "pure_types.h"
#include <list>
#include "pure_io.h"
#include "pure_mutex.h"
#include "../gunny_profile.h"
#include "../symbian_clock.h"
namespace Gunny {
struct Image {
    Bitmap bitmap;Bytes encoded;std::string name;int offset,width,height;bool mutableImage,resident;uint64_t used,version;std::list<int>::iterator decodedPosition;
    std::vector<Rect> frames;std::map<uint64_t,int> regions,rawOffsets;std::map<unsigned,uint64_t> pageVersions;
    Image():offset(0),width(0),height(0),mutableImage(false),resident(false),used(0),version(0){}
};
inline uint64_t frameKey(int x,int y,int w,int h){return uint64_t(uint16_t(x))<<48|uint64_t(uint16_t(y))<<32|uint64_t(uint16_t(w))<<16|uint16_t(h);}
struct State {int target,color,stroke,font;Rect clip;State():target(0),color(0),stroke(0),font(16),clip(0,0,GUNNY_WIDTH,GUNNY_HEIGHT){}};
struct Platform {
    virtual ~Platform(){}
    virtual bool uiThread()const=0;virtual Bitmap& framebuffer()=0;
    virtual void lockFrame(){}virtual void unlockFrame(){}
    virtual Bitmap primitive(int op,const int* a,int font,int stroke,uint32_t color,const Text& text,Rect& bounds)=0;
    virtual int textWidth(const Text& text,int height,bool bold)=0;
    virtual void requestDialog()=0;virtual void requestDataLocation()=0;virtual void requestStop(int result)=0;
    virtual void wakeServices()=0;virtual void vibration(int duration,int intensity)=0;
};
class Host;
// Accumulated wall-clock microseconds, not a per-call log or credential trace.
struct PerfSpan {NativeClock& clock;uint64_t& total;TInt64 start;PerfSpan(NativeClock& c,uint64_t& t):clock(c),total(t),start(c.nsecsElapsed()){}~PerfSpan(){TInt64 elapsed=clock.nsecsElapsed()-start;if(elapsed>0)total+=uint64_t(elapsed/1000);}};
class Renderer {
public:
    virtual ~Renderer(){}virtual bool initialize()=0;virtual void begin()=0;virtual void end()=0;virtual void flush()=0;
    virtual void draw(int id,int sx,int sy,int w,int h,int tr,int x,int y)=0;
    virtual void rectangle(int x,int y,int w,int h,uint32_t color)=0;
    virtual void evict(int id)=0;virtual void warm(int id)=0;
    virtual bool preparePow(int w,int h)=0;virtual bool pow(bool capture,int phase,int dark,int x,int y,int left,int top)=0;
    virtual Bitmap snapshot()=0;virtual int bytes()const=0;
};
Renderer* createRenderer(Host& host,Platform& platform);
class Host {
    Pak pak_;Platform& platform_;Renderer* renderer_;std::map<int,Image> images_;std::map<int,Stream*> streams_;std::map<int,std::string> stores_;
    std::vector<std::string> storeNames_;NativeFile prepared_;std::string preparedPath_;int preparedSize_;int nextImage_,nextStream_,nextStore_,preparingFrom_;
    std::set<int> battleImages_;std::vector<int> pendingWarm_;std::map<uint64_t,int> rgbTiles_;int rgbBytes_;
    struct PrimitiveTile {int id;Rect bounds;};std::map<std::string,PrimitiveTile> primitives_;int primitiveBytes_;Bytes reference_;
    struct ReturnText {unsigned thread;Text text;ReturnText():thread(0){}};ReturnText returns_[32];
    std::vector<std::string> pendingEffects_;bool clearEffects_;std::string wantedMusic_,playingMusic_;int musicLevel_,toneLevel_,requestedAt_;bool musicPending_,levelsPending_,dialogPending_;int tonePending_,vibrationDuration_,vibrationIntensity_;bool vibrationPending_;
    std::string record(int store,int id)const;std::vector<std::string> records(int store)const;bool readRecord(int store,int id,Bytes& out);bool writeRecord(int store,int id,const void* p,int n);
    int allocationBytes_,allocationHandles_,lastGcAt_;
    std::list<int> decodedLru_;
    int decodedBytes_,decodedBudget_,memoryCheckAt_;
    bool lowMemory_;
    int add(Image& image);void discardDecoded(Image& image);void eraseImage(int id);void trim(int keep);void refreshMemoryPressure();void primitive(int op,int* a,const Text& text);void drawCommand(int op,int* a,const Text& text);void changed(int id,Rect area);
public:
    PureMutex mutex;State state;std::string profile,smoke,online,role;NativeClock clock;bool failed,painting,testing;uint64_t serial,decodes,uploads,draws,calls,pakReadFailures,rawReadFailures,gpuFailures,pakReadUs,pngDecodeUs,rawReadUs,textureUs;int stopped;
    Host(Platform& p);~Host();bool open(const std::string& path,const std::string& save,std::string& error);bool initialize();
    int command(int op,int* args,int count,signed char* bytes,int byteCount,int* pixels,int pixelCount,const Text& text);
    const unsigned short* text(int op,int id,const Text& text,int* length);
    Image* image(int id);Bitmap* decode(int id);Bitmap region(int id,int x,int y,int w,int h);bool prepare(int id);void services();
    void drawRegion(int id,int sx,int sy,int w,int h,int tr,int x,int y);
    void begin();void end();Bitmap snapshot();void capture(const std::string& name);void log(const std::string& text);
    int decodedBytes()const{return decodedBytes_;}
    int pakCacheBytes()const{return pak_.cacheBytes();}
    uint64_t pakCacheHits()const{return pak_.cacheHits();}
    uint64_t pakReadCalls()const{return pak_.readCalls();}
    bool lowMemory()const{return lowMemory_;}
    Renderer& renderer(){return *renderer_;}std::map<int,Image>& images(){return images_;}
};
extern Host* host;
void trace(const std::string& message);
}
#endif
