#ifndef GUNNY_RAW_KEY_BRIDGE_H
#define GUNNY_RAW_KEY_BRIDGE_H
#include <map>
// Independent of Qt/Symbian: tested with real down/character/up sequences.
// MIDP receives exactly one press and release per stroke. The translated
// character wins in an editor; physical position wins in gameplay.
class RawKeyBridge {
    struct Stroke {int value,fallback;bool editing;Stroke(int v=0,int f=0,bool e=false):value(v),fallback(f),editing(e){}};
    std::map<unsigned int,Stroke> held;
public:
    bool owns(unsigned int scan) const {return scan&&held.find(scan)!=held.end();}
    void clear(){held.clear();}
    bool empty()const{return held.empty();}
    template<class Sink> bool event(int kind,unsigned int scan,int physical,int translated,int fallback,bool editing,int repeats,Sink& sink){
        std::map<unsigned int,Stroke>::iterator it=held.find(scan);
        if(scan&&it!=held.end()){
            Stroke& s=it->second;
            if(kind==1){
                int v=s.value, f=s.fallback;bool edit=s.editing;held.erase(it);
                if(v)sink(1,v);
                else if(f&&edit==editing){sink(0,f);sink(1,f);}
            }else if(kind==2){
                if(!s.value){
                    if(s.editing!=editing){s.fallback=0;return true;}
                    s.value=translated?translated:s.fallback;
                    if(s.value)sink(0,s.value);
                }else if(repeats>0)sink(2,s.value);
            }
            return true;
        }
        if(kind==1)return false;
        if(kind==0){
            // On Symbian iCode is not reliable at KeyDown. Wait for EEventKey
            // for printable input, including Fn symbols and uppercase letters.
            if(!scan||!physical)return false;
            int v=(!editing||physical<0)?physical:0;
            held.insert(std::make_pair(scan,Stroke(v,editing?fallback:0,editing)));
            if(v)sink(0,v);
            return true;
        }
        // Some emulator/firmware paths deliver EEventKey without KeyDown.
        // Send a complete tap so movement/fire cannot get stuck.
        const int v=editing?(translated?translated:fallback):(physical?physical:translated);
        if(!v)return false;
        sink(0,v);sink(1,v);return true;
    }
};
#endif
