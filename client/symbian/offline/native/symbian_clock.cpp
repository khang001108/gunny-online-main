#include "symbian_clock.h"
#ifdef __SYMBIAN32__
#include <hal.h>
#include <hal_data.h>
namespace {struct CounterInfo {
    TInt frequency,up,period;bool fast;RFastLock lock;
    CounterInfo():frequency(0),up(1),period(0),fast(false){
        if(lock.CreateLocal()!=KErrNone)User::Panic(_L("GunnyClock"),1);
        if(HAL::Get(HALData::ENanoTickPeriod,period)!=KErrNone||period<1)period=15625;
        fast=HAL::Get(HALData::EFastCounterFrequency,frequency)==KErrNone&&frequency>0;
        if(fast&&HAL::Get(HALData::EFastCounterCountsUp,up)!=KErrNone)fast=false;
        if(frequency<1)frequency=64;
    }
    ~CounterInfo(){lock.Close();}
};CounterInfo& info(){static CounterInfo value;return value;}}
unsigned NativeClock::frequency(){return info().frequency;}bool NativeClock::countsUp(){return info().up!=0;}bool NativeClock::useFast(){return info().fast;}
NativeClock::NativeClock():counter_(0,frequency(),countsUp()),coarse_(0,1,true),fast_(useFast()){start();}
void NativeClock::start(){CounterInfo& c=info();c.lock.Wait();coarse_=CounterMath(User::NTickCount(),1,true);counter_=CounterMath(fast_?User::FastCounter():0,frequency(),countsUp());c.lock.Signal();}
TInt64 NativeClock::nanos()const{CounterInfo& c=info();c.lock.Wait();uint64_t micros=coarse_.advance(User::NTickCount())*uint64_t(c.period);uint64_t result;
    if(fast_){uint64_t expected=micros/1000000*c.frequency+(micros%1000000)*c.frequency/1000000;counter_.advanceNear(User::FastCounter(),expected);result=counter_.nanos();}
    else result=micros*1000;c.lock.Signal();return result;
}
TInt64 NativeClock::elapsed()const{return nanos()/1000000;}
TInt64 NativeClock::nsecsElapsed()const{return nanos();}
#endif
