#include "pure_io.h"
#include <e32std.h>
namespace Gunny {
static TFileName pathName(const std::string& path){
    Text text=utf16(path);TFileName result;
    if(!text.empty()){
        // Use the same UTF-16 descriptor construction as NativeFile::open.
        result.Copy(TPtrC(text.data(),minimum<int>(text.size(),KMaxFileName)));
        for(int i=0;i<result.Length();i++)if(result[i]=='/')result[i]='\\';
    }
    return result;
}
static RFs* files(){struct Session {RFs fs;RMutex mutex;bool ready;Session():ready(false){User::LeaveIfError(mutex.CreateLocal());}~Session(){fs.Close();mutex.Close();}RFs* get(){mutex.Wait();if(!ready){TInt e=fs.Connect();if(!e)e=fs.ShareAuto();if(e)fs.Close();else ready=true;}mutex.Signal();return ready?&fs:0;}};static Session session;return session.get();}
std::vector<std::string> mountedDataDrives(){
    std::vector<std::string> result;RFs* fs=files();if(!fs)return result;
    TDriveList drives;if(fs->DriveList(drives)!=KErrNone)return result;
    for(int i=EDriveC;i<EDriveZ;i++){
        if(!drives[i]||i==EDriveD)continue;
        TVolumeInfo volume;if(fs->Volume(volume,i)!=KErrNone)continue;
        std::string drive(1,char('A'+i));result.push_back(drive+":/");
    }
    return result;
}
bool makeDirectory(const std::string& p){RFs* fs=files();if(!fs||p.empty())return false;TFileName name=pathName(p);if(name[name.Length()-1]!='\\')name.Append('\\');TInt e=fs->MkDirAll(name);return e==KErrNone||e==KErrAlreadyExists;}
bool removeDirectory(const std::string& p){RFs* fs=files();if(!fs)return false;TFileName name=pathName(p);if(name.Length()&&name[name.Length()-1]!='\\')name.Append('\\');return fs->RmDir(name)==KErrNone;}
static std::string entryName(const TEntry& entry){
    Text name(entry.iName.Ptr(),entry.iName.Ptr()+entry.iName.Length());
    return utf8(name);
}
static void addUnique(std::vector<std::string>& names,const std::string& name){
    if(!name.empty()&&name!="."&&name!=".."&&std::find(names.begin(),names.end(),name)==names.end())names.push_back(name);
}
std::vector<std::string> directory(const std::string& p,const std::string& pattern,bool dirs){
    std::vector<std::string> out;RFs* fs=files();if(!fs)return out;
    CDir* list=0;CDir* fileList=0;
    std::string prefix=p+(p.empty()||p[p.size()-1]!='/'?"/":"");
    TFileName name=pathName(prefix+pattern);
    TInt error=dirs?fs->GetDir(name,KEntryAttNormal,ESortByName,fileList,list):fs->GetDir(name,KEntryAttNormal,ESortByName,list);
    delete fileList;
    if(error==KErrNone&&list){
        for(int i=0;i<list->Count();i++){
            const TEntry& entry=(*list)[i];
            if(entry.IsDir()==dirs)addUnique(out,entryName(entry));
        }
    }
    delete list;return out;
}
static void collectDataEntry(const TEntry& entry,std::vector<std::string>& folders,std::vector<std::string>& pakFiles){
    std::string name=entryName(entry);
    if(entry.IsDir()){addUnique(folders,name);return;}
    if(name.size()<4)return;
    size_t i=name.size()-4;
    if(name[i]=='.'&&(name[i+1]=='p'||name[i+1]=='P')&&(name[i+2]=='a'||name[i+2]=='A')&&(name[i+3]=='k'||name[i+3]=='K'))
        addUnique(pakFiles,name);
}
static TInt scanDataEntries(RFs& fs,const TDesC& name,TUint mask,std::vector<std::string>& folders,std::vector<std::string>& pakFiles){
    CDir* list=0;
    TInt error=fs.GetDir(name,mask,ESortByName,list);
    if(error==KErrNone&&list)
        for(int i=0;i<list->Count();i++)collectDataEntry((*list)[i],folders,pakFiles);
    delete list;
    return error;
}
static TInt scanDataCursor(RFs& fs,const TDesC& name,TUint mask,std::vector<std::string>& folders,std::vector<std::string>& pakFiles){
    RDir dir;
    TInt error=dir.Open(fs,name,mask);
    if(error!=KErrNone)return error;
    TEntry entry;
    while((error=dir.Read(entry))==KErrNone)collectDataEntry(entry,folders,pakFiles);
    dir.Close();
    return error==KErrEof?KErrNone:error;
}
int browseDataFolder(const std::string& p,std::vector<std::string>& folders,std::vector<std::string>& pakFiles,std::string* diagnostic){
    folders.clear();pakFiles.clear();
    RFs* fs=files();if(!fs)return KErrNotReady;
    std::string prefix=p+(p.empty()||p[p.size()-1]!='/'?"/":"");
    Text path=utf16(prefix);
    if(path.empty()||path.size()+1>KMaxFileName)return KErrBadName;
    TFileName folder=pathName(prefix),wildcard=pathName(prefix+"*");
    // Some S60 file servers return an empty directory list with the two-list
    // overload and a normal-file mask. Enumerate a single list of all entries.
    TInt error=scanDataEntries(*fs,wildcard,KEntryAttMaskSupported,folders,pakFiles);
    std::string details="GetDir(all)="+number(error);
    if(folders.empty()){
        // Check the directory-only mask independently, including when the
        // first query reports success but returned only files.
        TInt alternate=scanDataEntries(*fs,wildcard,KEntryAttDir|KEntryAttMatchExclusive,folders,pakFiles);
        details+=" GetDir(dirs)="+number(alternate);
        if(alternate==KErrNone)error=KErrNone;
    }
    if(folders.empty()){
        TInt alternate=scanDataEntries(*fs,folder,KEntryAttMaskSupported,folders,pakFiles);
        details+=" GetDir(path)="+number(alternate);
        if(alternate==KErrNone)error=KErrNone;
    }
    if(folders.empty()){
        // RDir also accepts a directory path without a wildcard. Use the
        // single-entry API for older file servers with incomplete list support.
        TInt alternate=scanDataCursor(*fs,folder,KEntryAttMaskSupported,folders,pakFiles);
        details+=" RDir(path)="+number(alternate);
        if(alternate==KErrNone)error=KErrNone;
        if(folders.empty()){
            alternate=scanDataCursor(*fs,wildcard,KEntryAttDir|KEntryAttMatchExclusive,folders,pakFiles);
            details+=" RDir(dirs)="+number(alternate);
            if(alternate==KErrNone)error=KErrNone;
        }
        if(pakFiles.empty()&&folders.empty()){
            alternate=scanDataCursor(*fs,wildcard,KEntryAttMaskSupported,folders,pakFiles);
            details+=" RDir(all)="+number(alternate);
            if(alternate==KErrNone)error=KErrNone;
            else if(error!=KErrNone)error=alternate;
        }
    }
    if(diagnostic)*diagnostic=details;
    std::sort(folders.begin(),folders.end());
    std::sort(pakFiles.begin(),pakFiles.end());
    return error;
}
bool openFile(NativeFile& f,const std::string& p,int mode,bool buffered){Text text=utf16(p);return !text.empty()&&f.open(text.data(),text.size(),mode,buffered);}
int fileSize(const std::string& p){Text t=utf16(p);return NativeFile::fileSize(t.data(),t.size());}
bool exists(const std::string& p){Text t=utf16(p);return NativeFile::exists(t.data(),t.size());}
bool removeFile(const std::string& p){Text t=utf16(p);return NativeFile::remove(t.data(),t.size());}
bool renameFile(const std::string& a,const std::string& b){Text x=utf16(a),y=utf16(b);return NativeFile::rename(x.data(),x.size(),y.data(),y.size());}
bool readFile(const std::string& p,Bytes& out,int limit){NativeFile f;if(!openFile(f,p,0))return false;int size=f.size();if(size<0||size>limit)return false;out.resize(size);return !size||f.read(reinterpret_cast<char*>(&out[0]),size)==size;}
bool writeFile(const std::string& p,const void* data,int n,bool append){NativeFile f;if(!openFile(f,p,append?1:2)){if(!append||!openFile(f,p,3))return false;}if(append&&!f.seek(f.size()))return false;return f.write(static_cast<const char*>(data),n)==n&&f.flush();}
bool Stream::open(NativeFile& file,const std::string& entry,int base,int length,uint64_t& readCalls){
    if(base<0||length<0||!file.isOpen())return false;
    file_=&file;readCalls_=&readCalls;base_=base;length_=length;name=entry;
    position_=0;cachedAt_=-1;cachedSize_=0;return true;
}
int Stream::read(void* data,int n){
    if(n<0||!file_)return -1;
    n=minimum(n,length_-position_);int remaining=n;
    unsigned char* p=static_cast<unsigned char*>(data);
    while(remaining){
        if(position_>=cachedAt_&&position_<cachedAt_+cachedSize_){
            int take=minimum(remaining,cachedAt_+cachedSize_-position_);
            memcpy(p,&cache_[position_-cachedAt_],take);
            position_+=take;p+=take;remaining-=take;
        }else if(remaining>=CacheSize){
            int take=minimum(remaining,128*1024);
            ++(*readCalls_);
            if(file_->readAt(base_+position_,reinterpret_cast<char*>(p),take)!=take)return -1;
            position_+=take;p+=take;remaining-=take;
        }else{
            cachedAt_=position_;
            if(cache_.empty())cache_.resize(CacheSize);
            ++(*readCalls_);
            cachedSize_=file_->readAt(base_+position_,reinterpret_cast<char*>(&cache_[0]),minimum<int>(CacheSize,length_-position_));
            if(cachedSize_<=0)return -1;
        }
    }
    return n;
}
static bool valid(const std::string& name){if(name.empty()||name[0]=='/'||name.find('\\')!=std::string::npos||name.find(':')!=std::string::npos||name.find('\0')!=std::string::npos||utf8(utf16(name))!=name)return false;size_t at=0;while(at<name.size()){size_t end=name.find('/',at);if(end==std::string::npos)end=name.size();std::string part=name.substr(at,end-at);if(part.empty()||part=="."||part=="..")return false;at=end+1;}return name[name.size()-1]!='/';}
bool Pak::open(const std::string& path,std::string& error){error="Invalid or unreadable PAK index";entries_.clear();cache_.clear();prefixes_.assign(512,PrefixEntry());verifiedAudio_.clear();cachedBytes_=0;cacheClock_=cacheHits_=readCalls_=0;file_.close();NativeFile& f=file_;if(!openFile(f,path,0,true)){error="Cannot open Indexed PAK";return false;}unsigned char header[64];if(f.read(reinterpret_cast<char*>(header),64)!=64){error="Truncated PAK header";return false;}uint64_t offset=be64(header+16),length=be64(header+24);unsigned count=be32(header+12);if(memcmp(header,"GNPAK1\0\0",8)||be32(header+8)!=1||!count||count>10000||offset<64||offset>unsigned(f.size())||length<40||length>2*1024*1024||offset+length!=unsigned(f.size())){error="Invalid PAK header";return false;}for(int i=52;i<64;i++)if(header[i])return false;Bytes index(static_cast<size_t>(length));if(!f.seek(int(offset))||f.read(reinterpret_cast<char*>(&index[0]),index.size())!=int(index.size()))return false;Sha1 hash;hash.add(&index[0],index.size());unsigned char digest[20];hash.finish(digest);if(memcmp(digest,header+32,20)){error="PAK checksum mismatch";return false;}size_t at=0;uint64_t end=64;std::map<uint64_t,PakEntry> payloads;std::string previous;for(unsigned i=0;i<count;i++){if(at+40>index.size())return false;const unsigned char* p=&index[at];unsigned n=p[0]*256+p[1],flags=p[2]*256+p[3];uint64_t start=be64(p+4),size=be64(p+12);at+=40;if(!n||n>1024||at+n>index.size())return false;std::string name(reinterpret_cast<const char*>(&index[at]),n);at+=n;if(flags||!valid(name)||name<=previous||start<64||start>offset||size>offset-start)return false;PakEntry e;e.offset=int(start);e.length=int(size);memcpy(e.hash,p+20,20);if(start<end){std::map<uint64_t,PakEntry>::const_iterator old=payloads.find(start);if(old==payloads.end()||old->second.length!=e.length||memcmp(old->second.hash,e.hash,20))return false;}else{payloads[start]=e;end=start+size;}entries_[name]=e;previous=name;}if(at!=index.size())return false;error.clear();return true;}
const PakEntry* Pak::find(const std::string& name,int offset)const{
    size_t start=name.find_first_not_of('/');
    if(start==std::string::npos||offset<0)return 0;
    std::string key=start?name.substr(start):name;
    std::map<std::string,PakEntry>::const_iterator found=entries_.find(key);
    return found==entries_.end()||offset>found->second.length?0:&found->second;
}
Stream* Pak::stream(std::string name,int offset)const{
    const PakEntry* entry=find(name,offset);if(!entry)return 0;
    while(!name.empty()&&name[0]=='/')name.erase(0,1);
    Stream* s=new Stream;
    if(!s->open(file_,name,entry->offset+offset,entry->length-offset,readCalls_)){delete s;return 0;}
    return s;
}
void Pak::trimCache(int incoming)const{
    while(!cache_.empty()&&(cachedBytes_+incoming>cacheBudget_||(incoming>0&&cache_.size()>=192))){
        std::map<CacheKey,CacheEntry>::iterator old=cache_.begin();
        for(std::map<CacheKey,CacheEntry>::iterator i=cache_.begin();i!=cache_.end();++i)
            if(i->second.used<old->second.used)old=i;
        cachedBytes_-=old->second.bytes.size();cache_.erase(old);
    }
}
bool Pak::prefix(const std::string& name,int offset,void* out,int bytes)const{
    const PakEntry* entry=find(name,offset);
    if(!entry||bytes<0||bytes>entry->length-offset)return false;
    if(!bytes)return true;
    CacheKey key(entry->offset+offset,entry->length-offset);
    std::map<CacheKey,CacheEntry>::iterator old=cache_.find(key);
    if(old!=cache_.end()){
        memcpy(out,&old->second.bytes[0],bytes);old->second.used=++cacheClock_;++cacheHits_;return true;
    }
    if(bytes==24&&!prefixes_.empty()){
        int absolute=entry->offset+offset;
        PrefixEntry& prefix=prefixes_[(uint32_t(absolute)*2654435761u)>>23];
        if(prefix.offset==absolute){memcpy(out,prefix.bytes,24);++cacheHits_;return true;}
        ++readCalls_;
        if(file_.readAt(absolute,reinterpret_cast<char*>(prefix.bytes),24)!=24){prefix.offset=-1;return false;}
        prefix.offset=absolute;memcpy(out,prefix.bytes,24);return true;
    }
    ++readCalls_;
    return file_.readAt(entry->offset+offset,static_cast<char*>(out),bytes)==bytes;
}
bool Pak::bytes(const std::string& name,int offset,Bytes& out)const{
    const PakEntry* entry=find(name,offset);if(!entry)return false;
    int n=entry->length-offset;if(n>32*1024*1024)return false;
    CacheKey key(entry->offset+offset,n);
    std::map<CacheKey,CacheEntry>::iterator old=cache_.find(key);
    if(old!=cache_.end()){
        out=old->second.bytes;old->second.used=++cacheClock_;++cacheHits_;return true;
    }
    out.resize(n);
    for(int at=0;at<n;){
        int take=minimum(n-at,128*1024);++readCalls_;
        if(file_.readAt(entry->offset+offset+at,reinterpret_cast<char*>(&out[at]),take)!=take){out.clear();return false;}
        at+=take;
    }
    if(n>0&&n<=(cacheBudget_>1024*1024?512:256)*1024&&n<=cacheBudget_){
        trimCache(n);CacheEntry& cached=cache_[key];cached.bytes=out;
        cached.used=++cacheClock_;cachedBytes_+=n;
    }
    return true;
}
std::string Pak::audio(const std::string& name,const std::string& cache)const{std::map<std::string,PakEntry>::const_iterator e=entries_.find(name);if(e==entries_.end()||e->second.length<1||e->second.length>2*1024*1024)return "";bool sample=name.find("sfx-")==0||name.find("ui-sfx-")==0||name.find("wfx-")==0;std::string extension=sample?".wav":".mp3";std::string target=cache+'/'+hex(e->second.hash,20)+extension;
    if(verifiedAudio_.count(target)&&fileSize(target)==e->second.length)return target;
    verifiedAudio_.erase(target);
    if(!makeDirectory(cache))return "";
    if(verifiedAudio_.size()>=128)verifiedAudio_.erase(verifiedAudio_.begin());
    Bytes bytes;if(readFile(target,bytes,2*1024*1024)&&int(bytes.size())==e->second.length){Sha1 hash;hash.add(&bytes[0],bytes.size());unsigned char digest[20];hash.finish(digest);if(!memcmp(digest,e->second.hash,20)){verifiedAudio_.insert(target);return target;}}if(!this->bytes(name,0,bytes))return "";Sha1 hash;hash.add(&bytes[0],bytes.size());unsigned char digest[20];hash.finish(digest);if(memcmp(digest,e->second.hash,20)||!writeFile(target+".tmp",&bytes[0],bytes.size()))return "";removeFile(target);if(!renameFile(target+".tmp",target))return "";std::vector<std::string> old=directory(cache,sample?"*.wav":"*.mp3");for(size_t i=0;old.size()>size_t(sample?96:2)&&i<old.size();i++)if(cache+'/'+old[i]!=target){removeFile(cache+'/'+old[i]);verifiedAudio_.erase(cache+'/'+old[i]);old.erase(old.begin()+i);--i;}verifiedAudio_.insert(target);return target;}
}
