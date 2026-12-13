#include "native_core.h"
#include "release.h"
#include <fstream>
#include <iostream>
#include <iterator>
#include <cstdlib>
static int checks=0;
static void check(bool ok,const char* message) {
    if(!ok) { std::cerr<<message<<std::endl; std::exit(1); } ++checks;
}
int main(int argc,char** argv) {
    using namespace gunny;
    Writer utf; JavaString s;
    const uint16_t units[]={0,65,0x1ebf,0xd83d,0xde00};
    s.assign(units,units+5); utf.utf(s);
    const unsigned char expected[]={0,12,0xc0,0x80,65,0xe1,0xba,0xbf,0xed,0xa0,0xbd,0xed,0xb8,0x80};
    check(utf.bytes==Bytes(expected,expected+sizeof(expected)),"Modified UTF mismatch");
    unsigned char kit[]={1,2,255}; Bytes body; body.push_back(0);body.push_back(128);body.push_back(255);
    Bytes wire=request(GUNNY_WIRE_MAGIC,1,0x01020304,s,kit,body);
    if(argc>1) {
        std::ifstream file(argv[1],std::ios::binary);
        Bytes java((std::istreambuf_iterator<char>(file)),std::istreambuf_iterator<char>());
        check(file.eof() || !file.fail(),"Java vector missing");
        check(wire==java,"Java/native TCP bytes differ");
    }
    Writer response;response.u32(200);response.u32(3);
    response.bytes.insert(response.bytes.end(),body.begin(),body.end());
    for(size_t split=0;split<=response.bytes.size();++split) {
        Reply reply;
        bool done=reply.feed(&response.bytes[0],split);
        if(split<response.bytes.size()) check(!done,"Early completion");
        if(!done) done=reply.feed(&response.bytes[split],response.bytes.size()-split);
        check(done && reply.status==200 && reply.body==body,"Fragmented reply");
    }
    Reply empty;const unsigned char noBody[]={0,0,1,0xaa,0,0,0,0};
    check(empty.feed(noBody,8)&&empty.status==426&&empty.body.empty(),"Error status lost");
    bool rejected=false;try {const unsigned char bad[]={0,0,0,200,255,255,255,255};Reply r;r.feed(bad,8);}catch(const std::length_error&){rejected=true;}
    check(rejected,"Unbounded reply accepted");
    rejected=false;try {Reply r;r.feed(&response.bytes[0],response.bytes.size());unsigned char extra=0;r.feed(&extra,1);}catch(const std::length_error&){rejected=true;}
    check(rejected,"Unexpected reply tail accepted");
    rejected=false;try{Writer w;w.utf(JavaString(65536,65));}catch(const std::length_error&){rejected=true;}
    check(rejected,"Oversized UTF accepted");
    std::vector<Vertex> vertices;quad(vertices,0,0,640,480,0,1,1,-1);
    check(vertices.size()==6&&vertices[5].x==640&&vertices[5].y==480,"Native viewport changed");
    check(vertices[0].v==1&&vertices[5].v==0,"Texture origin changed");
    std::cout<<checks<<" native core checks passed"<<std::endl;
}
