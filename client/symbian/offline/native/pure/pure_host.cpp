#include "pure_host.h"
#include "../host_api.h"
#include "../symbian_audio.h"
#include "../native_sound.h"
#include "../symbian_tcp.h"
#include <e32debug.h>
#include <hal.h>
#include <stdio.h>
namespace Gunny {
Host* host=0;
void trace(const std::string& value){TBuf8<512> line;line.Copy(TPtrC8(reinterpret_cast<const TUint8*>(value.data()),minimum<int>(value.size(),500)));RDebug::RawPrint(line);if(host)host->log(value);}
Host::Host(Platform& p):platform_(p),renderer_(0),preparedSize_(0),nextImage_(1),nextStream_(1),nextStore_(1),preparingFrom_(-1),rgbBytes_(0),primitiveBytes_(0),allocationBytes_(0),allocationHandles_(0),lastGcAt_(-500),decodedBytes_(0),decodedBudget_(GUNNY_WIDTH==320?5*1024*1024:10*1024*1024),memoryCheckAt_(0),lowMemory_(false),clearEffects_(false),musicLevel_(100),toneLevel_(65),requestedAt_(0),musicPending_(false),levelsPending_(false),dialogPending_(false),tonePending_(0),vibrationDuration_(0),vibrationIntensity_(0),vibrationPending_(false),failed(false),painting(false),testing(false),serial(0),decodes(0),uploads(0),draws(0),calls(0),pakReadFailures(0),rawReadFailures(0),gpuFailures(0),pakReadUs(0),pngDecodeUs(0),rawReadUs(0),textureUs(0),stopped(-1){host=this;renderer_=createRenderer(*this,p);}
Host::~Host(){gunnyTcpCloseAll();gunnyEffectsClose();gunnyMusicClose();gunnyStopTone();delete renderer_;for(std::map<int,Stream*>::iterator i=streams_.begin();i!=streams_.end();++i)delete i->second;prepared_.close();if(!preparedPath_.empty())removeFile(preparedPath_);host=0;}
void Host::log(const std::string& s){if(profile.empty())return;std::string path=profile+"/native.log";if(fileSize(path)>512*1024)removeFile(path);std::string line=s+'\n';writeFile(path,line.data(),line.size(),true);}
bool Host::open(const std::string& path,const std::string& save,std::string& error){profile=save;if(!makeDirectory(profile)){error="Cannot create profile directory";return false;}if(!pak_.open(path,error))return false;pak_.setCacheBudget(GUNNY_WIDTH==320?768*1024:1536*1024);Bytes screen;if(!pak_.bytes("screen.dat",0,screen)||screen.size()!=1||screen[0]!=(GUNNY_WIDTH==320?1:2)){error="Wrong handset Indexed PAK";return false;}std::string cache=profile+"/native-combat-cache";if(makeDirectory(cache)){std::vector<std::string> old=directory(cache,"pure-*.raw");for(size_t i=0;i<old.size();i++)removeFile(cache+'/'+old[i]);preparedPath_=cache+"/pure-"+number(User::FastCounter()&0x7fffffff)+".raw";if(!openFile(prepared_,preparedPath_,2))preparedPath_.clear();}if(!prepared_.isOpen())trace("native_raw_cache_disabled");clock.start();trace("native_pure_asset_store "+number(pak_.count()));return true;}
bool Host::initialize(){return renderer_->initialize();}
Image* Host::image(int id){std::map<int,Image>::iterator i=images_.find(id);return i==images_.end()?0:&i->second;}
int Host::add(Image& r){if(r.width<1||r.height<1||int64_t(r.width)*r.height>32*1024*1024)return -1;allocationBytes_=minimum(0x3fffffff,allocationBytes_+r.bitmap.size());++allocationHandles_;int id=nextImage_++;r.used=++serial;images_[id]=r;return id;}
void Host::discardDecoded(Image& r){
    if(r.bitmap.empty()||r.mutableImage||(r.name.empty()&&r.encoded.empty()))return;
    if(r.resident){decodedLru_.erase(r.decodedPosition);decodedBytes_-=r.bitmap.size();r.resident=false;}r.bitmap=Bitmap();
}
void Host::eraseImage(int id){
    std::map<int,Image>::iterator found=images_.find(id);
    if(found==images_.end())return;
    discardDecoded(found->second);images_.erase(found);
}
void Host::trim(int keep){
    while(decodedBytes_>decodedBudget_&&!decodedLru_.empty()){
        std::list<int>::iterator oldest=decodedLru_.begin();
        if(*oldest==keep){++oldest;if(oldest==decodedLru_.end())break;}
        Image* r=image(*oldest);
        if(!r){decodedLru_.erase(oldest);continue;}
        discardDecoded(*r);
    }
}
void Host::refreshMemoryPressure(){
    int now=clock.elapsed();if(now<memoryCheckAt_)return;memoryCheckAt_=now+1500;
    TInt freeBytes=0;if(HAL::Get(HALData::EMemoryRAMFree,freeBytes)!=KErrNone||freeBytes<0)return;
    bool low=lowMemory_?freeBytes<12*1024*1024:freeBytes<8*1024*1024;
    if(low==lowMemory_)return;
    lowMemory_=low;
    decodedBudget_=(GUNNY_WIDTH==320?5:10)*1024*1024/(low?2:1);
    pak_.setCacheBudget((GUNNY_WIDTH==320?768:1536)*1024/(low?2:1));
    trim(-1);trace(std::string("native_cache_pressure ")+(low?"low":"normal")+" free_KiB="+number(freeBytes/1024));
}
Bitmap* Host::decode(int id){
    Image* r=image(id);if(!r)return 0;
    bool reloadable=!r->mutableImage&&(!r->name.empty()||!r->encoded.empty());
    if(!r->bitmap.empty()){
        if(r->resident)decodedLru_.splice(decodedLru_.end(),decodedLru_,r->decodedPosition);
        r->used=++serial;
        return &r->bitmap;
    }
    Bytes data;const Bytes* encoded=&r->encoded;
    if(!r->name.empty()){
        PerfSpan time(clock,pakReadUs);
        if(!pak_.bytes(r->name,r->offset,data)){++pakReadFailures;return 0;}
        encoded=&data;
    }
    if(encoded->empty())return 0;
    // Make room before PNG expands into RGBA. Keep space for the decoder's
    // temporary storage when large combat atlases are first encountered.
    if(reloadable){
        int incoming=r->width*r->height*4;
        while(!decodedLru_.empty()&&decodedBytes_+int64_t(incoming)>decodedBudget_){
            Image* victim=image(decodedLru_.front());
            if(!victim){decodedLru_.erase(decodedLru_.begin());continue;}
            discardDecoded(*victim);
        }
    }
    ++decodes;
    {PerfSpan time(clock,pngDecodeUs);r->bitmap=pngDecode(&(*encoded)[0],encoded->size());}
    if(r->bitmap.empty()){trace("native_png_failed "+r->name);return 0;}
    r->used=++serial;
    if(reloadable){
        decodedBytes_+=r->bitmap.size();decodedLru_.push_back(id);
        r->decodedPosition=--decodedLru_.end();r->resident=true;trim(id);
    }
    return &r->bitmap;
}
Bitmap Host::region(int id,int x,int y,int w,int h){Image* r=image(id);if(!r||w<1||h<1||x<0||y<0||x>r->width-w||y>r->height-h)return Bitmap();if(!r->bitmap.empty()){Bitmap* cached=decode(id);if(cached)return cached->copy(x,y,w,h);}uint64_t key=frameKey(x,y,w,h);std::map<uint64_t,int>::iterator exact=r->rawOffsets.find(key);if(exact!=r->rawOffsets.end()){PerfSpan time(clock,rawReadUs);Bitmap out(w,h);if(!out.empty()&&prepared_.readAt(exact->second,reinterpret_cast<char*>(out.data()),out.size())==out.size())return out;++rawReadFailures;r->rawOffsets.erase(exact);}
    if(!r->frames.empty()&&r->regions.empty()&&!r->rawOffsets.empty()){PerfSpan time(clock,rawReadUs);Bitmap out(w,h);if(out.empty())return out;int covered=0;Rect wanted(x,y,w,h);for(size_t i=0;i<r->frames.size();i++){Rect page=r->frames[i],hit=page.intersect(wanted);if(hit.empty())continue;std::map<uint64_t,int>::iterator off=r->rawOffsets.find(frameKey(page.x,page.y,page.w,page.h));if(off==r->rawOffsets.end())break;// Read consecutive source rows in one file-server request, even
        // when the visible region begins in the middle of a cached atlas page.
        int firstRow=hit.y-page.y;
        Bitmap slice(page.w,hit.h);
        if(slice.empty())break;
        if(prepared_.readAt(off->second+firstRow*page.w*4,reinterpret_cast<char*>(slice.data()),slice.size())!=slice.size()){
            ++rawReadFailures;r->rawOffsets.erase(off);break;
        }
        for(int row=0;row<hit.h;row++)
            memcpy(out.row(hit.y-y+row)+hit.x-x,slice.row(row)+hit.x-page.x,hit.w*4);covered+=hit.w*hit.h;}if(covered==w*h)return out;}
    Bitmap* source=decode(id);return source?source->copy(x,y,w,h):Bitmap();
}
bool Host::prepare(int id){
    if(!prepared_.isOpen())return false;
    Image* r=image(id);if(!r||r->mutableImage)return false;
    Bitmap* source=0;int started=clock.elapsed();
    for(size_t i=0;i<r->frames.size();i++){
        if(clock.elapsed()-started>=200)return false;
        Rect b=r->frames[i];uint64_t key=frameKey(b.x,b.y,b.w,b.h);
        if(r->rawOffsets.count(key))continue;
        int offset=preparedSize_,size=b.w*b.h*4;
        if(int64_t(offset)+size>(GUNNY_WIDTH==320?8:16)*1024*1024)return false;
        if(!source){source=decode(id);if(!source)return false;}
        if(!prepared_.seek(offset))return false;
        // Write a whole region at once rather than issuing one file-server
        // request for every row of a sprite or map tile.
        Bitmap packed;
        const uint32_t* data=0;
        if(b.x==0&&b.w==source->stride)data=source->row(b.y);
        else{packed=source->copy(b.x,b.y,b.w,b.h);if(packed.empty())return false;data=packed.data();}
        if(prepared_.write(reinterpret_cast<const char*>(data),size)!=size)return false;
        r->rawOffsets[key]=offset;preparedSize_+=size;
    }
    return true;
}
void Host::changed(int id,Rect area){Image* r=image(id);if(!r)return;area=area.intersect(state.clip).intersect(Rect(0,0,r->width,r->height));if(area.empty())return;++r->version;for(int y=area.y/512;y<=(area.y+area.h-1)/512;y++)for(int x=area.x/512;x<=(area.x+area.w-1)/512;x++)r->pageVersions[(y<<16)|x]=r->version;}
void Host::drawRegion(int id,int sx,int sy,int w,int h,int tr,int x,int y){
    if(w<=0||h<=0||state.clip.intersect(Rect(x,y,tr>=4?h:w,tr>=4?w:h)).empty())return;
    if(state.target){
        Image* source=image(id);
        if(!source||sx<0||sy<0||sx>source->width-w||sy>source->height-h)return;
        if(!tr&&id!=state.target&&!source->bitmap.empty()){
            Bitmap resident=*decode(id);
            Bitmap* target=decode(state.target);
            if(!target)return;
            blitRegion(*target,resident,Rect(sx,sy,w,h),state.clip,x,y);
            changed(state.target,Rect(x,y,w,h));
            return;
        }
        Bitmap part=region(id,sx,sy,w,h);
        if(part.empty())return;
        if(tr)part=part.copy(0,0,w,h,tr);
        Bitmap* target=decode(state.target);if(!target)return;
        blit(*target,part,state.clip,x,y);changed(state.target,Rect(x,y,part.width,part.height));
    }else if(painting)renderer_->draw(id,sx,sy,w,h,tr,x,y);
}
void Host::primitive(int op,int* a,const Text& text){int x=a[1],y=a[2],w=a[3],h=a[4];uint32_t color=0xff000000u|state.color;Bitmap* target=state.target?decode(state.target):0;if(state.target&&!target)return;
    if(op==32){Bitmap screen;if(!state.target)screen=renderer_->snapshot();Bitmap* source=state.target?target:&screen;if(source->empty())return;Bitmap part=source->copy(x,y,w,h);if(state.target){blit(*target,part,state.clip,a[5],a[6]);changed(state.target,Rect(a[5],a[6],w,h));}else{Image r;r.bitmap=part;r.width=w;r.height=h;r.mutableImage=true;int id=add(r);drawRegion(id,0,0,w,h,0,a[5],a[6]);eraseImage(id);}return;}
    if(op==21||op==22||op==23){
        if(target){if(op==21)fillRect(*target,Rect(x,y,w,h),state.clip,color);else if(op==22){fillRect(*target,Rect(x,y,w+1,1),state.clip,color);fillRect(*target,Rect(x,y+h,w+1,1),state.clip,color);fillRect(*target,Rect(x,y,1,h+1),state.clip,color);fillRect(*target,Rect(x+w,y,1,h+1),state.clip,color);}else line(*target,x,y,w,h,state.clip,color,state.stroke!=0);changed(state.target,op==23?Rect(minimum(x,w),minimum(y,h),abs(w-x)+1,abs(h-y)+1):Rect(x,y,w+(op==22?1:0),h+(op==22?1:0)));}
        else if(op==21)renderer_->rectangle(x,y,w,h,color);else if(op==22){renderer_->rectangle(x,y,w+1,1,color);renderer_->rectangle(x,y+h,w+1,1,color);renderer_->rectangle(x,y,1,h+1,color);renderer_->rectangle(x+w,y,1,h+1,color);}else{int dx=abs(w-x),dy=abs(h-y),sx=x<w?1:-1,sy=y<h?1:-1,error=dx-dy,px=x,py=y,run=x;for(;;){if(px==w&&py==h){renderer_->rectangle(minimum(run,px),py,abs(px-run)+1,1,color);break;}int ox=px,oy=py,e=error*2;if(e>-dy){error-=dy;px+=sx;}if(e<dx){error+=dx;py+=sy;}if(py!=oy){renderer_->rectangle(minimum(run,ox),oy,abs(ox-run)+1,1,color);run=px;}}}return;}
    int local[16]={0};memcpy(local,a,8*sizeof(int));local[1]=local[2]=0;if(op==28){local[3]-=x;local[4]-=y;local[5]-=x;local[6]-=y;}
    std::string key=number(op)+":"+number(state.font)+":"+number(state.stroke)+":"+number(state.color);for(int i=3;i<7;i++)key+=":"+number(local[i]);key+=":"+utf8(text);
    std::map<std::string,PrimitiveTile>::iterator cached=primitives_.find(key);int id=0;Rect bounds;
    if(cached!=primitives_.end()){id=cached->second.id;bounds=cached->second.bounds;}
    else{Bitmap tile=platform_.primitive(op,local,state.font,state.stroke,color,text,bounds);if(tile.empty())return;Image r;r.bitmap=tile;r.width=tile.width;r.height=tile.height;id=add(r);
        if(tile.size()<=512*1024){while(!primitives_.empty()&&(primitives_.size()>=256||primitiveBytes_+tile.size()>512*1024)){std::map<std::string,PrimitiveTile>::iterator old=primitives_.begin();for(std::map<std::string,PrimitiveTile>::iterator i=primitives_.begin();i!=primitives_.end();++i)if(image(i->second.id)->used<image(old->second.id)->used)old=i;primitiveBytes_-=image(old->second.id)->bitmap.size();eraseImage(old->second.id);primitives_.erase(old);}PrimitiveTile value;value.id=id;value.bounds=bounds;primitives_[key]=value;primitiveBytes_+=tile.size();}}
    Image* r=image(id);r->used=++serial;bounds.x+=x;bounds.y+=y;if(target){blit(*target,r->bitmap,state.clip,bounds.x,bounds.y);changed(state.target,bounds);}else drawRegion(id,0,0,r->width,r->height,0,bounds.x,bounds.y);if(r->bitmap.size()>512*1024)eraseImage(id);
}
std::string Host::record(int store,int id)const{std::map<int,std::string>::const_iterator s=stores_.find(store);return s==stores_.end()?std::string():s->second+'/'+number(id)+".rec";}
std::vector<std::string> Host::records(int store)const{std::map<int,std::string>::const_iterator s=stores_.find(store);return s==stores_.end()?std::vector<std::string>():directory(s->second,"*.rec");}
bool Host::readRecord(int store,int id,Bytes& out){std::string path=record(store,id);if(path.empty())return false;if(!exists(path)&&exists(path+".bak"))renameFile(path+".bak",path);Bytes encoded;if(!readFile(path,encoded)||encoded.size()<28||be32(&encoded[0])!=0x474e5231||be32(&encoded[4])!=encoded.size()-28)return false;Sha1 hash;hash.add(&encoded[0]+28,encoded.size()-28);unsigned char digest[20];hash.finish(digest);if(memcmp(digest,&encoded[8],20))return false;out.assign(encoded.begin()+28,encoded.end());return true;}
bool Host::writeRecord(int store,int id,const void* data,int n){std::string path=record(store,id);if(path.empty()||id<1||n<0||n>4*1024*1024)return false;Bytes out(n+28);put32(&out[0],0x474e5231);put32(&out[4],n);Sha1 hash;hash.add(data,n);hash.finish(&out[8]);if(n)memcpy(&out[28],data,n);if(!writeFile(path+".tmp",&out[0],out.size()))return false;removeFile(path+".bak");bool existed=exists(path);if(existed&&!renameFile(path,path+".bak"))return false;if(!renameFile(path+".tmp",path)){if(existed)renameFile(path+".bak",path);return false;}removeFile(path+".bak");return true;}
void Host::begin(){PureLock lock(mutex);refreshMemoryPressure();painting=true;renderer_->begin();}
void Host::end(){PureLock lock(mutex);renderer_->end();painting=false;}
Bitmap Host::snapshot(){PureLock lock(mutex);renderer_->flush();return renderer_->snapshot();}
void Host::capture(const std::string& name){makeDirectory(smoke);Bytes png=pngEncode(snapshot());if(png.empty()||!writeFile(smoke+'/'+name+".png",&png[0],png.size()))failed=true;}
void Host::services(){PureLock lock(mutex);if(vibrationPending_){vibrationPending_=false;platform_.vibration(vibrationDuration_,vibrationIntensity_);}if(levelsPending_){levelsPending_=false;gunnyMusicVolume(musicLevel_);gunnyEffectsVolume(toneLevel_);}if(musicPending_){musicPending_=false;playingMusic_=wantedMusic_;gunnyMusicClose();if(!playingMusic_.empty()){std::string file=pak_.audio("music-"+playingMusic_+".mp3",profile+"/audio-cache/music");Text path=utf16(file);if(!path.empty())gunnyMusicOpen(path.data(),path.size(),musicLevel_,true);}}if(clearEffects_){clearEffects_=false;gunnyEffectsClose();}for(size_t i=0;i<pendingEffects_.size();i++){std::string file=pak_.audio(pendingEffects_[i],profile+"/audio-cache/effects");Text path=utf16(file);if(!path.empty()){int error=gunnyEffectOpen(path.data(),path.size(),toneLevel_);if(error)trace("native_effect_open_error "+number(error));}else trace("native_effect_missing "+pendingEffects_[i]);}pendingEffects_.clear();if(tonePending_){int tone=tonePending_;tonePending_=0;if(!gunnyMusicPlaying())gunnyTone(tone,toneLevel_);}for(size_t i=0;i<pendingWarm_.size();i++)renderer_->warm(pendingWarm_[i]);pendingWarm_.clear();}
static int network(int op,const int* args,int count,signed char* bytes,int n,const Text& text){if(op==70){std::string endpoint=utf8(text);if(endpoint.compare(0,9,"socket://"))return gunnyTcpOpen(0,0,0,0);size_t colon=endpoint.rfind(':');if(colon==std::string::npos||colon<10)return gunnyTcpOpen(0,0,0,0);std::string name=endpoint.substr(9,colon-9),value=endpoint.substr(colon+1);if(!value.empty()&&value[value.size()-1]=='/')value.erase(value.size()-1);char* end=0;int port=strtol(value.c_str(),&end,10);if(!end||*end)return gunnyTcpOpen(0,0,0,0);Text host=utf16(name);return gunnyTcpOpen(host.data(),host.size(),port,count?clamp(args[0],1000,120000):30000);}return gunnyTcpCall(op,args,count,bytes,n);}
void Host::drawCommand(int op,int* a,const Text& text){
    if(op==20){
        state.target=a[0];state.color=a[1];state.clip=Rect(a[2],a[3],a[4],a[5]);state.stroke=a[6];state.font=a[7];
    }else if(op==29){
        drawRegion(a[1],a[2],a[3],a[4],a[5],a[6],a[7],a[8]);
    }else{
        primitive(op,a,text);
    }
}
int Host::command(int op,int* args,int count,signed char* bytes,int byteCount,int* pixels,int pixelCount,const Text& text){if(op==99)return 0;if(op==100){if(count>0&&args[0]==1)platform_.requestDataLocation();return 1;}if(op>=70&&op<=75)return network(op,args,count,bytes,byteCount,text);PureLock lock(mutex);++calls;
    if(op==34){if(count<1||args[0]<1||args[0]>count)return -1;int pos=1;while(pos<args[0]){if(pos+2>args[0])return -1;int code=args[pos++],n=args[pos++];if(!((code>=20&&code<=29)||code==32)||n!=(code==29?9:8)||pos+n>args[0])return -1;drawCommand(code,args+pos,Text());++calls;pos+=n;}return 0;}
    int a[16]={0};for(int i=0;i<minimum(count,16);i++)a[i]=args[i];
    // Never wait for a finalizer while paint owns the host mutex: finalizers
    // release native image handles through this same mutex on another thread.
    if(op==90){
        if(painting||(allocationBytes_<2*1024*1024&&allocationHandles_<96))return 0;
        // Coalesce small allocation bursts. Heavy allocations and low-memory
        // conditions still trigger collection without waiting.
        int urgentBytes=(GUNNY_WIDTH==320?4:8)*1024*1024;
        return lowMemory_||allocationBytes_>=urgentBytes||allocationHandles_>=256||
            clock.elapsed()-lastGcAt_>=250?1:0;
    }
    if(op==91){allocationBytes_=allocationHandles_=0;lastGcAt_=clock.elapsed();return 0;}
    if(op==94){int total=0;for(std::map<int,Image>::iterator i=images_.begin();i!=images_.end();++i)total+=i->second.bitmap.size()+i->second.encoded.size();if(testing&&count&&a[0]){TInt heap=0;User::AllocSize(heap);trace("native_memory_check pixels_KiB="+number(total/1024)+" heap_KiB="+number(heap/1024)+" images="+number(images_.size()));}return total;}
    if(op==95)return images_.size();
    if(op==98)return testing?1:0;
    if(op==97){failed=true;trace("native_game_exception "+utf8(text));platform_.requestStop(7);return 0;}
    if(op==85){failed=a[0]!=0;std::string result=failed?"FAIL\n":"PASS\n";writeFile(profile+"/online-check.result",result.data(),result.size());platform_.requestStop(failed?19:0);return 0;}
    if(op==1){Stream* s=pak_.stream(utf8(text));if(!s){trace("missing_resource "+utf8(text));return -1;}int id=nextStream_++;streams_[id]=s;return id;}
    if(op>=2&&op<=5){std::map<int,Stream*>::iterator i=streams_.find(a[0]);if(i==streams_.end())return -2;Stream* s=i->second;if(op==2){if(a[1]<0||a[2]<0||a[1]>byteCount-a[2]||(count>3&&s->position()!=a[3]&&!s->seek(a[3])))return -2;int n=s->read(bytes+a[1],a[2]);return n<0?-2:n==0?-1:n;}if(op==3){int before=s->position();return s->seek(minimum(s->length(),before+a[1]))?s->position()-before:-1;}if(op==4){delete s;streams_.erase(i);return 0;}return s->length()-a[1];}
    if(op==10||op==14||op==15){Image r;unsigned char prefix[24];if(op==14){if(a[0]<0||a[1]<24||a[0]>byteCount-a[1])return -1;r.encoded.assign(reinterpret_cast<unsigned char*>(bytes+a[0]),reinterpret_cast<unsigned char*>(bytes+a[0]+a[1]));memcpy(prefix,&r.encoded[0],24);}else{if(op==10)r.name=utf8(text);else{std::map<int,Stream*>::iterator f=streams_.find(a[0]);if(f==streams_.end())return -1;r.name=f->second->name;r.offset=a[1];}if(!pak_.prefix(r.name,r.offset,prefix,24))return -1;}if(!pngInfo(prefix,24,r.width,r.height))return -1;return add(r);}
    if(op==11){Image r;r.width=a[0];r.height=a[1];r.mutableImage=true;if(int64_t(r.width)*r.height>4*1024*1024||!r.bitmap.allocate(r.width,r.height))return -1;r.bitmap.fill(0xffffffffu);return add(r);}
    if(op==12||op==13){Image* r=image(a[0]);return r?(op==12?r->width:r->height):-1;}
    if(op==16){Bitmap* src=decode(a[0]);if(!src)return -1;Image r;r.bitmap=src->copy(a[1],a[2],a[3],a[4],a[5]);r.width=r.bitmap.width;r.height=r.bitmap.height;return add(r);}
    if(op==17){if(a[0]<1||a[1]<1||a[0]>pixelCount/a[1])return -1;Image r;r.width=a[0];r.height=a[1];if(!r.bitmap.allocate(r.width,r.height))return -1;for(int i=0;i<r.width*r.height;i++)r.bitmap.data()[i]=uint32_t(pixels[i])|(a[2]?0:0xff000000u);return add(r);}
    if(op==18){Bitmap part=region(a[0],a[3],a[4],a[5],a[6]);if(part.empty())return -1;for(int y=0;y<a[6];y++){int64_t start=int64_t(a[1])+int64_t(y)*a[2];if(start<0||start+a[5]>pixelCount)return -1;memcpy(pixels+int(start),part.row(y),a[5]*4);}return 0;}
    if(op==19){eraseImage(a[0]);return 0;}
    if((op>=20&&op<=29)||op==31||op==32){drawCommand(op,a,text);return 0;}
    if(op==30){if(a[5]<1||a[6]<1)return 0;int64_t size=int64_t(a[5])*a[6]*4;if(size>16*1024*1024)return -1;for(int y=0;y<a[6];y++){int64_t at=int64_t(a[1])+int64_t(y)*a[2];if(at<0||at+a[5]>pixelCount)return -1;}uint64_t key=uint64_t(unsigned(a[5]))<<32|unsigned(a[6]);int id=rgbTiles_.count(key)?rgbTiles_[key]:0;if(!id){while(!rgbTiles_.empty()&&(rgbTiles_.size()>=4||rgbBytes_+size>2*1024*1024)){std::map<uint64_t,int>::iterator old=rgbTiles_.begin();Image* r=image(old->second);if(r)rgbBytes_-=r->bitmap.size();eraseImage(old->second);rgbTiles_.erase(old);}Image r;r.width=a[5];r.height=a[6];r.mutableImage=true;if(!r.bitmap.allocate(r.width,r.height))return -1;id=add(r);if(size<=2*1024*1024){rgbTiles_[key]=id;rgbBytes_+=int(size);}}Image* r=image(id);for(int y=0;y<r->height;y++){int at=int(int64_t(a[1])+int64_t(y)*a[2]);for(int x=0;x<r->width;x++)r->bitmap.row(y)[x]=uint32_t(pixels[at+x])|(a[7]?0:0xff000000u);}++r->version;for(int y=0;y<r->height;y+=512)for(int x=0;x<r->width;x+=512)r->pageVersions[(y/512<<16)|x/512]=r->version;drawRegion(id,0,0,r->width,r->height,0,a[3],a[4]);if(size>2*1024*1024)eraseImage(id);return 0;}
    if(op==33)return platform_.textWidth(text,a[0],(a[1]&1)!=0);
    if(op==35||op==39){Image* r=image(a[0]);if(!r||r->mutableImage)return -1;battleImages_.insert(a[0]);if(op==35){if(pixelCount%4||pixelCount>2048)return -1;for(int i=0;i<pixelCount;i+=4){Rect b(pixels[i],pixels[i+1],pixels[i+2],pixels[i+3]);if(!b.w||!b.h)continue;if(b.x<0||b.y<0||b.w<1||b.h<1||b.w>512||b.h>512||b.x>r->width-b.w||b.y>r->height-b.h)return -1;uint64_t key=frameKey(b.x,b.y,b.w,b.h);if(!r->regions.count(key)){r->regions[key]=r->frames.size();r->frames.push_back(b);}}}else if(r->frames.empty()){int page=GUNNY_WIDTH==320?256:512;for(int y=0;y<r->height;y+=page)for(int x=0;x<r->width;x+=page)r->frames.push_back(Rect(x,y,minimum(page,r->width-x),minimum(page,r->height-y)));}return op==35?int(r->frames.size()):0;}
    if(op==36||op==38){if(platform_.uiThread())renderer_->flush();battleImages_.clear();pendingWarm_.clear();for(std::map<int,Image>::iterator i=images_.begin();i!=images_.end();++i)i->second.rawOffsets.clear();prepared_.resize(0);preparedSize_=0;preparingFrom_=op==36?nextImage_:-1;if(testing)trace("preload_begin from="+number(preparingFrom_));return 0;}
    if(op==37){int started=clock.elapsed();for(std::map<int,Image>::iterator i=images_.begin();i!=images_.end();++i){Image& r=i->second;if(r.mutableImage||!battleImages_.count(i->first)||r.frames.empty())continue;if(clock.elapsed()-started>=800||!prepare(i->first))break;}preparingFrom_=-1;if(prepared_.isOpen())prepared_.flush();trace("battle_assets_ready raw_KiB="+number(preparedSize_/1024));return 0;}
    if(op==45){dialogPending_=true;platform_.requestDialog();return 0;}if(op==46){platform_.requestStop(0);return 0;}
    if(op==50){if(text.empty()||text.size()>128)return -1;std::string path=profile+'/'+percent(utf8(text));if(!exists(path)&&(!a[0]||!makeDirectory(path)))return -1;std::vector<std::string> backups=directory(path,"*.rec.bak");for(size_t i=0;i<backups.size();i++){std::string file=path+'/'+backups[i],original=file.substr(0,file.size()-4);if(!exists(original)&&!renameFile(file,original))return -1;}int id=nextStore_++;stores_[id]=path;return id;}
    if(op==51)return records(a[0]).size();if(op==52){std::vector<std::string> list=records(a[0]);int largest=0;for(size_t i=0;i<list.size();i++)largest=maximum(largest,atoi(list[i].c_str()));return largest+1;}
    if(op==53||op==54){Bytes data;if(!readRecord(a[0],a[1],data))return -1;if(op==54){if(data.size()>unsigned(byteCount))return -1;if(!data.empty())memcpy(bytes,&data[0],data.size());}return data.size();}
    if(op==55){if(a[2]<0||a[3]<0||a[2]>byteCount-a[3])return -1;return writeRecord(a[0],a[1],bytes?bytes+a[2]:0,a[3])?0:-1;}
    if(op==56)return removeFile(record(a[0],a[1]))?0:-1;
    if(op==57){std::string path=profile+'/'+percent(utf8(text));std::vector<std::string> entries=directory(path,"*");for(size_t i=0;i<entries.size();i++)if(!removeFile(path+'/'+entries[i]))return -1;return removeDirectory(path)?0:-1;}
    if(op==58){storeNames_=directory(profile,"*",true);return storeNames_.size();}if(op==59){stores_.erase(a[0]);return 0;}
    if(op==60){wantedMusic_=utf8(text);musicPending_=true;requestedAt_=int(clock.elapsed());platform_.wakeServices();return 0;}
    if(op==61){tonePending_=a[0];platform_.wakeServices();return 0;}if(op==62){musicLevel_=clamp(a[0],0,100);toneLevel_=clamp(a[1],0,100);levelsPending_=true;platform_.wakeServices();return 0;}
    if(op==66){pendingEffects_.clear();clearEffects_=true;platform_.wakeServices();return 0;}if(op==67){std::string name=utf8(text);if(toneLevel_>0&&pendingEffects_.size()<8&&(name.find("sfx-")==0||name.find("ui-sfx-")==0||name.find("wfx-")==0)&&name.find("/")==std::string::npos&&name.find("\\")==std::string::npos){pendingEffects_.push_back(name);if(testing&&(a[0]>=170&&a[0]<=173||a[0]>=600&&a[0]<700))trace("native_pet_sound cue="+number(a[0])+" asset="+name);}platform_.wakeServices();return 0;}
    if(op==63)return text.empty()||clock.elapsed()-requestedAt_>=4000||(playingMusic_==utf8(text)&&gunnyMusicReady())?1:0;if(op==64){gunnyPrepareTone();return 0;}
    if(op==65){vibrationDuration_=clamp(a[0],0,1000);vibrationIntensity_=clamp(a[1],0,100);vibrationPending_=true;platform_.wakeServices();return 0;}
    if(op==86&&testing){Image* r=image(a[0]);if(r)discardDecoded(*r);renderer_->evict(a[0]);return 0;}if(op==87){if(testing)trace("decode_counter "+number(int(decodes)));return int(decodes);}
    if(op==89)return renderer_->preparePow(a[0],a[1])?1:0;if(op==88)return renderer_->pow(a[0]!=0,a[1],a[2],a[3],a[4],a[5],a[6])?1:0;
    if(op==92||op==93){if(!testing||!painting)return -1;Bitmap frame=snapshot();Bytes data(frame.width*frame.height*4);for(int y=0;y<frame.height;y++)memcpy(&data[y*frame.width*4],frame.row(y),frame.width*4);if(op==93){reference_.swap(data);return 0;}bool equal=data==reference_;reference_.clear();return equal?0:-1;}
    if(op==96){if(!testing||!painting)return -1;Bitmap frame=snapshot();Bitmap* ref=decode(a[0]);if(!ref||ref->width!=frame.width||ref->height!=frame.height)return -1;int different=0;for(int y=0;y<frame.height;y++)for(int x=0;x<frame.width;x++)if((frame.row(y)[x]&0xffffff)!=(ref->row(y)[x]&0xffffff))++different;if(different)trace("native_pixel_mismatch "+number(different));return different;}
    trace("unknown_native_op "+number(op));return -1;
}
const unsigned short* Host::text(int op,int id,const Text&,int* length){PureLock lock(mutex);TUint thread=TUint(RThread().Id());ReturnText* result=0;for(int i=0;i<32;i++)if(returns_[i].thread==thread){result=&returns_[i];break;}if(!result)for(int i=0;i<32;i++)if(!returns_[i].thread){result=&returns_[i];result->thread=thread;break;}if(!result){*length=0;return 0;}std::string value;if(op==70){int e=gunnyTcpError();if(e)value="Symbian TCP error "+number(e);}else if(op==80)value=online;else if(op==81)value=role;else if(op==58&&id>=0&&unsigned(id)<storeNames_.size())value=unpercent(storeNames_[id]);else if(op==60)value="Symbian native MMF: "+playingMusic_+" music="+number(gunnyMusicError())+" sfx="+number(gunnyEffectsError());result->text=utf16(value);*length=result->text.size();return result->text.data();}
}
extern "C" int gunny_host_call(int op,int* a,int n,signed char* b,int nb,int* p,int np,const unsigned short* t,int nt){return Gunny::host?Gunny::host->command(op,a,n,b,nb,p,np,t&&nt>0?Gunny::Text(t,t+nt):Gunny::Text()):-1;}
extern "C" const unsigned short* gunny_host_text(int op,int id,const unsigned short* t,int n,int* length){if(!Gunny::host){*length=0;return 0;}return Gunny::host->text(op,id,t&&n>0?Gunny::Text(t,t+n):Gunny::Text(),length);}
extern "C" void gunny_startup_trace(const char* stage){Gunny::trace(stage);}
