/* Original game logic is statically compiled into Main.c. No VM is created. */
static void gunny_register_roots(void);
extern void gunny_startup_trace(const char* stage);
#ifdef GUNNY_PURE_NATIVE
#include <stdlib.h>
extern void gunny_native_exit(int status);
/* Java has already saved/destroyed the application before normal main exit.
   Terminate this process through the kernel, not PIPS pthread/stdio teardown. */
#define exit gunny_native_exit
#endif
#define main gunny_aot_main
#include "Main.c"
#undef main
#ifdef GUNNY_PURE_NATIVE
#undef exit
#endif
#include "host_api.h"
#include <stdlib.h>
#include "gunny_profile.h"
static void gunny_register_roots(void){
    GC_set_max_heap_size(GUNNY_HEAP);
#include "gunny_roots.h"
}
typedef char gunny_jint_must_be_32_bits[(sizeof(jint)==4&&sizeof(int)==4)?1:-1];

static JNIEnv* callback_env;
static unsigned short* string_copy(java_lang_String value,int* length) {
    unsigned short* out;int i;
    if(value==jnull){*length=0;return NULL;}
    *length=value->count;
    out=(unsigned short*)malloc((unsigned)(*length+1)*sizeof(unsigned short));
    if(!out){*length=0;return NULL;}
    for(i=0;i<*length;i++)out[i]=java_lang_String__getValueAt__LoI(value->value,value->offset+i);
    out[*length]=0;return out;
}
static jstring new_string(JNIEnv* env,const unsigned short* chars,int length) {
    java_lang_String JCGO_TRY_VOLATILE str=jnull;
    jcharArr JCGO_TRY_VOLATILE array=jnull;
    JCGO_NATCBACK_BEGIN(env)
    array=(jcharArr)jcgo_newArray(JCGO_CORECLASS_FOR(OBJT_jchar),0,length);
    str=(java_lang_String)jcgo_newObject((jvtable)&java_lang_String_methods);
    JCGO_NATCBACK_END(env)
    if(str!=jnull){str->value=(void*)array;str->count=length;
        if(length)memcpy(&JCGO_ARR_INTERNALACC(jchar,array,0),chars,(unsigned)length*sizeof(jchar));}
    return (jstring)jcgo_jniToLocalRef(env,(jObject)str);
}
JNIEXPORT jint JNICALL Java_nativegunny_Host_invoke(JNIEnv* env,jclass cls,jint op,jintArray args,jbyteArray bytes,jintArray pixels,jstring text) {
    jintArr a=(jintArr)jcgo_jniDeRef((jobject)args);
    jbyteArr b=(jbyteArr)jcgo_jniDeRef((jobject)bytes);
    jintArr p=(jintArr)jcgo_jniDeRef((jobject)pixels);
    int length,result;unsigned short* chars=string_copy((java_lang_String)jcgo_jniDeRef((jobject)text),&length);
    (void)env;(void)cls;
    result=gunny_host_call(op,a==jnull?NULL:(int*)&JCGO_ARR_INTERNALACC(jint,a,0),a==jnull?0:JCGO_ARRAY_LENGTH(a),
        b==jnull?NULL:&JCGO_ARR_INTERNALACC(jbyte,b,0),b==jnull?0:JCGO_ARRAY_LENGTH(b),
        p==jnull?NULL:(int*)&JCGO_ARR_INTERNALACC(jint,p,0),p==jnull?0:JCGO_ARRAY_LENGTH(p),chars,length);
    free(chars);return result;
}
JNIEXPORT jstring JNICALL Java_nativegunny_Host_text(JNIEnv* env,jclass cls,jint op,jint handle,jstring text) {
    int length,resultLength;unsigned short* chars=string_copy((java_lang_String)jcgo_jniDeRef((jobject)text),&length);
    const unsigned short* result=gunny_host_text(op,handle,chars,length,&resultLength);jstring value;
    (void)cls;value=new_string(env,result,resultLength);free(chars);return value;
}
JNIEXPORT void JNICALL Java_nativegunny_Host_loop(JNIEnv* env,jclass cls) {
    (void)cls;callback_env=env;gunny_host_loop();callback_env=NULL;
}
int gunny_dispatch(int kind,int a,int b,int c) {
    jint JCGO_TRY_VOLATILE result=33;
    JCGO_NATCBACK_BEGIN(callback_env)
    result=package_NativeGame__dispatch__IIII(kind,a,b,c);
    JCGO_NATCBACK_END(callback_env)
    return result;
}
int gunny_form_text(int part,int index,const unsigned short* value,int length,unsigned short* out,int capacity) {
    jstring input=value?new_string(callback_env,value,length):NULL;
    java_lang_String JCGO_TRY_VOLATILE str=jnull;int count=0;unsigned short* chars;
    JCGO_NATCBACK_BEGIN(callback_env)
    str=package_NativeGame__formText__IILs((java_lang_String)jcgo_jniDeRef((jobject)input),part,index);
    JCGO_NATCBACK_END(callback_env)
    chars=string_copy(str,&count);if(count>capacity)count=capacity;if(count)memcpy(out,chars,(unsigned)count*sizeof(unsigned short));free(chars);
    if(input)jcgo_JniDeleteLocalRef(callback_env,(jobject)input);return count;
}
