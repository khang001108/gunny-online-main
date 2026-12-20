#include "pure_host.h"
#include "pure_pow.h"
#ifndef GUNNY_SOFTWARE
#include <GLES2/gl2.h>
#include <stddef.h>
namespace Gunny {
class GpuRenderer:public Renderer {
    Host& host_;Platform& platform_;GLuint program_,white_,batchTexture_,vertexBuffer_;int position_,uv_,color_,bytes_;bool arrays_,scissor_,emulator_;Rect batchClip_,appliedClip_;PurePowZoom pow_;
    struct Vertex {GLfloat x,y,u,v,r,g,b,a;};std::vector<Vertex> batch_;
    struct Key {int id;uint64_t region;bool frame;bool operator<(const Key& b)const{return id!=b.id?id<b.id:frame!=b.frame?frame<b.frame:region<b.region;}};
    struct Texture {GLuint id;int bytes;uint64_t used,version;bool pinned;};std::map<Key,Texture> textures_;
    void useProgram(){for(int i=0;i<8;i++)glDisableVertexAttribArray(i);glUseProgram(program_);glUniform1i(glGetUniformLocation(program_,"image"),0);glBindBuffer(GL_ARRAY_BUFFER,0);glEnableVertexAttribArray(position_);glEnableVertexAttribArray(uv_);glEnableVertexAttribArray(color_);arrays_=scissor_=false;}
    void trim(int incoming){for(std::map<Key,Texture>::iterator i=textures_.begin();i!=textures_.end();){if(!host_.image(i->first.id)){flush();glDeleteTextures(1,&i->second.id);bytes_-=i->second.bytes;textures_.erase(i++);}else{if(i->second.pinned&&!host_.image(i->first.id)->rawOffsets.count(i->first.region))i->second.pinned=false;++i;}}while(!textures_.empty()&&bytes_+incoming>8*1024*1024){std::map<Key,Texture>::iterator old=textures_.begin();for(std::map<Key,Texture>::iterator i=textures_.begin();i!=textures_.end();++i)if((old->second.pinned&&!i->second.pinned)||(old->second.pinned==i->second.pinned&&i->second.used<old->second.used))old=i;flush();glDeleteTextures(1,&old->second.id);bytes_-=old->second.bytes;textures_.erase(old);}}
    static bool drainGlErrors(){for(int i=0;i<8;i++)if(glGetError()==GL_NO_ERROR)return true;return false;}
    GLuint texture(int id,int x,int y,int w,int h,bool frame){Image* r=host_.image(id);if(!r)return 0;Key key={id,frameKey(x,y,w,h),frame};unsigned page=(y/512<<16)|x/512;uint64_t version=r->pageVersions.count(page)?r->pageVersions[page]:0;std::map<Key,Texture>::iterator old=textures_.find(key);if(old!=textures_.end()&&old->second.version==version){old->second.used=++host_.serial;return old->second.id;}Bitmap part=host_.region(id,x,y,w,h);if(part.empty())return 0;PerfSpan time(host_.clock,host_.textureUs);Bytes rgba(w*h*4);for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++){uint32_t c=part.row(yy)[xx];unsigned char* p=&rgba[((h-1-yy)*w+xx)*4];p[0]=static_cast<unsigned char>(c>>16);p[1]=static_cast<unsigned char>(c>>8);p[2]=static_cast<unsigned char>(c);p[3]=static_cast<unsigned char>(c>>24);}host_.uploads+=rgba.size();if(old!=textures_.end()){flush();glBindTexture(GL_TEXTURE_2D,old->second.id);if(!drainGlErrors()){++host_.gpuFailures;return 0;}glTexSubImage2D(GL_TEXTURE_2D,0,0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,&rgba[0]);if(glGetError()==GL_NO_ERROR){old->second.version=version;old->second.used=++host_.serial;return old->second.id;}++host_.gpuFailures;glDeleteTextures(1,&old->second.id);bytes_-=old->second.bytes;textures_.erase(old);}
        trim(w*h*4);flush();Texture value;value.bytes=w*h*4;value.version=version;value.used=++host_.serial;value.pinned=w*h<=64*64&&r->rawOffsets.count(frameKey(x,y,w,h));if(!drainGlErrors()){++host_.gpuFailures;return 0;}glGenTextures(1,&value.id);glBindTexture(GL_TEXTURE_2D,value.id);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);glPixelStorei(GL_UNPACK_ALIGNMENT,1);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,&rgba[0]);if(glGetError()!=GL_NO_ERROR){glDeleteTextures(1,&value.id);++host_.gpuFailures;return 0;}textures_[key]=value;bytes_+=value.bytes;return value.id;
    }
    static void transform(float x,float y,int w,int h,int tr,float& dx,float& dy){switch(tr){case 1:dx=x;dy=h-y;break;case 2:dx=w-x;dy=y;break;case 3:dx=w-x;dy=h-y;break;case 4:dx=y;dy=x;break;case 5:dx=h-y;dy=x;break;case 6:dx=y;dy=w-x;break;case 7:dx=h-y;dy=w-x;break;default:dx=x;dy=y;}}
    bool visibleTile(int x,int y,int w,int h,int tr,int tx,int ty,int fullw,int fullh)const{
        float ax,ay,bx,by;transform(tx,ty,fullw,fullh,tr,ax,ay);transform(tx+w,ty+h,fullw,fullh,tr,bx,by);
        Rect dest(x+int(minimum(ax,bx)),y+int(minimum(ay,by)),int(maximum(ax,bx)-minimum(ax,bx)),int(maximum(ay,by)-minimum(ay,by)));
        return !host_.state.clip.intersect(dest).empty();
    }
    void quad(GLuint texture,float x,float y,float w,float h,int tr,int tx,int ty,int fullw,int fullh,uint32_t color,float u0=0,float v0=1,float u1=1,float v1=0){if(!host_.painting||!texture||host_.state.clip.empty())return;if(batchTexture_!=texture||batchClip_!=host_.state.clip||batch_.size()>4096){flush();batchTexture_=texture;batchClip_=host_.state.clip;}const int order[]={0,1,2,0,2,3};const float cx[]={0,w,w,0},cy[]={0,0,h,h},u[]={u0,u1,u1,u0},v[]={v0,v0,v1,v1};Vertex corners[4];float r=((color>>16)&255)/255.f,g=((color>>8)&255)/255.f,b=(color&255)/255.f,a=(color>>24)/255.f;for(int i=0;i<4;i++){float dx,dy;transform(cx[i]+tx,cy[i]+ty,fullw,fullh,tr,dx,dy);Vertex p={x+dx,y+dy,u[i],v[i],r,g,b,a};corners[i]=p;}for(int i=0;i<6;i++)batch_.push_back(corners[order[i]]);}
