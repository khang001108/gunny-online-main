"""Build/sign SISX with the Indexed PAK inside the installer (not a sidecar)."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import zipfile
import shutil
from indexed_pak import build as build_pak, verify as verify_pak
from arm_compat import check_fp2

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[2]

def digest(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda:f.read(1048576),b''):h.update(block)
    return h.hexdigest()

def pkg_path(path):return str(path.resolve()).replace('/','\\')

def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);p.add_argument('--device',choices=['e6','e72'],default='e6');a=p.parse_args()
    workspace=a.workspace.resolve();e72=a.device=='e72';device=a.device.upper()
    sdk=workspace/('sdk112/Symbian/SDKs/Symbian1Qt463' if e72 else 'sdk/Symbian/SDKs/Symbian3Qt474')
    workname='offline-e72' if e72 else 'offline';work=workspace/('work/'+workname+'-symbian');assets=workspace/('work/'+workname+'/assets')
    target='GunnyE72' if e72 else 'GunnyOffline';uid='0xE1247925' if e72 else '0xE1247924';folder='GunnyOfflineE72' if e72 else 'GunnyOffline'
    output=workspace/'output';output.mkdir(exist_ok=True);tools=workspace/'sdk/Symbian/SDKs/Symbian3Qt474/epoc32/tools'
    key=workspace/'keys/native-preview.key';cert=workspace/'keys/native-preview.cer'
    if not key.is_file() or not cert.is_file():raise SystemExit('Prepare the local signing key/certificate first.')
    pak=assets.parent/'game.pak';info=build_pak(assets,pak);verify_pak(pak,assets)
    if (assets/'screen.dat').read_bytes()!=(b'\x01' if e72 else b'\x02'):raise ValueError('Wrong original device assets')
    exe=sdk/('epoc32/release/armv5/urel/'+target+'.exe')
    icon=sdk/('epoc32/data/z/resource/apps/'+target+'.mif')
    if not icon.is_file() or icon.stat().st_size<32:raise ValueError('Missing application launcher icon')
    rss=(work/(target+'.rss')).read_text()
    if not re.search(r'number_of_icons\s*=\s*1\s*;',rss):raise ValueError('Application icon is not registered')
    header=subprocess.check_output([str(tools/'elf2e32.exe'),'--e32input='+str(exe),'--dump=hi'],text=True)
    capabilities=re.search(r'Capabilities:\s*([0-9a-fA-F]+)\s+([0-9a-fA-F]+)',header)
    if not capabilities or not int(capabilities[2],16)&(1<<13):raise ValueError('ARM binary lacks network capability')
    if e72 and ('QtOpenGL' in header or 'libGLES' in header):raise ValueError('E72 must not require a 3D GPU')
    if e72:check_fp2(header,exe.with_suffix('.exe.sym').read_bytes())
    (work/'arm-inspection.txt').write_text(header)
    version=re.search(r'VERSION\s*=\s*"([\d.]+)"',(ROOT/'client/src/GameRelease.java').read_text(encoding='utf-8-sig'))[1]
    install='!:\\data\\'+folder+'\\'
    metadata={'format':3,'profile':a.device+'-native-indexed-pak','version':version,'width':320 if e72 else 640,'height':240 if e72 else 480,
        'runtime':'Symbian C/C++ + Qt '+('4.6.3 CPU raster' if e72 else '4.7.4 GLES2')+'; original rules compiled ahead of time',
        'jvm_required':False,'online':True,'hardware_tested':False,'uid':uid,'renderer_revision':'cpu-frames-settings-2' if e72 else 'preloaded-pow-gpu-4',
        'eka2l1':{'tested_build':'0.0.9 d45af36a0','verified_playable':True,'tested_rom':'RM-632 E5 S60 FP2' if e72 else 'RM-609 E6 Belle','hardware_fps_verified':False},
        'asset_files':info['entries'],'asset_bytes':info['asset_bytes'],'pak':info,'install_pak':install+'game.pak',
        'profile_policy':'installer never owns, resets or deletes profiles; offline and online retain original separation',
        'arm_exe_sha256':digest(exe),'icon_png_sha256':digest(assets/'icon.png'),'icon_mif_sha256':digest(icon),
        'sources':json.loads((work/'source-hashes.json').read_text()),'toolchain':json.loads((HERE/'toolchain.lock.json').read_text())}
    metadata['native_sources']={x.relative_to(HERE).as_posix():digest(x) for x in sorted(HERE.rglob('*')) if x.is_file() and x.suffix in ('.cpp','.c','.h','.java','.py','.ps1','.json') and '__pycache__' not in x.parts}
    signed=output/('GunnyE72.sisx' if e72 else 'GunnyE6Offline.sisx')
    # E6 keeps its existing UID/name/file/save path so installing over the
    # accepted Offline build cannot create a separate profile or lose progress.
    runtime=workspace/('sdk112/Symbian/sis/Symbian^1/Qt/4.6.3/qt_installer.sis' if e72 else 'sdk/Symbian/sis/Symbian_Anna/Qt/4.7.4/Qt-4.7.403-for-Anna.sis')
    if not runtime.is_file():raise ValueError('Missing original compatible Qt installer')
    eka_runtime=None
    embedded_runtime=[]
    if e72:
        from eka_runtime import build as build_eka_runtime
        eka_runtime=build_eka_runtime(workspace)
        from phone_runtime import prepare as prepare_phone_runtime
        embedded_runtime=prepare_phone_runtime(workspace)
    shutil.copyfile(HERE/'Install-EKA2L1.ps1',output/'Install-EKA2L1.ps1')
    instructions=f"""GUNNY {device} NATIVE - ONLINE + OFFLINE, SISX + INDEXED PAK

