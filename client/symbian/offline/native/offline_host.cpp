#ifndef _WIN32_WINNT
#define _WIN32_WINNT 0x0501
#endif
#include "offline_host.h"
#include "host_api.h"
#include "game_keys.h"
#include "native_sound.h"
#include "native_network.h"
#include <QtCore/QThread>
#include <QtCore/QThreadStorage>
#include <QtCore/QMutexLocker>
#include <QtCore/QDir>
#include <QtCore/QFileInfo>
#include <QtCore/QBuffer>
#include <QtCore/QDataStream>
#include <QtCore/QCryptographicHash>
#include <QtCore/QDebug>
#include <QtCore/QTextCodec>
#include <QtCore/QUrl>
#include <QtGui/QApplication>
#include <QtGui/QImageReader>
#include <QtGui/QPainter>
#include <QtGui/QKeyEvent>
#include <QtGui/QFocusEvent>
#include <QtGui/QInputMethodEvent>
#ifdef Q_OS_SYMBIAN
#include <qsymbianevent.h>
#include <w32std.h>
#include <e32keys.h>
#endif
#include <QtGui/QMouseEvent>
#include <QtGui/QCloseEvent>
#include <QtGui/QMessageBox>
#include <QtGui/QInputDialog>
#include <QtGui/QFileDialog>
#include <QtGui/QDesktopWidget>
#include "native_keyboard.h"
#include "symbian_audio.h"
#ifndef Q_OS_SYMBIAN
#include <phonon/MediaObject>
#include <phonon/AudioOutput>
#include <phonon/Path>
#endif
#include <algorithm>
#include <cstring>
#include <cstdlib>
#if defined(Q_OS_SYMBIAN) && !defined(GUNNY_SOFTWARE)
#include <GLES2/gl2.h>
#endif
#ifdef Q_OS_WIN
#include <windows.h>
#include <stdio.h>
static LONG WINAPI nativeFault(EXCEPTION_POINTERS* error){
    if(error->ExceptionRecord->ExceptionCode==EXCEPTION_ACCESS_VIOLATION||error->ExceptionRecord->ExceptionCode==EXCEPTION_STACK_OVERFLOW){
        fprintf(stderr,"NATIVE_FAULT code=%08lx pc=%08lx sp=%08lx bp=%08lx\n",error->ExceptionRecord->ExceptionCode,error->ContextRecord->Eip,error->ContextRecord->Esp,error->ContextRecord->Ebp);fflush(stderr);
    }return EXCEPTION_CONTINUE_SEARCH;
}
#endif
#ifndef GL_CLAMP_TO_EDGE
#define GL_CLAMP_TO_EDGE 0x812f
#endif

static OfflineHost* host=0;
extern "C" void gunny_startup_trace(const char* stage){qDebug()<<stage;}
static QThreadStorage<QString*> resultTexts;
#ifndef Q_OS_SYMBIAN
static Phonon::MediaObject* music=0;
#endif
static const int CPU_BUDGET=8*1024*1024,GPU_BUDGET=16*1024*1024;
static qint64 elapsedNs(const PlatformElapsedClock& timer){
#if defined(Q_OS_SYMBIAN) || QT_VERSION >= 0x040800
    return timer.nsecsElapsed();
#else
    return timer.elapsed()*1000000;
#endif
}
static QGLFormat nativeFormat(){QGLFormat f;f.setVersion(2,0);f.setDoubleBuffer(true);f.setDepth(false);f.setStencil(false);f.setAlpha(false);f.setSampleBuffers(false);f.setSwapInterval(1);return f;}
struct NextFrame {
    PlatformTimer& timer;const PlatformClock& clock;const int& deadline;
    NextFrame(PlatformTimer& t,const PlatformClock& c,const int& d):timer(t),clock(c),deadline(d){}
    ~NextFrame(){timer.start(int(qBound<qint64>(1,qint64(deadline)-clock.elapsed(),100)));}
};

static QString formText(int part,int index=0,const QString* input=0) {
    ushort buffer[8192];int n=gunny_form_text(part,index,input?input->utf16():0,input?input->size():0,buffer,8192);
    return QString::fromUtf16(buffer,n);
}
extern "C" int gunny_host_call(int op,int* args,int count,signed char* bytes,int bytesLength,int* pixels,int pixelsLength,const unsigned short* text,int length) {
    if(op==99)return 0;
    if(op>=70&&op<=75)return gunnyNetwork(op,args,count,bytes,bytesLength,QString::fromUtf16(text,length));
    if(!host)return -1;
    return host->command(op,args,count,bytes,bytesLength,pixels,pixelsLength,QString::fromUtf16(text,length));
}
extern "C" const unsigned short* gunny_host_text(int op,int handle,const unsigned short* text,int length,int* resultLength) {
    if(!resultTexts.hasLocalData())resultTexts.setLocalData(new QString());QString& resultText=*resultTexts.localData();
    resultText=op==70?gunnyNetworkError():host?host->text(op,handle,QString::fromUtf16(text,length)):QString();*resultLength=resultText.size();return resultText.utf16();
}
extern "C" void gunny_host_loop() {
    gunny_startup_trace("native_event_loop");
    if(!host)return;
#ifdef Q_OS_SYMBIAN
    host->showFullScreen();
    host->setFocus(Qt::OtherFocusReason);
#else
    host->show();
#endif
    int result=qApp->exec();host->finishLogs();
    // JCGO's threaded shutdown calls exit(0), so propagate test/UI failures
    // and flush native buffered diagnostics before returning to that runtime.
    if(result)exit(result);
}

OfflineHost::OfflineHost(const AssetStore& assets,const QString& profile):NativeSurface(nativeFormat()),assets_(assets),profile_(profile),nextImage_(1),nextFile_(1),nextStore_(1),serial_(0),cpuBytes_(0),gpuBytes_(0),ready_(false),painting_(false),dialogPending_(false),white_(0),batchTexture_(0),nextTick_(0),frames_(0),reportAt_(0),lastMode_(-1),hostMutex_(QMutex::Recursive) {
#if defined(Q_OS_SYMBIAN) && !defined(GUNNY_SOFTWARE)
    nativeProgram_=0;
#endif
    calls_=draws_=decodes_=uploads_=0;tickNs_=paintNs_=presentNs_=lastTickNs_=0;ticks_=primitiveBytes_=rgbBytes_=rgbLastUse_=rendered_=fxFrames_=0;pixelsChecked_=fxPrepared_=legacyEffects=false;
#ifndef Q_OS_SYMBIAN
    audioOutput_=0;
#endif
    musicLevel_=100;toneLevel_=65;audioRequestedAt_=0;
    preparingFrom_=-1;pinnedBytes_=0;preparedFile_.setFileTemplate(profile_+"/native-combat-cache/frame-XXXXXX.raw");
    host=this;smokeStage=pcTestSeconds=0;smokeAt_=500;failed=runAudit=false;auditIndex_=auditPhase_=0;setWindowTitle("Gunny - Symbian C++ Offline");setFixedSize(640,480);setFocusPolicy(Qt::StrongFocus);setAutoFillBackground(false);setAttribute(Qt::WA_OpaquePaintEvent);
    QDir().mkpath(profile_);
    setAttribute(Qt::WA_InputMethodEnabled,false); // game uses its own inline editor
    keyTrace_=QFileInfo(profile_+"/keyboard-debug.on").exists();
    if(keyTrace_)PlatformFile::remove(profile_+"/keyboard-debug.log");
    QDir cache(profile_+"/native-combat-cache");QDir().mkpath(cache.path());
    QStringList stale=cache.entryList(QStringList()<<"frame-*.raw",QDir::Files);
    for(int i=0;i<stale.size();i++)cache.remove(stale[i]);
#ifdef Q_OS_SYMBIAN
    timer_.callback(timerCallback,this);
#else
    connect(&timer_,SIGNAL(timeout()),this,SLOT(tick()));timer_.setSingleShot(true);
#endif
    clock_.start();timer_.start(1);
}
void OfflineHost::timerCallback(void* self){static_cast<OfflineHost*>(self)->tick();}
OfflineHost::~OfflineHost(){timer_.stop();if(frameLog_.isOpen()){frameLog_.write(frameRows_);frameLog_.close();}gunnyNetworkCloseAll();gunnyStopTone();
#ifdef Q_OS_SYMBIAN
    gunnyMusicClose();
#endif
    makeCurrent();flush();powZoom_.release();for(QHash<quint64,NativeTexture>::iterator it=textures_.begin();it!=textures_.end();++it)glDeleteTextures(1,&it.value().id);if(white_)glDeleteTextures(1,&white_);
#ifdef Q_OS_SYMBIAN
    if(nativeProgram_)glDeleteProgram(nativeProgram_);
#endif
    qDeleteAll(files_);host=0;}
