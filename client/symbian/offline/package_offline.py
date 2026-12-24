"""Build/sign SISX and package the handset Indexed PAK alongside it."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import zipfile
import shutil
import struct
from indexed_pak import ensure as build_pak, verify as verify_pak
from arm_compat import check_fp2, check_fp2_imports, check_fp2_stack
from build_cache import outputs_match, output_hashes, write_json

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[2]

def digest(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda:f.read(1048576),b''):h.update(block)
    return h.hexdigest()

def pkg_path(path):return str(path.resolve()).replace('/','\\')

def packaging_tool(source, work):
    """Give the 32-bit SDK packer a 4 GiB address space on 64-bit Windows.

    Large original-asset installers otherwise exhaust the default 2 GiB limit.
    Preserve the SDK executable; only the PE memory-addressing flag changes in
    a reproducible workspace copy. Package contents and signing are unchanged.
    """
    source=Path(source);data=bytearray(source.read_bytes())
    if data[:2]!=b'MZ':raise ValueError('Expected SDK PE tool')
    pe=struct.unpack_from('<I',data,60)[0]
    if data[pe:pe+4]!=b'PE\0\0':raise ValueError('Invalid SDK PE header')
    if struct.unpack_from('<H',data,pe+4)[0]!=0x14c:return source
    flags=struct.unpack_from('<H',data,pe+22)[0]
    struct.pack_into('<H',data,pe+22,flags|0x20)
    folder=Path(work)/'large-package-tools';folder.mkdir(exist_ok=True)
    dest=folder/source.name
    if not dest.is_file() or dest.read_bytes()!=data:dest.write_bytes(data)
    # Original SDK tools load their accompanying libraries from the SDK folder.
    return dest


def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);p.add_argument('--device',choices=['e6','e72'],default='e6');p.add_argument('--no-cache',action='store_true');a=p.parse_args()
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
    pure=(work/'pure-native.enabled').is_file()
    header=subprocess.check_output([str(tools/'elf2e32.exe'),'--e32input='+str(exe),'--dump=hi'],text=True)
    capabilities=re.search(r'Capabilities:\s*([0-9a-fA-F]+)\s+([0-9a-fA-F]+)',header)
    if not capabilities or not int(capabilities[2],16)&(1<<13):raise ValueError('ARM binary lacks network capability')
    if pure and re.search(r'(?i)Qt(Core|Gui|Network|OpenGL)|qts60|phonon',header):raise ValueError('Qt dependency leaked into pure native game')
    if 'phonon' in header.lower():raise ValueError('Phone audio must use native MMF, not Phonon')
    if e72 and ('QtOpenGL' in header or 'libGLES' in header):raise ValueError('E72 must not require a 3D GPU')
    if e72:check_fp2(header,exe.with_suffix('.exe.sym').read_bytes())
    (work/'arm-inspection.txt').write_text(header)
    version=re.search(r'VERSION\s*=\s*"([\d.]+)"',(ROOT/'client/src/GameRelease.java').read_text(encoding='utf-8-sig'))[1]
    install='!:\\data\\'+folder+'\\'
    metadata={'format':3,'profile':a.device+'-native-indexed-pak','version':version,'width':320 if e72 else 640,'height':240 if e72 else 480,
        'runtime':'Symbian native services + Qt '+('4.6.3 window/PNG, native CPU sprites' if e72 else '4.7.4 window/PNG, GLES2')+'; original rules compiled ahead of time',
        'jvm_required':False,'online':True,'hardware_tested':False,'uid':uid,'renderer_revision':'native-cpu-sprites-3' if e72 else 'native-services-gles2-5',
        'qt_framework_required':not pure,'native_modules':['TKeyEvent/scan codes','RTimer','HAL counter','RFs/RFile','MMF music/tone','RSocket TCP'],
        'qt_remaining':['window/event integration','PNG decoding/image transforms','containers','primitive rasterizer','GC coordination'],
        'eka2l1':{'tested_build':'0.0.9 d45af36a0','verified_playable':True,'tested_rom':'RM-632 E5 S60 FP2' if e72 else 'RM-609 E6 Belle','hardware_fps_verified':False},
        'asset_files':info['entries'],'asset_bytes':info['asset_bytes'],'pak':info,'install_pak':install+'game.pak',
        'profile_policy':'installer never owns, resets or deletes profiles; offline and online retain original separation',
        'arm_exe_sha256':digest(exe),'icon_png_sha256':digest(assets/'icon.png'),'icon_mif_sha256':digest(icon),
        'sources':json.loads((work/'source-hashes.json').read_text()),'toolchain':json.loads((HERE/'toolchain.lock.json').read_text())}
    if pure:
        metadata.update(runtime='Pure Symbian C/C++ Window Server, RFbs/CPU' if e72 else 'Pure Symbian C/C++ Window Server, EGL/OpenGL ES 2.0',
            renderer_revision='pure-cpu-1' if e72 else 'pure-gles2-1',qt_remaining=[],native_modules=['RWsSession/RWindow','scan codes/QWERTY/Fn/Shift','RTimer/HAL','RFs/Indexed PAK','PNG RGBA decoder','bounded sprite/texture cache','MMF music/tone','RSocket TCP','native GC gate'])
    pak_archive_path=f'data/{folder}/game.pak'
    metadata.update(pak_embedded=not pure)
    if pure:
        metadata['pak_archive_path']=pak_archive_path
        metadata['install_pak']='E:/'+pak_archive_path+' (or application drive)'
    metadata['native_sources']={x.relative_to(HERE).as_posix():digest(x) for x in sorted(HERE.rglob('*')) if x.is_file() and x.suffix in ('.cpp','.c','.h','.java','.py','.ps1','.json') and '__pycache__' not in x.parts}
    signed=output/('GunnyE72.sisx' if e72 else 'GunnyE6Offline.sisx')
    # E6 keeps its existing UID/name/file/save path so installing over the
    # accepted Offline build cannot create a separate profile or lose progress.
    runtime=workspace/('sdk112/Symbian/sis/Symbian^1/Qt/4.6.3/qt_installer.sis' if e72 else 'sdk/Symbian/sis/Symbian_Anna/Qt/4.7.4/Qt-4.7.403-for-Anna.sis')
    if not pure and not runtime.is_file():raise ValueError('Missing original compatible Qt installer')
    eka_runtime=None
    embedded_runtime=[]
    optional_runtime=[]
    if e72 and not pure:
        from eka_runtime import build as build_eka_runtime
        eka_runtime=build_eka_runtime(workspace)
        from phone_runtime import prepare as prepare_phone_runtime
        embedded_runtime=prepare_phone_runtime(workspace)
    if e72 and pure:
        from phone_runtime import prepare as prepare_phone_runtime
        optional_runtime=prepare_phone_runtime(workspace,{'pips','stdcpp'})
        launcher=sdk/'epoc32/release/armv5/urel/GunnyE72Start.exe'
        if not launcher.is_file():raise ValueError('E72 startup launcher was not built')
        launcher_header=subprocess.check_output([str(tools/'elf2e32.exe'),'--e32input='+str(launcher),'--dump=hi'],text=True)
        check_fp2_stack(launcher_header)
        check_fp2_imports(launcher_header,required=False)
        imports=re.findall(r'imports from ([^\{\s]+)',launcher_header,re.I)
        if not imports or any(name.lower().startswith(('libc','libm','libpthread','libstdcpp','libssl','libz','qt','phonon')) for name in imports):
            raise ValueError('E72 launcher must load without Open C or Qt')
        if not re.search(r'Secure ID:\s*e1247925\b',launcher_header,re.I):
            raise ValueError('Wrong E72 launcher secure ID')
        if not re.search(r'Secure ID:\s*e1247926\b',header,re.I):
            raise ValueError('Wrong E72 engine secure ID')
        metadata['launcher']={'file':launcher.name,'sha256':digest(launcher)}
        metadata['optional_runtime']=[{k:v for k,v in item.items() if k!='path'} for item in optional_runtime]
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
Keyboard decoding, frame timing, file I/O, music and TCP use direct Symbian APIs.
Phone binaries no longer import Phonon. Qt still owns the window, PNG decoder,
image transforms/primitive drawing and remaining utility/GC adapters; this is
the first validated migration stage, not a completely Qt-free game release.
Network I/O is on worker threads. Offline remains available without a server.
Original PC/native regression checks cover rules, image pixels/alpha, all
39 PvP maps / 6 dungeon stages, and an E6/E72 local Online match.

This is a locally test-signed installer. ARM builds and PC checks passed;
installation, networking, total RAM and FPS still need verification on real
{device}. PC testing does not emulate phone CPU speed or establish phone FPS.
Performance log: <install-drive>:/data/{folder}/profile/performance.log
Sources/build scripts: client/symbian/offline in the repository.
"""
    if pure:
        instructions=f"""GUNNY {device} - PURE SYMBIAN C/C++, ONLINE + OFFLINE

1. Extract this ZIP on a PC. Install {signed.name} on the same drive as
   the previous game to keep saves. The SISX contains the runtime and launcher.
2. After installing, copy the extracted data folder to the root of E: (or
   the application drive). The resulting path must be E:/{pak_archive_path}.
   Replace game.pak with this release's file. Keep the existing profile folder.
3. Open Gunny from Applications. On the first launch, select game.pak
   using the data location picker. You can also browse another drive or
   folder. Change the saved path in Settings > Features > Data location;
   close and reopen the game to use the newly chosen PAK.
   No Qt Framework, JAR/JVM or download required.
The separate PAK contains all {info['entries']} original {metadata['width']}x{metadata['height']} assets.
E6: Symbian Anna/Belle, direct EGL/OpenGL ES 2.0.
E72/E5: S60 3rd Edition FP2, native CPU drawing. E71/E63 are not hardware verified.
The E72 SISX contains the game and a small Symbian-only startup launcher.
Open C/PIPS and Standard C++ remain genuine engine dependencies. The original
signed runtime/pips.sis and runtime/stdcpp.sis are optional separate installers.
Install a runtime only if the launcher reports it missing, then reopen Gunny.
Open C SSL/libz and Qt are not used by the pure game.
The E6 platform already supplies Open C/C++ and GLES2 services.

Suggested PAK: E:/{pak_archive_path}
Data location: <install-drive>:/data/{folder}/data-location.txt
Save: <install-drive>:/data/{folder}/profile
Installer never owns or resets profiles. Install on the previous drive.
If upgrading from an older all-in-one SISX, copy the PAK after installation.
Press O in the hall for Online. Existing account/server/protocol are unchanged.
Offline is available without a server. Gameplay is the original Java compiled AOT.
Images/DAT/MP3 are unchanged; no stretching, recoloring or quality reduction.
Keyboard, window/events, timer, PNG, storage, audio and TCP all run without Qt.
Combat assets prepare during loading; RAM caches have fixed limits.

EKA2L1: extract ZIPs together, close emulator, then run:
powershell -NoProfile -ExecutionPolicy Bypass -File Install-EKA2L1.ps1 -EmulatorRoot "D:\\EKA2L1-Windows-x86_64" -Device both
Use -Device e6 or e72 for one game. The pure build never installs Qt.
Runtime tests use RM-609 (E6) and RM-632 (E5 for E72); PC/emulator FPS does
not predict physical phone FPS. Real phone performance remains to be measured.
Startup log: <install-drive>:/data/{folder}/startup.log
E72 loader log: <install-drive>:/data/{folder}/launcher.log
Performance log: <install-drive>:/data/{folder}/profile/native.log
This is a locally test-signed installer.
Sources and full build: client/symbian/offline in the repository.
"""
    readme=output/('READ-ME-E72.txt' if e72 else 'READ-ME-OFFLINE.txt');readme.write_text(instructions,encoding='utf-8-sig')
    installed=work/'installed-build.json';installed.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    licenses={'JCGO-LICENSE.txt':workspace/'tools/aot/JCGO-master/LICENSE','JCGO-COPYING.txt':workspace/'tools/aot/JCGO-master/COPYING',
        'CLASSPATH-COPYING.txt':workspace/'tools/aot/JCGO-master/classpath-0.93/COPYING','TINYGC-LICENSE.txt':workspace/'tools/aot/tinygc-master/LICENSE',
        'QT-LGPL.txt':workspace/'sdk/Symbian/SDKs/Symbian3Qt474/LICENSE.LGPL'}
    if pure:
        licenses.pop('QT-LGPL.txt')
        licenses['STB-LICENSE.txt']=HERE/'native/pure/third_party/LICENSE.txt'
    if not all(x.is_file() for x in licenses.values()):raise ValueError('Missing license')
    base=(work/(target+'_template.pkg')).read_text().replace('$(PLATFORM)','armv5').replace('$(TARGET)','urel')
    if '$(' in base or '('+uid+')' not in base:raise ValueError('Unexpected package template')
    # PNG/WAV/MP3 payload is already compressed. Avoid another huge temporary
    # compressed/uncompressed copy in the legacy 32-bit SIS tool.
    if not pure and pak.stat().st_size>64*1024*1024:
        base=re.sub(r'(?m)^(#\{[^\n]+)$',r'\1,NOCOMPRESS',base)
        metadata['sis_no_recompression']=True
    if ('\\resource\\apps\\'+target+'.mif').lower() not in base.lower():raise ValueError('Installer omits launcher icon')
    if pure and e72 and '\\sys\\bin\\GunnyE72Start.exe'.lower() not in base.lower():raise ValueError('Installer omits E72 startup launcher')
    # Old Qt qmake writes drive-relative SDK paths; make the source files exact.
    if e72:base=re.sub(r'"(/[^"\n]+)"',lambda m:'"'+sdk.drive+m[1]+'"',base)
    if e72:
        from phone_runtime import pkg_lines
        if embedded_runtime:base+='\n'+pkg_lines(embedded_runtime)
        metadata['embedded_runtime']=[{k:v for k,v in entry.items()if k!='path'}for entry in embedded_runtime]
        installed.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    payload=base+'\n; Application files.\n'
    assets_in_sis=[(pak,install+'game.pak')] if not pure else []
    if pure:
        # The initial file picker runs before the main PAK is selected. Ship
        # only its original UI sprites as tiny installer-owned resources.
        for name in ('settings743-popup.png','popup751-button.png','settingspc-section.png','auth714-input.png','bag715-close.png','invite-up.png','invite-down.png','hud-select-glow.png','army-small-white.png','army-font.dat'):
            source=assets/name
            if not source.is_file():raise ValueError('Missing original picker UI: '+name)
            assets_in_sis.append((source,install+'picker-ui\\'+name))
    for source,dest in assets_in_sis+[(readme,install+'READ-ME.txt'),(installed,install+'installed-build.json')]+[(path,install+'licenses\\'+name) for name,path in licenses.items()]:
        payload+='"'+pkg_path(source)+'" - "'+dest+'"\n'
    if '\\profile\\' in payload.lower():raise ValueError('Installer must never own saves')
    pkg=work/(target+'-indexed.pkg');pkg.write_text(payload,encoding='ascii')
    unsigned=work/(target+'-unsigned.sis')
    sources=[Path(x) for x in re.findall(r'^"([^"]+)"\s*-',payload,re.M)]
    sources.extend(Path(x) for x in re.findall(r'^@"([^"]+)"',payload,re.M))
    inputs={'pkg_sha256':digest(pkg),'payload':output_hashes(sources),'cert':digest(cert),'key':digest(key),
        'makesis':digest(tools/'makesis.exe'),'signsis':digest(tools/'signsis.exe')}
    packer=packaging_tool(tools/'makesis.exe',work);signer=packaging_tool(tools/'signsis.exe',work)
    inputs['large_address_packer']=digest(packer);inputs['large_address_signer']=digest(signer)
    stamp=work/'sisx-cache.json'
    if not a.no_cache and outputs_match(stamp,inputs,[signed]):print('[CACHE] Signed SISX unchanged')
    else:
        stamp.unlink(missing_ok=True)
        subprocess.run([str(packer),str(pkg),str(unsigned)],check=True)
        subprocess.run([str(signer),'-s',str(unsigned),str(signed),str(cert),str(key)],check=True)
    subprocess.run([str(signer),'-o',str(signed)],check=True)
    with signed.open('rb') as f:
        if f.read(4)!=bytes.fromhex('7a1a2010'):raise ValueError('Invalid SIS header')
    write_json(stamp,{'inputs':inputs,'outputs':output_hashes([signed])})
    metadata.update(sisx_sha256=digest(signed),sisx_bytes=signed.stat().st_size)
    meta=output/('manifest-native-e72.json' if e72 else 'manifest-native.json');meta.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    archive=output/('e72-native.zip' if e72 else 'e6-native-offline.zip')
    entries=[(x,x.name) for x in (signed,readme,meta)]+[(HERE/'Install-EKA2L1.ps1','Install-EKA2L1.ps1')]
    if pure:
        entries.append((pak,pak_archive_path))
        entries.extend((item['path'],'runtime/'+item['name']+'.sis') for item in embedded_runtime+optional_runtime)
    else:entries.append((runtime,'runtime/'+runtime.name))
    if e72 and not pure:entries.append((HERE/'QT-E72.md','QT-E72.md'))
    if eka_runtime:entries.append((eka_runtime,'runtime/'+eka_runtime.name))
    entries.extend((path,'licenses/'+name) for name,path in licenses.items())
    zip_inputs={'compression':'deflate-6; stored external PAK','entries':{name:digest(path) for path,name in entries}}
    zip_stamp=work/'native-zip-cache.json'
    if not a.no_cache and outputs_match(zip_stamp,zip_inputs,[archive]):print('[CACHE] Verified native ZIP unchanged')
    else:
        zip_stamp.unlink(missing_ok=True)
        with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
            for path,name in entries:z.write(path,name,compress_type=zipfile.ZIP_STORED if pure and name==pak_archive_path else zipfile.ZIP_DEFLATED)
        with zipfile.ZipFile(archive) as z:
            if z.testzip():raise ValueError('ZIP CRC failed')
            if any('/profile/' in n or n.endswith(('.key','.jar','.jad','.class')) for n in z.namelist()):raise ValueError('Private payload in ZIP')
            if [n for n in z.namelist() if n.endswith('.pak')]!=([pak_archive_path] if pure else []):
                raise ValueError('Incorrect external Indexed PAK payload')
        write_json(zip_stamp,{'inputs':zip_inputs,'outputs':output_hashes([archive])})
    output.joinpath(a.device+'-native'+('' if e72 else '-offline')+'.sha256').write_text(digest(archive)+'  '+archive.name+'\n'+digest(signed)+'  '+signed.name+'\n',encoding='ascii')
    print('Native Online + Offline:',signed,signed.stat().st_size,'bytes;',info['entries'],'assets')
    print('Download:',archive,archive.stat().st_size,'bytes')

if __name__=='__main__':main()
