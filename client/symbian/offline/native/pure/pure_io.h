#ifndef GUNNY_PURE_IO_H
#define GUNNY_PURE_IO_H
#include "pure_types.h"
#include "../symbian_file.h"
namespace Gunny {
bool makeDirectory(const std::string& path);bool removeDirectory(const std::string& path);
std::vector<std::string> directory(const std::string& path,const std::string& pattern,bool dirs=false);
bool readFile(const std::string& path,Bytes& bytes,int limit=4*1024*1024);bool writeFile(const std::string& path,const void* data,int size,bool append=false);
bool exists(const std::string& p);bool removeFile(const std::string& p);bool renameFile(const std::string& a,const std::string& b);
bool openFile(NativeFile& f,const std::string& path,int mode);int fileSize(const std::string& path);
class Stream {
    NativeFile file_;int base_,length_,position_;unsigned char cache_[8192];int cachedAt_,cachedSize_;
public:
    std::string name;
    Stream():base_(0),length_(0),position_(0),cachedAt_(-1),cachedSize_(0){}
    bool open(const std::string& file,const std::string& entry,int base,int length);
    int read(void* p,int n);bool seek(int pos){if(pos<0||pos>length_)return false;position_=pos;return true;}
    int position()const{return position_;}int length()const{return length_;}
};
struct PakEntry {int offset,length;unsigned char hash[20];};
class Pak {
    std::string file_;std::map<std::string,PakEntry> entries_;
public:
    bool open(const std::string& file,std::string& error);Stream* stream(std::string name,int offset=0)const;
    bool bytes(const std::string& name,int offset,Bytes& out)const;
    std::string audio(const std::string& name,const std::string& cache)const;
    int count()const{return entries_.size();}
};
}
#endif