bool OfflineHost::openFrameLog(const QString& path){frameLog_.setFileName(path);if(!frameLog_.open(QIODevice::WriteOnly|QIODevice::Truncate))return false;frameLog_.write("frame,elapsed_ms,effects,tick_ms,paint_ms,draws,decodes,upload_bytes\n");return true;}
void OfflineHost::finishLogs(){timer_.stop();if(frameLog_.isOpen()){frameLog_.write(frameRows_);frameRows_.clear();frameLog_.flush();frameLog_.close();}}
int OfflineHost::addImage(const NativeImage& image){if(image.width<1||image.height<1||qint64(image.width)*image.height>32*1024*1024)return -1;int id=nextImage_++;images_.insert(id,image);return id;}
QImage* OfflineHost::decode(int id) {
    if(!images_.contains(id))return 0;NativeImage& r=images_[id];r.used=++serial_;
    if(r.image.isNull()){
        ++decodes_;
        if(!r.file.isEmpty()){AssetStream* f=assets_.stream(r.file,r.offset);if(f){{QImageReader reader(f,"PNG");r.image=reader.read();}delete f;}}
        else r.image=QImage::fromData(r.encoded,"PNG");
        if(r.image.isNull()){qWarning()<<"decode_failed"<<id<<r.file<<r.offset;return 0;}
        r.image=r.image.convertToFormat(QImage::Format_ARGB32);trimCpu(id);
    }
    return &r.image;
}
void OfflineHost::trimCpu(int keep){
    int total=0;for(QMap<int,NativeImage>::iterator i=images_.begin();i!=images_.end();++i)if(!i.value().mutableImage)total+=i.value().image.byteCount();
    while(total>CPU_BUDGET){QMap<int,NativeImage>::iterator old=images_.end();for(QMap<int,NativeImage>::iterator i=images_.begin();i!=images_.end();++i)if(i.key()!=keep&&!i.value().mutableImage&&!i.value().image.isNull()&&(!i.value().file.isEmpty()||!i.value().encoded.isEmpty())&&(old==images_.end()||i.value().used<old.value().used))old=i;
        if(old==images_.end())break;total-=old.value().image.byteCount();old.value().image=QImage();}
    cpuBytes_=total;
}
void OfflineHost::releaseImage(int id){images_.remove(id);/* GL deletion is deferred until a context is current. */}
void OfflineHost::changed(int id,const QRect& dirty){
    if(!images_.contains(id))return;NativeImage& r=images_[id];QRect area=dirty.intersected(state_.clip).intersected(QRect(0,0,r.width,r.height));if(area.isEmpty())return;
    ++r.version;for(int y=area.top()/512;y<=area.bottom()/512;y++)for(int x=area.left()/512;x<=area.right()/512;x++)r.pageVersions[(y<<16)|x]=r.version;
}

