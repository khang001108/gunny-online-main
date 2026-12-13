#include "native_view.h"
#include "release.h"
#include <QtCore/QFile>
#include <QtCore/QDataStream>
#include <QtCore/QDebug>
#include <QtCore/QDir>
#include <QtGui/QImageReader>
#include <QtGui/QKeyEvent>
#include <QtGui/QMouseEvent>
#include <QtGui/QApplication>
#include <QtGui/QMessageBox>
#include <algorithm>
#ifndef GL_CLAMP_TO_EDGE
#define GL_CLAMP_TO_EDGE 0x812F
#endif

DecodeWorker::DecodeWorker(const QString& root):root_(root),stop_(false) { start(); }
DecodeWorker::~DecodeWorker() { stop(); }
void DecodeWorker::stop() {
    {QMutexLocker lock(&mutex_);stop_=true;jobs_.clear();condition_.wakeAll();}
    wait();
}
void DecodeWorker::enqueue(const QString& name,int generation) {
    QMutexLocker lock(&mutex_);
    if(stop_ || jobs_.size()>=8 || name.contains('/') || name.contains('\\')) return;
    Job job;job.name=name;job.generation=generation;jobs_.enqueue(job);condition_.wakeOne();
}
void DecodeWorker::run() {
    for(;;) {
        Job job;
        {QMutexLocker lock(&mutex_);while(!stop_ && jobs_.isEmpty()) condition_.wait(&mutex_);
         if(stop_) return;job=jobs_.dequeue();}
        QImageReader reader(root_+'/'+job.name+".png");
        QSize size=reader.size();QImage image;QString error;
        if(size.width()<1 || size.height()<1 || size.width()>1024 || size.height()>1024)
            error="Invalid image dimensions: "+job.name;
        else {image=reader.read();if(image.isNull()) error=reader.errorString();}
        emit decoded(job.name,image,job.generation,error);
    }
}

