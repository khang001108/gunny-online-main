#ifndef GUNNY_POW_ZOOM_H
#define GUNNY_POW_ZOOM_H
#include "surface.h"
#include <QtCore/QByteArray>
/** Exact integer sampling/shading with a GPU snapshot, no full-frame Java loop. */
class NativePowZoom {
public:
    NativePowZoom();bool prepare(int width,int height);bool draw(bool capture,int phase,int dark,int fx,int fy,int left,int top);void release();
private:
#ifndef GUNNY_SOFTWARE
#ifdef Q_OS_WIN
    bool loadFunctions();
    typedef void (__stdcall *F_glActiveTexture)(GLenum);F_glActiveTexture glActiveTexture;
    typedef GLuint (__stdcall *F_glCreateShader)(GLenum);F_glCreateShader glCreateShader;
    typedef void (__stdcall *F_glShaderSource)(GLuint,GLsizei,const char**,const GLint*);F_glShaderSource glShaderSource;
    typedef void (__stdcall *F_glCompileShader)(GLuint);F_glCompileShader glCompileShader;
    typedef void (__stdcall *F_glGetShaderiv)(GLuint,GLenum,GLint*);F_glGetShaderiv glGetShaderiv;
    typedef void (__stdcall *F_glGetShaderInfoLog)(GLuint,GLsizei,GLsizei*,char*);F_glGetShaderInfoLog glGetShaderInfoLog;
    typedef GLuint (__stdcall *F_glCreateProgram)();F_glCreateProgram glCreateProgram;
    typedef void (__stdcall *F_glAttachShader)(GLuint,GLuint);F_glAttachShader glAttachShader;
    typedef void (__stdcall *F_glBindAttribLocation)(GLuint,GLuint,const char*);F_glBindAttribLocation glBindAttribLocation;
    typedef void (__stdcall *F_glLinkProgram)(GLuint);F_glLinkProgram glLinkProgram;
    typedef void (__stdcall *F_glGetProgramiv)(GLuint,GLenum,GLint*);F_glGetProgramiv glGetProgramiv;
    typedef void (__stdcall *F_glGetProgramInfoLog)(GLuint,GLsizei,GLsizei*,char*);F_glGetProgramInfoLog glGetProgramInfoLog;
    typedef void (__stdcall *F_glDeleteShader)(GLuint);F_glDeleteShader glDeleteShader;
    typedef void (__stdcall *F_glDeleteProgram)(GLuint);F_glDeleteProgram glDeleteProgram;
    typedef void (__stdcall *F_glUseProgram)(GLuint);F_glUseProgram glUseProgram;
    typedef GLint (__stdcall *F_glGetUniformLocation)(GLuint,const char*);F_glGetUniformLocation glGetUniformLocation;
    typedef void (__stdcall *F_glUniform1i)(GLint,GLint);F_glUniform1i glUniform1i;
    typedef void (__stdcall *F_glBindBuffer)(GLenum,GLuint);F_glBindBuffer glBindBuffer;
    typedef void (__stdcall *F_glEnableVertexAttribArray)(GLuint);F_glEnableVertexAttribArray glEnableVertexAttribArray;
    typedef void (__stdcall *F_glVertexAttribPointer)(GLuint,GLint,GLenum,GLboolean,GLsizei,const void*);F_glVertexAttribPointer glVertexAttribPointer;
#endif
    GLuint program_,world_,mask_,lut_,mapX_,mapY_;GLfloat quad_[24];
    int width_,height_,phase_,dark_,focusX_,focusY_,left_,top_;
    bool copyViaCpu_;QByteArray captureBytes_,maskBytes_,xBytes_,yBytes_;int distanceX_[640];
    void maps(int phase,int dark,int fx,int fy,int left,int top);
#endif
};
#endif