public:
    GpuRenderer(Host& h,Platform& p):host_(h),platform_(p),program_(0),white_(0),batchTexture_(0),vertexBuffer_(0),bytes_(0),arrays_(false),scissor_(false),emulator_(false){batch_.reserve(4104);}
    ~GpuRenderer(){flush();pow_.release();for(std::map<Key,Texture>::iterator i=textures_.begin();i!=textures_.end();++i)glDeleteTextures(1,&i->second.id);if(vertexBuffer_)glDeleteBuffers(1,&vertexBuffer_);if(white_)glDeleteTextures(1,&white_);if(program_)glDeleteProgram(program_);}
    bool initialize(){const char* vs="attribute vec2 position;attribute vec2 texcoord;attribute vec4 color;varying mediump vec2 uv;varying lowp vec4 rgba;void main(){uv=texcoord;rgba=color;gl_Position=vec4(position.x/320.0-1.0,1.0-position.y/240.0,0.0,1.0);}";const char* fs="precision mediump float;varying mediump vec2 uv;varying lowp vec4 rgba;uniform sampler2D image;void main(){gl_FragColor=texture2D(image,uv)*rgba;}";GLuint shaders[]={glCreateShader(GL_VERTEX_SHADER),glCreateShader(GL_FRAGMENT_SHADER)};const char* sources[]={vs,fs};bool ok=true;for(int i=0;i<2;i++){GLint length=strlen(sources[i]);glShaderSource(shaders[i],1,&sources[i],&length);glCompileShader(shaders[i]);GLint success;glGetShaderiv(shaders[i],GL_COMPILE_STATUS,&success);if(!success){char log[2048]={0};glGetShaderInfoLog(shaders[i],2047,0,log);trace(log);ok=false;}}if(ok){program_=glCreateProgram();glAttachShader(program_,shaders[0]);glAttachShader(program_,shaders[1]);glLinkProgram(program_);GLint linked;glGetProgramiv(program_,GL_LINK_STATUS,&linked);ok=linked!=0;}for(int i=0;i<2;i++)glDeleteShader(shaders[i]);if(!ok)return false;glGenBuffers(1,&vertexBuffer_);position_=glGetAttribLocation(program_,"position");uv_=glGetAttribLocation(program_,"texcoord");color_=glGetAttribLocation(program_,"color");unsigned char white[]={255,255,255,255};glGenTextures(1,&white_);glBindTexture(GL_TEXTURE_2D,white_);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,1,1,0,GL_RGBA,GL_UNSIGNED_BYTE,white);glViewport(0,0,GUNNY_WIDTH,GUNNY_HEIGHT);const char* renderer=reinterpret_cast<const char*>(glGetString(GL_RENDERER));emulator_=renderer&&strstr(renderer,"EKA2L1");trace(std::string("native_direct_gles2 ")+(renderer?renderer:"unknown"));return true;}
    void begin(){trim(0);useProgram();glActiveTexture(GL_TEXTURE0);glDisable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);glDisable(GL_DITHER);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);glDisable(GL_SCISSOR_TEST);glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT);batchTexture_=0;}
    void end(){flush();}void flush(){if(batch_.empty())return;glBindTexture(GL_TEXTURE_2D,batchTexture_);if(!scissor_){glEnable(GL_SCISSOR_TEST);scissor_=true;appliedClip_=Rect();}if(appliedClip_!=batchClip_){glScissor(batchClip_.x,GUNNY_HEIGHT-batchClip_.y-batchClip_.h,batchClip_.w,batchClip_.h);appliedClip_=batchClip_;}// Stream vertices into driver-owned storage. Never retain pointers into a
        // cleared/reused C++ vector across draws on the physical E6 driver.
        if(emulator_){
            // EKA2L1's GLES bridge retains its client-array compatibility path.
            glBindBuffer(GL_ARRAY_BUFFER,0);
            glVertexAttribPointer(position_,2,GL_FLOAT,GL_FALSE,sizeof(Vertex),&batch_[0].x);
            glVertexAttribPointer(uv_,2,GL_FLOAT,GL_FALSE,sizeof(Vertex),&batch_[0].u);
            glVertexAttribPointer(color_,4,GL_FLOAT,GL_FALSE,sizeof(Vertex),&batch_[0].r);
        }else{
            glBindBuffer(GL_ARRAY_BUFFER,vertexBuffer_);
            glBufferData(GL_ARRAY_BUFFER,batch_.size()*sizeof(Vertex),&batch_[0],GL_STREAM_DRAW);
            glVertexAttribPointer(position_,2,GL_FLOAT,GL_FALSE,sizeof(Vertex),reinterpret_cast<const void*>(offsetof(Vertex,x)));
            glVertexAttribPointer(uv_,2,GL_FLOAT,GL_FALSE,sizeof(Vertex),reinterpret_cast<const void*>(offsetof(Vertex,u)));
            glVertexAttribPointer(color_,4,GL_FLOAT,GL_FALSE,sizeof(Vertex),reinterpret_cast<const void*>(offsetof(Vertex,r)));
        }
        glDrawArrays(GL_TRIANGLES,0,batch_.size());
        batch_.clear();++host_.draws;}
    void draw(int id,int sx,int sy,int w,int h,int tr,int x,int y){if(host_.state.clip.intersect(Rect(x,y,tr>=4?h:w,tr>=4?w:h)).empty())return;Image* r=host_.image(id);if(!r||w<=0||h<=0||sx<0||sy<0||sx>r->width-w||sy>r->height-h)return;if(r->regions.count(frameKey(sx,sy,w,h))){quad(texture(id,sx,sy,w,h,true),x,y,w,h,tr,0,0,w,h,0xffffffffu);return;}for(int yy=sy;yy<sy+h;){int by=yy/512*512,th=minimum(512,r->height-by),bottom=minimum(sy+h,by+th);for(int xx=sx;xx<sx+w;){int bx=xx/512*512,tw=minimum(512,r->width-bx),right=minimum(sx+w,bx+tw);if(visibleTile(x,y,right-xx,bottom-yy,tr,xx-sx,yy-sy,w,h))quad(texture(id,bx,by,tw,th,false),x,y,right-xx,bottom-yy,tr,xx-sx,yy-sy,w,h,0xffffffffu,float(xx-bx)/tw,1.f-float(yy-by)/th,float(right-bx)/tw,1.f-float(bottom-by)/th);xx=right;}yy=bottom;}}
    void rectangle(int x,int y,int w,int h,uint32_t color){quad(white_,x,y,w,h,0,0,0,w,h,color);}
    void evict(int id){flush();for(std::map<Key,Texture>::iterator i=textures_.begin();i!=textures_.end();){if(i->first.id==id){bytes_-=i->second.bytes;glDeleteTextures(1,&i->second.id);textures_.erase(i++);}else ++i;}}
    void warm(int id){
        // Raw asset preloading remains in Host::prepare. Upload lazily on the
        // render thread: eager uploading every battle sprite in one callback
        // can stall the low-memory E6 and churn the 16 MiB texture cache.
        (void)id;
    }
    bool preparePow(int w,int h){flush();bool ok=pow_.prepare(w,h);if(ok)pow_.draw(false,0,0,0,0,0,0);useProgram();return ok;}
    bool pow(bool capture,int phase,int dark,int x,int y,int left,int top){flush();glDisableVertexAttribArray(position_);glDisableVertexAttribArray(uv_);glDisableVertexAttribArray(color_);bool ok=pow_.draw(capture,phase,dark,x,y,left,top);useProgram();return ok;}
    Bitmap snapshot(){flush();Bitmap out(GUNNY_WIDTH,GUNNY_HEIGHT);if(out.empty())return out;glReadPixels(0,0,GUNNY_WIDTH,GUNNY_HEIGHT,GL_RGBA,GL_UNSIGNED_BYTE,out.data());for(int y=0;y<GUNNY_HEIGHT/2;y++)for(int x=0;x<GUNNY_WIDTH;x++){uint32_t a=out.row(y)[x],b=out.row(GUNNY_HEIGHT-1-y)[x];out.row(y)[x]=(b&0xff00ff00u)|((b&255)<<16)|((b>>16)&255);out.row(GUNNY_HEIGHT-1-y)[x]=(a&0xff00ff00u)|((a&255)<<16)|((a>>16)&255);}return out;}
    int bytes()const{return bytes_;}
};
Renderer* createRenderer(Host& host,Platform& platform){return new GpuRenderer(host,platform);}
}
#endif
