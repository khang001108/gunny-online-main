#include "symbian_timer.h"
#ifdef __SYMBIAN32__
// Keep the frame callback at the same priority as input/redraw events.
// An idle-priority timer can be delayed indefinitely by a busy WS/audio queue.
NativeFrameTimer::NativeFrameTimer():CActive(EPriorityStandard),callback_(0),owner_(0),highRes_(true),delay_(1000){User::LeaveIfError(timer_.CreateLocal());CActiveScheduler::Add(this);}
NativeFrameTimer::~NativeFrameTimer(){Cancel();timer_.Close();}
void NativeFrameTimer::start(int millis){Cancel();delay_=millis<1?1000:millis>2147483?2147483000:millis*1000;if(highRes_)timer_.HighRes(iStatus,delay_);else timer_.After(iStatus,delay_);SetActive();}
void NativeFrameTimer::DoCancel(){timer_.Cancel();}
void NativeFrameTimer::RunL(){if(iStatus==KErrNotSupported&&highRes_){highRes_=false;timer_.After(iStatus,delay_);SetActive();return;}if(iStatus==KErrNone&&callback_)callback_(owner_);}
#endif