void OfflineHost::initializeGL(){
    ready_=false;textures_.clear();gpuBytes_=pinnedBytes_=0;batch_.clear();batchTexture_=0;
    const char* vs="attribute vec2 position;attribute vec2 texcoord;attribute vec4 color;varying vec2 uv;varying vec4 rgba;void main(){uv=texcoord;rgba=color;gl_Position=vec4(position.x/320.0-1.0,1.0-position.y/240.0,0.0,1.0);}";
    const char* fs="#ifdef GL_ES\nprecision mediump float;\n#endif\nvarying vec2 uv;varying vec4 rgba;uniform sampler2D image;void main(){gl_FragColor=texture2D(image,uv)*rgba;}";
#ifdef Q_OS_SYMBIAN
    // Qt4 splits GLSL into several source strings. Some emulated GLES drivers
    // lose those fragments; send one complete source while retaining the same
    // vertex math, sampling, blending and original pixels.
    GLuint shaders[2]={glCreateShader(GL_VERTEX_SHADER),glCreateShader(GL_FRAGMENT_SHADER)};
    const char* sources[2]={vs,fs};bool compiled=true;char message[2048];GLsizei written=0;
    for(int i=0;i<2;i++){
        GLint length=int(strlen(sources[i]));glShaderSource(shaders[i],1,&sources[i],&length);glCompileShader(shaders[i]);
        GLint ok=0;glGetShaderiv(shaders[i],GL_COMPILE_STATUS,&ok);
        if(!ok){glGetShaderInfoLog(shaders[i],sizeof(message),&written,message);error=QString::fromLatin1(message,written);compiled=false;}
    }
    if(compiled){nativeProgram_=glCreateProgram();for(int i=0;i<2;i++)glAttachShader(nativeProgram_,shaders[i]);glLinkProgram(nativeProgram_);
        GLint ok=0;glGetProgramiv(nativeProgram_,GL_LINK_STATUS,&ok);if(!ok){glGetProgramInfoLog(nativeProgram_,sizeof(message),&written,message);error=QString::fromLatin1(message,written);compiled=false;}}
    for(int i=0;i<2;i++)glDeleteShader(shaders[i]);
    if(!compiled){failed=true;qWarning()<<"native_shader_failed"<<error;return;}
    positionAttribute_=glGetAttribLocation(nativeProgram_,"position");uvAttribute_=glGetAttribLocation(nativeProgram_,"texcoord");colorAttribute_=glGetAttribLocation(nativeProgram_,"color");
#else
    shader_.removeAllShaders();if(!shader_.addShaderFromSourceCode(QGLShader::Vertex,vs)||!shader_.addShaderFromSourceCode(QGLShader::Fragment,fs)||!shader_.link()){error=shader_.log();failed=true;qWarning()<<error;return;}
    positionAttribute_=shader_.attributeLocation("position");uvAttribute_=shader_.attributeLocation("texcoord");colorAttribute_=shader_.attributeLocation("color");
#endif
    batch_.reserve(4104);
    glDisable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);glDisable(GL_DITHER);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
    unsigned char white[4]={255,255,255,255};glGenTextures(1,&white_);glBindTexture(GL_TEXTURE_2D,white_);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,1,1,0,GL_RGBA,GL_UNSIGNED_BYTE,white);
    ready_=true;qDebug()<<"native_offline_gpu"<<(const char*)glGetString(GL_RENDERER);
    PlatformFile log(profile_+"/performance.log");if(log.open(QIODevice::WriteOnly|QIODevice::Append)){
        log.write("\nrenderer=impact-frames-3 gpu=");log.write((const char*)glGetString(GL_RENDERER));log.write(" gl=");log.write((const char*)glGetString(GL_VERSION));log.write("\n");
    }
}
void OfflineHost::resizeGL(int w,int h){glViewport((w-640)/2,(h-480)/2,640,480);}
void OfflineHost::flush(){
    if(batch_.empty())return;glBindTexture(GL_TEXTURE_2D,batchTexture_);
    if(!scissorReady_){glEnable(GL_SCISSOR_TEST);scissorReady_=true;appliedClip_=QRect();}
    if(appliedClip_!=batchClip_){glScissor(batchClip_.x(),480-batchClip_.y()-batchClip_.height(),batchClip_.width(),batchClip_.height());appliedClip_=batchClip_;}
    if(!vertexArraysReady_){
#ifdef Q_OS_SYMBIAN
        glBindBuffer(GL_ARRAY_BUFFER,0);
        glVertexAttribPointer(positionAttribute_,2,GL_FLOAT,GL_FALSE,sizeof(NativeVertex),&batch_[0].x);glVertexAttribPointer(uvAttribute_,2,GL_FLOAT,GL_FALSE,sizeof(NativeVertex),&batch_[0].u);glVertexAttribPointer(colorAttribute_,4,GL_FLOAT,GL_FALSE,sizeof(NativeVertex),&batch_[0].r);
#else
        shader_.setAttributeArray(positionAttribute_,GL_FLOAT,&batch_[0].x,2,sizeof(NativeVertex));shader_.setAttributeArray(uvAttribute_,GL_FLOAT,&batch_[0].u,2,sizeof(NativeVertex));shader_.setAttributeArray(colorAttribute_,GL_FLOAT,&batch_[0].r,4,sizeof(NativeVertex));
#endif
        vertexArraysReady_=true;
    }
    ++draws_;glDrawArrays(GL_TRIANGLES,0,int(batch_.size()));
    batch_.clear();
}
static void transformPoint(float x,float y,int w,int h,int tr,float& dx,float& dy){switch(tr){case 1:dx=x;dy=h-y;break;case 2:dx=w-x;dy=y;break;case 3:dx=w-x;dy=h-y;break;case 4:dx=y;dy=x;break;case 5:dx=h-y;dy=x;break;case 6:dx=y;dy=w-x;break;case 7:dx=h-y;dy=w-x;break;default:dx=x;dy=y;}}
void OfflineHost::quad(GLuint tex,float x,float y,float w,float h,int tr,int tx,int ty,int fullw,int fullh,QRgb color,float u0,float v0,float u1,float v1){
    if(!painting_||!tex||state_.clip.isEmpty())return;
    if(batchTexture_!=tex||batchClip_!=state_.clip||batch_.size()>4096){flush();batchTexture_=tex;batchClip_=state_.clip;}
    const int order[6]={0,1,2,0,2,3};const float cx[4]={0,w,w,0},cy[4]={0,0,h,h},u[4]={u0,u1,u1,u0},v[4]={v0,v0,v1,v1};NativeVertex corners[4];
    const float red=qRed(color)/255.f,green=qGreen(color)/255.f,blue=qBlue(color)/255.f,alpha=qAlpha(color)/255.f;
    for(int i=0;i<4;i++){float dx,dy;transformPoint(cx[i]+tx,cy[i]+ty,fullw,fullh,tr,dx,dy);NativeVertex p={x+dx,y+dy,u[i],v[i],red,green,blue,alpha};corners[i]=p;}
    for(int i=0;i<6;i++)batch_.push_back(corners[order[i]]);
}
void OfflineHost::rect(float x,float y,float w,float h,QRgb color){quad(white_,x,y,w,h,0,0,0,int(w),int(h),color);}
void OfflineHost::trimGpu(int incoming){
    for(QHash<quint64,NativeTexture>::iterator i=textures_.begin();i!=textures_.end();){if(!images_.contains(i.value().source)){flush();gpuBytes_-=i.value().bytes;if(i.value().pinned)pinnedBytes_-=i.value().bytes;glDeleteTextures(1,&i.value().id);i=textures_.erase(i);}else ++i;}
    while(gpuBytes_+incoming>GPU_BUDGET&&!textures_.isEmpty()){
        QHash<quint64,NativeTexture>::iterator old=textures_.begin();for(QHash<quint64,NativeTexture>::iterator i=textures_.begin();i!=textures_.end();++i)if((old.value().pinned&&!i.value().pinned)||(old.value().pinned==i.value().pinned&&i.value().used<old.value().used))old=i;
        flush();gpuBytes_-=old.value().bytes;if(old.value().pinned)pinnedBytes_-=old.value().bytes;glDeleteTextures(1,&old.value().id);textures_.erase(old);
    }
}
void OfflineHost::evictPreparedTest(int id){
    flush();for(QHash<quint64,NativeTexture>::iterator i=textures_.begin();i!=textures_.end();){
        if(i.value().source==id){gpuBytes_-=i.value().bytes;if(i.value().pinned)pinnedBytes_-=i.value().bytes;glDeleteTextures(1,&i.value().id);i=textures_.erase(i);}else ++i;
    }
}
static quint64 frameKey(int x,int y,int w,int h){return (quint64(quint16(x))<<48)|(quint64(quint16(y))<<32)|(quint64(quint16(w))<<16)|quint16(h);}
GLuint OfflineHost::texture(int id,int x,int y,int w,int h,int frame){
    QMap<int,NativeImage>::iterator source=images_.find(id);if(source==images_.end())return 0;
    const quint64 key=frame<0?(quint64(quint32(id))<<32)|(quint32(y/512)<<16)|quint32(x/512):(quint64(1)<<63)|(quint64(quint32(id))<<32)|quint32(frame);
    const quint64 version=source.value().pageVersions.value((y/512<<16)|(x/512),0);
    QHash<quint64,NativeTexture>::iterator found=textures_.find(key);
    if(found!=textures_.end()&&found.value().version==version){found.value().used=++serial_;return found.value().id;}
    QImage part=preparedRegion(id,x,y,w,h);if(part.isNull()){QImage* src=decode(id);if(!src)return 0;part=src->copy(x,y,w,h);}
    QImage gl=QGLWidget::convertToGLFormat(part);
    uploads_+=w*h*4;
    if(found!=textures_.end()){
        // Finish earlier users before updating a mutable page. Keep its storage
        // instead of allocating another texture for every version of terrain.
        flush();NativeTexture& t=found.value();glBindTexture(GL_TEXTURE_2D,t.id);glTexSubImage2D(GL_TEXTURE_2D,0,0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,gl.constBits());t.version=version;t.used=++serial_;return t.id;
    }
    trimGpu(w*h*4);flush();NativeTexture t;t.source=id;t.width=w;t.height=h;t.bytes=w*h*4;t.used=++serial_;t.version=version;
    // Attribute failures to this upload rather than a preceding Qt operation.
    while(glGetError()!=GL_NO_ERROR){}
    glGenTextures(1,&t.id);glBindTexture(GL_TEXTURE_2D,t.id);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);glPixelStorei(GL_UNPACK_ALIGNMENT,1);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,gl.constBits());
    if(glGetError()!=GL_NO_ERROR){glDeleteTextures(1,&t.id);qWarning()<<"texture_failed"<<w<<h;return 0;}
    t.pinned=source.value().preparedOffsets.contains(frameKey(x,y,w,h))&&w*h<=64*64&&pinnedBytes_+t.bytes<=512*1024;
    if(t.pinned)pinnedBytes_+=t.bytes;
    textures_.insert(key,t);gpuBytes_+=t.bytes;return t.id;
}
static QImage transformed(const QImage& src,int tr){
    if(!tr)return src;QImage out(tr>=4?src.height():src.width(),tr>=4?src.width():src.height(),QImage::Format_ARGB32);
    for(int y=0;y<src.height();y++)for(int x=0;x<src.width();x++){float dx,dy;transformPoint(x+0.5f,y+0.5f,src.width(),src.height(),tr,dx,dy);out.setPixel(int(dx),int(dy),src.pixel(x,y));}return out;
}
void OfflineHost::drawRegion(int image,int sx,int sy,int w,int h,int tr,int x,int y){
    if(state_.target){
        QImage part=preparedRegion(image,sx,sy,w,h);if(part.isNull()){QImage* src=decode(image);if(!src)return;part=src->copy(sx,sy,w,h);}
        if(tr)part=transformed(part,tr);
        QImage* dst=decode(state_.target);if(!dst)return;QPainter p(dst);p.setClipRect(state_.clip);p.drawImage(x,y,part);p.end();
        changed(state_.target,QRect(x,y,part.width(),part.height()));return;
    }
    int dw=tr>=4?h:w,dh=tr>=4?w:h;if(!state_.clip.intersects(QRect(x,y,dw,dh)))return;
    if(!images_.contains(image))return;const NativeImage& r=images_[image];
    QHash<quint64,int>::const_iterator frame=r.frameRegions.constFind(frameKey(sx,sy,w,h));
    if(frame!=r.frameRegions.constEnd()){
        quad(texture(image,sx,sy,w,h,frame.value()),x,y,w,h,tr,0,0,w,h,qRgb(255,255,255));return;
    }
    for(int yy=sy;yy<sy+h;){int by=yy/512*512,th=qMin(512,r.height-by),bottom=qMin(sy+h,by+th);
        for(int xx=sx;xx<sx+w;){int bx=xx/512*512,tw=qMin(512,r.width-bx),right=qMin(sx+w,bx+tw);
            quad(texture(image,bx,by,tw,th),x,y,right-xx,bottom-yy,tr,xx-sx,yy-sy,w,h,qRgb(255,255,255),float(xx-bx)/tw,1.f-float(yy-by)/th,float(right-bx)/tw,1.f-float(bottom-by)/th);xx=right;
        }yy=bottom;
    }
}
void OfflineHost::primitive(int op,int* a,const QString& text){
    const int x=a[1],y=a[2],w=a[3],h=a[4];QRgb color=0xff000000u|state_.color;
    if(!state_.target){
        if(op==21){rect(x,y,w,h,color);return;}
        if(op==22){rect(x,y,w+1,1,color);rect(x,y+h,w+1,1,color);rect(x,y,1,h+1,color);rect(x+w,y,1,h+1,color);return;}
        if(op==23){int dx=qAbs(w-x),dy=qAbs(h-y),sx=x<w?1:-1,sy=y<h?1:-1,err=dx-dy,px=x,py=y,run=x;for(;;){if(px==w&&py==h){rect(qMin(run,px),py,qAbs(px-run)+1,1,color);break;}int oldx=px,oldy=py,e=err*2;if(e>-dy){err-=dy;px+=sx;}if(e<dx){err+=dx;py+=sy;}if(py!=oldy){rect(qMin(run,oldx),oldy,qAbs(oldx-run)+1,1,color);run=px;}}return;}
        // Rare arcs, triangles and fallback text are rasterized into a tight tile.
        QRect bounds=op==31?QRect(x,y,qMax(1,QFontMetrics(QFont("Sans",state_.font)).width(text)+4),state_.font*2):op==28?QRect(QPoint(qMin(x,qMin(w,a[5])),qMin(y,qMin(h,a[6]))),QPoint(qMax(x,qMax(w,a[5])),qMax(y,qMax(h,a[6])))):QRect(x,y,w+1,h+1);
        if(bounds.width()<1||bounds.height()<1||!bounds.intersects(state_.clip))return;
        QString key=QString("%1:%2:%3:%4:%5:%6:%7:%8:%9").arg(op).arg(state_.color).arg(state_.font).arg(bounds.width()).arg(bounds.height()).arg(op==28?w-x:a[5]).arg(op==28?h-y:a[6]).arg(op==28?a[5]-x:0).arg(op==28?a[6]-y:0)+':'+text;
        if(primitiveTiles_.contains(key)){int id=primitiveTiles_.value(key);images_[id].used=++serial_;drawRegion(id,0,0,bounds.width(),bounds.height(),0,bounds.x(),bounds.y());return;}
        QImage tile(bounds.size(),QImage::Format_ARGB32);tile.fill(0);QPainter p(&tile);p.translate(-bounds.x(),-bounds.y());p.setPen(QColor(color));p.setBrush(op==24||op==26||op==28?QBrush(QColor(color)):Qt::NoBrush);QFont font("Sans");font.setPixelSize(state_.font);p.setFont(font);
        if(op==24||op==25)p.drawRoundedRect(x,y,w,h,a[5]/2.0,a[6]/2.0,Qt::AbsoluteSize);else if(op==26)p.drawPie(x,y,w,h,a[5]*16,a[6]*16);else if(op==27)p.drawArc(x,y,w,h,a[5]*16,a[6]*16);else if(op==28){QPolygon points;points<<QPoint(x,y)<<QPoint(w,h)<<QPoint(a[5],a[6]);p.drawPolygon(points);}else if(op==31)p.drawText(x,y+QFontMetrics(font).ascent(),text);p.end();
        while(!primitiveTiles_.isEmpty()&&(primitiveTiles_.size()>=256||primitiveBytes_+tile.byteCount()>512*1024)){
            QHash<QString,int>::iterator old=primitiveTiles_.begin();for(QHash<QString,int>::iterator i=primitiveTiles_.begin();i!=primitiveTiles_.end();++i)if(images_[i.value()].used<images_[old.value()].used)old=i;
            primitiveBytes_-=images_[old.value()].image.byteCount();releaseImage(old.value());primitiveTiles_.erase(old);
        }
        NativeImage r;r.image=tile;r.width=tile.width();r.height=tile.height();r.mutableImage=true;r.used=++serial_;int id=addImage(r);drawRegion(id,0,0,r.width,r.height,0,bounds.x(),bounds.y());
        if(tile.byteCount()<=512*1024){primitiveTiles_.insert(key,id);primitiveBytes_+=tile.byteCount();}else releaseImage(id);return;
    }
    QImage* dst=decode(state_.target);if(!dst)return;QPainter p(dst);p.setClipRect(state_.clip);QPen pen;pen.setColor(QColor(color));if(state_.stroke)pen.setStyle(Qt::DotLine);p.setPen(pen);p.setBrush(Qt::NoBrush);QFont f("Sans");f.setPixelSize(state_.font);p.setFont(f);
    if(op==21)p.fillRect(x,y,w,h,QColor(color));else if(op==22)p.drawRect(x,y,w,h);else if(op==23)p.drawLine(x,y,w,h);else if(op==24||op==25){if(op==24)p.setBrush(QColor(color));p.drawRoundedRect(x,y,w,h,a[5]/2.0,a[6]/2.0,Qt::AbsoluteSize);}else if(op==26){p.setBrush(QColor(color));p.drawPie(x,y,w,h,a[5]*16,a[6]*16);}else if(op==27)p.drawArc(x,y,w,h,a[5]*16,a[6]*16);else if(op==28){p.setBrush(QColor(color));QPolygon points;points<<QPoint(x,y)<<QPoint(w,h)<<QPoint(a[5],a[6]);p.drawPolygon(points);}else if(op==31)p.drawText(x,y+QFontMetrics(f).ascent(),text);else if(op==32){QImage part=dst->copy(x,y,w,h);p.drawImage(a[5],a[6],part);}
    p.end();QRect dirty(x,y,w+1,h+1);
    if(op==23)dirty=QRect(QPoint(qMin(x,w),qMin(y,h)),QPoint(qMax(x,w),qMax(y,h)));
    else if(op==28)dirty=QRect(QPoint(qMin(x,qMin(w,a[5])),qMin(y,qMin(h,a[6]))),QPoint(qMax(x,qMax(w,a[5])),qMax(y,qMax(h,a[6]))));
    else if(op==31)dirty=QRect(x,y,QFontMetrics(f).width(text)+4,state_.font*2);
    else if(op==32)dirty=QRect(a[5],a[6],w,h);
    changed(state_.target,dirty);
}

