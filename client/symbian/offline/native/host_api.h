#ifndef GUNNY_OFFLINE_HOST_API_H
#define GUNNY_OFFLINE_HOST_API_H
#ifdef __cplusplus
extern "C" {
#endif
int gunny_aot_main(int argc,char** argv);
int gunny_dispatch(int kind,int a,int b,int c);
int gunny_form_text(int part,int index,const unsigned short* value,int length,unsigned short* out,int capacity);
int gunny_host_call(int op,int* args,int count,signed char* bytes,int bytesLength,int* pixels,int pixelsLength,const unsigned short* text,int length);
const unsigned short* gunny_host_text(int op,int handle,const unsigned short* text,int length,int* resultLength);
void gunny_host_loop(void);
#ifdef __cplusplus
}
#endif
#endif
