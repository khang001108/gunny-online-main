#include "battle_core.h"
#include <fstream>
#include <iostream>
#include <cstdlib>
static std::ifstream input;
static int checks=0;
static int number() {unsigned char b[4];input.read(reinterpret_cast<char*>(b),4);if(!input)throw std::runtime_error("Truncated oracle");return static_cast<int32_t>(gunny::read32(b));}
static gunny::Bytes bytes(size_t count) {gunny::Bytes b(count);input.read(reinterpret_cast<char*>(&b[0]),count);if(!input)throw std::runtime_error("Truncated oracle bytes");return b;}
static void check(bool ok,const char* field,int index) {if(!ok){std::cerr<<"Parity failure: "<<field<<" at "<<index<<std::endl;std::exit(1);}++checks;}
int main(int argc,char** argv) {
 try {
  if(argc!=2)return 2;input.open(argv[1],std::ios::binary);check(number()==0x4e425431,"magic",0);
  for(int i=0;i<91;++i)check(number()==gunny::SIN[i],"sine",i);
  for(int i=0;i<101;++i)check(number()==gunny::PC_SPEED[i],"power table",i);
  int count=number();check(count==1900,"case count",0);
  for(int n=0;n<count;++n) {
   gunny::Actor u;u.weapon=number();int wind=number();u.x=number();u.y=number();u.face=number();u.slope=number();
   int angle=number(),power=number(),mode=number(),ray=number(),pow=number(),rows=number();
   u.flightAim=mode==1;u.angel=mode==3?10:0;
   gunny::Ball b=gunny::launch(u,angle,power,pow!=0,mode==2,mode==1,u.angel,ray);
   check(number()==b.radius,"blast radius",n);check(number()==gunny::craterRadius(b),"crater radius",n);
   int states=number();check(states==161,"state count",n);
   for(int step=0;step<states;++step) {
    check(number()==b.x,"x",n);check(number()==b.y,"y",n);check(number()==b.vx,"vx",n);
    check(number()==b.vy,"vy",n);check(number()==b.age,"age",n);
    check(number()==gunny::projectileFrame(b,rows),"sprite direction",n);
    if(step+1<states)gunny::advance(b,wind);
   }
  }
  count=number();check(count==1000,"RNG cases",0);gunny::Random rng(0x87654321u);
  for(int i=0;i<count;++i) {int bound=number(),expected=number();check(rng.next(bound)==expected,"Java RNG",i);}
  count=number();check(count==3,"terrain cases",0);
  for(int map=0;map<count;++map) {
   gunny::Terrain ground;int id=number();gunny::Bytes collision=bytes(gunny::Terrain::BYTES),hard=bytes(gunny::Terrain::BYTES);ground.load(collision,hard,id);
   std::vector<uint32_t> pixels(1200*660);for(size_t i=0;i<pixels.size();++i)pixels[i]=static_cast<uint32_t>(number());
   std::vector<std::vector<uint32_t> > tiles(10,std::vector<uint32_t>(120*660));
   for(int t=0;t<10;++t)for(int y=0;y<660;++y)std::copy(pixels.begin()+y*1200+t*120,pixels.begin()+y*1200+(t+1)*120,tiles[t].begin()+y*120);
   int craters=number();check(craters==8,"crater count",map);
   for(int i=0;i<craters;++i) {int x=number(),y=number(),r=number();ground.crater(x,y,r);
    ground.craterPixels(&pixels[0],1200,660,0,x,y,r);
    for(int t=0;t<10;++t)ground.craterPixels(&tiles[t][0],120,660,t*120,x,y,r);
   }
   check(ground.collision==bytes(gunny::Terrain::BYTES),"collision crater mask",id);
   for(int y=0;y<660;++y)for(int x=0;x<1200;++x) {
    uint32_t expected=static_cast<uint32_t>(number());
    check(pixels[y*1200+x]==expected,"crater pixels",id);
    check(tiles[x/120][y*120+x%120]==expected,"strip crater pixels",id);
   }
   for(int x=-3;x<=603;x+=3)for(int k=0;k<6;++k){const int ys[6]={-4,0,55,200,329,340};check(number()==(ground.solid(x,ys[k])?1:0),"solid",id);check(number()==ground.surface(x,ys[k]),"surface",id);}
  }
  check(input.peek()==std::char_traits<char>::eof(),"oracle tail",0);
  std::cout<<checks<<" Java/C++ battle checks passed"<<std::endl;
 }catch(const std::exception& e){std::cerr<<e.what()<<std::endl;return 1;}
}
