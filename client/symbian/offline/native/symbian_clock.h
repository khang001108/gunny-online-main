#ifndef GUNNY_SYMBIAN_CLOCK_H
#define GUNNY_SYMBIAN_CLOCK_H
#ifdef __SYMBIAN32__
#include <e32std.h>
#include "counter_math.h"
class NativeClock {
    mutable CounterMath counter_,coarse_;bool fast_;
    static unsigned frequency();static bool countsUp();static bool useFast();
    TInt64 nanos()const;
public:
    NativeClock();void start();TInt64 elapsed()const;TInt64 nsecsElapsed()const;
};
#endif
#endif
