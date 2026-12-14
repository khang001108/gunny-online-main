#include "native_keyboard.h"
#include "raw_key_bridge.h"
#include <vector>
#include <utility>
#include <stdio.h>
#include <stdlib.h>
struct Sink {std::vector<std::pair<int,int> > events;void operator()(int kind,int key){events.push_back(std::make_pair(kind,key));}};
static int checks=0;
static void check(bool ok){++checks;if(!ok){fprintf(stderr,"FAIL %d\n",checks);exit(1);}}
static void stroke(unsigned scan,unsigned code,unsigned mods,int expected){
 using namespace NativeKeyboard;RawKeyBridge bridge;Sink sink;int p=physical(scan),f=fallback(scan,mods);
 check(bridge.event(0,scan,p,0,f,true,0,sink));
 check(bridge.event(2,scan,p,editorKey(scan,code,mods),f,true,0,sink));
 check(bridge.event(1,scan,p,0,f,true,0,sink));
 check(sink.events.size()==2);check(sink.events[0]==std::make_pair(0,expected));check(sink.events[1]==std::make_pair(1,expected));check(bridge.empty());
}
int main(){using namespace NativeKeyboard;
 const char* scan="ASDFGHJKL";const char* wrong="asd456@kl";
 for(int i=0;scan[i];i++)stroke(scan[i],wrong[i],0,scan[i]+32);
 for(unsigned s='A';s<='Z';s++){
  stroke(s,'4',0,s+32);stroke(s,'@',ShiftMask,s);stroke(s,'4',FnMask,'4');stroke(s,'@',FnMask,'@');stroke(s,'4',0x8000,'4');stroke(s,0x1ebf,0,0x1ebf);stroke(s,s+32,0,s+32);
 }
 for(unsigned s='0';s<='9';s++)stroke(s,s,0,s);
 stroke(0x89,'1',0,'1');stroke(3,13,0,-5);stroke(1,8,0,-8);
 printf("PASS NativeEditorRegression: %d assertions\n",checks);
}
