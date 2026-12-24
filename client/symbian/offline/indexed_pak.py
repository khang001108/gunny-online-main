"""Deterministic seekable native PAK; original compressed assets stay byte exact."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import struct

MAGIC=b'GNPAK1\0\0'
HEADER=struct.Struct('>8sIIQQ20s12s')
ENTRY=struct.Struct('>HHQQ20s')

def valid_name(name):
    return bool(name) and '\\' not in name and ':' not in name and '\0' not in name and not name.startswith('/') and all(p not in ('','.','..') for p in name.split('/'))

def read_index(path):
    with Path(path).open('rb') as f:
        raw=f.read(HEADER.size)
        if len(raw)!=HEADER.size:raise ValueError('Truncated PAK header')
        magic,version,count,offset,size,sha,reserved=HEADER.unpack(raw)
        file_size=Path(path).stat().st_size
        if magic!=MAGIC or version!=1 or not 0<count<=10000 or reserved!=b'\0'*12 or offset<64 or size>2*1024*1024 or offset+size!=file_size or file_size>0x7fffffff:raise ValueError('Invalid PAK header')
        f.seek(offset);index=f.read(size)
        if hashlib.sha1(index).digest()!=sha:raise ValueError('PAK index checksum mismatch')
    entries={};cursor=0;previous=b'';end=64;payloads={}
    for _ in range(count):
        if cursor+ENTRY.size>len(index):raise ValueError('Truncated PAK index')
        n,flags,start,length,digest=ENTRY.unpack_from(index,cursor);cursor+=ENTRY.size
        if not 0<n<=1024 or cursor+n>len(index):raise ValueError('Invalid entry name')
        encoded=index[cursor:cursor+n];cursor+=n;name=encoded.decode('utf-8')
        if flags or not valid_name(name) or encoded<=previous or start<64 or start>offset or length>offset-start:raise ValueError('Invalid PAK entry')
        if start<end and payloads.get(start)!=(length,digest):raise ValueError('Overlapping PAK entry')
        if start>=end:payloads[start]=(length,digest);end=start+length
        entries[name]={'offset':start,'bytes':length,'sha1':digest.hex()};previous=encoded
    if cursor!=len(index):raise ValueError('Trailing PAK index bytes')
    return entries

def build(assets,dest):
    assets=Path(assets);dest=Path(dest);manifest=json.loads((assets/'native-assets.json').read_text());dest.parent.mkdir(parents=True,exist_ok=True)
    temporary=dest.with_suffix(dest.suffix+'.tmp');index=bytearray();total=0;stored={}
    with temporary.open('wb') as out:
        out.write(b'\0'*64)
        for name in sorted(manifest,key=lambda n:n.encode('utf-8')):
            encoded=name.encode('utf-8')
            if not valid_name(name) or len(encoded)>1024 or name.endswith(('.class','.jar','.jad')):raise ValueError('Unsafe asset name')
            path=assets.joinpath(*PurePosixPath(name).parts);data=path.read_bytes();expected=manifest[name]
            if len(data)!=expected['bytes'] or hashlib.sha256(data).hexdigest()!=expected['sha256']:raise ValueError('Asset mismatch: '+name)
            key=(len(data),expected['sha256']);total+=len(data)
            if key in stored:offset=stored[key]
            else:
                out.write(b'\0'*((-out.tell())%8));offset=out.tell();out.write(data);stored[key]=offset
            index.extend(ENTRY.pack(len(encoded),0,offset,len(data),hashlib.sha1(data).digest()));index.extend(encoded)
        offset=out.tell();out.write(index);out.seek(0);out.write(HEADER.pack(MAGIC,1,len(manifest),offset,len(index),hashlib.sha1(index).digest(),b'\0'*12))
    read_index(temporary);temporary.replace(dest)
    digest=hashlib.sha256()
    with dest.open('rb') as stream:
        for block in iter(lambda:stream.read(1024*1024),b''):digest.update(block)
    report={'format':1,'file':dest.name,'entries':len(manifest),'asset_bytes':total,'bytes':dest.stat().st_size,'sha256':digest.hexdigest(),'index_bytes':len(index),'unique_asset_bytes':sum(size for size,sha in stored),'duplicate_bytes_saved':total-sum(size for size,sha in stored)}
    dest.with_suffix('.json').write_text(json.dumps(report,indent=2),encoding='ascii')
    return report

def ensure(assets,dest,force=False):
    from build_cache import digest, read_json, write_json
    assets=Path(assets);dest=Path(dest);stamp=dest.with_suffix('.cache.json')
    inputs={'manifest':digest(assets/'native-assets.json'),'builder':digest(__file__)}
    old=read_json(stamp);report=read_json(dest.with_suffix('.json'))
    if not force and isinstance(old,dict) and old.get('inputs')==inputs and isinstance(report,dict) and old.get('report')==report and dest.is_file() and digest(dest)==report.get('sha256'):
        read_index(dest)
        print('[CACHE] Indexed PAK unchanged',flush=True)
        return report
    stamp.unlink(missing_ok=True)
    report=build(assets,dest);write_json(stamp,{'inputs':inputs,'report':report});return report


def verify(pak,assets):
    entries=read_index(pak);manifest=json.loads((Path(assets)/'native-assets.json').read_text())
    if set(entries)!=set(manifest):raise ValueError('PAK file set mismatch')
    with Path(pak).open('rb') as stream:
        for name,entry in entries.items():
            stream.seek(entry['offset']);data=stream.read(entry['bytes'])
            if hashlib.sha1(data).hexdigest()!=entry['sha1'] or hashlib.sha256(data).hexdigest()!=manifest[name]['sha256']:raise ValueError('PAK bytes mismatch: '+name)
    return len(entries)

def main():
    p=argparse.ArgumentParser();p.add_argument('--assets',type=Path,required=True);p.add_argument('--output',type=Path,required=True);p.add_argument('--verify',action='store_true');a=p.parse_args()
    if a.verify:print('PAK byte verification passed:',verify(a.output,a.assets),'original assets')
    else:print(json.dumps(build(a.assets,a.output),indent=2))

if __name__=='__main__':main()
