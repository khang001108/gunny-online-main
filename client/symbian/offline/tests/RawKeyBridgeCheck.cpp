#include "raw_key_bridge.h"
#include <vector>
#include <utility>
#include <stdio.h>
#include <stdlib.h>
struct Sink{std::vector<std::pair<int,int> > events;void operator()(int kind,int value){events.push_back(std::make_pair(kind,value));}};
static int checks=0;
static void check(bool b){++checks;if(!b){fprintf(stderr,"Failed %d\n",checks);exit(1);}}
static void expect(Sink& s,int i,int kind,int value){check(i<(int)s.events.size()&&s.events[i]==std::make_pair(kind,value));}
int main(){RawKeyBridge b;Sink s;
 for(int c='A';c<='Z';++c){int l=c+32; s.events.clear();
  check(b.event(0,c,l,0,l,false,0,s));check(b.owns(c));
  check(b.event(2,c,l,'1',l,false,0,s));check(b.event(2,c,l,'1',l,false,1,s));
  check(b.event(1,c,l,0,l,true,0,s));check(!b.owns(c));check(s.events.size()==3);
  expect(s,0,0,l);expect(s,1,2,l);expect(s,2,1,l);
  s.events.clear();check(b.event(0,c,l,0,l,true,0,s));check(s.events.empty());
  check(b.event(2,c,l,c,l,true,0,s));check(b.event(1,c,l,0,l,true,0,s));check(s.events.size()==2);expect(s,0,0,c);expect(s,1,1,c);
 }
 s.events.clear();b.event(0,'R','r',0,0,true,0,s);b.event(2,'R','r','1',0,true,0,s);b.event(1,'R','r',0,0,true,0,s);expect(s,0,0,'1');expect(s,1,1,'1');
 s.events.clear();b.event(0,'Q','q',0,'q',true,0,s);b.event(1,'Q','q',0,'q',true,0,s);expect(s,0,0,'q');expect(s,1,1,'q');
 s.events.clear();b.event(0,'Q','q',0,0,true,0,s);b.event(1,'Q','q',0,0,true,0,s);check(s.events.empty());
 s.events.clear();b.event(0,'Q','q',0,'q',true,0,s);b.event(1,'Q','q',0,'q',false,0,s);check(s.events.empty());
 s.events.clear();check(b.event(2,0,0,'@',0,true,0,s));expect(s,0,0,'@');expect(s,1,1,'@');
 s.events.clear();check(b.event(2,0,0,'z',0,false,0,s));expect(s,0,0,'z');expect(s,1,1,'z');
 s.events.clear();b.event(0,15,-3,0,0,false,0,s);b.event(2,15,-3,-3,0,false,0,s);b.event(1,15,-3,0,0,false,0,s);check(s.events.size()==2);expect(s,0,0,-3);expect(s,1,1,-3);
 s.events.clear();b.event(0,1,-8,0,0,true,0,s);b.event(2,1,-8,-8,0,true,2,s);b.event(1,1,-8,0,0,true,0,s);expect(s,0,0,-8);expect(s,1,2,-8);expect(s,2,1,-8);
 s.events.clear();b.event(0,'A','a',0,'a',false,0,s);b.clear();check(b.empty());check(!b.event(1,'A','a',0,'a',false,0,s));check(s.events.size()==1);
 printf("PASS RawKeyBridgeCheck: %d assertions\n",checks);
}