QString OfflineHost::record(int store,int id)const{return stores_.value(store)+QString("/%1.rec").arg(id);}
QStringList OfflineHost::records(int store)const{return QDir(stores_.value(store)).entryList(QStringList()<<"*.rec",QDir::Files);}
QByteArray OfflineHost::readRecord(int store,int id,bool* ok)const {
    *ok=false;QString name=record(store,id);if(!PlatformFile::exists(name)&&PlatformFile::exists(name+".bak"))PlatformFile::rename(name+".bak",name);
    PlatformFile f(name);if(!f.open(QIODevice::ReadOnly)||f.size()<28||f.size()>4*1024*1024)return QByteArray();QDataStream in(&f);quint32 magic,size;in>>magic>>size;QByteArray hash=f.read(20),data=f.readAll();
    if(magic!=0x474e5231||quint32(data.size())!=size||QCryptographicHash::hash(data,QCryptographicHash::Sha1)!=hash)return QByteArray();*ok=true;return data;
}
bool OfflineHost::writeRecord(int store,int id,const QByteArray& data){
    if(!stores_.contains(store)||id<1||data.size()>4*1024*1024)return false;QString name=record(store,id);PlatformFile temp(name+".tmp");if(!temp.open(QIODevice::WriteOnly|QIODevice::Truncate))return false;QDataStream out(&temp);out<<quint32(0x474e5231)<<quint32(data.size());QByteArray hash=QCryptographicHash::hash(data,QCryptographicHash::Sha1);if(temp.write(hash)!=hash.size()||temp.write(data)!=data.size()||!temp.flush()){temp.close();return false;}temp.close();
    PlatformFile::remove(name+".bak");bool existed=PlatformFile::exists(name);if(existed&&!PlatformFile::rename(name,name+".bak"))return false;
    if(!PlatformFile::rename(name+".tmp",name)){if(existed)PlatformFile::rename(name+".bak",name);return false;}PlatformFile::remove(name+".bak");return true;
}
int OfflineHost::command(int op,int* args,int count,signed char* bytes,int byteCount,int* pixels,int pixelCount,const QString& text){
    QMutexLocker guard(&hostMutex_);
    ++calls_;
    if(op==92||op==93){
        if(smokeDir.isEmpty()||!painting_)return -1;flush();QByteArray pixels(640*480*4,0);glReadPixels(0,0,640,480,GL_RGBA,GL_UNSIGNED_BYTE,pixels.data());
        if(op==93){gpuReference_=pixels;return 0;}bool same=pixels==gpuReference_;gpuReference_.clear();if(!same)qWarning()<<"effect_frame_pixel_mismatch";return same?0:-1;
    }
    if(op==96){
        if(smokeDir.isEmpty()||!painting_)return -1;flush();QImage* expected=decode(args[0]);if(!expected||expected->size()!=QSize(640,480))return -1;
        QByteArray bytes(640*480*4,0);glReadPixels(0,0,640,480,GL_RGBA,GL_UNSIGNED_BYTE,bytes.data());int different=0;
        for(int y=0;y<480;y++)for(int x=0;x<640;x++){const unsigned char* p=(const unsigned char*)bytes.constData()+((479-y)*640+x)*4;QRgb e=expected->pixel(x,y);if(p[0]!=qRed(e)||p[1]!=qGreen(e)||p[2]!=qBlue(e)){if(different<10)qWarning()<<"gpu_pixel_at"<<x<<y<<qRgb(p[0],p[1],p[2])<<e;++different;}}
        if(different)qWarning()<<"gpu_pixel_mismatch"<<different;return different;
    }
    if(op==34){
        if(count<1||args[0]<1||args[0]>count)return -1;
        const quint64 entered=calls_;int pos=1;
        while(pos<args[0]){if(pos+2>args[0])return -1;int code=args[pos++],n=args[pos++];
            if(n<0||n>9||pos+n>args[0]||!(code>=20&&code<=29||code==32))return -1;
            command(code,args+pos,n,0,0,0,0,QString());pos+=n;
        }
        calls_=entered;return 0;
    }
    int a[16]={0};for(int i=0;i<qMin(count,16);i++)a[i]=args[i];
    if(op==35){
        if(legacyEffects)return 0;
        if(!images_.contains(a[0])||images_[a[0]].mutableImage||pixelCount%4||pixelCount>2048)return -1;
        NativeImage& r=images_[a[0]];battleImages_.insert(a[0]);
        for(int i=0;i<pixelCount;i+=4){int x=pixels[i],y=pixels[i+1],w=pixels[i+2],h=pixels[i+3];
            if(w==0||h==0)continue;
            if(x<0||y<0||w<1||h<1||w>512||h>512||x>r.width-w||y>r.height-h||r.width>65535||r.height>65535)return -1;
            quint64 key=frameKey(x,y,w,h);if(!r.frameRegions.contains(key)){r.frameRegions.insert(key,r.frameRects.size());r.frameRects.append(QRect(x,y,w,h));}
        }
        prepareFrames(a[0]);
        if(QThread::currentThread()!=qApp->thread()){pendingWarm_.append(a[0]);QMetaObject::invokeMethod(this,"warmPrepared",Qt::QueuedConnection);}
        else if(ready_){makeCurrent();warmImage(a[0]);}
        return r.frameRects.size();
    }
    if(op==39){
        if(!images_.contains(a[0]))return -1;NativeImage& r=images_[a[0]];
        if(r.mutableImage)return 0;battleImages_.insert(a[0]);
        if(r.frameRects.isEmpty())for(int y=0;y<r.height;y+=512)for(int x=0;x<r.width;x+=512)
            r.frameRects.append(QRect(x,y,qMin(512,r.width-x),qMin(512,r.height-y)));
        return prepareFrames(a[0])?0:-1;
    }
    if(op==38){
        flush();for(QHash<quint64,NativeTexture>::iterator i=textures_.begin();i!=textures_.end();++i)i.value().pinned=false;
        pinnedBytes_=0;pendingWarm_.clear();battleImages_.clear();preparingFrom_=-1;
        for(QMap<int,NativeImage>::iterator i=images_.begin();i!=images_.end();++i)i.value().preparedOffsets.clear();
        if(preparedFile_.isOpen())preparedFile_.resize(0);return 0;
    }
    if(op==36){
        // One bounded temporary raw-frame file per encounter, never a saved game.
        flush();for(QHash<quint64,NativeTexture>::iterator i=textures_.begin();i!=textures_.end();++i)i.value().pinned=false;
        pinnedBytes_=0;pendingWarm_.clear();battleImages_.clear();
        for(QMap<int,NativeImage>::iterator i=images_.begin();i!=images_.end();++i)i.value().preparedOffsets.clear();
        if(preparedFile_.isOpen())preparedFile_.resize(0);
        preparingFrom_=nextImage_;return 0;
    }
    if(op==37){
        if(QThread::currentThread()!=qApp->thread())return -1;
        if(ready_)makeCurrent();
        for(QMap<int,NativeImage>::iterator i=images_.begin();i!=images_.end();++i){
            NativeImage& r=i.value();if(r.mutableImage||i.key()<preparingFrom_&&!battleImages_.contains(i.key()))continue;
            if(r.frameRects.isEmpty())for(int y=0;y<r.height;y+=512)for(int x=0;x<r.width;x+=512){
                QRect b(x,y,qMin(512,r.width-x),qMin(512,r.height-y));
                r.frameRects.append(b); // Normal drawRegion paging remains unchanged.
            }
            prepareFrames(i.key());if(ready_)warmImage(i.key());
        }
        preparingFrom_=-1;preparedFile_.flush();
        qDebug()<<"battle_assets_ready"<<"raw_KiB"<<preparedFile_.size()/1024<<"pinned_KiB"<<pinnedBytes_/1024;
        return 0;
    }
    if(op==98)return smokeDir.isEmpty()&&effectsDir.isEmpty()&&onlineEndpoint.isEmpty()?0:1;
    if(op==89){
        if(!ready_)return 0;makeCurrent();flush();bool ok=powZoom_.prepare(a[0],a[1]);
        if(ok){
#ifdef Q_OS_SYMBIAN
            glDisableVertexAttribArray(positionAttribute_);glDisableVertexAttribArray(uvAttribute_);glDisableVertexAttribArray(colorAttribute_);
#endif
            powZoom_.draw(false,0,0,0,0,0,0);
#ifdef Q_OS_SYMBIAN
            glUseProgram(nativeProgram_);glDisableVertexAttribArray(0);glDisableVertexAttribArray(1);glEnableVertexAttribArray(positionAttribute_);glEnableVertexAttribArray(uvAttribute_);glEnableVertexAttribArray(colorAttribute_);
#else
            shader_.bind();
#endif
        }
        vertexArraysReady_=scissorReady_=false;return ok?1:0;
    }
    if(op==88){flush();
#ifdef Q_OS_SYMBIAN
        glDisableVertexAttribArray(positionAttribute_);glDisableVertexAttribArray(uvAttribute_);glDisableVertexAttribArray(colorAttribute_);
#endif
        bool ok=powZoom_.draw(a[0]!=0,a[1],a[2],a[3],a[4],a[5],a[6]);
#ifdef Q_OS_SYMBIAN
        glUseProgram(nativeProgram_);glDisableVertexAttribArray(0);glDisableVertexAttribArray(1);glEnableVertexAttribArray(positionAttribute_);glEnableVertexAttribArray(uvAttribute_);glEnableVertexAttribArray(colorAttribute_);
#else
        shader_.bind();
#endif
        vertexArraysReady_=scissorReady_=false;return ok?1:0;}
    if(op==86&&(!smokeDir.isEmpty()||!effectsDir.isEmpty())){
        if(images_.contains(a[0])){NativeImage& r=images_[a[0]];if(!r.file.isEmpty()||!r.encoded.isEmpty())r.image=QImage();evictPreparedTest(a[0]);}return 0;
    }
    if(op==87)return int(decodes_);
    if(op==85){failed=a[0]!=0;PlatformFile result(profile_+"/online-check.result");if(result.open(QIODevice::WriteOnly|QIODevice::Truncate)){result.write(failed?"FAIL\n":"PASS\n");result.flush();}QMetaObject::invokeMethod(this,"finishOnlineCheck",Qt::QueuedConnection);return 0;}
    if(op==97){error=text;failed=true;qWarning()<<"native_game_exception"<<a[0]<<text;QApplication::exit(7);return 0;}
    if(op==1){AssetStream* file=assets_.stream(text);if(!file){qWarning()<<"missing_resource"<<text;return -1;}int id=nextFile_++;files_.insert(id,file);return id;}
    if(op>=2&&op<=5){if(!files_.contains(a[0]))return -2;AssetStream* f=files_[a[0]];if(op==2){if(a[1]<0||a[2]<0||a[1]>byteCount-a[2]||(count>3&&f->pos()!=a[3]&&!f->seek(a[3])))return -2;qint64 n=f->read((char*)bytes+a[1],a[2]);return n==0?-1:int(n);}if(op==3){qint64 before=f->pos();return f->seek(qMin(f->size(),before+a[1]))?int(f->pos()-before):-1;}if(op==4){files_.remove(a[0]);delete f;return 0;}return int(f->size()-a[1]);}
    if(op==10||op==14||op==15){NativeImage r;QImageReader reader;QBuffer buffer;AssetStream* f=0;
        if(op==10){r.file=text;f=assets_.stream(text);if(!f)return -1;reader.setDevice(f);}
        if(op==14){if(a[0]<0||a[1]<0||a[0]>byteCount-a[1])return -1;r.encoded=QByteArray((char*)bytes+a[0],a[1]);buffer.setData(r.encoded);buffer.open(QIODevice::ReadOnly);reader.setDevice(&buffer);}
        if(op==15){if(!files_.contains(a[0]))return -1;r.file=files_[a[0]]->name();r.offset=a[1];f=assets_.stream(r.file,r.offset);if(!f)return -1;reader.setDevice(f);}
        reader.setFormat("PNG");QSize size=reader.size();r.width=size.width();r.height=size.height();if(size.isEmpty())qWarning()<<"image_metadata_failed"<<r.file<<r.offset<<reader.errorString();reader.setDevice(0);delete f;return addImage(r);
    }
    if(op==11){if(a[0]<1||a[1]<1||qint64(a[0])*a[1]>4*1024*1024)return -1;NativeImage r;r.width=a[0];r.height=a[1];r.mutableImage=true;r.image=QImage(r.width,r.height,QImage::Format_ARGB32);r.image.fill(0xffffffff);return addImage(r);}
    if(op==12||op==13)return images_.contains(a[0])?(op==12?images_[a[0]].width:images_[a[0]].height):-1;
    if(op==16){QImage* src=decode(a[0]);if(!src)return -1;NativeImage r;r.image=transformed(src->copy(a[1],a[2],a[3],a[4]),a[5]);r.width=r.image.width();r.height=r.image.height();return addImage(r);}
    if(op==17){if(a[0]<1||a[1]<1||a[0]>pixelCount/a[1])return -1;NativeImage r;r.width=a[0];r.height=a[1];r.image=QImage(r.width,r.height,QImage::Format_ARGB32);for(int y=0;y<r.height;y++){QRgb* row=(QRgb*)r.image.scanLine(y);for(int x=0;x<r.width;x++)row[x]=quint32(pixels[y*r.width+x])|(a[2]?0:0xff000000u);}return addImage(r);}
    if(op==18){
        QImage part=preparedRegion(a[0],a[3],a[4],a[5],a[6]);
        if(part.isNull()){QImage* image=decode(a[0]);if(!image)return -1;part=image->copy(a[3],a[4],a[5],a[6]);}
        for(int y=0;y<a[6];y++){qint64 start=qint64(a[1])+qint64(y)*a[2];if(start<0||start+a[5]>pixelCount)return -1;const QRgb* row=(const QRgb*)part.constScanLine(y);for(int x=0;x<a[5];x++)pixels[int(start)+x]=int(row[x]);}return 0;
    }
    if(op==19){releaseImage(a[0]);return 0;}
    if(op==20){state_.target=a[0];state_.color=a[1];state_.clip=QRect(a[2],a[3],a[4],a[5]);state_.stroke=a[6];state_.font=a[7];return 0;}
    if(op>=21&&op<=28||op==31||op==32){primitive(op,a,text);return 0;}
    if(op==29){drawRegion(a[1],a[2],a[3],a[4],a[5],a[6],a[7],a[8]);return 0;}
    if(op==30){
        if(a[5]<1||a[6]<1)return 0;const qint64 size=qint64(a[5])*a[6]*4;if(size>16*1024*1024)return -1;
        // Validate the complete source before changing a cached image.
        for(int y=0;y<a[6];y++){qint64 start=qint64(a[1])+qint64(y)*a[2];if(start<0||start+a[5]>pixelCount)return -1;}
        const quint64 key=(quint64(quint32(a[5]))<<32)|quint32(a[6]);int id=rgbTiles_.value(key,0);
        if(!id){
            while(!rgbTiles_.isEmpty()&&(rgbTiles_.size()>=4||rgbBytes_+size>2*1024*1024)){
                QHash<quint64,int>::iterator old=rgbTiles_.begin();for(QHash<quint64,int>::iterator i=rgbTiles_.begin();i!=rgbTiles_.end();++i)if(images_[i.value()].used<images_[old.value()].used)old=i;
                rgbBytes_-=images_[old.value()].image.byteCount();releaseImage(old.value());rgbTiles_.erase(old);
            }
            NativeImage r;r.width=a[5];r.height=a[6];r.mutableImage=true;r.image=QImage(r.width,r.height,QImage::Format_ARGB32);id=addImage(r);
            if(size<=2*1024*1024){rgbTiles_.insert(key,id);rgbBytes_+=r.image.byteCount();}
        }
        NativeImage& r=images_[id];r.used=++serial_;rgbLastUse_=clock_.elapsed();
        for(int y=0;y<r.height;y++){int start=int(qint64(a[1])+qint64(y)*a[2]);QRgb* row=(QRgb*)r.image.scanLine(y);if(a[7])memcpy(row,pixels+start,r.width*4);else for(int x=0;x<r.width;x++)row[x]=quint32(pixels[start+x])|0xff000000u;}
        ++r.version;for(int y=0;y<r.height;y+=512)for(int x=0;x<r.width;x+=512)r.pageVersions[(y/512<<16)|(x/512)]=r.version;
        drawRegion(id,0,0,r.width,r.height,0,a[3],a[4]);if(size>2*1024*1024)releaseImage(id);return 0;
    }
    if(op==33){QFont font("Sans");font.setPixelSize(a[0]);font.setBold((a[1]&1)!=0);return QFontMetrics(font).width(text);}
    if(op==45){if(!dialogPending_){dialogPending_=true;QMetaObject::invokeMethod(this,"dialog",Qt::QueuedConnection);}return 0;}
    if(op==46){qApp->quit();return 0;}
    if(op==50){if(text.isEmpty()||text.size()>128)return -1;QString dir=profile_+'/'+QString::fromLatin1(QUrl::toPercentEncoding(text));if(!QDir(dir).exists()&&(!a[0]||!QDir().mkpath(dir)))return -1;
        QDir folder(dir);QStringList backups=folder.entryList(QStringList()<<"*.rec.bak",QDir::Files);for(int i=0;i<backups.size();i++){QString name=dir+'/'+backups[i];QString original=name.left(name.size()-4);if(!PlatformFile::exists(original)&&!PlatformFile::rename(name,original))return -1;}
        int id=nextStore_++;stores_[id]=dir;return id;}
    if(op==51)return records(a[0]).size();
    if(op==52){int max=0;QStringList list=records(a[0]);for(int i=0;i<list.size();i++)max=qMax(max,list[i].section('.',0,0).toInt());return max+1;}
    if(op==53||op==54){bool ok;QByteArray data=readRecord(a[0],a[1],&ok);if(!ok)return -1;if(op==54){if(data.size()>byteCount)return -1;memcpy(bytes,data.constData(),data.size());}return data.size();}
    if(op==55){if(a[2]<0||a[3]<0||a[2]>byteCount-a[3])return -1;return writeRecord(a[0],a[1],QByteArray(bytes?(char*)bytes+a[2]:0,a[3]))?0:-1;}
    if(op==56)return PlatformFile::remove(record(a[0],a[1]))?0:-1;
    if(op==57){QString dir=profile_+'/'+QString::fromLatin1(QUrl::toPercentEncoding(text));QDir folder(dir);QStringList entries=folder.entryList(QDir::Files);for(int i=0;i<entries.size();i++)if(!folder.remove(entries[i]))return -1;return QDir().rmdir(dir)?0:-1;}
    if(op==58){storeNames_=QDir(profile_).entryList(QDir::Dirs|QDir::NoDotAndDotDot);return storeNames_.size();}
    if(op==59){stores_.remove(a[0]);return 0;}
    if(op==60){audioRequestedAt_=clock_.elapsed();QMetaObject::invokeMethod(this,"applyMusic",Qt::QueuedConnection,Q_ARG(QString,text));return 0;}
    if(op==63){if(text.isEmpty())return 1;if(clock_.elapsed()-audioRequestedAt_>=4000)return 1;
#ifdef Q_OS_SYMBIAN
        return playingTrack_==text&&gunnyMusicReady()?1:0;
#else
        return playingTrack_==text&&music&&(music->state()==Phonon::PlayingState||music->state()==Phonon::ErrorState)?1:0;
#endif
    }
    if(op==65)return 0; // desktop has no phone vibration motor
    if(op==64){if(QThread::currentThread()==qApp->thread())gunnyPrepareTone();return 0;}
    if(op==62){QMetaObject::invokeMethod(this,"applyLevels",Qt::QueuedConnection,Q_ARG(int,a[0]),Q_ARG(int,a[1]));return 0;}
    if(op==61){QMetaObject::invokeMethod(this,"playTone",Qt::QueuedConnection,Q_ARG(int,a[0]));return 0;}
    qWarning()<<"unknown_native_op"<<op;return -1;
}
QString OfflineHost::text(int op,int handle,const QString& value){Q_UNUSED(value);if(op==80)return onlineEndpoint;if(op==81)return onlineRole;if(op==58&&handle>=0&&handle<storeNames_.size())return QUrl::fromPercentEncoding(storeNames_[handle].toLatin1());if(op==60)return audioState_;return QString();}

