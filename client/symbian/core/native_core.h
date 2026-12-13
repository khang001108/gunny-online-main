#ifndef GUNNY_NATIVE_CORE_H
#define GUNNY_NATIVE_CORE_H
#include <vector>
#include <string>
#include <stdexcept>
#include <stdint.h>

namespace gunny {
typedef std::vector<unsigned char> Bytes;
typedef std::basic_string<uint16_t> JavaString;

// DataOutputStream uses big endian and *modified* UTF-8, including UTF-16
// surrogate pairs. Plain UTF-8 would break non-ASCII account/session fields.
class Writer {
public:
    Bytes bytes;
    void u8(unsigned v) { bytes.push_back(static_cast<unsigned char>(v)); }
    void u16(unsigned v) { u8(v >> 8); u8(v); }
    void u32(uint32_t v) { u16(v >> 16); u16(v); }
    void utf(const JavaString& value) {
        Bytes encoded;
        for (size_t i=0; i<value.size(); ++i) {
            unsigned c=value[i];
            if (c && c<128) encoded.push_back(static_cast<unsigned char>(c));
            else if (c<2048) {
                encoded.push_back(static_cast<unsigned char>(192 | (c>>6)));
                encoded.push_back(static_cast<unsigned char>(128 | (c&63)));
            } else {
                encoded.push_back(static_cast<unsigned char>(224 | (c>>12)));
                encoded.push_back(static_cast<unsigned char>(128 | ((c>>6)&63)));
                encoded.push_back(static_cast<unsigned char>(128 | (c&63)));
            }
        }
        if (encoded.size()>65535) throw std::length_error("Java UTF length");
        u16(static_cast<unsigned>(encoded.size()));
        bytes.insert(bytes.end(), encoded.begin(), encoded.end());
    }
};

inline uint32_t read32(const unsigned char* b) {
    return (uint32_t(b[0])<<24)|(uint32_t(b[1])<<16)|(uint32_t(b[2])<<8)|b[3];
}

inline Bytes request(uint32_t magic, unsigned kind, uint32_t flags,
                     const JavaString& token, const unsigned char kit[3], const Bytes& body) {
    if (kind>2 || body.size()>131072) throw std::length_error("TCP request");
    Writer out; out.u32(magic); out.u8(kind); out.u32(flags); out.utf(token);
    for (int i=0;i<3;++i) out.u8(kit[i]);
    out.u32(static_cast<uint32_t>(body.size()));
    out.bytes.insert(out.bytes.end(),body.begin(),body.end());
    return out.bytes;
}

// Bounded incremental receive: a TCP read is not necessarily a whole frame.
class Reply {
    Bytes pending_;
public:
    uint32_t status;
    Bytes body;
    Reply():status(0) {}
    void clear() { pending_.clear(); body.clear(); status=0; }
    bool feed(const unsigned char* data, size_t count) {
        if (count>131080 || pending_.size()+count>131080)
            throw std::length_error("TCP reply capacity");
        if (count) pending_.insert(pending_.end(),data,data+count);
        if (pending_.size()<8) return false;
        uint32_t length=read32(&pending_[4]);
        if (length>131072) throw std::length_error("TCP reply length");
        if (pending_.size()>8+length) throw std::length_error("Unexpected TCP reply tail");
        if (pending_.size()!=8+length) return false;
        status=read32(&pending_[0]); body.assign(pending_.begin()+8,pending_.end());
        return true;
    }
};

struct Vertex { float x,y,u,v; };
// Six vertices per sprite, in original pixel coordinates. No display stretching.
inline void quad(std::vector<Vertex>& out,float x,float y,float w,float h,
                 float u,float v,float uw,float vh) {
    const Vertex corners[6]={{x,y,u,v},{x+w,y,u+uw,v},{x,y+h,u,v+vh},
                            {x,y+h,u,v+vh},{x+w,y,u+uw,v},{x+w,y+h,u+uw,v+vh}};
    out.insert(out.end(),corners,corners+6);
}
}
#endif
