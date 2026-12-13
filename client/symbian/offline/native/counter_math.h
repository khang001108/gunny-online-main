#ifndef GUNNY_COUNTER_MATH_H
#define GUNNY_COUNTER_MATH_H
#include <stdint.h>
// Sample at least once per 32-bit counter period. Never multiply the whole
// uptime by 1e9: that overflows after a few hours at MHz counter frequencies.
class CounterMath {
    uint32_t last_,frequency_;bool up_;uint64_t ticks_;
public:
    CounterMath(uint32_t value,uint32_t frequency,bool up):last_(value),frequency_(frequency?frequency:1),up_(up),ticks_(0){}
    uint64_t advance(uint32_t now){ticks_+=uint32_t(up_?now-last_:last_-now);last_=now;return ticks_;}
    uint64_t advanceNear(uint32_t now,uint64_t expected){advance(now);if(expected>ticks_&&expected-ticks_>0x80000000ULL)ticks_+=((expected-ticks_+0x80000000ULL)>>32)<<32;return ticks_;}
    uint64_t millis()const{return ticks_/frequency_*1000+(ticks_%frequency_)*1000/frequency_;}
    uint64_t nanos()const{return ticks_/frequency_*1000000000ULL+(ticks_%frequency_)*1000000000ULL/frequency_;}
};
#endif
