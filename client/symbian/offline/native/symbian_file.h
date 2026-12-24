#ifndef GUNNY_SYMBIAN_FILE_H
#define GUNNY_SYMBIAN_FILE_H
#ifdef __SYMBIAN32__
#include <f32file.h>
class NativeFile {
    RFile file_;bool opened_;TInt error_;
    NativeFile(const NativeFile&);NativeFile& operator=(const NativeFile&);
public:
    NativeFile():opened_(false),error_(0){}~NativeFile(){close();}
    // 0 read, 1 existing read/write, 2 replace, 3 exclusive new file.
    bool open(const unsigned short* path,int length,int mode,bool buffered=false);void close();
    bool isOpen()const{return opened_;}int error()const{return error_;}
    int size()const;bool resize(int bytes);bool seek(int position);
    int read(char* data,int bytes);int readAt(int position,char* data,int bytes);int write(const char* data,int bytes);bool flush();
    static bool exists(const unsigned short*,int);static bool remove(const unsigned short*,int);
    static int fileSize(const unsigned short*,int);
    static bool rename(const unsigned short*,int,const unsigned short*,int);
};
#endif
#endif
