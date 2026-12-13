"""Build/test the Qt4 native Indexed PAK reader against valid/corrupt archives."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import struct
import subprocess
from indexed_pak import build, read_index, HEADER

HERE=Path(__file__).resolve().parent

def main():
    p=argparse.ArgumentParser();p.add_argument('--work-dir',type=Path,required=True);p.add_argument('--pak',type=Path,required=True);p.add_argument('--qmake',type=Path,required=True);p.add_argument('--make',type=Path,required=True);a=p.parse_args();work=a.work_dir.resolve();work.mkdir(parents=True,exist_ok=True)
    assets=work/'fixture';assets.mkdir(exist_ok=True);files={'alpha.dat':bytes(range(256))*8,'zeta.dat':b'second-entry','việt.dat':b'unicode'}
    for i in range(3):files[f'music-{i}.mp3']=bytes([i])*1002
    manifest={}
    for name,data in files.items():(assets/name).write_bytes(data);manifest[name]={'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
    (assets/'native-assets.json').write_text(json.dumps(manifest),encoding='utf-8');build(assets,work/'fixture.pak');raw=(work/'fixture.pak').read_bytes();head=list(HEADER.unpack(raw[:64]));start=head[3]
    cases={'magic':b'BADMAGIC'+raw[8:],'truncated':raw[:-1],'hash':raw[:start]+bytes([raw[start]^1])+raw[start+1:],'huge-count':raw[:12]+struct.pack('>I',10001)+raw[16:]}
    for name,at,replacement in [('flags',2,struct.pack('>H',1)),('overlap',4,struct.pack('>Q',0)),('oversize',12,struct.pack('>Q',0xffffffffffffffff))]:
        index=bytearray(raw[start:]);index[at:at+len(replacement)]=replacement;h=head.copy();h[5]=hashlib.sha1(index).digest();cases[name]=HEADER.pack(*h)+raw[64:start]+index
    for name,data in cases.items():(work/f'bad-{name}.pak').write_bytes(data)
    entries=read_index(a.pak);(work/'expected.tsv').write_text(''.join(f"{name}\t{e['bytes']}\t{e['sha1']}\n" for name,e in entries.items()),encoding='utf-8')
    for name in ('asset_store.cpp','asset_store.h'):shutil.copy2(HERE/'native'/name,work/name)
    shutil.copy2(HERE/'tests/pak_check.cpp',work/'pak_check.cpp')
    (work/'PakCheck.pro').write_text('TEMPLATE=app\nTARGET=PakCheck\nQT += core\nQT -= gui\nCONFIG += console release\nCONFIG -= debug debug_and_release\nSOURCES += asset_store.cpp pak_check.cpp\nHEADERS += asset_store.h\n',encoding='ascii')
    subprocess.run([str(a.qmake),'PakCheck.pro'],cwd=work,check=True);subprocess.run([str(a.make),'-j2'],cwd=work,check=True)
    subprocess.run([str(work/'PakCheck.exe'),str(work),str(a.pak.resolve()),str(work/'expected.tsv')],check=True)

if __name__=='__main__':main()
