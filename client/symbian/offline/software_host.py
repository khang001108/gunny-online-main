"""Select the CPU renderer at build time; shared game/IO code stays identical."""
from pathlib import Path
from build_offline import replace_body

def generate(work):
    path=work/'offline_host.cpp';s=path.read_text(encoding='utf-8')
    s='#include "cpu_blit.h"\n'+s
    s=s.replace('    if(QByteArray((const char*)glGetString(GL_RENDERER)).contains("EKA2L1"))return;','')
    s=s.replace('static const int CPU_BUDGET=8*1024*1024,GPU_BUDGET=16*1024*1024;','static const int CPU_BUDGET=4*1024*1024,GPU_BUDGET=0;')
    begin=s.index('static QGLFormat nativeFormat()');end=s.index('\nstruct NextFrame',begin)
    s=s[:begin]+'static int nativeFormat(){return 0;}\n'+s[end:]
    begin=s.index('void OfflineHost::initializeGL()');end=s.index('static QImage transformed',begin)
    s=s[:begin]+'''
void OfflineHost::initializeGL(){ready_=true;softwareBytes_=0;softwareTiles_.clear();qDebug()<<"native_software_renderer"<<GUNNY_WIDTH<<GUNNY_HEIGHT;}
void OfflineHost::resizeGL(int,int){}
void OfflineHost::flush(){}
void OfflineHost::trimGpu(int){}
void OfflineHost::evictPreparedTest(int id){
    for(QHash<SoftwareKey,SoftwareTile>::iterator i=softwareTiles_.begin();i!=softwareTiles_.end();){if(i.key().source==id){softwareBytes_-=i.value().image.byteCount();i=softwareTiles_.erase(i);}else ++i;}
}
void OfflineHost::quad(GLuint,float,float,float,float,int,int,int,int,int,QRgb,float,float,float,float){}
void OfflineHost::rect(float,float,float,float,QRgb){}
static quint64 frameKey(int x,int y,int w,int h){return (quint64(quint16(x))<<48)|(quint64(quint16(y))<<32)|(quint64(quint16(w))<<16)|quint16(h);}
static void transformPoint(float x,float y,int w,int h,int tr,float& dx,float& dy){switch(tr){case 1:dx=x;dy=h-y;break;case 2:dx=w-x;dy=y;break;case 3:dx=w-x;dy=h-y;break;case 4:dx=y;dy=x;break;case 5:dx=h-y;dy=x;break;case 6:dx=y;dy=w-x;break;case 7:dx=h-y;dy=w-x;break;default:dx=x;dy=y;}}
GLuint OfflineHost::texture(int id,int x,int y,int w,int h,int){return softwareImage(id,x,y,w,h,0).isNull()?0:1;}
''' + s[end:]
    before=s.index('void OfflineHost::drawRegion(')
    s=s[:before]+'''
QImage OfflineHost::softwareImage(int id,int x,int y,int w,int h,int tr){
    if(!images_.contains(id))return QImage();NativeImage& r=images_[id];SoftwareKey key={id,x,y,w,h,tr};
    QHash<SoftwareKey,SoftwareTile>::iterator found=softwareTiles_.find(key);
    if(!r.mutableImage&&found!=softwareTiles_.end()){found.value().used=++serial_;return found.value().image;}
    QImage part=preparedRegion(id,x,y,w,h);if(part.isNull()){QImage* original=decode(id);if(!original)return QImage();part=original->copy(x,y,w,h);}
    QImage result=transformed(part,tr).convertToFormat(QImage::Format_ARGB32_Premultiplied);
    if(!r.mutableImage&&result.byteCount()<=4*1024*1024){
        while(!softwareTiles_.isEmpty()&&softwareBytes_+result.byteCount()>4*1024*1024){QHash<SoftwareKey,SoftwareTile>::iterator old=softwareTiles_.begin();for(QHash<SoftwareKey,SoftwareTile>::iterator i=softwareTiles_.begin();i!=softwareTiles_.end();++i)if(i.value().used<old.value().used)old=i;softwareBytes_-=old.value().image.byteCount();softwareTiles_.erase(old);}
        SoftwareTile tile;tile.image=result;tile.used=++serial_;softwareBytes_+=result.byteCount();softwareTiles_.insert(key,tile);
    }
    return result;
}
''' + s[before:]
    s=s.replace('image->constScanLine(', 'static_cast<const QImage*>(image)->scanLine(')
    s=s.replace('part.constScanLine(', 'static_cast<const QImage&>(part).scanLine(').replace('rows.constScanLine(', 'static_cast<const QImage&>(rows).scanLine(').replace('part.constBits()', 'static_cast<const QImage&>(part).bits()')
    s=replace_body(s,'OfflineHost::~OfflineHost()', '''timer_.stop();if(frameLog_.isOpen()){frameLog_.write(frameRows_);frameLog_.close();}gunnyNetworkCloseAll();gunnyStopTone();
#ifdef Q_OS_SYMBIAN
    gunnyMusicClose();
#endif
    qDeleteAll(files_);host=0;''')
    s=replace_body(s,'void OfflineHost::releaseImage(int id)', '''
    for(QHash<SoftwareKey,SoftwareTile>::iterator i=softwareTiles_.begin();i!=softwareTiles_.end();){if(i.key().source==id){softwareBytes_-=i.value().image.byteCount();i=softwareTiles_.erase(i);}else ++i;}
    images_.remove(id);
''')
    s=replace_body(s,'void OfflineHost::drawRegion(', '''
    if(!state_.target&&!surfacePainter_.isActive())return;
    if(state_.target){QImage part=preparedRegion(image,sx,sy,w,h);if(part.isNull()){QImage* src=decode(image);if(!src)return;part=src->copy(sx,sy,w,h);}part=transformed(part,tr);QImage* dst=decode(state_.target);if(!dst)return;QPainter p(dst);p.setClipRect(state_.clip);p.drawImage(x,y,part);p.end();changed(state_.target,QRect(x,y,part.width(),part.height()));return;}
    if(!state_.clip.intersects(QRect(x,y,tr>=4?h:w,tr>=4?w:h))||!images_.contains(image))return;
    NativeImage& r=images_[image];bool frame=r.frameRegions.contains(frameKey(sx,sy,w,h));
    const bool region=tr||frame;QImage pixels=region?softwareImage(image,sx,sy,w,h,tr):softwareImage(image,0,0,r.width,r.height,0);
    if(pixels.isNull())return;
#ifdef GUNNY_REFERENCE_RASTER
    surfacePainter_.setClipRect(state_.clip);
    if(region)surfacePainter_.drawImage(x,y,pixels);else surfacePainter_.drawImage(QPoint(x,y),pixels,QRect(sx,sy,w,h));
#else
    CpuBlit::draw(reinterpret_cast<uint32_t*>(surfaceImage_.bits()),surfaceImage_.width(),surfaceImage_.height(),surfaceImage_.bytesPerLine()/4,
        reinterpret_cast<const uint32_t*>(static_cast<const QImage&>(pixels).bits()),pixels.width(),pixels.height(),pixels.bytesPerLine()/4,
        region?0:sx,region?0:sy,region?pixels.width():w,region?pixels.height():h,x,y,state_.clip.x(),state_.clip.y(),state_.clip.x()+state_.clip.width(),state_.clip.y()+state_.clip.height());
#endif
    ++draws_;
''')
    s=replace_body(s,'void OfflineHost::primitive(', '''
    const int x=a[1],y=a[2],w=a[3],h=a[4];QRgb color=0xff000000u|state_.color;
    if(!state_.target&&!surfacePainter_.isActive())return;
    QImage* dst=state_.target?decode(state_.target):&surfaceImage_;if(!dst)return;
    QPainter local;QPainter* paint=&surfacePainter_;if(state_.target){local.begin(dst);paint=&local;}QPainter& p=*paint;
    p.save();p.setClipRect(state_.clip);QPen pen;pen.setColor(QColor(color));if(state_.stroke)pen.setStyle(Qt::DotLine);p.setPen(pen);p.setBrush(Qt::NoBrush);QFont f("Sans");f.setPixelSize(state_.font);p.setFont(f);
    if(op==21)p.fillRect(x,y,w,h,QColor(color));else if(op==22)p.drawRect(x,y,w,h);else if(op==23)p.drawLine(x,y,w,h);else if(op==24||op==25){if(op==24)p.setBrush(QColor(color));p.drawRoundedRect(x,y,w,h,a[5]/2.0,a[6]/2.0,Qt::AbsoluteSize);}else if(op==26){p.setBrush(QColor(color));p.drawPie(x,y,w,h,a[5]*16,a[6]*16);}else if(op==27)p.drawArc(x,y,w,h,a[5]*16,a[6]*16);else if(op==28){p.setBrush(QColor(color));QPolygon points;points<<QPoint(x,y)<<QPoint(w,h)<<QPoint(a[5],a[6]);p.drawPolygon(points);}else if(op==31)p.drawText(x,y+QFontMetrics(f).ascent(),text);else if(op==32){QImage part=dst->copy(x,y,w,h);p.drawImage(a[5],a[6],part);}
    p.restore();if(state_.target){local.end();changed(state_.target,QRect(0,0,dst->width(),dst->height()));}++draws_;
''')
    begin=s.index('    if(op==89)');end=s.index('    if(op==86',begin)
    s=s[:begin]+'    if(op==89||op==88)return 0;\n'+s[end:]
    begin=s.index('    if(op==92||op==93)');end=s.index('    if(op==34)',begin)
    s=s[:begin]+'''
    if(op==92||op==93){if(smokeDir.isEmpty()||!painting_)return -1;QByteArray pixels((const char*)static_cast<const QImage&>(surfaceImage_).bits(),surfaceImage_.byteCount());if(op==93){gpuReference_=pixels;return 0;}bool same=pixels==gpuReference_;gpuReference_.clear();return same?0:-1;}
    if(op==96){if(smokeDir.isEmpty()||!painting_)return -1;QImage* expected=decode(args[0]);if(!expected||expected->size()!=surfaceImage_.size())return -1;int different=0;for(int y=0;y<GUNNY_HEIGHT;y++)for(int x=0;x<GUNNY_WIDTH;x++)if((expected->pixel(x,y)&0xffffff)!=(surfaceImage_.pixel(x,y)&0xffffff))++different;return different;}
''' + s[end:]
    begin=s.index('    if(!ready_)return;PlatformElapsedClock measure;',s.index('void OfflineHost::paintGL()'))
    end=s.index('    const quint64 beforeDraws',begin)
    s=s[:begin]+'''    if(!ready_)return;PlatformElapsedClock measure;measure.start();painting_=true;surfacePainter_.begin(&surfaceImage_);surfacePainter_.setRenderHint(QPainter::SmoothPixmapTransform,false);surfacePainter_.setRenderHint(QPainter::Antialiasing,false);
''' + s[end:]
    s=s.replace('shader_.release();painting_=false;','surfacePainter_.end();painting_=false;')
    s=s.replace('"gpu_KiB=%10 images_KiB=%11', '"gpu_KiB=%10 images_KiB=%11')
    s=s.replace('PC GPU (not phone GPU)','CPU raster (no GPU)')
    import re
    s=re.sub(r'\b640\b','GUNNY_WIDTH',s);s=re.sub(r'\b480\b','GUNNY_HEIGHT',s)
    s=s.replace('Gunny E6 Offline','Gunny E72').replace('Bản này dành cho màn hình E6 GUNNY_WIDTH×GUNNY_HEIGHT.','Bản này dành cho màn hình E72 320×240.')
    s=s.replace('QByteArray(1,char(2))','QByteArray(1,char(1))')
    s=s.replace('"/data/GunnyOffline/game.pak"','"/data/GunnyOfflineE72/game.pak"')
    # Both renderers compile from this shared source; no GLES import may leak.
    import re
    if re.search(r'\b(?:gl[A-Z]\w*|QGL\w*)',s):raise ValueError('GPU call leaked into software renderer')
    path.write_text(s,encoding='utf-8')
