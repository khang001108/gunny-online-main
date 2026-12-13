"""Extract the original Qt 4.6.3/S60 SDK alongside, never over E6's Qt 4.7.4.

The historical IFW installer is read as data, never executed. The compressed
outer ZIP needs a full resumable download; only the required nested packages
are extracted. All files stay below --workspace.
"""
import argparse,hashlib,json,struct,subprocess,shutil,sys
from pathlib import Path

def prepare(root):
    root=root.resolve();sdk=root/'sdk112/Symbian/SDKs/Symbian1Qt463'
    marker=sdk/'gunny-sdk-ready.json'
    if marker.is_file() and (sdk/'bin/qmake.exe').is_file():return sdk
    subprocess.run([sys.executable,str(Path(__file__).with_name('fetch_qt112.py')),'--workspace',str(root)],check=True)
    source=root/'downloads/QtSdk-Win-1.1.2.exe';h=hashlib.sha256()
    with source.open('rb') as f:
        for block in iter(lambda:f.read(4194304),b''):h.update(block)
    if h.hexdigest()!='ce16cbd7c99e607f51789d857fe8573852a999053a79af1fa20d645457044e30':raise ValueError('SDK checksum mismatch')
    tool=root/'tools/7zip/x64/7za.exe'
    if not tool.is_file():raise ValueError('Prepare the E6 toolchain and 7zip first')
    packages=root/'downloads/packages/qt112';packages.mkdir(parents=True,exist_ok=True)
    with source.open('rb') as f:
        f.seek(-262144,2);tail=f.read();start=source.stat().st_size-len(tail);cookie=tail.rfind(struct.pack('<Q',0xc2630a1c99d668f8))
        _,_,count,size,_,_=struct.unpack_from('<6Q',tail,cookie-40);base=start+cookie+8-size
        offset,length=struct.unpack_from('<2Q',tail,cookie-40-count*16-16);f.seek(base+offset);index=f.read(length)
        def records(data):
            at=0
            def number():
                nonlocal at
                v=struct.unpack_from('<Q',data,at)[0];at+=8;return v
            result=[]
            for _ in range(number()):
                n=number();name=data[at:at+n].decode();at+=n;result.append((name,base+number(),number()))
            return result
        wanted={'com.nokia.ndk.tools.symbian.symbian1.tools','com.nokia.ndk.tools.symbian.common','com.nokia.ndk.tools.symbian.sis'}
        for name,offset,length in records(index):
            if name not in wanted:continue
            f.seek(offset);archives=records(f.read(min(length,65536)))
            for name,offset,length in archives:
                if name not in {'cache_symbian.7z','cache_qt463_symbian.7z','qt_symbian_sis_packages.7z'}:continue
                archive=packages/name;f.seek(offset);archive.write_bytes(f.read(length))
                listing=subprocess.check_output([str(tool),'l','-slt',str(archive)],text=True)
                for line in listing.splitlines():
                    if line.startswith('Path = '):
                        value=line[7:].replace('\\','/');path=Path(value)
                        if value==str(archive).replace('\\','/'):continue
                        if path.is_absolute() or '..' in path.parts or ':' in value:raise ValueError('Unsafe SDK archive path')
                subprocess.run([str(tool),'x',str(archive),'-o'+str(root/'sdk112'),'-y','-bsp0','-bso0'],check=True)
    for name in ('Symbian1.7z','Qt463_Symbian.7z'):
        subprocess.run([str(tool),'x',str(root/'sdk112/Symbian/cache'/name),'-o'+str(sdk),'-y','-bsp0','-bso0'],check=True)
    cache=sdk/'.qmake.cache';cache.write_text(cache.read_text().replace('C:\\NokiaQtSDK\\Symbian\\SDK',sdk.as_posix()))
    (sdk/'bin/qt.conf').write_text('[Paths]\nPrefix = '+sdk.as_posix()+'\nHeaders = include\nLibraries = lib\nBinaries = bin\nData = .\n')
    (sdk/'mkspecs/default/qmake.conf').write_text('include(../symbian-sbsv2/qmake.conf)\n')
    # New SBS host tools understand paging flags; target headers/imports and
    # usrt2_2 remain the original old SDK. This does not add newer phone APIs.
    for name in ('checklib.exe','elf2e32.exe'):
        shutil.copy2(root/'sdk/Symbian/SDKs/Symbian3Qt474/epoc32/tools'/name,sdk/'epoc32/tools'/name)
    marker.write_text(json.dumps({'qt':'4.6.3','installer_sha256':h.hexdigest(),'target_runtime':'usrt2_2','renderer':'CPU, no GLES'},indent=2))
    return sdk

if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);a=p.parse_args();print(prepare(a.workspace))
