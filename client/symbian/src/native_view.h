#ifndef GUNNY_NATIVE_VIEW_H
#define GUNNY_NATIVE_VIEW_H
#include <QtOpenGL/QGLWidget>
#include <QtOpenGL/QGLShaderProgram>
#include <QtCore/QThread>
#include <QtCore/QMutex>
#include <QtCore/QWaitCondition>
#include <QtCore/QQueue>
#include <QtCore/QMap>
#include <QtCore/QSet>
#include <QtCore/QElapsedTimer>
#include <QtCore/QTimer>
#include <QtNetwork/QTcpSocket>
#include "native_core.h"
#include "battle_lab.h"

class DecodeWorker:public QThread {
    Q_OBJECT
public:
    explicit DecodeWorker(const QString& root);
    ~DecodeWorker();
    void enqueue(const QString& name,int generation);
    void stop();
signals:
    void decoded(QString name,QImage image,int generation,QString error);
protected:
    void run();
private:
    struct Job { QString name;int generation; };
    QString root_;QMutex mutex_;QWaitCondition condition_;QQueue<Job> jobs_;bool stop_;
};

class NativeView:public QGLWidget {
    Q_OBJECT
public:
    NativeView(const QString& root,bool benchmark,const QString& host,int port);
    ~NativeView();
    void smokeTest(const QString& output,bool audit=false);
protected:
    void initializeGL();
    void resizeGL(int w,int h);
    void paintGL();
    void keyPressEvent(QKeyEvent* event);
    void mousePressEvent(QMouseEvent* event);
    void showEvent(QShowEvent* event);
    void hideEvent(QHideEvent* event);
private slots:
    void decoded(QString name,QImage image,int generation,QString error);
    void frame();
    void connected();
    void received();
    void socketError(QAbstractSocket::SocketError error);
    void networkTimeout();
    void smokeTimeout();
private:
    struct Texture { GLuint id;int width,height,bytes;unsigned used; };
    struct Glyph { int index,advance; };
    void beginScene(int next,bool reset=false);
    void dispatch();
    void commitScene();
    bool upload(const QString& name,const QImage& image);
    void releaseTextures();
    bool trim(int incoming);
    void draw(const QString& name,int x,int y);
    void text(const QString& value,int x,int y);
    void drawRegion(const QString& name,int x,int y,int sx,int sy,int w,int h,bool mirror=false);
    void drawWeapon(int section,int frame,int x,int y,bool mirror=false);
    void drawBattle();
    void updateTerrain();
    void flush(GLuint texture,const std::vector<gunny::Vertex>& vertices);
    void fail(const QString& message);
    QGLShaderProgram program_;
    DecodeWorker worker_;QTimer timer_,networkTimeout_;QTcpSocket socket_;
    QMap<QString,Texture> textures_;QMap<uint,Glyph> glyphs_;
    QSet<QString> needed_;QMap<QString,QImage> decoded_;
    QSet<QString> pending_,visible_;
    BattleLab lab_;int simulationAt_,simulationDebt_;
    gunny::Reply reply_;QString root_,error_,networkStatus_;
    QElapsedTimer clock_;unsigned serial_;int scene_,wanted_,generation_,bytes_,frames_,lastReport_,switchAt_;
    bool ready_,benchmark_,contextReady_,loading_;int transitions_;
    QString smokeOutput_;int smokeStage_;
    QImage smokeFrame_;
    int renderFps_,auditIndex_;bool assetAudit_;
};
#endif
