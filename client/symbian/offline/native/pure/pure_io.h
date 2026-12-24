#ifndef GUNNY_PURE_IO_H
#define GUNNY_PURE_IO_H
#include "pure_types.h"
#include "../symbian_file.h"
namespace Gunny {
std::vector<std::string> mountedDataDrives();
bool makeDirectory(const std::string& path);bool removeDirectory(const std::string& path);
std::vector<std::string> directory(const std::string& path,const std::string& pattern,bool dirs=false);
int browseDataFolder(const std::string& path,std::vector<std::string>& folders,std::vector<std::string>& pakFiles,std::string* diagnostic=0);
bool readFile(const std::string& path,Bytes& bytes,int limit=4*1024*1024);bool writeFile(const std::string& path,const void* data,int size,bool append=false);
bool exists(const std::string& p);bool removeFile(const std::string& p);bool renameFile(const std::string& a,const std::string& b);
bool openFile(NativeFile& f,const std::string& path,int mode,bool buffered=false);int fileSize(const std::string& path);
class Stream {
    NativeFile* file_;uint64_t* readCalls_;int base_,length_,position_;Bytes cache_;int cachedAt_,cachedSize_;
    enum {CacheSize=8192};
public:
    std::string name;
    Stream():file_(0),readCalls_(0),base_(0),length_(0),position_(0),cachedAt_(-1),cachedSize_(0){}
    bool open(NativeFile& file,const std::string& entry,int base,int length,uint64_t& readCalls);
    int read(void* p,int n);bool seek(int pos){if(pos<0||pos>length_)return false;position_=pos;return true;}
    int position()const{return position_;}int length()const{return length_;}
};
struct PakEntry {int offset,length;unsigned char hash[20];};
class Pak {
    mutable NativeFile file_;std::map<std::string,PakEntry> entries_;
    struct CacheEntry {Bytes bytes;uint64_t used;};
    typedef std::pair<int,int> CacheKey;
    mutable std::map<CacheKey,CacheEntry> cache_;
    struct PrefixEntry {int offset;unsigned char bytes[24];PrefixEntry():offset(-1){memset(bytes,0,sizeof(bytes));}};
    mutable std::vector<PrefixEntry> prefixes_;
    mutable std::set<std::string> verifiedAudio_;
    mutable int cachedBytes_,cacheBudget_;mutable uint64_t cacheClock_,cacheHits_,readCalls_;
    const PakEntry* find(const std::string& name,int offset)const;
    void trimCache(int incoming)const;
public:
    Pak():cachedBytes_(0),cacheBudget_(768*1024),cacheClock_(0),cacheHits_(0),readCalls_(0){}
    void setCacheBudget(int bytes){cacheBudget_=bytes;trimCache(0);}
    int cacheBytes()const{return cachedBytes_;}
    uint64_t cacheHits()const{return cacheHits_;}
    uint64_t readCalls()const{return readCalls_;}
    bool prefix(const std::string& name,int offset,void* out,int bytes)const;
    bool open(const std::string& file,std::string& error);Stream* stream(std::string name,int offset=0)const;
    bool bytes(const std::string& name,int offset,Bytes& out)const;
    std::string audio(const std::string& name,const std::string& cache)const;
    int count()const{return entries_.size();}
};
}
#endif
