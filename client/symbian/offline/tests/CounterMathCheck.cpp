#include "counter_math.h"
#include <stdio.h>
#include <stdlib.h>
static int checks;
static void check(bool ok){++checks;if(!ok){fprintf(stderr,"CounterMathCheck failed %d\n",checks);exit(1);}}
int main(){
    CounterMath up(0xfffffff0u,1000,true);check(up.advance(0x20)==48);check(up.millis()==48);check(up.nanos()==48000000);
    CounterMath down(16,1000,false);check(down.advance(0xffffffe0u)==48);check(down.millis()==48);
    const unsigned frequencies[]={64,1000,1000000,19200000,1000000000};
    for(unsigned i=0;i<sizeof(frequencies)/sizeof(*frequencies);i++)for(int direction=0;direction<2;direction++){
        const unsigned f=frequencies[i];unsigned raw=0xabcddcbau;CounterMath clock(raw,f,direction!=0);
        for(unsigned seconds=1;seconds<=48*3600;seconds++){
            raw=direction?raw+f:raw-f;clock.advance(raw);
            if(seconds%3600==0){check(clock.millis()==uint64_t(seconds)*1000);check(clock.nanos()==uint64_t(seconds)*1000000000ULL);}
        }
    }
    CounterMath fraction(0,19200000,true);fraction.advance(19200001);check(fraction.millis()==1000);check(fraction.nanos()==1000000052ULL);
    CounterMath suspended(0,19200000,true);uint64_t ticks=uint64_t(19200000)*48*3600;
    suspended.advanceNear(uint32_t(ticks),ticks);check(suspended.millis()==uint64_t(48)*3600000);check(suspended.nanos()==uint64_t(48)*3600000000000ULL);
    printf("PASS CounterMathCheck: %d assertions (48-hour up/down counters)\n",checks);
}
