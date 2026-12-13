#ifndef GUNNY_PURE_POW_H
#define GUNNY_PURE_POW_H
#include "pure_types.h"
#ifndef GUNNY_SOFTWARE
#include <GLES2/gl2.h>
#endif
using Gunny::maximum;
class ByteArray:public std::vector<char> {
public:
    ByteArray(){}ByteArray(int n,char v):std::vector<char>(n,v){}explicit ByteArray(const char* p):std::vector<char>(p,p+strlen(p)){}
    bool contains(const char* s)const{return std::string(begin(),end()).find(s)!=std::string::npos;}
    char* data(){return empty()?0:&(*this)[0];}const char* constData()const{return empty()?0:&(*this)[0];}void fill(char c){std::fill(begin(),end(),c);}
};
namespace Gunny {void trace(const std::string&);}
class Log {std::string value_;public:~Log(){Gunny::trace(value_);}Log& operator<<(const char* p){value_+=p?p:"";value_+=' ';return *this;}Log& operator<<(int n){value_+=Gunny::number(n);value_+=' ';return *this;}};
class PurePowZoom {
public:
    PurePowZoom();bool prepare(int width,int height);bool draw(bool capture,int phase,int dark,int fx,int fy,int left,int top);void release();
private:
#ifndef GUNNY_SOFTWARE
    GLuint program_,world_,mask_,lut_,mapX_,mapY_;GLfloat quad_[24];int width_,height_,phase_,dark_,focusX_,focusY_,left_,top_;
    bool copyViaCpu_;ByteArray captureBytes_,maskBytes_,xBytes_,yBytes_;int distanceX_[640];void maps(int phase,int dark,int fx,int fy,int left,int top);
#endif
};
#endif