void OfflineHost::paintGL(){
    if(!ready_)return;PlatformElapsedClock measure;measure.start();painting_=true;vertexArraysReady_=scissorReady_=false;glDisable(GL_SCISSOR_TEST);glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT);
#ifdef Q_OS_SYMBIAN
    glUseProgram(nativeProgram_);glUniform1i(glGetUniformLocation(nativeProgram_,"image"),0);glEnableVertexAttribArray(positionAttribute_);glEnableVertexAttribArray(uvAttribute_);glEnableVertexAttribArray(colorAttribute_);
#else
    shader_.bind();shader_.setUniformValue("image",0);shader_.enableAttributeArray(positionAttribute_);shader_.enableAttributeArray(uvAttribute_);shader_.enableAttributeArray(colorAttribute_);
#endif
    batchTexture_=0;
    const quint64 beforeDraws=draws_,beforeDecodes=decodes_,beforeUploads=uploads_;int effectCount=0;
    if(!smokeDir.isEmpty()&&!pixelsChecked_){pixelsChecked_=true;gunny_dispatch(8,0,0,0);flush();batchTexture_=0;}
    if(!effectsDir.isEmpty()){
        if(!fxPrepared_){PlatformElapsedClock setup;setup.start();if(gunny_dispatch(10,0,0,0)<0){QApplication::exit(9);return;}qDebug()<<"effects_setup_ms"<<setup.elapsed()<<"legacy_pages"<<legacyEffects;fxPrepared_=true;}
        static const int counts[]={1,4,8,16};effectCount=counts[qMin(3,fxFrames_/100)];gunny_dispatch(11,effectCount,fxFrames_%25,0);++fxFrames_;
    }else gunny_dispatch(1,0,0,0);
    flush();
    shader_.release();painting_=false;++frames_;++rendered_;qint64 duration=elapsedNs(measure);paintNs_+=duration;
    if(frameLog_.isOpen()){
        frameRows_+=QByteArray::number(rendered_)+','+QByteArray::number(clock_.elapsed())+','+QByteArray::number(effectCount)+','+QByteArray::number(lastTickNs_/1000000.0,'f',3)+','+QByteArray::number(duration/1000000.0,'f',3)+','+QByteArray::number(draws_-beforeDraws)+','+QByteArray::number(decodes_-beforeDecodes)+','+QByteArray::number(uploads_-beforeUploads)+'\n';
        if(frameRows_.size()>8192){frameLog_.write(frameRows_);frameRows_.clear();}
    }
}
void OfflineHost::reportPerformance(int now){
    QMutexLocker guard(&hostMutex_);
    if(now-rgbLastUse_>3000){for(QHash<quint64,int>::const_iterator i=rgbTiles_.constBegin();i!=rgbTiles_.constEnd();++i)releaseImage(i.value());rgbTiles_.clear();rgbBytes_=0;}
    int imageBytes=0;for(QMap<int,NativeImage>::const_iterator i=images_.constBegin();i!=images_.constEnd();++i)imageBytes+=i.value().image.byteCount()+i.value().encoded.size();
    QString line=QString("mode=%1 fps=%2 tick_ms=%3 paint_ms=%4 present_ms=%5 native_calls_frame=%6 draws_frame=%7 decodes=%8 upload_KiB=%9 gpu_KiB=%10 images_KiB=%11 heap_KiB=%12")
        .arg(gunny_dispatch(7,0,0,0)).arg(frames_*1000.0/qMax(1,now-reportAt_),0,'f',1).arg(tickNs_/1000000.0/qMax(1,ticks_),0,'f',3).arg(paintNs_/1000000.0/qMax(1,frames_),0,'f',3).arg(presentNs_/1000000.0/qMax(1,frames_),0,'f',3)
        .arg(calls_/qMax(1,frames_)).arg(draws_/qMax(1,frames_)).arg(decodes_).arg(uploads_/1024).arg(gpuBytes_/1024).arg(imageBytes/1024).arg(gunny_dispatch(7,7,0,0)/1024);
    qDebug()<<"offline_performance"<<line;
    if(!testDevice.isEmpty())setWindowTitle(QString("Gunny PC test %1 | FPS %2 | paint %3 ms | PC GPU (not phone GPU)").arg(testDevice.toUpper()).arg(frames_*1000.0/qMax(1,now-reportAt_),0,'f',1).arg(paintNs_/1000000.0/qMax(1,frames_),0,'f',1));
    QString path=profile_+"/performance.log";if(QFileInfo(path).size()>256*1024)PlatformFile::remove(path);
    PlatformFile log(path);if(log.open(QIODevice::WriteOnly|QIODevice::Append)){log.write(line.toUtf8());log.write("\n");}
    calls_=draws_=decodes_=uploads_=0;tickNs_=paintNs_=presentNs_=0;ticks_=frames_=0;reportAt_=now;
}
void OfflineHost::tick(){
    // Re-arm after rendering, using the original game deadline. An expensive
    // frame must not incur another fixed 16 ms polling delay on the E6.
    NextFrame schedule(timer_,clock_,nextTick_);
    if(pcTestSeconds>0&&clock_.elapsed()>=pcTestSeconds*1000){QApplication::exit(failed?2:0);return;}
    if(!effectsDir.isEmpty()&&fxFrames_>=400){reportPerformance(clock_.elapsed());qDebug()<<"effects_benchmark_passed 400 frames; 1/4/8/16 original explosions";QApplication::exit(failed?2:0);return;}
    int now=clock_.elapsed();PlatformElapsedClock measure;bool advanced=now>=nextTick_;if(advanced){measure.start();int period=effectsDir.isEmpty()?qBound(1,gunny_dispatch(0,0,0,0),100):33;lastTickNs_=elapsedNs(measure);tickNs_+=lastTickNs_;++ticks_;nextTick_+=period;if(nextTick_<clock_.elapsed()-period*2)nextTick_=clock_.elapsed()+period;}
    if(advanced){measure.start();qint64 beforePaint=paintNs_;updateGL();presentNs_+=elapsedNs(measure)-(paintNs_-beforePaint);}if(now-reportAt_>=3000)reportPerformance(now);
    if(!smokeDir.isEmpty()&&now>=smokeAt_){
        if(smokeStage==31){audit();return;}
        static const int actions[]={0,1,2,3,3,3,4,4,4,6,11,5,5,10,7,8,9,16,9,17,19,18,12,14,12,15,12,15,12,13};
        static const int values[] ={0,0,0,0,1,2,0,2,1,0, 0,0,1, 0,0,0,0,19,0, 0,0, 0, 0,40, 0, 0, 0, 5, 0, 0};
        static const char* names[]={"sound","intro","home","bag","shop-equipment","shop-fashion","shop-props","forge-strengthen","forge-transfer","forge-refine","quests","achievements","rooms-free","rooms-team","dungeon-room","practice-room","practice-battle","practice-flight","minotaure-ready","minotaure-flight","bpow-zoom","bpow-checked","practice-side-two","home-return","bot-battle","home-after-bot","ant-cave","home-after-ants","tribal-boss","home-return-final","saved"};
        capture(QString::fromLatin1(names[smokeStage]));
        if(smokeStage==30){qDebug()<<"offline_smoke_passed";if(runAudit){smokeStage=31;auditIndex_=auditPhase_=0;if(gunny_dispatch(6,14,1000,0)<0){QApplication::exit(8);return;}smokeAt_=clock_.elapsed()+5500;}else QApplication::exit(failed?2:0);return;}
        int result=gunny_dispatch(6,actions[smokeStage],values[smokeStage],0);qDebug()<<"offline_smoke_action"<<smokeStage<<result;
        if(result<0){failed=true;QApplication::exit(3);return;}
        ++smokeStage;smokeAt_=clock_.elapsed()+((smokeStage==16||smokeStage==24||smokeStage==26||smokeStage==28)?6000:(smokeStage==17||smokeStage==19||smokeStage==20)?700:1200);
    }
}
void OfflineHost::audit(){
    int mode=gunny_dispatch(7,0,0,0);if(mode!=1&&mode!=5){qWarning()<<"offline_audit_bad_mode"<<auditPhase_<<auditIndex_<<mode;failed=true;QApplication::exit(8);return;}
    capture(QString("audit-%1-%2").arg(auditPhase_).arg(auditIndex_));qDebug()<<"offline_audit_loaded"<<auditPhase_<<auditIndex_;
    int result;
    if(auditPhase_==0){++auditIndex_;if(auditIndex_<gunny_dispatch(7,9,0,0))result=gunny_dispatch(6,14,1000+auditIndex_,0);else{auditPhase_=1;auditIndex_=1;result=gunny_dispatch(6,15,1,0);}}
    else{++auditIndex_;if(auditIndex_<=6)result=gunny_dispatch(6,15,auditIndex_,0);else{gunny_dispatch(6,12,0,0);qDebug()<<"offline_audit_passed 39 PvP maps and 6 dungeon stages";QApplication::exit(0);return;}}
    if(result<0){failed=true;QApplication::exit(8);return;}smokeAt_=clock_.elapsed()+5500;
}
#ifdef Q_OS_SYMBIAN
void OfflineHost::applyMusic(QString text){QMutexLocker guard(&hostMutex_);playingTrack_=text;gunnyMusicClose();
    if(text.isEmpty()){audioState_="Tắt nhạc";return;}
    QString problem;QString file=assets_.audioFile("music-"+text+".mp3",QDir::cleanPath(profile_+"/../cache/music"),&problem);
    if(file.isEmpty()){audioState_=problem;qWarning()<<problem;return;}
    int error=gunnyMusicOpen(file.utf16(),file.size(),musicLevel_,true);
    audioState_=error?QString("Native MMF error %1").arg(error):"Symbian MMF: "+text;
}
void OfflineHost::applyLevels(int bg,int fx){musicLevel_=qBound(0,bg,100);toneLevel_=qBound(0,fx,100);gunnyMusicVolume(musicLevel_);}
void OfflineHost::playTone(int value){if(!gunnyMusicPlaying())gunnyTone(value,toneLevel_);}
void OfflineHost::musicFinished(){}
#else
void OfflineHost::applyMusic(QString text){QMutexLocker guard(&hostMutex_);playingTrack_=text;if(text.isEmpty()&&!music)return;if(!music){music=new Phonon::MediaObject(this);audioOutput_=new Phonon::AudioOutput(Phonon::GameCategory,this);audioOutput_->setVolume(musicLevel_/100.0);Phonon::createPath(music,audioOutput_);connect(music,SIGNAL(finished()),this,SLOT(musicFinished()));}music->stop();music->clearQueue();music->setCurrentSource(Phonon::MediaSource());if(!text.isEmpty()){QString problem;QString file=assets_.audioFile("music-"+text+".mp3",QDir::cleanPath(profile_+"/../cache/music"),&problem);if(file.isEmpty()){audioState_=problem;qWarning()<<problem;return;}music->setCurrentSource(Phonon::MediaSource(file));music->play();}audioState_=text.isEmpty()?"Tắt nhạc":"Native streaming: "+text;return;}
void OfflineHost::applyLevels(int bg,int fx){musicLevel_=qBound(0,bg,100);toneLevel_=qBound(0,fx,100);if(audioOutput_)audioOutput_->setVolume(musicLevel_/100.0);}
void OfflineHost::playTone(int value){if(!music||music->state()!=Phonon::PlayingState)gunnyTone(value,toneLevel_);}
void OfflineHost::musicFinished(){if(music&&!playingTrack_.isEmpty()){music->seek(0);music->play();}}
#endif
void OfflineHost::finishOnlineCheck(){QApplication::exit(failed?19:0);}
QImage OfflineHost::preparedRegion(int id,int x,int y,int w,int h){
    if(!images_.contains(id))return QImage();
    const NativeImage& r=images_[id];quint64 key=frameKey(x,y,w,h);
    if(!preparedFile_.isOpen())return QImage();
    QImage part(w,h,QImage::Format_ARGB32);if(part.isNull())return QImage();
    if(r.preparedOffsets.contains(key)){
        if(!preparedFile_.seek(r.preparedOffsets.value(key))||preparedFile_.read((char*)part.bits(),part.byteCount())!=part.byteCount())return QImage();
    }else{
        // Character cells and pixel reads may be smaller than a prepared page.
        // Read a contiguous row strip rather than re-decoding the source atlas.
        if(!r.frameRegions.isEmpty())return QImage();
        const QRect wanted(x,y,w,h);int covered=0;
        for(int i=0;i<r.frameRects.size();i++){
            QRect page=r.frameRects[i],hit=wanted.intersected(page);if(hit.isEmpty())continue;
            quint64 pageKey=frameKey(page.x(),page.y(),page.width(),page.height());
            if(!r.preparedOffsets.contains(pageKey))return QImage();
            QImage rows(page.width(),hit.height(),QImage::Format_ARGB32);
            qint64 offset=r.preparedOffsets.value(pageKey)+qint64(hit.y()-page.y())*page.width()*4;
            if(rows.isNull()||!preparedFile_.seek(offset)||preparedFile_.read((char*)rows.bits(),rows.byteCount())!=rows.byteCount())return QImage();
            for(int row=0;row<hit.height();row++)memcpy(part.scanLine(hit.y()-y+row)+(hit.x()-x)*4,rows.constScanLine(row)+(hit.x()-page.x())*4,hit.width()*4);
            covered+=hit.width()*hit.height();
        }
        if(covered!=w*h)return QImage();
    }
    return part;
}
bool OfflineHost::prepareFrames(int id){
    if(!images_.contains(id)||images_[id].mutableImage)return false;
    NativeImage& r=images_[id];
    if(!preparedFile_.isOpen()&&!preparedFile_.open()){qWarning()<<"combat_cache_unavailable";return false;}
    QImage* source=0;
    for(int i=0;i<r.frameRects.size();i++){
        const QRect b=r.frameRects[i];quint64 key=frameKey(b.x(),b.y(),b.width(),b.height());
        if(r.preparedOffsets.contains(key))continue;
        // Disk cache is capped; CPU/GPU caches retain their existing budgets.
        if(preparedFile_.size()+qint64(b.width())*b.height()*4>128*1024*1024)return false;
        if(!source){source=decode(id);if(!source)return false;}
        QImage part=source->copy(b);qint64 offset=preparedFile_.size();
        if(!preparedFile_.seek(offset)||preparedFile_.write((const char*)part.constBits(),part.byteCount())!=part.byteCount())return false;
        r.preparedOffsets.insert(key,offset);
    }
    return true;
}
void OfflineHost::warmImage(int id){
    // EKA's bulk GLES upload path can crash the emulator process. Frames are
    // still decoded into the bounded raw cache; physical E6 prewarms the GPU.
    if(QByteArray((const char*)glGetString(GL_RENDERER)).contains("EKA2L1"))return;
    if(!images_.contains(id))return;NativeImage& r=images_[id];
    for(int i=0;i<r.frameRects.size();i++){
        const QRect b=r.frameRects[i];quint64 k=frameKey(b.x(),b.y(),b.width(),b.height());
        int frame=r.frameRegions.contains(k)?r.frameRegions.value(k):-1;
        if(!texture(id,b.x(),b.y(),b.width(),b.height(),frame))break;
    }
}
void OfflineHost::warmPrepared(){QMutexLocker guard(&hostMutex_);if(!ready_)return;makeCurrent();QVector<int> ids=pendingWarm_;pendingWarm_.clear();for(int n=0;n<ids.size();n++)warmImage(ids[n]);}
bool OfflineHost::editingKeys()const {return gunny_dispatch(7,10,0,0)>0;}
int OfflineHost::key(QKeyEvent* e)const {
#ifdef Q_OS_SYMBIAN
    const bool positional=true;
#else
    const bool positional=false;
#endif
    return gunnyKey(e,positional,editingKeys());
}
void OfflineHost::traceKey(const char* source,quint32 scan,quint32 code,quint32 modifiers,int value){
    // Never record text-entry characters (including passwords) in diagnostics.
    if(editingKeys())return;
    gunny_dispatch(13,int(scan),int(code),value);
    if(!keyTrace_)return;
    PlatformFile log(profile_+"/keyboard-debug.log");
    if(log.size()>=65536||!log.open(QIODevice::WriteOnly|QIODevice::Append))return;
    QByteArray row(source);row+=" scan="+QByteArray::number(scan,16)+" code="+QByteArray::number(code,16)+" mods="+QByteArray::number(modifiers,16)+" mapped="+QByteArray::number(value)+"\n";
    log.write(row);
}
#ifdef Q_OS_SYMBIAN
struct NativeKeySink {void operator()(int kind,int value){gunny_dispatch(2,kind,value,0);}};
bool OfflineHost::rawKeyboardEvent(int kind,quint32 scan,quint32 code,quint32 modifiers,int repeats){
    const bool editing=editingKeys();
    const int physical=NativeKeyboard::physical(scan);
    int translated=kind==2?NativeKeyboard::translated(code):0;
    if(!editing){const int letter=gunnyAsciiLetter(translated);if(letter)translated=letter;}
    const int fallback=NativeKeyboard::fallback(scan,modifiers);
    // A Qt-originated stroke already belongs to the Qt path, not raw.
    if(!rawKeys_.owns(scan)&&scan&&heldKeys_.contains(scan))return false;
    if(kind!=1)traceKey(kind==0?"raw-down":"raw-char",scan,code,modifiers,editing?0:(physical?physical:translated));
    NativeKeySink sink;
    return rawKeys_.event(kind,scan,physical,translated,fallback,editing,repeats,sink);
}
#endif
void OfflineHost::keyPressEvent(QKeyEvent* e){
    const quint32 scan=gunnyKeyIdentity(e);
    if(rawKeys_.owns(e->nativeScanCode())){e->accept();return;}
    const bool already=heldKeys_.contains(scan);
    const int value=already?heldKeys_.value(scan):key(e);
    if(!already)traceKey("qt",e->nativeScanCode(),quint32(e->key()),e->nativeModifiers(),value);
    if(value){heldKeys_.insert(scan,value);gunny_dispatch(2,already?2:0,value,0);}
    e->accept();
}
void OfflineHost::keyReleaseEvent(QKeyEvent* e){
    if(!e->isAutoRepeat()&&!rawKeys_.owns(e->nativeScanCode())){
        const int value=heldKeys_.take(gunnyKeyIdentity(e));
        if(value)gunny_dispatch(2,1,value,0);
    }
    e->accept();
}
bool OfflineHost::routeGameInput(QEvent* event){
    if(event->type()==QEvent::KeyPress){keyPressEvent(static_cast<QKeyEvent*>(event));return true;}
    if(event->type()==QEvent::KeyRelease){keyReleaseEvent(static_cast<QKeyEvent*>(event));return true;}
    if(event->type()==QEvent::ShortcutOverride){event->accept();return true;}
    if(event->type()==QEvent::InputMethod&&editingKeys()){
        QInputMethodEvent* input=static_cast<QInputMethodEvent*>(event);
        const QString text=input->commitString();
        // Game owns its inline editor. Only committed characters, no preedit.
        for(int i=0;i<text.size()&&editingKeys();++i){int value=text.at(i).unicode();if(gunnyPrintable(value)){gunny_dispatch(2,0,value,0);gunny_dispatch(2,1,value,0);}}
        event->accept();return true;
    }
    return false;
}
void OfflineHost::focusOutEvent(QFocusEvent* e){
    if(!heldKeys_.isEmpty()||!rawKeys_.empty()){
        heldKeys_.clear();rawKeys_.clear();
        gunny_dispatch(12,0,0,0);
    }
    NativeSurface::focusOutEvent(e);
}
class GunnyApplication:public QApplication {
public:
    GunnyApplication(int& argc,char** argv):QApplication(argc,argv){}
    bool gameWindow()const{return host&&host->isVisible()&&!activeModalWidget()&&!activePopupWidget()&&(!activeWindow()||activeWindow()==host);}
    bool notify(QObject* receiver,QEvent* event){
        // Route input before Qt widget focus/shortcut handling can swallow it.
        // Do not intercept keys for modal dialogs or other windows.
        if(gameWindow()&&receiver&&receiver->isWidgetType()){
            QWidget* widget=static_cast<QWidget*>(receiver);
            if((widget==host||host->isAncestorOf(widget))&&host->routeGameInput(event))return true;
        }
        return QApplication::notify(receiver,event);
    }
#ifdef Q_OS_SYMBIAN
protected:
    bool symbianEventFilter(const QSymbianEvent* event){
        if(gameWindow()&&event->type()==QSymbianEvent::WindowServerEvent){
            const TWsEvent* ws=event->windowServerEvent();
            if(ws){
                int kind=-1;
                switch(ws->Type()){case EEventKeyDown:kind=0;break;case EEventKeyUp:kind=1;break;case EEventKey:kind=2;break;default:break;}
                if(kind>=0){const TKeyEvent* k=ws->Key();if(k&&host->rawKeyboardEvent(kind,k->iScanCode,k->iCode,k->iModifiers,k->iRepeats))return true;}
            }
        }
        return QApplication::symbianEventFilter(event);
    }
#endif
};
void OfflineHost::pointer(int kind,QMouseEvent* e){if(kind==0&&!hasFocus())setFocus(Qt::MouseFocusReason);gunny_dispatch(3,kind,e->x(),e->y());e->accept();}
void OfflineHost::mousePressEvent(QMouseEvent* e){pointer(0,e);}void OfflineHost::mouseReleaseEvent(QMouseEvent* e){pointer(1,e);}void OfflineHost::mouseMoveEvent(QMouseEvent* e){if(e->buttons())pointer(2,e);}
void OfflineHost::closeEvent(QCloseEvent* e){timer_.stop();e->accept();}
void OfflineHost::capture(const QString& name){QDir().mkpath(smokeDir);grabFrameBuffer().save(smokeDir+'/'+name+".png");}
void OfflineHost::dialog(){
    dialogPending_=false;QString title=formText(0),body=formText(1),value=formText(2);
    if(!onlineEndpoint.isEmpty()&&!body.isEmpty()){qWarning()<<"native_online_alert"<<title<<body;failed=true;finishOnlineCheck();return;}
    if(!body.isEmpty())QMessageBox::information(this,title,body);
    else {bool ok=false;QString entered=QInputDialog::getText(this,title,title,QLineEdit::Normal,value,&ok);if(ok)formText(2,0,&entered);}
    gunny_dispatch(5,0,0,0);
}

