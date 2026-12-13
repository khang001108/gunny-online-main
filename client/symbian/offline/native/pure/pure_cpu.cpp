#include "pure_host.h"
#include "../cpu_blit.h"
#ifdef GUNNY_SOFTWARE
namespace Gunny {
class CpuRenderer:public Renderer {
    Host& host_;Platform& platform_;int bytes_;
    struct Key {int id,x,y,w,h,tr;bool operator<(const Key& b)const{if(id!=b.id)return id<b.id;if(x!=b.x)return x<b.x;if(y!=b.y)return y<b.y;if(w!=b.w)return w<b.w;if(h!=b.h)return h<b.h;return tr<b.tr;}};
    struct Tile {Bitmap pixels;uint64_t used,version;};std::map<Key,Tile> tiles_;
    Bitmap tile(int id,int x,int y,int w,int h,int tr){Image* r=host_.image(id);if(!r)return Bitmap();Key key={id,x,y,w,h,tr};std::map<Key,Tile>::iterator found=tiles_.find(key);uint64_t version=r->version;if(r->mutableImage&&x%512==0&&y%512==0&&w<=512&&h<=512){unsigned page=(y/512<<16)|x/512;version=r->pageVersions.count(page)?r->pageVersions[page]:0;}if(found!=tiles_.end()&&found->second.version==version){found->second.used=++host_.serial;return found->second.pixels;}if(found!=tiles_.end()){bytes_-=found->second.pixels.size();tiles_.erase(found);}Bitmap result=host_.region(id,x,y,w,h);if(result.empty())return result;if(tr)result=result.copy(0,0,w,h,tr);for(int yy=0;yy<result.height;yy++)for(int xx=0;xx<result.width;xx++)result.row(yy)[xx]=premultiply(result.row(yy)[xx]);
        if(result.size()<=4*1024*1024){while(!tiles_.empty()&&bytes_+result.size()>4*1024*1024){std::map<Key,Tile>::iterator old=tiles_.begin();for(std::map<Key,Tile>::iterator i=tiles_.begin();i!=tiles_.end();++i)if(i->second.used<old->second.used)old=i;bytes_-=old->second.pixels.size();tiles_.erase(old);}Tile value;value.pixels=result;value.used=++host_.serial;value.version=version;tiles_[key]=value;bytes_+=result.size();}return result;
    }
public:
    CpuRenderer(Host& h,Platform& p):host_(h),platform_(p),bytes_(0){}
    bool initialize(){trace("native_cpu_renderer no Qt/GPU");return true;}
    void begin(){platform_.lockFrame();for(std::map<Key,Tile>::iterator i=tiles_.begin();i!=tiles_.end();){if(!host_.image(i->first.id)){bytes_-=i->second.pixels.size();tiles_.erase(i++);}else ++i;}}
    void end(){platform_.unlockFrame();}void flush(){}
    void draw(int id,int sx,int sy,int w,int h,int tr,int x,int y){if(!host_.painting)return;Image* r=host_.image(id);if(!r||host_.state.clip.intersect(Rect(x,y,tr>=4?h:w,tr>=4?w:h)).empty())return;bool frame=r->regions.count(frameKey(sx,sy,w,h))!=0;
        if(!tr&&!frame&&(r->width>512||r->height>512)){
            Rect visible=Rect(x,y,w,h).intersect(host_.state.clip).intersect(Rect(0,0,GUNNY_WIDTH,GUNNY_HEIGHT));if(visible.empty())return;Rect wanted(sx+visible.x-x,sy+visible.y-y,visible.w,visible.h);Bitmap& dst=platform_.framebuffer();
            for(int by=wanted.y/512*512;by<wanted.y+wanted.h;by+=512)for(int bx=wanted.x/512*512;bx<wanted.x+wanted.w;bx+=512){Rect page(bx,by,minimum(512,r->width-bx),minimum(512,r->height-by)),hit=page.intersect(wanted);if(hit.empty())continue;Bitmap source=tile(id,bx,by,page.w,page.h,0);if(source.empty())continue;CpuBlit::draw(dst.data(),dst.width,dst.height,dst.stride,source.data(),source.width,source.height,source.stride,hit.x-bx,hit.y-by,hit.w,hit.h,x+hit.x-sx,y+hit.y-sy,visible.x,visible.y,visible.x+visible.w,visible.y+visible.h);++host_.draws;}return;
        }
        Bitmap source=(!tr&&!frame)?tile(id,0,0,r->width,r->height,0):tile(id,sx,sy,w,h,tr);if(source.empty())return;Bitmap& dst=platform_.framebuffer();Rect c=host_.state.clip;CpuBlit::draw(dst.data(),dst.width,dst.height,dst.stride,source.data(),source.width,source.height,source.stride,(!tr&&!frame)?sx:0,(!tr&&!frame)?sy:0,(!tr&&!frame)?w:source.width,(!tr&&!frame)?h:source.height,x,y,c.x,c.y,c.x+c.w,c.y+c.h);++host_.draws;}
    void rectangle(int x,int y,int w,int h,uint32_t c){if(host_.painting)fillRect(platform_.framebuffer(),Rect(x,y,w,h),host_.state.clip,c);}
    void evict(int id){for(std::map<Key,Tile>::iterator i=tiles_.begin();i!=tiles_.end();){if(i->first.id==id){bytes_-=i->second.pixels.size();tiles_.erase(i++);}else ++i;}}
    void warm(int id){Image* r=host_.image(id);if(!r)return;for(size_t i=0;i<r->frames.size();i++){Rect b=r->frames[i];tile(id,b.x,b.y,b.w,b.h,0);}}
    bool preparePow(int,int){return false;}bool pow(bool,int,int,int,int,int,int){return false;}
    Bitmap snapshot(){platform_.lockFrame();Bitmap& frame=platform_.framebuffer();Bitmap out=frame.copy(0,0,frame.width,frame.height);if(!host_.painting)platform_.unlockFrame();return out;}
    int bytes()const{return bytes_;}
};
Renderer* createRenderer(Host& host,Platform& platform){return new CpuRenderer(host,platform);}
}
#endif