EKA2L1 0.0.9 d45af36a0: tested on E6 RM-609 Belle / E72 with E5 RM-632 FP2.
Extract both native ZIPs to one folder, close EKA2L1, then run:
powershell -NoProfile -ExecutionPolicy Bypass -File Install-EKA2L1.ps1 -EmulatorRoot "D:\\EKA2L1-Windows-x86_64" -Device both
Use -Device e6 or e72 for one build. The helper checks hashes, installs the
SISX, and adds only missing original Qt FP2 files for the E72/E5 emulator.
It does not reset profiles or overwrite a different Qt installation.
On physical E72 the SISX embeds the original signed Qt 4.6.3, PIPS, Open C
and C++ installers. Missing components install with the game when the original
Nokia certificate is accepted. If the phone reports an expired certificate,
install runtime/qt_installer.sis separately with the phone date set to 1 July
2015, restore the correct current date, then install GunnyE72.sisx.
See QT-E72.md in the ZIP for this E72-only procedure. Existing Qt
packages are retained. Never copy the emulator DLL ZIP onto a phone.
See client/symbian/offline/EKA2L1.md for test details.

1. Install {signed.name}, preferably on E:. The installer includes all
   {info['entries']} original {metadata['width']}x{metadata['height']} resources in game.pak.
   No JAR/JVM, no manual asset copying, no automatic data download.
2. Open {target} in Applications. Offline works without a connection.
3. Press O in the main hall to open Online and log in using the existing game
   account. The server address/protocol and gameplay are unchanged.
   Press O again to confirm logout and return to the separate Offline profile.
4. Requires {'S60 3rd Edition FP2 / E72 and Qt 4.6.3' if e72 else 'E6 Symbian Anna/Belle and Qt 4.7.4+'}.
   If the appropriate Qt is missing, runtime/{runtime.name} is the original
   SDK runtime. E72 must use the S60 Qt 4.6.3 runtime, not the E6 Anna package.

PAK: <install-drive>:/data/{folder}/game.pak
Save: <install-drive>:/data/{folder}/profile
Reinstall on the same drive to keep progress. Installer never deploys or deletes
save files. Moving drives requires copying the old profile to the new location.
Images/DAT/MP3 bytes are preserved. No stretching, palette/quality reduction.
E72 uses CPU drawing with bounded caches; E6 uses the GLES2 frame cache.
Network I/O is on worker threads. Offline remains available without a server.
Original PC/native regression checks cover rules, image pixels/alpha, all
39 PvP maps / 6 dungeon stages, and an E6/E72 local Online match.

