#ifndef GUNNY_NATIVE_SURFACE_H
#define GUNNY_NATIVE_SURFACE_H
#include "gunny_profile.h"
#include <QtCore/QtGlobal>
#include <QtCore/QTime>
#if QT_VERSION >= 0x040700
#include <QtCore/QElapsedTimer>
#else
class QElapsedTimer {QTime time_;public:void start(){time_.start();}qint64 elapsed()const{return time_.elapsed();}};
#endif
#ifdef GUNNY_SOFTWARE
#include <QtGui/QWidget>
#include <QtGui/QImage>
#include <QtGui/QPainter>
typedef unsigned int GLuint;
class NativeSurface:public QWidget {
    bool initialized_;
protected:
    QImage surfaceImage_;
    virtual void initializeGL()=0;virtual void paintGL()=0;
    void paintEvent(QPaintEvent*){if(!initialized_){initializeGL();initialized_=true;}paintGL();QPainter p(this);p.drawImage(0,0,surfaceImage_);}
public:
    explicit NativeSurface(int):QWidget(0),initialized_(false),surfaceImage_(GUNNY_WIDTH,GUNNY_HEIGHT,QImage::Format_RGB32){surfaceImage_.fill(0xff000000);}
    void makeCurrent(){}void updateGL(){repaint();}QImage grabFrameBuffer(){return surfaceImage_;}
};
struct SoftwareKey {
    int source,x,y,w,h,transform;
    bool operator==(const SoftwareKey& b)const{return source==b.source&&x==b.x&&y==b.y&&w==b.w&&h==b.h&&transform==b.transform;}
};
inline uint qHash(const SoftwareKey& k){return uint(k.source)*2654435761u^uint(k.x)*97u^uint(k.y)*193u^uint(k.w)*389u^uint(k.h)*769u^uint(k.transform);}
struct SoftwareTile {QImage image;quint64 used;};
#else
#include <QtOpenGL/QGLWidget>
#include <QtOpenGL/QGLShaderProgram>
typedef QGLWidget NativeSurface;
#endif
#endif
