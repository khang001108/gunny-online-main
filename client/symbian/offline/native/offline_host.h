#ifndef GUNNY_OFFLINE_HOST_H
#define GUNNY_OFFLINE_HOST_H
#include "surface.h"
#include <QtCore/QMap>
#include <QtCore/QHash>
#include <QtGui/QImage>
#include <QtCore/QRect>
#include <QtCore/QVector>
#include <QtCore/QSet>
#include <QtCore/QMutex>
#include "platform_file.h"
#include "platform_clock.h"
#include <vector>
#include "asset_store.h"
#include "pow_zoom.h"
#include "raw_key_bridge.h"
namespace Phonon {class AudioOutput;}

struct NativeImage {
    QString file;QByteArray encoded;QImage image;int width,height;quint64 used;quint64 version;bool mutableImage;qint64 offset;QHash<int,quint64> pageVersions;
    QHash<quint64,qint64> preparedOffsets;QHash<quint64,int> frameRegions;QVector<QRect> frameRects;
    NativeImage():width(0),height(0),used(0),version(0),mutableImage(false),offset(0){}
};
struct NativeTexture {bool pinned;GLuint id;int width,height,source;quint64 used,version;int bytes;};
struct NativeVertex {float x,y,u,v,r,g,b,a;};
class OfflineHost:public NativeSurface {
    Q_OBJECT
public:
    OfflineHost(const AssetStore& assets,const QString& profile);
    ~OfflineHost();
    int command(int op,int* args,int count,signed char* bytes,int byteCount,int* pixels,int pixelCount,const QString& text);
    QString text(int op,int handle,const QString& value);
    QString error;QString smokeDir,effectsDir,testDevice,onlineEndpoint,onlineRole;int smokeStage,pcTestSeconds;bool failed,runAudit,legacyEffects;
    bool openFrameLog(const QString& path);
#ifdef Q_OS_SYMBIAN
    bool rawKeyboardEvent(int kind,quint32 scan,quint32 code,quint32 modifiers,int repeats);
#endif
    void finishLogs();
    bool routeGameInput(QEvent* event);
protected:
    void initializeGL();void resizeGL(int w,int h);void paintGL();
    void keyPressEvent(QKeyEvent* e);void keyReleaseEvent(QKeyEvent* e);
    void focusOutEvent(QFocusEvent* e);
    void mousePressEvent(QMouseEvent* e);void mouseReleaseEvent(QMouseEvent* e);void mouseMoveEvent(QMouseEvent* e);
    void closeEvent(QCloseEvent* e);
private slots:
    void applyMusic(QString text);void playTone(int value);void applyLevels(int music,int effects);void tick();void dialog();void musicFinished();void warmPrepared();void finishOnlineCheck();
private:
    AssetStore assets_;QString profile_,audioState_,playingTrack_;QMap<int,NativeImage> images_;QHash<int,AssetStream*> files_;QMap<int,QString> stores_;QStringList storeNames_;
    int nextImage_,nextFile_,nextStore_;quint64 serial_;int cpuBytes_,gpuBytes_;bool ready_,painting_,dialogPending_;
    QHash<quint64,NativeTexture> textures_;GLuint white_,batchTexture_;QRect batchClip_;std::vector<NativeVertex> batch_;
    int positionAttribute_,uvAttribute_,colorAttribute_;
    QHash<QString,int> primitiveTiles_;int primitiveBytes_;
    QHash<quint64,int> rgbTiles_;int rgbBytes_,rgbLastUse_;
    bool pixelsChecked_;
    bool vertexArraysReady_,scissorReady_;QRect appliedClip_;
    struct State {int target,color,stroke,font;QRect clip;State():target(0),color(0),stroke(0),font(16),clip(0,0,GUNNY_WIDTH,GUNNY_HEIGHT){}} state_;
#ifdef GUNNY_SOFTWARE
    QPainter surfacePainter_;QHash<SoftwareKey,SoftwareTile> softwareTiles_;int softwareBytes_;
    QImage softwareImage(int id,int x,int y,int w,int h,int transform);
#else
    QGLShaderProgram shader_;
#ifdef Q_OS_SYMBIAN
    GLuint nativeProgram_;
#endif
#endif
    PlatformTimer timer_;PlatformClock clock_;int nextTick_,frames_,reportAt_;int lastMode_;int smokeAt_,auditIndex_,auditPhase_;
    quint64 calls_,draws_,decodes_,uploads_;qint64 tickNs_,paintNs_,presentNs_;int ticks_;
    PlatformFile frameLog_;QByteArray frameRows_,gpuReference_;int rendered_,fxFrames_;bool fxPrepared_;qint64 lastTickNs_;
    NativePowZoom powZoom_;
#ifndef Q_OS_SYMBIAN
    Phonon::AudioOutput* audioOutput_;
#endif
    static void timerCallback(void* self);
    int musicLevel_,toneLevel_,audioRequestedAt_;
    PlatformTempFile preparedFile_;int preparingFrom_,pinnedBytes_;
    QImage preparedRegion(int id,int x,int y,int w,int h);bool prepareFrames(int id);void warmImage(int id);
    QMutex hostMutex_;QVector<int> pendingWarm_;QSet<int> battleImages_;QHash<quint32,int> heldKeys_;RawKeyBridge rawKeys_;bool keyTrace_;
    void reportPerformance(int now);
    int addImage(const NativeImage& image);QImage* decode(int id);void trimCpu(int keep);void trimGpu(int incoming);void evictPreparedTest(int id);
    void releaseImage(int id);void flush();void rect(float x,float y,float w,float h,QRgb color);
    void quad(GLuint texture,float x,float y,float w,float h,int tr,int tx,int ty,int fullw,int fullh,QRgb color,float u0=0,float v0=1,float u1=1,float v1=0);
    GLuint texture(int id,int x,int y,int w,int h,int frame=-1);void drawRegion(int image,int sx,int sy,int w,int h,int tr,int x,int y);
    void primitive(int op,int* a,const QString& text);void changed(int id,const QRect& dirty);
    int key(QKeyEvent* e)const;bool editingKeys()const;
    void traceKey(const char* source,quint32 scan,quint32 code,quint32 modifiers,int value);
    void pointer(int kind,QMouseEvent* e);
    QString record(int store,int id)const;QByteArray readRecord(int store,int id,bool* ok)const;bool writeRecord(int store,int id,const QByteArray& bytes);QStringList records(int store)const;
    void capture(const QString& name);void audit();
};
#endif
