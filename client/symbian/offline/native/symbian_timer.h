#ifndef GUNNY_SYMBIAN_TIMER_H
#define GUNNY_SYMBIAN_TIMER_H
#ifdef __SYMBIAN32__
#include <e32base.h>
// An active object, not a sleeping UI thread. Callback rearms the next frame.
class NativeFrameTimer:public CActive {
    RTimer timer_;void(*callback_)(void*);void* owner_;bool highRes_;TInt delay_;
    void RunL();void DoCancel();
public:
    NativeFrameTimer();~NativeFrameTimer();
    void callback(void(*fn)(void*),void* owner){callback_=fn;owner_=owner;}
    void start(int millis);void stop(){Cancel();}
};
#endif
#endif
