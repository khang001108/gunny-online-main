#include "pow_zoom.h"
#ifndef GUNNY_SOFTWARE
#include <QtCore/QDebug>
#ifdef Q_OS_WIN
#include <QtOpenGL/qglfunctions.h>
#endif
#ifdef Q_OS_SYMBIAN
#include <GLES2/gl2.h>
#endif
#include <cstring>
static GLuint makeTexture(int w,int h,GLenum format,const void* bytes){
    GLuint id=0;glGenTextures(1,&id);glBindTexture(GL_TEXTURE_2D,id);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
    glPixelStorei(GL_UNPACK_ALIGNMENT,1);glTexImage2D(GL_TEXTURE_2D,0,format,w,h,0,format,GL_UNSIGNED_BYTE,bytes);return id;
}
NativePowZoom::NativePowZoom():program_(0),world_(0),mask_(0),lut_(0),mapX_(0),mapY_(0),width_(0),height_(0),phase_(-1),dark_(-1),focusX_(-1),focusY_(-1),left_(-1),top_(-1){}
#ifdef Q_OS_WIN
bool NativePowZoom::loadFunctions(){
    const QGLContext* c=QGLContext::currentContext();if(!c)return false;
    glActiveTexture=reinterpret_cast<F_glActiveTexture>(c->getProcAddress("glActiveTexture"));if(!glActiveTexture)return false;
    glCreateShader=reinterpret_cast<F_glCreateShader>(c->getProcAddress("glCreateShader"));if(!glCreateShader)return false;
    glShaderSource=reinterpret_cast<F_glShaderSource>(c->getProcAddress("glShaderSource"));if(!glShaderSource)return false;
    glCompileShader=reinterpret_cast<F_glCompileShader>(c->getProcAddress("glCompileShader"));if(!glCompileShader)return false;
    glGetShaderiv=reinterpret_cast<F_glGetShaderiv>(c->getProcAddress("glGetShaderiv"));if(!glGetShaderiv)return false;
    glGetShaderInfoLog=reinterpret_cast<F_glGetShaderInfoLog>(c->getProcAddress("glGetShaderInfoLog"));if(!glGetShaderInfoLog)return false;
    glCreateProgram=reinterpret_cast<F_glCreateProgram>(c->getProcAddress("glCreateProgram"));if(!glCreateProgram)return false;
    glAttachShader=reinterpret_cast<F_glAttachShader>(c->getProcAddress("glAttachShader"));if(!glAttachShader)return false;
    glBindAttribLocation=reinterpret_cast<F_glBindAttribLocation>(c->getProcAddress("glBindAttribLocation"));if(!glBindAttribLocation)return false;
    glLinkProgram=reinterpret_cast<F_glLinkProgram>(c->getProcAddress("glLinkProgram"));if(!glLinkProgram)return false;
    glGetProgramiv=reinterpret_cast<F_glGetProgramiv>(c->getProcAddress("glGetProgramiv"));if(!glGetProgramiv)return false;
    glGetProgramInfoLog=reinterpret_cast<F_glGetProgramInfoLog>(c->getProcAddress("glGetProgramInfoLog"));if(!glGetProgramInfoLog)return false;
    glDeleteShader=reinterpret_cast<F_glDeleteShader>(c->getProcAddress("glDeleteShader"));if(!glDeleteShader)return false;
    glDeleteProgram=reinterpret_cast<F_glDeleteProgram>(c->getProcAddress("glDeleteProgram"));if(!glDeleteProgram)return false;
    glUseProgram=reinterpret_cast<F_glUseProgram>(c->getProcAddress("glUseProgram"));if(!glUseProgram)return false;
    glGetUniformLocation=reinterpret_cast<F_glGetUniformLocation>(c->getProcAddress("glGetUniformLocation"));if(!glGetUniformLocation)return false;
    glUniform1i=reinterpret_cast<F_glUniform1i>(c->getProcAddress("glUniform1i"));if(!glUniform1i)return false;
    glBindBuffer=reinterpret_cast<F_glBindBuffer>(c->getProcAddress("glBindBuffer"));if(!glBindBuffer)return false;
    glEnableVertexAttribArray=reinterpret_cast<F_glEnableVertexAttribArray>(c->getProcAddress("glEnableVertexAttribArray"));if(!glEnableVertexAttribArray)return false;
    glVertexAttribPointer=reinterpret_cast<F_glVertexAttribPointer>(c->getProcAddress("glVertexAttribPointer"));if(!glVertexAttribPointer)return false;
    return true;
}
#endif
void NativePowZoom::release(){GLuint ids[]={world_,mask_,lut_,mapX_,mapY_};glDeleteTextures(5,ids);if(program_)glDeleteProgram(program_);program_=world_=mask_=lut_=mapX_=mapY_=0;}
bool NativePowZoom::prepare(int width,int height){
    if(width<1||width>640||height<1||height>480)return false;
    width_=width;height_=height;if(program_)return true;
    copyViaCpu_=QByteArray((const char*)glGetString(GL_RENDERER)).contains("EKA2L1");if(copyViaCpu_)captureBytes_.resize(width*height*4);
#ifdef Q_OS_WIN
    if(!loadFunctions())return false;
#endif
    const char* vs="attribute vec2 position;attribute vec2 uvIn;\n#ifdef GL_ES\nvarying mediump vec2 uv;\n#else\nvarying vec2 uv;\n#endif\nvoid main(){gl_Position=vec4(position,0.,1.);uv=uvIn;}";
    const char* fs=
        "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
        "#ifdef GL_ES\nvarying mediump vec2 uv;\n#else\nvarying vec2 uv;\n#endif\nuniform sampler2D world;uniform sampler2D mask;uniform sampler2D lut;uniform sampler2D mapX;uniform sampler2D mapY;uniform int worldWidth;"
        "void main(){vec2 x=floor(texture2D(mapX,vec2(uv.x,.5)).rg*255.+.5);vec2 y=floor(texture2D(mapY,vec2(.5,uv.y)).rg*255.+.5);"
        "float sx=x.x+x.y*256.;float sy=y.x+y.y*256.;if(sx>=float(worldWidth)){sx-=float(worldWidth);sy-=1.;}vec2 at=vec2((sx+.5)/1024.,(sy+.5)/512.);"
        "vec3 c=floor(texture2D(world,at).rgb*255.+.5);float f=floor(texture2D(mask,uv).r*255.+.5);"
        "gl_FragColor=vec4(texture2D(lut,vec2((c.r+.5)/256.,(f+.5)/256.)).r,texture2D(lut,vec2((c.g+.5)/256.,(f+.5)/256.)).r,texture2D(lut,vec2((c.b+.5)/256.,(f+.5)/256.)).r,1.);}";
    GLuint shaders[]={glCreateShader(GL_VERTEX_SHADER),glCreateShader(GL_FRAGMENT_SHADER)};const char* src[]={vs,fs};bool ok=true;
    for(int i=0;i<2;i++){GLint length=int(strlen(src[i]));glShaderSource(shaders[i],1,&src[i],&length);glCompileShader(shaders[i]);GLint compiled=0;glGetShaderiv(shaders[i],GL_COMPILE_STATUS,&compiled);if(!compiled){char log[2048]={0};glGetShaderInfoLog(shaders[i],2047,0,log);qWarning()<<"pow_shader_compile"<<i<<log;ok=false;}}
    if(ok){program_=glCreateProgram();glAttachShader(program_,shaders[0]);glAttachShader(program_,shaders[1]);glBindAttribLocation(program_,0,"position");glBindAttribLocation(program_,1,"uvIn");glLinkProgram(program_);GLint linked=0;glGetProgramiv(program_,GL_LINK_STATUS,&linked);ok=linked!=0;if(!ok){char log[2048]={0};glGetProgramInfoLog(program_,2047,0,log);qWarning()<<"pow_shader_link"<<log;}}
    glDeleteShader(shaders[0]);glDeleteShader(shaders[1]);
    if(!ok){release();qWarning()<<"pow_gpu_unavailable_using_original";return false;}
    QByteArray shade(256*256,0);for(int f=0;f<256;f++)for(int c=0;c<256;c++)shade[f*256+c]=char(c*f/255);
    while(glGetError()!=GL_NO_ERROR){}
    world_=makeTexture(1024,512,GL_RGBA,0);mask_=makeTexture(1024,512,GL_LUMINANCE,0);lut_=makeTexture(256,256,GL_LUMINANCE,shade.constData());
    mapX_=makeTexture(1024,1,GL_RGBA,0);mapY_=makeTexture(1,512,GL_RGBA,0);
    maskBytes_.resize(1024*512);xBytes_.resize(1024*4);yBytes_.resize(512*4);phase_=-1;
    if(glGetError()!=GL_NO_ERROR){release();return false;}
    qDebug()<<"pow_gpu_prepared"<<width<<height<<"KiB"<<(1024*512*5+256*256+1536*4)/1024;return true;
}
void NativePowZoom::maps(int phase,int dark,int fx,int fy,int left,int top){
    if(phase==phase_&&dark==dark_&&fx==focusX_&&fy==focusY_&&left==left_&&top==top_)return;
    phase_=phase;dark_=dark;focusX_=fx;focusY_=fy;left_=left;top_=top;
    const int zoom=1024+phase*1024/12,base=255-dark;
    for(int x=0;x<width_;x++){int sx=left+x*1024/zoom,dx=(sx-fx)/2;distanceX_[x]=dx*dx;xBytes_[x*4]=char(sx);xBytes_[x*4+1]=char(sx>>8);}
    maskBytes_.fill(char(base));int previousDy=-99999;
    for(int y=0;y<height_;y++){
        int sy=top+y*1024/zoom,gy=height_-1-sy,dy=(sy-fy)/2;
        yBytes_[y*4]=char(gy);yBytes_[y*4+1]=char(gy>>8);
        char* row=maskBytes_.data()+y*1024;
        if(y&&dy==previousDy){memcpy(row,row-1024,width_);continue;}
        previousDy=dy;int dy2=dy*dy;if(dy2>=1600)continue;
        for(int x=0;x<width_;x++){int d=distanceX_[x]+dy2;if(d<1600)row[x]=char(base+dark*(1600-qMax(400,d))/1200);}
    }
    glActiveTexture(GL_TEXTURE3);glBindTexture(GL_TEXTURE_2D,mapX_);glTexSubImage2D(GL_TEXTURE_2D,0,0,0,1024,1,GL_RGBA,GL_UNSIGNED_BYTE,xBytes_.constData());
    glActiveTexture(GL_TEXTURE4);glBindTexture(GL_TEXTURE_2D,mapY_);glTexSubImage2D(GL_TEXTURE_2D,0,0,0,1,512,GL_RGBA,GL_UNSIGNED_BYTE,yBytes_.constData());
    glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,mask_);glTexSubImage2D(GL_TEXTURE_2D,0,0,0,1024,512,GL_LUMINANCE,GL_UNSIGNED_BYTE,maskBytes_.constData());
}
bool NativePowZoom::draw(bool capture,int phase,int dark,int fx,int fy,int left,int top){
    if(!program_)return false;
    if(capture){glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,world_);if(copyViaCpu_){glReadPixels(0,0,width_,height_,GL_RGBA,GL_UNSIGNED_BYTE,captureBytes_.data());glTexSubImage2D(GL_TEXTURE_2D,0,0,0,width_,height_,GL_RGBA,GL_UNSIGNED_BYTE,captureBytes_.constData());}else glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,width_,height_);phase_=-1;}
    maps(phase,dark,fx,fy,left,top);glUseProgram(program_);glUniform1i(glGetUniformLocation(program_,"worldWidth"),width_);
    const GLuint images[]={world_,mask_,lut_,mapX_,mapY_};const char* names[]={"world","mask","lut","mapX","mapY"};
    for(int i=0;i<5;i++){glActiveTexture(GL_TEXTURE0+i);glBindTexture(GL_TEXTURE_2D,images[i]);glUniform1i(glGetUniformLocation(program_,names[i]),i);}
    const GLfloat u=float(width_)/1024,v=float(height_)/512;
    const GLfloat values[]={-1,1,0,0, 1,1,u,0, -1,-1,0,v, -1,-1,0,v, 1,1,u,0, 1,-1,u,v};
    memcpy(quad_,values,sizeof(quad_));
    glBindBuffer(GL_ARRAY_BUFFER,0);glEnableVertexAttribArray(0);glEnableVertexAttribArray(1);glVertexAttribPointer(0,2,GL_FLOAT,GL_FALSE,4*sizeof(GLfloat),quad_);glVertexAttribPointer(1,2,GL_FLOAT,GL_FALSE,4*sizeof(GLfloat),quad_+2);
    glDisable(GL_SCISSOR_TEST);glDrawArrays(GL_TRIANGLES,0,6);for(int unit=1;unit<5;unit++){glActiveTexture(GL_TEXTURE0+unit);glBindTexture(GL_TEXTURE_2D,0);}glActiveTexture(GL_TEXTURE0);return true;
}
#else
NativePowZoom::NativePowZoom(){}
bool NativePowZoom::prepare(int,int){return false;}
bool NativePowZoom::draw(bool,int,int,int,int,int,int){return false;}
void NativePowZoom::release(){}
#endif
