#include "pure_host.h"
#include "../cpu_blit.h"
#ifdef GUNNY_SOFTWARE
namespace Gunny {
class CpuRenderer:public Renderer {
    Host& host_;Platform& platform_;int bytes_,frames_;
    struct Key {int id,x,y,w,h,tr;bool operator<(const Key& b)const{if(id!=b.id)return id<b.id;if(x!=b.x)return x<b.x;if(y!=b.y)return y<b.y;if(w!=b.w)return w<b.w;if(h!=b.h)return h<b.h;return tr<b.tr;}};
    struct Tile {Bitmap pixels;uint64_t version;std::list<Key>::iterator position;bool opaque;Tile():version(0),opaque(false){}};
    typedef std::map<Key,Tile> Tiles;
    Tiles tiles_;
    std::list<Key> recent_;
    int budget()const{return (host_.lowMemory()?2560:5120)*1024;}
    void remove(Tiles::iterator it){
        bytes_-=it->second.pixels.size();recent_.erase(it->second.position);tiles_.erase(it);
    }
    void trim(int incoming){
        while(!recent_.empty()&&(bytes_+incoming>budget()||tiles_.size()>=768)){
            Tiles::iterator old=tiles_.find(recent_.front());
            if(old==tiles_.end()){recent_.erase(recent_.begin());continue;}
            remove(old);
        }
    }
    Tile tile(int id,int x,int y,int w,int h,int tr){
        Image* r=host_.image(id);if(!r)return Tile();
        Key key={id,x,y,w,h,tr};Tiles::iterator found=tiles_.find(key);
        uint64_t version=r->version;
        if(r->mutableImage&&x/512==(x+w-1)/512&&y/512==(y+h-1)/512){
            unsigned page=(y/512<<16)|x/512;
            std::map<unsigned,uint64_t>::const_iterator v=r->pageVersions.find(page);
            version=v==r->pageVersions.end()?0:v->second;
        }
        if(found!=tiles_.end()&&found->second.version==version){
            recent_.splice(recent_.end(),recent_,found->second.position);return found->second;
        }
        if(found!=tiles_.end())remove(found);
        Tile result;result.pixels=host_.region(id,x,y,w,h);
        if(result.pixels.empty())return result;
        if(tr)result.pixels=result.pixels.copy(0,0,w,h,tr);
        if(result.pixels.empty())return result;
        result.opaque=true;
        for(int yy=0;yy<result.pixels.height;yy++){
            uint32_t* row=result.pixels.row(yy);
            for(int xx=0;xx<result.pixels.width;xx++){
                if((row[xx]>>24)!=255){result.opaque=false;row[xx]=premultiply(row[xx]);}
            }
        }
        result.version=version;
        if(result.pixels.size()<=budget()){
            trim(result.pixels.size());recent_.push_back(key);result.position=--recent_.end();tiles_[key]=result;
            bytes_+=result.pixels.size();
        }
        return result;
    }
    void mirror(const Tile& tile,int x,int y){
        Bitmap& dst=platform_.framebuffer();const Bitmap& source=tile.pixels;
        Rect visible=Rect(x,y,source.width,source.height).intersect(host_.state.clip).intersect(Rect(0,0,dst.width,dst.height));
        for(int yy=0;yy<visible.h;yy++){
            uint32_t* out=dst.row(visible.y+yy)+visible.x;
            const uint32_t* row=source.row(visible.y-y+yy);
            int from=source.width-1-(visible.x-x);
            if(tile.opaque)for(int xx=0;xx<visible.w;xx++)out[xx]=row[from-xx];
            else for(int xx=0;xx<visible.w;xx++)out[xx]=CpuBlit::over(row[from-xx],out[xx]);
        }
    }
public:
    CpuRenderer(Host& h,Platform& p):host_(h),platform_(p),bytes_(0),frames_(0){}
    bool initialize(){trace("native_cpu_renderer bounded opaque and mirrored tiles");return true;}
    void begin(){
        platform_.lockFrame();
        if((frames_++&7)==0){
            for(Tiles::iterator i=tiles_.begin();i!=tiles_.end();){
                if(!host_.image(i->first.id))remove(i++);else ++i;
            }
        }
        if(bytes_>budget())trim(0);
    }
    void end(){platform_.unlockFrame();}void flush(){}
    void draw(int id,int sx,int sy,int w,int h,int tr,int x,int y){
        if(!host_.painting)return;
        Image* r=host_.image(id);
        if(!r||w<=0||h<=0||sx<0||sy<0||sx>r->width-w||sy>r->height-h||
           host_.state.clip.intersect(Rect(x,y,tr>=4?h:w,tr>=4?w:h)).empty())return;
        bool frame=r->regions.count(frameKey(sx,sy,w,h))!=0;
        const int pageSize=256;
        if(!tr&&!frame&&(r->width>pageSize||r->height>pageSize)){
            Rect visible=Rect(x,y,w,h).intersect(host_.state.clip).intersect(Rect(0,0,GUNNY_WIDTH,GUNNY_HEIGHT));
            if(visible.empty())return;
            Rect wanted(sx+visible.x-x,sy+visible.y-y,visible.w,visible.h);
            Bitmap& dst=platform_.framebuffer();
            for(int by=wanted.y/pageSize*pageSize;by<wanted.y+wanted.h;by+=pageSize)
                for(int bx=wanted.x/pageSize*pageSize;bx<wanted.x+wanted.w;bx+=pageSize){
                    Rect page(bx,by,minimum(pageSize,r->width-bx),minimum(pageSize,r->height-by)),hit=page.intersect(wanted);
                    if(hit.empty())continue;
                    Tile source=tile(id,bx,by,page.w,page.h,0);
                    if(source.pixels.empty())continue;
                    const Bitmap& pixels=source.pixels;
                    CpuBlit::draw(dst.data(),dst.width,dst.height,dst.stride,pixels.data(),pixels.width,pixels.height,pixels.stride,
                        hit.x-bx,hit.y-by,hit.w,hit.h,x+hit.x-sx,y+hit.y-sy,visible.x,visible.y,
                        visible.x+visible.w,visible.y+visible.h,source.opaque);
                    ++host_.draws;
                }
            return;
        }
        // The usual left/right animation uses the same premultiplied frame
        // and walks it backwards, avoiding a second bitmap and decode.
        if(tr==2){
            Tile source=tile(id,sx,sy,w,h,0);
            if(!source.pixels.empty()){mirror(source,x,y);++host_.draws;}
            return;
        }
        bool whole=!tr&&!frame;
        Tile source=whole?tile(id,0,0,r->width,r->height,0):tile(id,sx,sy,w,h,tr);
        if(source.pixels.empty())return;
        const Bitmap& pixels=source.pixels;Bitmap& dst=platform_.framebuffer();Rect c=host_.state.clip;
        CpuBlit::draw(dst.data(),dst.width,dst.height,dst.stride,pixels.data(),pixels.width,pixels.height,pixels.stride,
            whole?sx:0,whole?sy:0,whole?w:pixels.width,whole?h:pixels.height,x,y,c.x,c.y,c.x+c.w,c.y+c.h,source.opaque);
        ++host_.draws;
    }
    void rectangle(int x,int y,int w,int h,uint32_t c){if(host_.painting)fillRect(platform_.framebuffer(),Rect(x,y,w,h),host_.state.clip,c);}
    void evict(int id){for(Tiles::iterator i=tiles_.begin();i!=tiles_.end();){if(i->first.id==id)remove(i++);else ++i;}}
    void warm(int id){Image* r=host_.image(id);if(!r)return;for(size_t i=0;i<r->frames.size();i++){Rect b=r->frames[i];tile(id,b.x,b.y,b.w,b.h,0);}}
    bool preparePow(int,int){return false;}bool pow(bool,int,int,int,int,int,int){return false;}
    Bitmap snapshot(){platform_.lockFrame();Bitmap& frame=platform_.framebuffer();Bitmap out=frame.copy(0,0,frame.width,frame.height);if(!host_.painting)platform_.unlockFrame();return out;}
    int bytes()const{return bytes_;}
};
Renderer* createRenderer(Host& host,Platform& platform){return new CpuRenderer(host,platform);}
}
#endif