This is a locally test-signed installer. ARM builds and PC checks passed;
installation, networking, total RAM and FPS still need verification on real
{device}. PC testing does not emulate phone CPU speed or establish phone FPS.
Performance log: <install-drive>:/data/{folder}/profile/performance.log
Sources/build scripts: client/symbian/offline in the repository.
"""
    readme=output/('READ-ME-E72.txt' if e72 else 'READ-ME-OFFLINE.txt');readme.write_text(instructions,encoding='utf-8-sig')
    installed=work/'installed-build.json';installed.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    licenses={'JCGO-LICENSE.txt':workspace/'tools/aot/JCGO-master/LICENSE','JCGO-COPYING.txt':workspace/'tools/aot/JCGO-master/COPYING',
        'CLASSPATH-COPYING.txt':workspace/'tools/aot/JCGO-master/classpath-0.93/COPYING','TINYGC-LICENSE.txt':workspace/'tools/aot/tinygc-master/LICENSE',
        'QT-LGPL.txt':workspace/'sdk/Symbian/SDKs/Symbian3Qt474/LICENSE.LGPL'}
    if not all(x.is_file() for x in licenses.values()):raise ValueError('Missing license')
    base=(work/(target+'_template.pkg')).read_text().replace('$(PLATFORM)','armv5').replace('$(TARGET)','urel')
    if '$(' in base or '('+uid+')' not in base:raise ValueError('Unexpected package template')
    if ('\\resource\\apps\\'+target+'.mif').lower() not in base.lower():raise ValueError('Installer omits launcher icon')
    # Old Qt qmake writes drive-relative SDK paths; make the source files exact.
    if e72:base=re.sub(r'"(/[^"\n]+)"',lambda m:'"'+sdk.drive+m[1]+'"',base)
    if e72:
        from phone_runtime import pkg_lines
        base+='\n'+pkg_lines(embedded_runtime)
        metadata['embedded_runtime']=[{k:v for k,v in entry.items()if k!='path'}for entry in embedded_runtime]
        installed.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    payload=base+'\n; Indexed PAK follows the application drive.\n'
    for source,dest in [(pak,install+'game.pak'),(readme,install+'READ-ME.txt'),(installed,install+'installed-build.json')]+[(path,install+'licenses\\'+name) for name,path in licenses.items()]:
        payload+='"'+pkg_path(source)+'" - "'+dest+'"\n'
    if '\\profile\\' in payload.lower():raise ValueError('Installer must never own saves')
    pkg=work/(target+'-indexed.pkg');pkg.write_text(payload,encoding='ascii')
    unsigned=work/(target+'-unsigned.sis')
    subprocess.run([str(tools/'makesis.exe'),str(pkg),str(unsigned)],check=True)
    subprocess.run([str(tools/'signsis.exe'),'-s',str(unsigned),str(signed),str(cert),str(key)],check=True)
    subprocess.run([str(tools/'signsis.exe'),'-o',str(signed)],check=True)
    with signed.open('rb') as f:
        if f.read(4)!=bytes.fromhex('7a1a2010'):raise ValueError('Invalid SIS header')
    metadata.update(sisx_sha256=digest(signed),sisx_bytes=signed.stat().st_size)
    meta=output/('manifest-native-e72.json' if e72 else 'manifest-native.json');meta.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    archive=output/('e72-native.zip' if e72 else 'e6-native-offline.zip')
    with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
        for x in (signed,readme,meta):z.write(x,x.name)
        if e72:z.write(HERE/'QT-E72.md','QT-E72.md')
        z.write(runtime,'runtime/'+runtime.name)
        z.write(HERE/'Install-EKA2L1.ps1','Install-EKA2L1.ps1')
        if eka_runtime:z.write(eka_runtime,'runtime/'+eka_runtime.name)
        for name,path in licenses.items():z.write(path,'licenses/'+name)
    with zipfile.ZipFile(archive) as z:
        if z.testzip():raise ValueError('ZIP CRC failed')
        if any('/profile/' in n or n.endswith(('.key','.pak','.jar','.jad','.class')) for n in z.namelist()):raise ValueError('Private/loose payload in ZIP')
    output.joinpath(a.device+'-native'+('' if e72 else '-offline')+'.sha256').write_text(digest(archive)+'  '+archive.name+'\n'+digest(signed)+'  '+signed.name+'\n',encoding='ascii')
    print('Native Online + Offline:',signed,signed.stat().st_size,'bytes;',info['entries'],'assets')
    print('Download:',archive,archive.stat().st_size,'bytes')

if __name__=='__main__':main()
