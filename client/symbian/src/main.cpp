#include "native_view.h"
#include <QtGui/QApplication>
#include <QtGui/QDesktopWidget>
#include <QtGui/QFileDialog>
#include <QtGui/QMessageBox>
#include <QtCore/QDir>
#include <QtCore/QFile>
#include <cstdio>

static FILE* nativeLog=0;
static void nativeMessage(QtMsgType type,const char* message) {
    if(nativeLog) {std::fprintf(nativeLog,"%s\n",message);std::fflush(nativeLog);}
    if(type==QtFatalMsg) std::abort();
}

int main(int argc,char** argv) {
    QApplication app(argc,argv);
    app.setApplicationName("GunnyE6NativePreview");
    QGLFormat format;format.setVersion(2,0);format.setDoubleBuffer(true);format.setSwapInterval(1);
    format.setDepth(false);format.setStencil(false);format.setSampleBuffers(false);
    QGLFormat::setDefaultFormat(format);
    if(!QGLFormat::hasOpenGL()) {QMessageBox::critical(0,"Gunny E6","OpenGL support is required.");return 1;}
    QString root,host,smokeOutput;int port=22122;bool benchmark=false,assetAudit=false;
    const QStringList args=app.arguments();
    for(int i=1;i<args.size();++i) {
        if(args[i]=="--assets" && i+1<args.size()) root=args[++i];
        else if(args[i]=="--host" && i+1<args.size()) host=args[++i];
        else if(args[i]=="--port" && i+1<args.size()) port=args[++i].toInt();
        else if(args[i]=="--benchmark") benchmark=true;
        else if(args[i]=="--smoke-output" && i+1<args.size()) smokeOutput=args[++i];
        else if(args[i]=="--asset-audit")assetAudit=true;
    }
    if(!smokeOutput.isEmpty()) {
        QDir().mkpath(smokeOutput);
        nativeLog=std::fopen(QFile::encodeName(smokeOutput+"/native.log").constData(),"wb");
        qInstallMsgHandler(nativeMessage);
    }
    if(port<1 || port>65535) {QMessageBox::critical(0,"Gunny E6","Invalid TCP port");return 1;}
#ifdef Q_OS_SYMBIAN
    if(app.desktop()->screenGeometry().size()!=QSize(640,480)) {
        QMessageBox::critical(0,"Gunny E6","This preview requires a 640x480 display.");return 1;
    }
    if(root.isEmpty() && QDir("E:/data/GunnyE6Native").exists()) root="E:/data/GunnyE6Native";
#endif
    if(root.isEmpty()) root=QFileDialog::getExistingDirectory(0,"Choose GunnyE6Native assets");
    if(root.isEmpty()) return 0;
    if(!QFile::exists(root+"/manifest.json") || !QFile::exists(root+"/army-font.dat")) {
        QMessageBox::critical(0,"Gunny E6","Run client/symbian/build.py --prepare and choose its assets folder.");return 1;
    }
    NativeView view(root,benchmark,host,port);
    if(!smokeOutput.isEmpty()) view.smokeTest(smokeOutput,assetAudit);
#ifdef Q_OS_SYMBIAN
    view.showFullScreen();
#else
    view.show();
#endif
    return app.exec();
}
