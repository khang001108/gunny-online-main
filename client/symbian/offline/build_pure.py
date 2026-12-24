"""Build the phone host with Avkon/SBS directly. Qt is only a PC/reference backend."""
from pathlib import Path
import re,subprocess,os
from build_cache import write_bytes,write_text
from native_icon import build as build_icon
from symbian_gc import generate,generate_runtime

HERE=Path(__file__).resolve().parent

def build(a,work,generated,asset_dir):
    for path in (HERE/'native').rglob('*'):
        if path.is_file():write_bytes(work/path.relative_to(HERE/'native'),path.read_bytes())
    e72=a.device=='e72';width,height,heap=(320,240,12582912) if e72 else (640,480,16777216)
    changed=write_text(work/'gunny_profile.h',f'#define GUNNY_WIDTH {width}\n#define GUNNY_HEIGHT {height}\n#define GUNNY_HEAP {heap}\n#define GUNNY_DEVICE "{a.device}"\n#define GUNNY_PURE_NATIVE 1\n'+('#define GUNNY_SOFTWARE 1\n' if e72 else ''),encoding='ascii')
    if changed:(work/'aot_bridge.c').touch()
    collector=work/'tinygc_symbian.c';generate(a.tinygc/'tinygc.c',collector)
    if generate_runtime(a.jcgo/'include',work):(work/'aot_bridge.c').touch()
    sdk=a.qmake.resolve().parents[1];target='GunnyE72' if e72 else 'GunnyOffline';uid='0xE1247925' if e72 else '0xE1247924'
    app_target='GunnyE72Start' if e72 else target
    engine_uid='0xE1247926' if e72 else uid
    build_icon(asset_dir/'icon.png',work/'app-icon.svg')
    icon=sdk/f'epoc32/data/z/resource/apps/{target}.mif';icon.parent.mkdir(parents=True,exist_ok=True)
    icon_stamp=work/'pure-icon.sha256'
    from build_cache import digest
    icon_hash=digest(work/'app-icon.svg')
    if not icon.is_file() or not icon_stamp.is_file() or icon_stamp.read_text()!=icon_hash:
        subprocess.run([str(sdk/'epoc32/tools/mifconv.exe'),str(icon),'/c32','app-icon.svg'],cwd=work,check=True)
        write_text(icon_stamp,icon_hash)
    rss=f'''#include <eikon.rh>
#include <avkon.rsg>
#include <appinfo.rh>
RESOURCE RSS_SIGNATURE {{ }}
RESOURCE TBUF {{ buf="Gunny"; }}
RESOURCE EIK_APP_INFO {{ cba=R_AVKON_SOFTKEYS_EMPTY; }}
RESOURCE LOCALISABLE_APP_INFO r_localisable_app_info {{
short_caption="Gunny {'E72' if e72 else 'E6'}";
caption_and_icon=CAPTION_AND_ICON_INFO {{caption="Gunny {'E72' if e72 else 'E6'}";number_of_icons=1;icon_file="\\\\resource\\\\apps\\\\{target}.mif";}};
}}
'''
    reg=f'''#include <{target}.rsg>
#include <appinfo.rh>
UID2 KUidAppRegistrationResourceFile
UID3 {uid}
RESOURCE APP_REGISTRATION_INFO {{app_file="{app_target}";localisable_resource_id=R_LOCALISABLE_APP_INFO;localisable_resource_file="\\\\resource\\\\apps\\\\{target}";}}
'''
    write_text(work/(target+'.rss'),rss,encoding='ascii');write_text(work/(target+'_reg.rss'),reg,encoding='ascii')
    sources=['aot_bridge.c','native_sound.cpp','native_gc.cpp','armv5_divide.c','symbian_clock.cpp','symbian_timer.cpp','symbian_file.cpp','symbian_audio.cpp','symbian_tcp.cpp','tinygc_symbian.c']
    sources += ['pure/'+name+'.cpp' for name in ('pure_types','pure_png','pure_io','pure_host','pure_cpu','pure_gpu','pure_pow','pure_app')]
    macros=['UNICODE','GUNNY_PURE_NATIVE','JCGO_NOCREATJVM','JCGO_NOSEGV','JCGO_SFTNULLP','JCGO_THREADS','GC_THREADS','GC_NO_THREAD_REDIRECTS',f'THREADSTACKSZ={65536 if e72 else 262144}','GC_STACKBOTTOMVAR=gunny_gc_stack_bottom',f'GC_MAXIMUM_HEAP_SIZE={heap}','JCGO_UNIX','JCGO_UNIFSYS','GC_FASTCALL=','GC_CLIBDECL=','_IEEEFP_H','_FPU_CONTROL_H']
    if e72:macros.extend(['GUNNY_SOFTWARE','GUNNY_E72_WORKER_STACK=65536'])
    else:macros.append('__SYMBIAN_STDCPP_SUPPORT__')
    includes=[str(generated),str(a.jcgo/'include'),str(a.jcgo/'native'),str(a.tinygc),'.','pure']
    system=['/epoc32/include','/epoc32/include/stdapis','/epoc32/include/stdapis/sys','/epoc32/include/stdapis/'+('stlport' if e72 else 'stlportv5'),'/epoc32/include/mw','/epoc32/include/platform','/epoc32/include/platform/mw','/epoc32/include/avkon']
    libs=(['stdnew'] if not e72 else [])+['euser','apgrfx','fbscli','bitgdi','ws32','gdi','bafl','efsrv','esock','insock','hal','mediaclientaudio','hwrmvibraclient','libpthread','libc','libm','libdl','libstdcpp' if e72 else 'libstdcppv5']
    if not e72:libs+=['libEGL','libGLESv2']
    mmp=f'''TARGET {target}.exe
TARGETTYPE exe
UID 0x100039CE {engine_uid}
SECUREID {engine_uid}
CAPABILITY ReadUserData WriteUserData NetworkServices
EPOCSTACKSIZE {'0x14000' if e72 else '0x80000'}
EPOCHEAPSIZE 0x200000 {'0x3000000' if e72 else '0x4000000'}
SOURCEPATH .
'''
    mmp+=''.join('SOURCE '+s+'\n' for s in sources)
    mmp+=''.join('MACRO '+s+'\n' for s in macros)
    mmp+=''.join('USERINCLUDE '+os.path.relpath(s,work).replace('\\','/')+'\n' if Path(s).is_absolute() else 'USERINCLUDE '+s+'\n' for s in includes)
    mmp+=''.join('SYSTEMINCLUDE '+s+'\n' for s in system)
    mmp+=''.join('LIBRARY '+s+'.lib\n' for s in libs)
    mmp+='OPTION GCCE -fvisibility-inlines-hidden -fwrapv -fno-strict-aliasing -fno-optimize-sibling-calls -Wno-unused-variable -Wno-unused-function\nARMFPU softvfp\n'
    if e72:mmp+='LINKEROPTION GCCE --target1-abs\n'
    for source,destination in [(target+'.rss','/resource/apps'),(target+'_reg.rss','/private/10003a3f/import/apps')]:
        mmp+='START RESOURCE '+source+'\n'+('HEADER\n' if source==target+'.rss' else 'DEPENDS '+target+'.rsg\n')+'TARGETPATH '+destination+'\nEND\n'
    write_text(work/'GunnyNative.mmp',mmp,encoding='ascii')
    bld='PRJ_MMPFILES\nGunnyNative.mmp\n'
    if e72:
        launcher=f'''TARGET {app_target}.exe
TARGETTYPE exe
UID 0x100039CE {uid}
SECUREID {uid}
CAPABILITY ReadUserData WriteUserData
EPOCSTACKSIZE 0x8000
EPOCHEAPSIZE 0x10000 0x100000
SOURCEPATH .
SOURCE e72_launcher.cpp
SYSTEMINCLUDE /epoc32/include
SYSTEMINCLUDE /epoc32/include/platform
LIBRARY euser.lib
LIBRARY efsrv.lib
ARMFPU softvfp
LINKEROPTION GCCE --target1-abs
'''
        write_text(work/'GunnyE72Start.mmp',launcher,encoding='ascii')
        bld+='GunnyE72Start.mmp\n'
    write_text(work/'bld.inf',bld,encoding='ascii')
    version=re.search(r'VERSION\s*=\s*"([\d.]+)"',(HERE.parents[1]/'src/GameRelease.java').read_text(encoding='utf-8-sig'))[1]
    parts=(version.split('.')+['0','0'])[:3]
    pkg=f'&EN\n#{{"Gunny {a.device.upper()}"}},({uid}),'+','.join(parts)+'\n%{"Gunny Java"}\n:"Gunny Java"\n'
    items=[(sdk/f'epoc32/release/armv5/urel/{target}.exe',f'!:\\sys\\bin\\{target}.exe'),(sdk/f'epoc32/data/z/resource/apps/{target}.rsc',f'!:\\resource\\apps\\{target}.rsc'),(sdk/f'epoc32/data/z/private/10003a3f/import/apps/{target}_reg.rsc',f'!:\\private\\10003a3f\\import\\apps\\{target}_reg.rsc'),(icon,f'!:\\resource\\apps\\{target}.mif')]
    if e72:
        items.insert(1,(sdk/f'epoc32/release/armv5/urel/{app_target}.exe',f'!:\\sys\\bin\\{app_target}.exe'))
    for source,dest in items:pkg+='"'+str(source.resolve()).replace('/','\\')+'" - "'+dest+'"\n'
    write_text(work/(target+'_template.pkg'),pkg,encoding='ascii');write_text(work/'pure-native.enabled','1\n',encoding='ascii')
    command=[str(Path(__import__('os').environ['SBS_HOME'])/'bin/sbs.bat'),'-b',str(work/'bld.inf')]
    if e72:
        cfg=work/'sbs-config';cfg.mkdir(exist_ok=True);write_text(cfg/'e72.xml','<build xmlns="http://symbian.com/xml/build"><var name="e72_runtime"><set name="USER_STATIC_RUNTIME_LIB" value="usrt2_2.lib"/><set name="USER_STATIC_RUNTIME_LIB_NESTED_EXCEPTIONS" value="usrt_nx_2_2.lib"/></var></build>\n')
        command+=['--configpath='+str(cfg),'-c','arm.v5.urel.gcce4_4_1.e72_runtime']
    else:command+=['-c','arm.v5.urel.gcce4_4_1']
    log=work/'native-build.log';print('[BUILD] '+a.device+' pure Window Server/C++ (no Qt); '+str(log),flush=True)
    with log.open('wb') as out:result=subprocess.run(command,cwd=work,stdout=out,stderr=subprocess.STDOUT)
    if result.returncode:print('\n'.join(log.read_text(errors='replace').splitlines()[-100:]),flush=True);result.check_returncode()
    print('[OK] Pure Symbian host built',flush=True)
