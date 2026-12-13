#define STBI_NO_THREAD_LOCALS
#include "pure_types.h"
#define STBI_ONLY_PNG
#define STBI_NO_STDIO
#define STBI_NO_LINEAR
#define STBI_NO_HDR
#define STBI_NO_SIMD
#define STBI_MAX_DIMENSIONS 65535
#define STB_IMAGE_IMPLEMENTATION
#include "third_party/stb_image.h"
#define STBI_WRITE_NO_STDIO
#define STB_IMAGE_WRITE_IMPLEMENTATION
#include "third_party/stb_image_write.h"
namespace Gunny {
bool pngInfo(const unsigned char* p,int n,int& w,int& h){if(n<24||memcmp(p,"\211PNG\r\n\032\n",8)||memcmp(p+12,"IHDR",4))return false;w=int(be32(p+16));h=int(be32(p+20));return w>0&&h>0&&int64_t(w)*h<=32*1024*1024;}
Bitmap pngDecode(const unsigned char* p,int n){Bitmap out;int w=0,h=0,c=0;if(!pngInfo(p,n,w,h))return out;unsigned char* data=stbi_load_from_memory(p,n,&w,&h,&c,4);if(!data)return out;for(int i=0;i<w*h;i++){unsigned char r=data[i*4];data[i*4]=data[i*4+2];data[i*4+2]=r;}out.attach(reinterpret_cast<uint32_t*>(data),w,h,w,true);return out;}
static void writePng(void* context,void* data,int n){Bytes& bytes=*static_cast<Bytes*>(context);unsigned char* p=static_cast<unsigned char*>(data);bytes.insert(bytes.end(),p,p+n);}
Bytes pngEncode(const Bitmap& image){Bytes out;if(image.empty())return out;Bytes rgba(image.width*image.height*4);for(int y=0;y<image.height;y++)for(int x=0;x<image.width;x++){uint32_t c=image.row(y)[x];unsigned char* p=&rgba[(y*image.width+x)*4];p[0]=static_cast<unsigned char>(c>>16);p[1]=static_cast<unsigned char>(c>>8);p[2]=static_cast<unsigned char>(c);p[3]=static_cast<unsigned char>(c>>24);}stbi_write_png_to_func(writePng,&out,image.width,image.height,4,&rgba[0],image.width*4);return out;}
}