NativeView::NativeView(const QString& root,bool benchmark,const QString& host,int port)
 :QGLWidget(),worker_(root),root_(root),serial_(0),scene_(-1),wanted_(-1),generation_(0),
  bytes_(0),frames_(0),lastReport_(0),switchAt_(3000),ready_(false),benchmark_(benchmark),
  contextReady_(false),loading_(false),transitions_(0),smokeStage_(0) {
    simulationAt_=simulationDebt_=0;
    renderFps_=0;auditIndex_=-1;assetAudit_=false;
    setWindowTitle("Gunny E6 C++ - renderer preview (not the full game)");
    setFixedSize(640,480);setAutoFillBackground(false);setAttribute(Qt::WA_OpaquePaintEvent);
    setFocusPolicy(Qt::StrongFocus);
    connect(&worker_,SIGNAL(decoded(QString,QImage,int,QString)),this,SLOT(decoded(QString,QImage,int,QString)),Qt::QueuedConnection);
    connect(&timer_,SIGNAL(timeout()),this,SLOT(frame()));
    connect(&socket_,SIGNAL(connected()),this,SLOT(connected()));
    connect(&socket_,SIGNAL(readyRead()),this,SLOT(received()));
    connect(&socket_,SIGNAL(error(QAbstractSocket::SocketError)),this,SLOT(socketError(QAbstractSocket::SocketError)));
    connect(&networkTimeout_,SIGNAL(timeout()),this,SLOT(networkTimeout()));
    networkTimeout_.setSingleShot(true);
    QFile font(root_+"/army-font.dat");
    if(font.open(QIODevice::ReadOnly)) {
        QDataStream in(&font);quint32 magic;quint16 count;in>>magic>>count;
        if(magic==0x41463234 && count<2048) {
            for(int i=0;i<count;++i) {quint16 code;quint8 smallAdvance,boldAdvance,largeAdvance;in>>code>>smallAdvance>>boldAdvance>>largeAdvance;
                Glyph glyph;glyph.index=i;glyph.advance=smallAdvance*2;glyphs_.insert(code,glyph);}
        }
        if(in.status()!=QDataStream::Ok) glyphs_.clear();
    }
    if(glyphs_.isEmpty()) error_="Missing or invalid Army font metadata";
    clock_.start();timer_.start(16);
    if(!host.isEmpty()) {networkStatus_="TCP connecting";socket_.connectToHost(host,port);networkTimeout_.start(10000);}
}
NativeView::~NativeView() {
    timer_.stop();worker_.stop();socket_.abort();makeCurrent();releaseTextures();
}
void NativeView::fail(const QString& message) {
    error_=message;timer_.stop();qWarning()<<message;
    if(!smokeOutput_.isEmpty()){QApplication::exit(4);return;}
    QMessageBox::critical(this,"Gunny E6 native preview",message);
}
void NativeView::initializeGL() {
    // A recreated GL context has no old texture names. Reload from the source.
    contextReady_=false;ready_=false;loading_=false;textures_.clear();bytes_=0;scene_=-1;wanted_=-1;
    const char* vertex="attribute vec2 position;attribute vec2 texcoord;varying vec2 uv;void main(){uv=texcoord;gl_Position=vec4(position.x/320.0-1.0,1.0-position.y/240.0,0.0,1.0);}";
    const char* fragment="#ifdef GL_ES\nprecision mediump float;\n#endif\nvarying vec2 uv;uniform sampler2D image;void main(){gl_FragColor=texture2D(image,uv);}";
    program_.removeAllShaders();
    qDebug()<<"gl_version"<<reinterpret_cast<const char*>(glGetString(GL_VERSION))
            <<"renderer"<<reinterpret_cast<const char*>(glGetString(GL_RENDERER));
    if(!program_.addShaderFromSourceCode(QGLShader::Vertex,vertex) ||
       !program_.addShaderFromSourceCode(QGLShader::Fragment,fragment) || !program_.link()) {
        // Avoid re-entering Qt painting with a modal dialog inside initializeGL.
        error_=program_.log();qWarning()<<error_;timer_.stop();return;
    }
    glDisable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);glDisable(GL_DITHER);
    glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
    contextReady_=true;beginScene(0);
}
void NativeView::resizeGL(int w,int h) {glViewport((w-640)/2,(h-480)/2,640,480);}
void NativeView::releaseTextures() {
    for(QMap<QString,Texture>::iterator it=textures_.begin();it!=textures_.end();++it) glDeleteTextures(1,&it.value().id);
    textures_.clear();bytes_=0;
}
bool NativeView::upload(const QString& name,const QImage& image) {
    if(image.isNull()) return false;
    // Source PNGs are never resized, palette-reduced or recompressed.
    QImage rgba=QGLWidget::convertToGLFormat(image);Texture t;
    t.width=image.width();t.height=image.height();t.bytes=t.width*t.height*4;t.used=++serial_;
    if(!trim(t.bytes))return false;
    glGenTextures(1,&t.id);glBindTexture(GL_TEXTURE_2D,t.id);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
    glPixelStorei(GL_UNPACK_ALIGNMENT,1);
    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,t.width,t.height,0,GL_RGBA,GL_UNSIGNED_BYTE,rgba.constBits());
    if(glGetError()!=GL_NO_ERROR) {glDeleteTextures(1,&t.id);return false;}
    textures_.insert(name,t);bytes_+=t.bytes;return true;
}
bool NativeView::trim(int incoming) {
    // Includes a full native terrain plus the current weapon's normal/POW pages.
    const int budget=12*1024*1024;
    while(bytes_+incoming>budget) {
        QMap<QString,Texture>::iterator oldest=textures_.end();
        for(QMap<QString,Texture>::iterator it=textures_.begin();it!=textures_.end();++it)
            if(!needed_.contains(it.key()) && (oldest==textures_.end() || it.value().used<oldest.value().used)) oldest=it;
        if(oldest==textures_.end()) {qWarning()<<"Scene exceeds 12 MiB texture budget";return false;}
        if(visible_.contains(oldest.key()))ready_=false;
        bytes_-=oldest.value().bytes;glDeleteTextures(1,&oldest.value().id);textures_.erase(oldest);
    }
    return true;
}
void NativeView::beginScene(int next,bool reset) {
    if(!contextReady_ || loading_) return;
    if(next==2) {
        QString error;
        if(!lab_.prepare(root_,reset,error)){fail(error);return;}
        if(reset) {
            const QString prefix=QString("land%1-").arg(lab_.map);
            makeCurrent();
            for(QMap<QString,Texture>::iterator it=textures_.begin();it!=textures_.end();) {
                if(it.key().startsWith(prefix)){bytes_-=it.value().bytes;glDeleteTextures(1,&it.value().id);it=textures_.erase(it);ready_=false;}
                else ++it;
            }
        }
    }
    loading_=true;wanted_=next;++generation_;needed_.clear();decoded_.clear();pending_.clear();
    needed_.insert("army-small-white");
    if(next==0) {needed_.insert("lobby780");needed_.insert("lobby780-online");needed_.insert("lobby780-forge");}
    else if(next==1) {needed_.insert("roomlist-background");needed_.insert("roomlist-card-free");}
    else needed_.unite(lab_.assets());
    dispatch();commitScene();
}
void NativeView::dispatch() {
    // At most one decoded/in-flight image, including large effect pages.
    if(!pending_.isEmpty()||!decoded_.isEmpty())return;
    if(needed_.contains("army-small-white")&&!textures_.contains("army-small-white")) {
        pending_.insert("army-small-white");worker_.enqueue("army-small-white",generation_);return;
    }
    for(QSet<QString>::const_iterator it=needed_.begin();it!=needed_.end();++it)
        if(!textures_.contains(*it)){pending_.insert(*it);worker_.enqueue(*it,generation_);return;}
}
void NativeView::decoded(QString name,QImage image,int generation,QString error) {
    if(generation!=generation_) return;
    pending_.remove(name);
    if(!error.isEmpty()) {fail(name+": "+error);return;}
    decoded_.insert(name,image); // <= 4 bounded decode jobs, never in paintGL.
}
void NativeView::commitScene() {
    for(QSet<QString>::const_iterator it=needed_.begin();it!=needed_.end();++it) if(!textures_.contains(*it)) return;
    if(!loading_&&scene_==wanted_&&ready_)return;
    const int previous=scene_;
    loading_=false;scene_=wanted_;visible_=needed_;ready_=true;simulationAt_=clock_.elapsed();simulationDebt_=0;
    if(previous==2&&scene_!=2) {
        makeCurrent();
        const QString prefix=QString("land%1-").arg(lab_.map);
        for(QMap<QString,Texture>::iterator it=textures_.begin();it!=textures_.end();) {
            if(it.key().startsWith(prefix)){bytes_-=it.value().bytes;glDeleteTextures(1,&it.value().id);it=textures_.erase(it);}
            else ++it;
        }
        lab_.strips.clear();lab_.terrain.collision.clear();lab_.terrain.hard.clear();lab_.flying=false;lab_.blastAge=-1;
    }
    ++transitions_;qDebug()<<"scene_ready"<<scene_<<"ms"<<clock_.elapsed()<<"texture_bytes"<<bytes_;
}
void NativeView::frame() {
    if(!contextReady_ || !error_.isEmpty()) return;
    // Upload at most one image per timer turn; old scene stays visible until all
    // destination textures are ready. No file open, PNG decode or socket wait in paintGL.
    if(!decoded_.isEmpty()) {
        makeCurrent();QMap<QString,QImage>::iterator it=decoded_.begin();
        QImage image=it.value();
        if(wanted_==2) {
            lab_.accept(it.key(),image);const QString prefix=QString("land%1-").arg(lab_.map);
            if(it.key().startsWith(prefix)){int tile=it.key().mid(prefix.size()).toInt();if(lab_.strips.contains(tile))image=lab_.strips[tile];}
        }
        const bool ok=upload(it.key(),image);decoded_.erase(it);
        if(!ok) {fail("GPU texture upload failed or scene exceeds its budget");return;}
        if(!error_.isEmpty()) return;commitScene();dispatch();
    }
    const int now=clock_.elapsed();
    if(scene_==2&&wanted_==2&&ready_&&!loading_) {
        simulationDebt_+=now-simulationAt_;simulationAt_=now;
        for(int catchup=0;catchup<12;++catchup) {
            int interval=lab_.flying?39:33;if(simulationDebt_<interval)break;
            simulationDebt_-=interval;lab_.tick();
            if(lab_.dirty){makeCurrent();updateTerrain();lab_.dirty=false;}
        }
    }else simulationAt_=now;
    if(benchmark_ && now>=switchAt_ && !loading_) {beginScene((scene_+1)%3);switchAt_=now+3000;}
    if(now-lastReport_>=1000) {
        renderFps_=frames_*1000/(now-lastReport_);
        qDebug()<<"render_fps"<<(frames_*1000.0/(now-lastReport_))<<"textures"<<bytes_<<"transitions"<<transitions_;
        frames_=0;lastReport_=now;
    }
    updateGL();
    if(assetAudit_&&smokeStage_==5&&!loading_) {
        qDebug()<<"asset_audit"<<auditIndex_<<"map"<<lab_.map<<"weapon"<<lab_.weapon<<"pow"<<lab_.powered<<"textures"<<bytes_;
        if(auditIndex_==114){auditIndex_=115;beginScene(0);return;}
        if(auditIndex_==115){
            if(!lab_.strips.isEmpty()||!lab_.terrain.collision.empty()){qWarning()<<"terrain_release_failed";QApplication::exit(5);return;}
            qDebug()<<"terrain_released";auditIndex_=116;beginScene(2);return;
        }
        if(auditIndex_==116){qDebug()<<"asset_audit_passed";QApplication::exit(0);return;}
        const int maps[3]={0,1,40};int index=auditIndex_++,w=index%38/2;bool reset=lab_.map!=maps[index/38];
        lab_.map=maps[index/38];lab_.weapon=w>=6?w+1:w;lab_.powered=(index%2)!=0;beginScene(2,reset);return;
    }
    if(!smokeOutput_.isEmpty() && ready_ && !loading_) {
        QString name;
        if(smokeStage_<2)name=scene_==0?"lobby":"rooms";
        else if(smokeStage_==2)name="battle-idle";
        else if(smokeStage_==3&&lab_.flying&&lab_.ball.age>=10)name="battle-flight";
        else if(smokeStage_>=3&&lab_.impacts>0&&lab_.blastAge>=5)name="battle-impact";
        if(name.isEmpty())return;
        const QString file=smokeOutput_+'/'+name+".png";
        if(smokeFrame_.isNull() || !smokeFrame_.save(file)) {qWarning()<<"smoke_capture_failed";QApplication::exit(3);return;}
        qDebug()<<"smoke_scene"<<scene_<<"texture_bytes"<<bytes_;
        if(smokeStage_<2) {++smokeStage_;beginScene(smokeStage_);}
        else if(smokeStage_==2){smokeStage_=3;lab_.actors[lab_.active].power=35;lab_.fire();}
        else if(name=="battle-flight")smokeStage_=4;
        else {smokeStage_=5;qDebug()<<"smoke_passed shots"<<lab_.shots<<"impacts"<<lab_.impacts;if(assetAudit_)auditIndex_=0;else QApplication::exit(0);}
    }
}
void NativeView::smokeTest(const QString& output,bool audit) {
    smokeOutput_=output;assetAudit_=audit;QDir().mkpath(output);QTimer::singleShot(audit?120000:20000,this,SLOT(smokeTimeout()));
}
void NativeView::smokeTimeout() {if(smokeStage_!=5||(assetAudit_&&auditIndex_<116)) {qWarning()<<"smoke_timeout";QApplication::exit(2);}}
void NativeView::flush(GLuint texture,const std::vector<gunny::Vertex>& vertices) {
    if(vertices.empty()) return;
    glBindTexture(GL_TEXTURE_2D,texture);
    program_.enableAttributeArray("position");program_.enableAttributeArray("texcoord");
    program_.setAttributeArray("position",GL_FLOAT,&vertices[0].x,2,sizeof(gunny::Vertex));
    program_.setAttributeArray("texcoord",GL_FLOAT,&vertices[0].u,2,sizeof(gunny::Vertex));
    glDrawArrays(GL_TRIANGLES,0,static_cast<GLsizei>(vertices.size()));
    program_.disableAttributeArray("position");program_.disableAttributeArray("texcoord");
}
void NativeView::draw(const QString& name,int x,int y) {
    QMap<QString,Texture>::iterator it=textures_.find(name);if(it==textures_.end()) return;
    Texture& t=it.value();t.used=++serial_;std::vector<gunny::Vertex> vertices;vertices.reserve(6);
    gunny::quad(vertices,float(x),float(y),float(t.width),float(t.height),0,1,1,-1);flush(t.id,vertices);
}
void NativeView::drawRegion(const QString& name,int x,int y,int sx,int sy,int w,int h,bool mirror) {
    if(!textures_.contains(name)||w<=0||h<=0)return;
    Texture& t=textures_[name];t.used=++serial_;std::vector<gunny::Vertex> vertices;vertices.reserve(6);
    float u=float(mirror?sx+w:sx)/t.width,uw=float(mirror?-w:w)/t.width;
    gunny::quad(vertices,float(x),float(y),float(w),float(h),u,1-float(sy)/t.height,uw,-float(h)/t.height);flush(t.id,vertices);
}
void NativeView::drawWeapon(int section,int frame,int x,int y,bool mirror) {
    const BattleLab::Region& r=lab_.region(section,frame);int dx=mirror?-r.dx-r.w:r.dx;
    drawRegion(lab_.pages[r.page],x+dx,y+r.dy,r.x,r.y,r.w,r.h,mirror);
}
void NativeView::drawBattle() {
    draw(QString("bg%1").arg(lab_.map),0,0);
    for(int i=0;i<10;++i){int x=i*120-lab_.cameraX*2;if(x>-120&&x<640)draw(QString("land%1-%2").arg(lab_.map).arg(i),x,-lab_.cameraY*2);}
    for(int i=0;i<2;++i)drawRegion(QString("hero-idle-%1").arg(i),(lab_.actors[i].x-lab_.cameraX)*2-32,
        (lab_.actors[i].y-lab_.cameraY)*2-76,0,0,64,80,lab_.actors[i].face<0);
    if(lab_.flying) {
        int section=lab_.powered?1:0,rows=std::max(1,lab_.sections[section].size()/16);
        drawWeapon(section,gunny::projectileFrame(lab_.ball,rows),(lab_.ball.x/256-lab_.cameraX)*2,(lab_.ball.y/256-lab_.cameraY)*2);
    }
    if(lab_.blastAge>=0)drawWeapon(lab_.powered?7:6,std::min(24,lab_.blastAge),(lab_.blastX-lab_.cameraX)*2,(lab_.blastY-lab_.cameraY)*2);
    const gunny::Actor& u=lab_.actors[lab_.active];
    text(QString("Map %1  Weapon %2  POW %3").arg(lab_.map).arg(lab_.weapon).arg(lab_.powered?1:0),16,38);
    text(QString("Angle %1  Power %2  Wind %3").arg(u.angle).arg(u.power).arg(lab_.wind),16,62);
    text("Space fire  W weapon  P POW  M map",16,400);
    text("Arrows angle/power  G wind  H side  R reset",16,424);
}
void NativeView::updateTerrain() {
    int cx=lab_.blastX*2,cy=lab_.blastY*2,outer=lab_.craterR*2+4;
    for(QMap<int,QImage>::const_iterator it=lab_.strips.begin();it!=lab_.strips.end();++it) {
        const QString name=QString("land%1-%2").arg(lab_.map).arg(it.key());if(!textures_.contains(name))continue;
        int left=std::max(0,cx-outer-it.key()*120),right=std::min(119,cx+outer-it.key()*120);
        int top=std::max(0,cy-outer),bottom=std::min(659,cy+outer);
        if(left>right||top>bottom)continue;
        QImage rgba=QGLWidget::convertToGLFormat(it.value().copy(left,top,right-left+1,bottom-top+1));
        glBindTexture(GL_TEXTURE_2D,textures_[name].id);
        glTexSubImage2D(GL_TEXTURE_2D,0,left,660-bottom-1,rgba.width(),rgba.height(),GL_RGBA,GL_UNSIGNED_BYTE,rgba.constBits());
    }
}
void NativeView::text(const QString& value,int x,int y) {
    if(!textures_.contains("army-small-white")) return;
    const Texture& t=textures_["army-small-white"];std::vector<gunny::Vertex> vertices;vertices.reserve(value.size()*6);
    for(int i=0;i<value.size();++i) {
        if(!glyphs_.contains(value[i].unicode())) continue;
        Glyph glyph=glyphs_[value[i].unicode()];int sx=(glyph.index%16)*26,sy=(glyph.index/16)*22;
        gunny::quad(vertices,float(x),float(y),26,22,float(sx)/t.width,1-float(sy)/t.height,26.0f/t.width,-22.0f/t.height);
        x+=glyph.advance;
    }
    flush(t.id,vertices); // one draw call for the whole label, not each glyph.
}
void NativeView::paintGL() {
    glViewport(0,0,640,480);
    glClearColor(0.03f,0.03f,0.03f,1);glClear(GL_COLOR_BUFFER_BIT);
    ++frames_;
    if(!contextReady_)return;
    if(!ready_) {
        program_.bind();program_.setUniformValue("image",0);
        text("Loading...",240,220);text(QString("FPS %1").arg(renderFps_),520,12);program_.release();return;
    }
    program_.bind();program_.setUniformValue("image",0);
    if(scene_==0) {
        draw("lobby780",0,0);draw("lobby780-forge",102,102);draw("lobby780-online",140,226);
    } else if(scene_==1) {
        draw("roomlist-background",0,0);
        // No fake online rooms. Only test the existing art and scene transition.
        draw("roomlist-card-free",24,120);
    } else drawBattle();
    text(scene_==2?"NATIVE PHYSICS LAB":"NATIVE RENDER PREVIEW",16,12);
    text(QString("FPS %1").arg(renderFps_),520,12);
    text(scene_==2?"Esc lobby":"Enter scene    Esc exit",16,448);
    if(loading_) text("Loading...",16,420);
    if(!networkStatus_.isEmpty()) text(networkStatus_,16,36);
    const GLenum drawError=glGetError();if(drawError!=GL_NO_ERROR) qWarning()<<"gl_draw_error"<<drawError;
    if(!smokeOutput_.isEmpty() && scene_==wanted_&&smokeStage_<5) {
        // Capture before the double-buffer swap. Reading the recycled back
        // buffer after updateGL can produce an empty image on desktop drivers.
        QImage pixels(640,480,QImage::Format_ARGB32);
        glReadPixels(0,0,640,480,GL_RGBA,GL_UNSIGNED_BYTE,pixels.bits());
        smokeFrame_=pixels.rgbSwapped().mirrored();
    }
    program_.release();
}
void NativeView::keyPressEvent(QKeyEvent* event) {
    if(scene_==2&&wanted_==2&&ready_&&!loading_) {
        if(event->key()==Qt::Key_Escape){beginScene(0);return;}
        if(!lab_.idle())return;
        gunny::Actor& u=lab_.actors[lab_.active];
        switch(event->key()) {
        case Qt::Key_Up:u.angle=std::min(gunny::maxAngle(lab_.weapon),u.angle+1);break;
        case Qt::Key_Down:u.angle=std::max(gunny::minAngle(lab_.weapon),u.angle-1);break;
        case Qt::Key_Right:u.power=std::min(100,u.power+1);break;
        case Qt::Key_Left:u.power=std::max(0,u.power-1);break;
        case Qt::Key_Space:case Qt::Key_Return:case Qt::Key_Enter:if(!event->isAutoRepeat())lab_.fire();break;
        case Qt::Key_W:lab_.nextWeapon();beginScene(2);break;
        case Qt::Key_P:lab_.powered=!lab_.powered;beginScene(2);break;
        case Qt::Key_M:lab_.nextMap();beginScene(2,true);break;
        case Qt::Key_R:beginScene(2,true);break;
        case Qt::Key_G:lab_.wind=lab_.wind==30?-30:lab_.wind+5;break;
        case Qt::Key_H:lab_.active=1-lab_.active;lab_.camera();break;
        default:QGLWidget::keyPressEvent(event);
        }
        return;
    }
    if(event->key()==Qt::Key_Escape)close();
    else if(event->key()==Qt::Key_Return || event->key()==Qt::Key_Enter || event->key()==Qt::Key_Space)beginScene((scene_+1)%3);
    else QGLWidget::keyPressEvent(event);
}
void NativeView::mousePressEvent(QMouseEvent*) {if(scene_==2){if(!loading_&&ready_)lab_.fire();}else beginScene((scene_+1)%3);}
void NativeView::hideEvent(QHideEvent* event) {timer_.stop();QGLWidget::hideEvent(event);}
void NativeView::showEvent(QShowEvent* event) {lastReport_=clock_.elapsed();simulationAt_=lastReport_;frames_=0;timer_.start(16);QGLWidget::showEvent(event);}
void NativeView::connected() {
    unsigned char kit[3]={0,0,0};gunny::Bytes body;
    const gunny::Bytes wire=gunny::request(GUNNY_LEGACY_MAGIC,0,0,gunny::JavaString(),kit,body);
    reply_.clear();socket_.write(reinterpret_cast<const char*>(&wire[0]),static_cast<qint64>(wire.size()));
}
void NativeView::received() {
    // Probe only: no credentials, room mutations or battle commands.
    try {
        while(socket_.bytesAvailable()>0) {
            QByteArray data=socket_.read(qMin<qint64>(4096,socket_.bytesAvailable()));
            if(reply_.feed(reinterpret_cast<const unsigned char*>(data.constData()),data.size())) {
                networkTimeout_.stop();
                const QByteArray body(reply_.body.empty()?"":reinterpret_cast<const char*>(&reply_.body[0]),static_cast<int>(reply_.body.size()));
                networkStatus_=reply_.status==200 && body.contains("\"wireEpoch\":"+QByteArray::number(GUNNY_EPOCH)+",") &&
                    body.contains("\"version\":\""+QByteArray(GUNNY_VERSION)+"\"") ? "TCP compatible" : "TCP version mismatch";
                socket_.disconnectFromHost();return;
            }
        }
    } catch(const std::exception& e) {networkStatus_="TCP invalid reply";qWarning()<<e.what();socket_.abort();}
}
void NativeView::socketError(QAbstractSocket::SocketError) {networkTimeout_.stop();networkStatus_="TCP unavailable";qWarning()<<socket_.errorString();}
void NativeView::networkTimeout() {networkStatus_="TCP timeout";socket_.abort();}
