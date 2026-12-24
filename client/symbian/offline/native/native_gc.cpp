// Every collector entry and the serialized JCGO scheduler share this gate.
// Acquire it BEFORE the allocator lock, also for native/JNI GC calls.
#if defined(Q_OS_SYMBIAN) || defined(__SYMBIAN32__)
#include <e32debug.h>
#include <e32std.h>
#ifdef GUNNY_PURE_NATIVE
#include "pure/pure_mutex.h"
#else
#include <QtCore/QMutex>
#endif
#include <pthread.h>
#include <errno.h>
#ifdef GUNNY_PURE_NATIVE
static PureMutex runtimeGate;
#else
static QMutex runtimeGate(QMutex::Recursive);
#endif
extern "C" void gunny_runtime_lock(){runtimeGate.lock();}
extern "C" void gunny_runtime_unlock(){runtimeGate.unlock();}
// Keep a bounded set of physical pthreads. EKA's FP2 Open C teardown can
// invalidate completion requests when a pthread exits. Java tasks still
// terminate/unregister normally; idle OS workers carry no Java references.
struct NativeWorker {RSemaphore wake;pthread_t id;void*(*entry)(void*);void* arg;bool used,busy;};
static NativeWorker workers[8];
struct WorkerGuard {RMutex mutex;WorkerGuard(){if(mutex.CreateLocal())User::Panic(_L("GunnyGC"),4);}};
static WorkerGuard workerGuard;
static void* nativeWorkerLoop(void* value){
    NativeWorker* w=(NativeWorker*)value;
    for(;;){w->wake.Wait();workerGuard.mutex.Wait();void*(*entry)(void*)=w->entry;void* arg=w->arg;workerGuard.mutex.Signal();
        entry(arg);arg=0;entry=0;
        workerGuard.mutex.Wait();w->arg=0;w->entry=0;w->busy=false;workerGuard.mutex.Signal();}
    return 0;
}
extern "C" int gunny_thread_create(pthread_t* thread,void*(*entry)(void*),void* arg,unsigned stackSize){
#ifdef GUNNY_E72_WORKER_STACK
    // S60 FP2 rejects oversized thread stacks. Leave room for PIPS'
    // thread wrapper rather than requesting the full 80 KiB OS limit.
    if(!stackSize||stackSize>GUNNY_E72_WORKER_STACK)stackSize=GUNNY_E72_WORKER_STACK;
#endif
    workerGuard.mutex.Wait();NativeWorker* w=0;
    for(unsigned i=0;i<8;i++)if(!workers[i].busy){w=&workers[i];break;}
    if(!w){workerGuard.mutex.Signal();return EAGAIN;}
    int result=0;
    if(!w->used){
        result=w->wake.CreateLocal(0);
        if(!result){pthread_attr_t attr;result=pthread_attr_init(&attr);
            if(!result){result=pthread_attr_setdetachstate(&attr,PTHREAD_CREATE_DETACHED);
                if(!result&&stackSize)result=pthread_attr_setstacksize(&attr,stackSize);
                if(!result)result=pthread_create(&w->id,&attr,nativeWorkerLoop,w);pthread_attr_destroy(&attr);}
            if(result)w->wake.Close();}
        if(!result)w->used=true;
    }
    if(!result){w->entry=entry;w->arg=arg;w->busy=true;*thread=w->id;w->wake.Signal();}
    workerGuard.mutex.Signal();return result;
}
extern "C" void gunny_gc_violation(){RDebug::Print(_L("native_gc_violation: another mutator was not parked"));}
extern "C" void gunny_gc_double_park(){RDebug::Print(_L("native_gc_violation: thread already parked"));}
extern "C" void gunny_gc_abort(){RDebug::Print(_L("native_gc_abort"));User::Panic(_L("GunnyGC"),1);}

// Save the caller's registers before a C prologue can reuse r4-r11. Fourteen
// words keep SP 8-byte aligned. ARM entry supports ARM/Thumb interworking.
__asm__(".text\n.align 2\n.arm\n.global gunny_gc_park\n"
        ".type gunny_gc_park, %function\ngunny_gc_park:\n"
        "stmdb sp!, {r0-r12, lr}\nmov r0, sp\nadd r1, sp, #56\n"
        "bl gunny_gc_park_impl\nldmia sp!, {r0-r12, lr}\nbx lr\n"
        ".size gunny_gc_park, .-gunny_gc_park\n.thumb\n");
#endif
