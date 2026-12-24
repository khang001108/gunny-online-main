#include "native_keyboard.h"
#include "raw_key_bridge.h"
#include <vector>
#include <utility>
#include <stdio.h>
#include <stdlib.h>
static int checks;
static void check(bool ok){++checks;if(!ok){fprintf(stderr,"NativeKeyboardCheck failed %d\n",checks);exit(1);}}
struct Sink {std::vector<std::pair<int,int> > e;void operator()(int kind,int key){e.push_back(std::make_pair(kind,key));}};
static void stroke(unsigned scan,unsigned code,unsigned mods,bool editing,int expected){
    RawKeyBridge bridge;Sink sink;
    int p=NativeKeyboard::physical(scan),t=NativeKeyboard::translated(code),f=NativeKeyboard::fallback(scan,mods);
    check(bridge.event(0,scan,p,0,f,editing,0,sink));
    check(bridge.event(2,scan,p,t,f,editing,0,sink));
    check(bridge.event(1,scan,p,0,f,editing,0,sink));
    check(sink.e.size()==2);check(sink.e[0]==std::make_pair(0,expected));check(sink.e[1]==std::make_pair(1,expected));check(bridge.empty());
}
int main(){
    using namespace NativeKeyboard;
    const unsigned modifiers[]={0,0x8,0x10,0x4,0x800,0x1000,0x2000,0x20,0x40,0x80};
    for(unsigned scan='A';scan<='Z';scan++){
        check(physical(scan)==int(scan+32));
        for(unsigned i=0;i<sizeof(modifiers)/sizeof(*modifiers);i++){
            stroke(scan,'1',modifiers[i],false,scan+32);
            stroke(scan,'1',modifiers[i],true,'1');
        }
        stroke(scan,scan,0x100,true,scan);stroke(scan,scan,0x200,true,scan);stroke(scan,scan,0x400,true,scan);
        check(fallback(scan,0)==int(scan+32));check(fallback(scan,Caps)==int(scan));
        check(fallback(scan,ShiftMask|Caps)==int(scan+32));
    }
    for(unsigned i=1;i<sizeof(modifiers)/sizeof(*modifiers);i++)check(fallback('R',modifiers[i])==0);
    stroke('R','1',0,false,'r');stroke('R','1',FnMask,true,'1');
    stroke(3,13,0,true,-5);stroke(0x88,13,0,false,-5);stroke(0xa7,0xf845,0,false,-5);
    stroke(1,8,0,true,-8);stroke(0x0d,127,0,true,-8);
    stroke(0xa4,0xf842,0,false,-6);stroke(0xa5,0xf843,0,false,-7);
    stroke(0x10,0xf809,0,false,-1);stroke(0x11,0xf80a,0,false,-2);
    stroke(0x0e,0xf807,0,false,-3);stroke(0x0f,0xf808,0,false,-4);
    check(physical(0x12)==0);check(physical(0x13)==0);check(physical(0x18)==0);check(physical(0x19)==0);
    check(!printable(0xf845));check(!printable(0xd800));check(!printable(0x7f));check(!printable(0x80));check(printable(0x1ebf));
    check(fallback(0x79,ShiftMask)=='<');check(fallback(0x7e,ShiftMask)=='"');check(fallback(0x82,ShiftMask)=='_');check(fallback(0x83,ShiftMask)=='+');
    for(unsigned s=0x89;s<=0x91;s++)check(physical(s)==int('1'+s-0x89));check(physical(0x92)=='0');
    const char* numericLayer="123*456#7890";
    const char* letters="rtyufghjvbn ";
    for(int i=0;numericLayer[i];i++){
        check(handsetGameplay(numericLayer[i],numericLayer[i])==letters[i]);
        check(handsetEditor(numericLayer[i],numericLayer[i],0)==letters[i]);
        check(numericEditor(numericLayer[i],numericLayer[i])==numericLayer[i]);
    }
    check(handsetGameplay(0x85,'*')=='u');
    check(handsetGameplay(0x7f,'#')=='j');
    check(handsetGameplay(0x89,'1')=='r');
    check(handsetGameplay(0x92,'0')==' ');
    check(handsetGameplay(5,'0')==' ');
    check(handsetGameplay(0,'0')==' ');
    check(handsetEditor('R','1',FnMask)=='1');
    check(numericEditor('R','r')=='1');
    RawKeyBridge handset;Sink input;
    check(handset.event(0,0x92,handsetPhysical(0x92),0,0,false,0,input));
    check(handset.event(2,0x92,handsetPhysical(0x92),handsetGameplay(0x92,'0'),0,false,0,input));
    check(handset.event(1,0x92,handsetPhysical(0x92),0,0,false,0,input));
    check(input.e.size()==2&&input.e[0]==std::make_pair(0,32)&&input.e[1]==std::make_pair(1,32));
    printf("PASS NativeKeyboardCheck: %d assertions\n",checks);
}