extern "C" {void* gunny_gc_stack_bottom=0;}
int main(int argc,char** argv){
#ifdef Q_OS_WIN
    AddVectoredExceptionHandler(1,nativeFault);
#endif
    gunny_gc_stack_bottom=&argc;
#if defined(Q_OS_SYMBIAN) && GUNNY_WIDTH == 320
    // The game uses UTF-16 internally and UTF-8 text assets. Select the built-in
    // codec before Qt probes optional locale codec plugins on S60 FP2.
    QTextCodec::setCodecForLocale(QTextCodec::codecForName("UTF-8"));
#endif
    GunnyApplication app(argc,argv);QString assets,profile,smoke,effects,frameLog,testDevice,online,role;QStringList args=app.arguments();bool audit=false,legacy=false;int pcSeconds=0;
    for(int i=1;i<args.size();i++){if((args[i]=="--assets"||args[i]=="--pak")&&i+1<args.size())assets=args[++i];else if(args[i]=="--profile"&&i+1<args.size())profile=args[++i];else if(args[i]=="--smoke"&&i+1<args.size())smoke=args[++i];else if(args[i]=="--audit")audit=true;
#ifdef Q_OS_WIN
        else if(args[i]=="--effects-benchmark"&&i+1<args.size())effects=args[++i];else if(args[i]=="--frame-log"&&i+1<args.size())frameLog=args[++i];else if(args[i]=="--test-device"&&i+1<args.size())testDevice=args[++i];else if(args[i]=="--legacy-effect-pages")legacy=true;else if(args[i]=="--test-seconds"&&i+1<args.size())pcSeconds=qBound(0,args[++i].toInt(),86400);
#endif
        else if(args[i]=="--online-check"&&i+1<args.size())online=args[++i];else if(args[i]=="--check-role"&&i+1<args.size())role=args[++i];
    }
#ifdef Q_OS_SYMBIAN
    if(app.desktop()->screenGeometry().size()!=QSize(640,480)){QMessageBox::critical(0,"Gunny E6 Offline",QString::fromUtf8("Bản này dành cho màn hình E6 640×480."));return 2;}
    if(assets.isEmpty()){const TFileName executable=RProcess().FileName();assets=QString::fromUtf16(executable.Ptr(),executable.Length()).left(2)+"/data/GunnyOffline/game.pak";}
#endif
    if(assets.isEmpty())assets=QCoreApplication::applicationDirPath()+"/game.pak";
    AssetStore store;QString problem;bool valid=store.open(assets,&problem);AssetStream* screen=valid?store.stream("screen.dat"):0;
    valid=screen&&screen->size()==1&&screen->read(1)==QByteArray(1,char(2));delete screen;
    if(!valid){qWarning()<<"pak_startup_failed"<<problem;QMessageBox::critical(0,"Gunny E6 Offline",QString::fromUtf8("Gói Indexed PAK thiếu hoặc hỏng. Hãy cài lại bộ SISX đầy đủ.")+"\n"+problem);return 2;}
    qDebug()<<"native_asset_store"<<(store.packed()?"indexed-pak":"loose-development")<<store.count()<<store.location();
    if(profile.isEmpty())profile=QDir::cleanPath((store.packed()?QFileInfo(assets).absolutePath():QDir(assets).absoluteFilePath(".."))+"/profile");
    if(!QDir().mkpath(profile)){QMessageBox::critical(0,"Gunny Offline",QString::fromUtf8("Không tạo được thư mục lưu tiến độ."));return 3;}
    qDebug()<<"native_ui_start";OfflineHost view(store,profile);qDebug()<<"native_ui_ready";view.smokeDir=smoke;view.runAudit=audit;view.effectsDir=effects;view.testDevice=testDevice;view.legacyEffects=legacy;view.pcTestSeconds=pcSeconds;
    view.onlineEndpoint=online;view.onlineRole=role;
    if(!frameLog.isEmpty()&&!view.openFrameLog(frameLog)){qWarning()<<"cannot_open_frame_log"<<frameLog;return 4;}return gunny_aot_main(argc,argv);
}
