"""Build the original offline game as native C/C++ (no JAR/VM on device).

Staging changes only platform entry points. Normal Java sources/releases stay intact.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import shutil
import subprocess
import zipfile
from indexed_pak import build as build_pak

HERE=Path(__file__).resolve().parent
CLIENT=HERE.parents[1]

def replace_body(text,signature,body):
    start=text.index(signature);brace=text.index('{',start);depth=1;end=brace+1
    # These entry methods have no brace literals or block comments with braces.
    while depth:
        if text[end]=='{':depth+=1
        elif text[end]=='}':depth-=1
        end+=1
    return text[:brace+1]+body+text[end-1:]

def stage(work,device='e6'):
    out=work/'java';out.mkdir(parents=True,exist_ok=True);hashes={}
    for path in (CLIENT/'src').glob('*.java'):
        text=path.read_text(encoding='utf-8-sig');hashes[path.name]=hashlib.sha256(path.read_bytes()).hexdigest()
        text=re.sub(r'(?:\b\w+\.)?getClass\(\)\.getResourceAsStream\(', 'nativegunny.Host.resource(',text)
        text=re.sub(r'\b\w+\.class\.getResourceAsStream\(', 'nativegunny.Host.resource(',text)
        text=re.sub(r'new (?:java\.io\.)?DataInputStream\(', 'new nativegunny.Host.Data(',text)
        if path.name=='PhoneCanvas.java':
            text=replace_body(text,'synchronized void start()', '\n        running = true;\n')
            # Native image handles are lazy; complete all action stages while Loading.
            signature='    void prepareBattleAssets() {'
            text=text.replace(signature,'''    void prepareBattleAssets() {
        if(vip.battleReady)return;
        NativeBattleAssets.begin();boolean completed=false;
        try{nativePrepareBattleAssets();NativeBattleAssets.finish(this);completed=true;}
        finally{if(!completed)vip.battleReady=false;}
    }
    void nativePrepareBattleAssets() {''',1)
            text=text.replace('    void releaseBattleArt() {','    void releaseBattleArt() {\n        NativeBattleAssets.release();',1)
            text=text.replace('    void resetPowWorld() {','    boolean nativePowFast,nativePowCaptured;\n    void resetPowWorld() {\n        nativePowCaptured=false;',1)
            text=text.replace('if (!zoom && (powWorld != null || powWorldPixels != null))','if (!zoom && (powWorld != null || powWorldPixels != null || nativePowCaptured))')
            text=text.replace('if (!zoom || powWorldPixels == null)', 'if (!zoom || (nativePowFast ? !nativePowCaptured : powWorldPixels == null))')
            text=text.replace('                if (powWorld == null)\n                    powWorld = Image.createImage(320 * s, viewHeight() * s);\n                g = powWorld.getGraphics();','                if (!nativePowFast) {\n                    if (powWorld == null) powWorld = Image.createImage(320 * s, viewHeight() * s);\n                    g = powWorld.getGraphics();\n                }')
            at=text.index('    void drawPowWorldZoom(Graphics screen, int oldX, int oldY) {')
            brace=text.index('{',at)
            text=text[:brace+1]+'''
        if(nativePowFast){
            boolean capture=!nativePowCaptured;int width=320*s,height=viewHeight()*s;
            if(capture){powFocusX=Battle.clamp((game.units[powCutinActor].x-cameraX)*s,0,width-1);powFocusY=Battle.clamp((game.units[powCutinActor].y-cameraY-18)*s,0,height-1);nativePowCaptured=true;}
            int age=POW_CUTIN_TIME-powCutinTicks,phase=Math.min(12,Math.min(age,Math.max(0,powCutinTicks-1))),dark=Math.min(205,age*205/21);
            if(powCutinTicks<12)dark=dark*Math.max(0,powCutinTicks-1)/12;
            int zoom=1024+phase*1024/12,left=Battle.clamp(powFocusX-(powCutinLeft?100:220)*s*1024/zoom,0,width-width*1024/zoom),top=Battle.clamp(powFocusY-133*s*1024/zoom,0,height-height*1024/zoom);
            powLightX=(powFocusX-left)*zoom/1024/s;powLightY=(powFocusY-top)*zoom/1024/s;
            g=screen;ox=oldX;oy=oldY;all();
            nativegunny.Host.command(88,capture?1:0,phase,dark,powFocusX,powFocusY,left,top,0,null);
            if(age<42&&presentation.effectsLevel>=50)part(fxRadial,age%4*320,0,320,190,0,0,false);
            return;
        }
'''+text[brace+1:]
            begin=text.index('    public void run() {');end=text.index('\n    boolean requireWeapon()',begin)
            old=text[begin:end]
            body=old[old.index('            long began ='):old.index('            // Clamp sleep')]
            # The loop's closing running brace is already included above.
            body=body.replace('                    repaint();\n                    serviceRepaints();','                    // Native frame is submitted by the Qt event loop.')
            text=text[:begin]+'''    long previousLoop, nextRender;
    boolean loopClockReady;
    public void run() { nativeTick(); }
    int nativeTick() {
'''+body+'''        return tickPeriod;
    }
'''+text[end:]
        if path.name=='WeaponCombatArt.java':
            anchor='p.atlas=Image.createImage(in);return p;'
            if anchor not in text:raise ValueError('Weapon frame preload staging anchor changed')
            text=text.replace(anchor,'''p.atlas=Image.createImage(in);
                boolean[] used=new boolean[count];int unique=0;
                for(int section=0;section<8;section++)for(int j=0;j<p.frames[section].length;j++){
                    int f=p.frames[section][j]&65535;if(!used[f]){used[f]=true;unique++;}}
                int[] rects=new int[unique*4];int at=0;
                for(int f=0;f<count;f++)if(used[f])for(int k=0;k<4;k++)rects[at++]=p.regions[f*6+k]*c.s;
                if(nativegunny.Host.call(35,new int[]{p.atlas.handle},null,rects,null)<0)
                    throw new IOException("Native weapon preparation failed");
                return p;''')
        if path.name=='VipSystem.java':
            text=text.replace('Image powWingImage;int powWingId=-1;', 'final Image[] nativePowWings=new Image[6];Image powWingImage;int powWingId=-1;')
            text=text.replace('    void release() {', '    void release() {\n        for(int i=0;i<nativePowWings.length;i++)nativePowWings[i]=null;',1)
            text=text.replace('powWingImage=c.combatRoomArt("wing796-static-"+wing+"-112");', 'if(nativePowWings[wing]==null)nativePowWings[wing]=c.combatRoomArt("wing796-static-"+wing+"-112");powWingImage=nativePowWings[wing];')
        if path.name=='StudioArmOverlay.java':
            text=text.replace('static final int SLOTS=4;','static final int SLOTS=40;')
            text=text.replace('int[] pixels;','int[] pixels;Image prepared;')
            text=replace_body(text,'void paint(Entry e,int x,int y)','''if(e.prepared!=null)c.g.drawImage(e.prepared,c.ox+(x-16)*c.s+e.left,c.oy+(y-38)*c.s+e.top,Graphics.TOP|Graphics.LEFT);else if(e.w>0&&e.h>0)c.g.drawRGB(e.pixels,0,e.w,c.ox+(x-16)*c.s+e.left,c.oy+(y-38)*c.s+e.top,e.w,e.h,true);''')
            text=text.replace('int slot=next[index];', 'if(e.w>0&&e.h>0){e.prepared=Image.createRGBImage(e.pixels,e.w,e.h,true);e.pixels=null;}int slot=next[index];')
        # Avoid a legacy translator temporary-reuse bug in three UI distance
        # expressions. The split arithmetic is equivalent Java integer math.
        if path.name in ('BagScreen.java','ShopScreen.java'):
            text=re.sub(r'int cost = Math.abs\(b\[1\] \* 2 \+ b\[3\] - (anchor|a)\[1\] \* 2 - \1\[3\]\) \* ([47])\s*\+ Math.abs\(b\[0\] - \1\[0\]\);',
                lambda m:'int dy=b[1]*2;dy+=b[3];dy-='+m[1]+'[1]*2;dy-='+m[1]+'[3];int dx=b[0]-'+m[1]+'[0];int cost=Math.abs(dy)*'+m[2]+';cost+=Math.abs(dx);',text)
        if path.name=='BagScreen.java':
            text=text.replace('return best >= 0 ? best\n                : Battle.clamp((anchor[1] + anchor[3] / 2 - 64) / 26, 0, 4) * 5 + (anchor[0] < 154 ? 0 : 4);',
                'if(best>=0)return best;int row=anchor[3]/2;row+=anchor[1];row-=64;row/=26;row=Battle.clamp(row,0,4)*5;return row+(anchor[0]<154?0:4);')
        (out/path.name).write_text(text,encoding='utf-8')
    for path in (HERE/'java').rglob('*.java'):
        dest=out/path.relative_to(HERE/'java');dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(path.read_bytes())
    width,height,scale=(320,240,1) if device=='e72' else (640,480,2)
    (out/'nativegunny/Platform.java').write_text('package nativegunny; public final class Platform {public static final int WIDTH='+str(width)+',HEIGHT='+str(height)+',SCALE='+str(scale)+';}\n',encoding='ascii')
    for path in out.rglob('*.java'):
        if '.getResourceAsStream(' in path.read_text(encoding='utf-8'):
            raise ValueError('Unadapted resource entry point: '+str(path))
    (work/'source-hashes.json').write_text(json.dumps(hashes,indent=2),encoding='ascii')
    return out

def assets(seed,out,device='e6'):
    out.mkdir(parents=True,exist_ok=True);manifest={}
    with zipfile.ZipFile(seed) as outer:
        nested=[name for name in outer.namelist() if name.endswith('.jar')]
        packed=io.BytesIO(outer.read(nested[0])) if nested else None
    with zipfile.ZipFile(packed if packed is not None else seed) as jar:
        if jar.read('screen.dat')!=(b'\x01' if device=='e72' else b'\x02'):raise ValueError('Native build requires original '+device+' assets')
        for info in jar.infolist():
            if info.is_dir() or info.filename.endswith('.class') or info.filename.startswith('META-INF/'):continue
            name=Path(info.filename)
            if name.is_absolute() or '..' in name.parts:raise ValueError('Unsafe resource path')
            data=jar.read(info);dest=out/name;dest.parent.mkdir(parents=True,exist_ok=True)
            if not dest.exists() or hashlib.sha256(dest.read_bytes()).digest()!=hashlib.sha256(data).digest():dest.write_bytes(data)
            manifest[info.filename]={'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
    (out/'native-assets.json').write_text(json.dumps(manifest,indent=2),encoding='ascii')

def main():
    p=argparse.ArgumentParser();p.add_argument('--work-dir',type=Path,required=True);p.add_argument('--jcgo',type=Path,required=True)
    p.add_argument('--seed',type=Path);p.add_argument('--asset-dir',type=Path);p.add_argument('--stage-only',action='store_true');p.add_argument('--javac-check',action='store_true')
    p.add_argument('--tinygc',type=Path);p.add_argument('--qmake',type=Path);p.add_argument('--make',type=Path);p.add_argument('--symbian',action='store_true');p.add_argument('--debug-symbols',action='store_true');p.add_argument('--device',choices=['e6','e72'],default='e6');a=p.parse_args()
    work=a.work_dir.resolve();work.mkdir(parents=True,exist_ok=True);out=stage(work,a.device)
    if a.seed:assets(a.seed,a.asset_dir if a.asset_dir else work/'assets',a.device)
    asset_dir=a.asset_dir if a.asset_dir else work/'assets'
    if (asset_dir/'native-assets.json').is_file():print('Indexed PAK:',build_pak(asset_dir,asset_dir.parent/'game.pak'),flush=True)
    if a.javac_check:
        classes=work/'classes';classes.mkdir(exist_ok=True);args=work/'javac.args'
        args.write_text('\n'.join('"'+str(x).replace('\\','/')+'"' for x in out.rglob('*.java')),encoding='utf-8')
        subprocess.run(['javac','--release','8','-encoding','UTF-8','-d',str(classes),'@'+str(args)],check=True)
    if a.stage_only:return
    generated=work/'generated';generated.mkdir(exist_ok=True)
    # This directory contains only generated compiler output. Stale headers
    # would otherwise register roots for classes removed from the program.
    for old in generated.iterdir():
        if old.is_file() and old.suffix in ('.c','.h'):old.unlink()
    subprocess.run(['java','-Xss16m','-Xmx1536m','-jar',str(a.jcgo/'jcgo.jar'),'-d',str(generated),'-sourcepath',str(out),
        '-sourcepath',str(a.jcgo/'goclsp/clsp_asc'),'NativeGame','@'+str(a.jcgo/'stdpaths.in')],check=True,cwd=a.jcgo)
    # TinyGC intentionally has no automatic executable-data root discovery.
    # Register each emitted GC global, independently of linker section order.
    roots=set()
    for header in generated.glob('*.h'):
        for decl in re.findall(r'JCGO_SEP_GCEXTERN\s+([^;]+);',header.read_text(encoding='ascii')):
            name=re.search(r'([A-Za-z_]\w*)\s*$',decl)
            if not name:raise ValueError('Unrecognized native GC root: '+decl)
            roots.add(name[1])
    if len(roots)<100:raise ValueError('Incomplete native GC root table')
    (generated/'gunny_roots.h').write_text('\n'.join('GC_add_roots((void*)&'+n+', (char*)&'+n+'+sizeof('+n+'));' for n in sorted(roots))+'\n',encoding='ascii')
    main=generated/'Main.c';text=main.read_text(encoding='ascii')
    text=text.replace(' JCGO_MAIN_LAUNCH(argc, targv);',' gunny_startup_trace("native_gc_start");\n GC_INIT();\n gunny_startup_trace("native_gc_ready");\n gunny_register_roots();\n gunny_startup_trace("native_rules_start");\n JCGO_MAIN_LAUNCH(argc, targv);')
    main.write_text(text,encoding='ascii')
    print('Registered',len(roots),'native static GC roots',flush=True)
    if a.qmake:
        if not a.tinygc or not a.make:p.error('--qmake needs --tinygc and --make')
        for src in (HERE/'native').iterdir():shutil.copy2(src,work/src.name)
        from native_icon import build as build_icon
        build_icon(asset_dir/'icon.png',work/'app-icon.svg')
        width,height,heap=(320,240,12582912) if a.device=='e72' else (640,480,16777216)
        (work/'gunny_profile.h').write_text('#define GUNNY_WIDTH '+str(width)+'\n#define GUNNY_HEIGHT '+str(height)+'\n#define GUNNY_HEAP '+str(heap)+'\n#define GUNNY_DEVICE "'+a.device+'"\n'+('#define GUNNY_SOFTWARE 1\n' if a.device=='e72' else ''),encoding='ascii')
        if a.device=='e72':
            from software_host import generate
            generate(work)
        # Qt4's scanner does not track nested generated .c includes. Always
        # recompile the combined AOT translation unit after regeneration.
        (work/'aot_bridge.c').touch()
        def q(path):return '"'+str(path.resolve()).replace('\\','/')+'"'
        project='''TEMPLATE = app
TARGET = GunnyOffline
VERSION = 7.9.23
QT += core gui opengl phonon
CONFIG += release console
CONFIG -= debug debug_and_release
SOURCES += aot_bridge.c offline_host.cpp native_sound.cpp asset_store.cpp native_network.cpp native_gc.cpp armv5_divide.c pow_zoom.cpp
HEADERS += offline_host.h host_api.h native_sound.h asset_store.h native_network.h surface.h gunny_profile.h pow_zoom.h
DEFINES += JCGO_NOCREATJVM JCGO_NOSEGV JCGO_SFTNULLP JCGO_THREADS GC_THREADS GC_NO_THREAD_REDIRECTS THREADSTACKSZ=262144 GC_STACKBOTTOMVAR=gunny_gc_stack_bottom GC_MAXIMUM_HEAP_SIZE=16777216
QMAKE_CFLAGS += -fwrapv -fno-strict-aliasing -fno-optimize-sibling-calls -Wno-unused-function -Wno-unused-variable
symbian {
    ICON = app-icon.svg
    # Qt 4.7's SBS branch skips assigning this before counting its icons.
    ICON_backslashed = $$ICON
    DEFINES += JCGO_UNIX JCGO_UNIFSYS GC_FASTCALL= GC_CLIBDECL= _IEEEFP_H _FPU_CONTROL_H
    TARGET.UID3 = 0xE1247924
    TARGET.CAPABILITY = ReadUserData WriteUserData NetworkServices
    LIBS += -lmediaclientaudio -llibpthread
    TARGET.EPOCHEAPSIZE = 0x200000 0x4000000
    TARGET.EPOCSTACKSIZE = 0x80000
}
win32 {
    DEFINES += JCGO_WIN32 GC_WIN32_THREADS
    LIBS += -lwinmm -lws2_32
}
'''
        collector=a.tinygc/'tinygc.c'
        if a.symbian:
            from symbian_gc import generate as generate_gc, generate_runtime
            collector=work/'tinygc_symbian.c';generate_gc(a.tinygc/'tinygc.c',collector)
            generate_runtime(a.jcgo/'include',work)
        project+='SOURCES += '+q(collector)+'\n'
        if a.device=='e72':
            project=project.replace('QT += core gui opengl phonon','QT += core gui phonon').replace('TARGET = GunnyOffline','TARGET = GunnyE72').replace('0xE1247924','0xE1247925').replace('0x4000000','0x3000000').replace('GC_MAXIMUM_HEAP_SIZE=16777216','GC_MAXIMUM_HEAP_SIZE=12582912')
            # usrt2_2 calls absolute constructor pointers. The newer SBS
            # default --target1-rel produces invalid PC values on S60 FP2.
            project+='symbian:MMP_RULES += "LINKEROPTION GCCE --target1-abs"\n'
        version=re.search(r'VERSION\s*=\s*"([\d.]+)"',(CLIENT/'src/GameRelease.java').read_text(encoding='utf-8-sig'))[1]
        project=project.replace('VERSION = 7.9.23','VERSION = '+version)
        project+='INCLUDEPATH += '+q(generated)+' '+q(a.jcgo/'include')+' '+q(a.jcgo/'native')+' '+q(a.tinygc)+'\n'
        if a.debug_symbols:project+='QMAKE_CFLAGS += -g\nQMAKE_CXXFLAGS += -g\nQMAKE_LFLAGS_RELEASE -= -Wl,-s\n'
        pro=work/'GunnyOffline.pro'
        if pro.exists() and pro.read_text(encoding='ascii')!=project:
            for obj in work.glob('*.o'):obj.unlink()
        pro.write_text(project,encoding='ascii')
        subprocess.run([str(a.qmake),'GunnyOffline.pro']+(['-spec','symbian-sbsv2'] if a.symbian else []),cwd=work,check=True)
        if a.symbian and a.device=='e72':
            # The original S60 SDK lacks the SBS2 mifconv makefile template.
            # Use its own older converter directly (not Anna's SVG encoding),
            # keeping qmake's generated registration and MIF deployment intact.
            sdk=a.qmake.resolve().parents[1]
            icon=sdk/'epoc32/data/z/resource/apps/GunnyE72.mif'
            icon.parent.mkdir(parents=True,exist_ok=True)
            subprocess.run([str(sdk/'epoc32/tools/mifconv.exe'),str(icon),'/c32','app-icon.svg'],cwd=work,check=True)
            inf=work/'bld.inf';contents=inf.read_text()
            contents,n=re.subn(r'START EXTENSION s60/mifconv\s.*?\bEND\b','',contents,flags=re.S)
            if n!=1:raise ValueError('Unexpected S60 icon build extension')
            inf.write_text(contents)
            # Qt 4.6 qmake emits the original SBS configuration alias, while
            # our pinned SBS 2.15 names the GCCE 4.4.1 configuration explicitly.
            configs=work/'sbs-config';configs.mkdir(exist_ok=True)
            (configs/'e72.xml').write_text('''<build xmlns="http://symbian.com/xml/build"><var name="e72_runtime">
<set name="USER_STATIC_RUNTIME_LIB" value="usrt2_2.lib"/>
<set name="USER_STATIC_RUNTIME_LIB_NESTED_EXCEPTIONS" value="usrt_nx_2_2.lib"/>
</var></build>''',encoding='ascii')
            makefile=work/'Makefile'
            makefile.write_text(makefile.read_text().replace('-c gcce_urel','--configpath="'+configs.as_posix()+'" -c arm.v5.urel.gcce4_4_1.e72_runtime'))
        subprocess.run([str(a.make),'release-gcce' if a.symbian else '-j2'],cwd=work,check=True)

if __name__=='__main__':main()
