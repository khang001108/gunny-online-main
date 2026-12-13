#ifndef GUNNY_PURE_MUTEX_H
#define GUNNY_PURE_MUTEX_H
#include <e32std.h>
class PureMutex {
    RMutex mutex_;volatile TUint owner_;unsigned depth_;
public:
    PureMutex():owner_(0),depth_(0){if(mutex_.CreateLocal()!=KErrNone)User::Panic(_L("GunnyMutex"),1);}
    ~PureMutex(){mutex_.Close();}
    void lock(){TUint thread=TUint(RThread().Id());if(owner_==thread){++depth_;return;}mutex_.Wait();owner_=thread;depth_=1;}
    void unlock(){if(!--depth_){owner_=0;mutex_.Signal();}}
};
struct PureLock {PureMutex& mutex;PureLock(PureMutex& value):mutex(value){mutex.lock();}~PureLock(){mutex.unlock();}};
#endif
