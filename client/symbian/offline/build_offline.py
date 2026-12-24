"""Build the original offline game as native C/C++ (no JAR/VM on device).

Staging changes only platform entry points. Normal Java sources/releases stay intact.
"""
import argparse
import hashlib
import io
import inspect
import json
import os
import tempfile
from pathlib import Path
import re
import shutil
import subprocess
import zipfile
from indexed_pak import ensure as ensure_pak
from build_cache import digest, write_bytes, write_text, tree_hashes, read_json, write_json, cache_matches, outputs_match, output_hashes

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
    out=work/'java';out.mkdir(parents=True,exist_ok=True);hashes={};expected=set()
    for path in (CLIENT/'src').glob('*.java'):
        text=path.read_text(encoding='utf-8-sig');hashes[path.name]=hashlib.sha256(path.read_bytes()).hexdigest()
        text=re.sub(r'(?:\b\w+\.)?getClass\(\)\.getResourceAsStream\(', 'nativegunny.Host.resource(',text)
        text=re.sub(r'\b\w+\.class\.getResourceAsStream\(', 'nativegunny.Host.resource(',text)
        text=re.sub(r'new (?:java\.io\.)?DataInputStream\(', 'new nativegunny.Host.Data(',text)
        if path.name=='PetBattleArt.java':
            # Native Image objects are handles; prepared pixels live on disk.
            # Leave the ordinary Java JAR's smaller RAM preload budget intact.
            text=text.replace('int budget=c.s==1?1600000:6400000;',
                              'int budget=c.s==1?4*1024*1024:12*1024*1024;')
        if path.name=='PetFullAnimation.java':
            text=text.replace('loaded[a][p]=page(c,value,a,p);',
                              'loaded[a][p]=page(c,value,a,p);NativeBattleAssets.petPage(loaded[a][p],frames,p,c.s);')
            text=text.replace('loaded[id]=page(c,value,a,id);',
                              'loaded[id]=page(c,value,a,id);NativeBattleAssets.petPage(loaded[id],PetPackedData.pageFrames(value,id),id,c.s);')
        if path.name=='PetFullFx.java':
            text=text.replace('Image image=c.combatRoomArt(key);',
                              'Image image=c.combatRoomArt(key);NativeBattleAssets.grid(image,64,64,c.s);')
        if path.name=='PetFullProjectileArt.java':
            text=text.replace('Image im=c.combatRoomArt(key);',
                              'Image im=c.combatRoomArt(key);NativeBattleAssets.grid(im,impact?64:24,impact?64:24,c.s);')
        if path.name=='SettingsPanel.java':
            text=replace_body(text,'boolean supportsDataLocation()', 'return nativegunny.Host.command(100,0,0,0,0,0,0,0,0,null)==1;')
            text=replace_body(text,'void selectDataLocation()', 'nativegunny.Host.command(100,1,0,0,0,0,0,0,0,null);')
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
        if path.name=='GamePresentation.java':
            # Reduce decorative particle density only when the native renderer
            # cannot keep up. Preserve configured quality and actual attacks.
            text=text.replace('boolean trailVisible(int index){return effects&&',
                'boolean trailVisible(int index){return effects&&index%NativeGame.trailStride==0&&')
        if path.name=='KeyBindings.java':
            # Native-only diagnostic, no changes to Java ME source or bindings.
            text=text.replace('void open(){opened=true;', 'void open(){NativeGame.keyboardTest=false;opened=true;')
            text=text.replace('void leave(){opened=false;', 'void leave(){NativeGame.keyboardTest=false;opened=false;')
            text=text.replace('if(!opened)return false;\n  if(capture>=0)', 'if(!opened)return false;\n  if(NativeGame.keyboardTest){if(raw==-7||raw==27)NativeGame.keyboardTest=false;return true;}\n  if(capture<0&&(raw==107||raw==75)){NativeGame.toggleKeyboardTest();return true;}\n  if(capture>=0)',1)
            text=text.replace('void pointer(int x,int y){', 'void pointer(int x,int y){\n  if(capture<0&&x>=24&&x<248&&y>=top()+27&&y<rowY()){NativeGame.toggleKeyboardTest();return;}\n  if(NativeGame.keyboardTest){NativeGame.keyboardTest=false;return;}')
            text=text.replace('c.pcText("Chọn chức năng để đổi phím",26,top()+31);', 'c.pcText(c.pcShort(NativeGame.keyboardStatus(),216),26,top()+31);')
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
            text=text.replace('if(key==32){if(tabFocused()){switchTab(', 'if(key==32){if(tabFocused()||lastPage()==0){switchTab(',1)
            text=text.replace('return best >= 0 ? best\n                : Battle.clamp((anchor[1] + anchor[3] / 2 - 64) / 26, 0, 4) * 5 + (anchor[0] < 154 ? 0 : 4);',
                'if(best>=0)return best;int row=anchor[3]/2;row+=anchor[1];row-=64;row/=26;row=Battle.clamp(row,0,4)*5;return row+(anchor[0]<154?0:4);')
        expected.add(path.name);write_text(out/path.name,text)
    for path in (HERE/'java').rglob('*.java'):
        relative=path.relative_to(HERE/'java');expected.add(relative.as_posix());write_bytes(out/relative,path.read_bytes())
    width,height,scale=(320,240,1) if device=='e72' else (640,480,2)
    expected.add('nativegunny/Platform.java');write_text(out/'nativegunny/Platform.java','package nativegunny; public final class Platform {public static final int WIDTH='+str(width)+',HEIGHT='+str(height)+',SCALE='+str(scale)+';}\n',encoding='ascii')
    for path in out.rglob('*.java'):
        if path.relative_to(out).as_posix() not in expected:
            path.unlink();continue
        if '.getResourceAsStream(' in path.read_text(encoding='utf-8'):
            raise ValueError('Unadapted resource entry point: '+str(path))
    write_json(work/'source-hashes.json',hashes)
    return out

def assets(seed,out,device='e6',force=False):
    out.mkdir(parents=True,exist_ok=True);manifest={}
    stamp=out.parent/'asset-seed-cache.json'
    seed_id={'sha256':digest(seed),'device':device,'extractor':hashlib.sha256(inspect.getsource(assets).encode()).hexdigest()}
    previous=read_json(stamp);old=read_json(out/'native-assets.json')
    if not force and isinstance(previous,dict) and previous.get('seed')==seed_id and isinstance(old,dict) and old and previous.get('manifest')==old:
        if all((out/name).is_file() and (out/name).stat().st_size==info['bytes'] and digest(out/name)==info['sha256'] for name,info in old.items()):
            print('[CACHE] Original assets unchanged',flush=True);return
    stamp.unlink(missing_ok=True)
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
    write_json(out/'native-assets.json',manifest)
    write_json(stamp,{'seed':seed_id,'manifest':manifest})

def finalize_generated(generated):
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

def compiler_signature(project):
    # Adding a C++ service or changing link libraries must not discard the
    # large, unchanged AOT object. Flags/includes still invalidate all objects.
    return '\n'.join(line.strip() for line in project.splitlines() if line.strip().startswith(
        ('CONFIG ', 'DEFINES ', 'QMAKE_CFLAGS ', 'QMAKE_CXXFLAGS ', 'INCLUDEPATH ', 'TARGET =')))

def configure_project(work,qmake,symbian,device,force=False):
    sdk=qmake.resolve().parents[1]
    inputs={'schema':1,'root':str(work.resolve()),'project':digest(work/'GunnyOffline.pro'),
        'qmake':digest(qmake),'symbian':symbian,'device':device,
        'generator':hashlib.sha256(inspect.getsource(configure_project).encode()).hexdigest(),
        'specs':tree_hashes(sdk/'mkspecs'),
        'meta_headers':sorted(p.name for p in work.glob('*.h') if b'Q_OBJECT' in p.read_bytes() or b'Q_GADGET' in p.read_bytes()),
        'icon':digest(work/'app-icon.svg'),
        'environment':{key:os.environ.get(key,'') for key in ('EPOCROOT','QTDIR','QMAKESPEC','QMAKEFEATURES','SBS_HOME','SBS_GCCE441BIN')}}
    def outputs():
        files=[work/'Makefile']
        if symbian:
            files += [work/'bld.inf']+sorted(work.glob('*.mmp'))+sorted(work.glob('*.rss'))+sorted(work.glob('*_template.pkg'))
            if device=='e72':files += [work/'sbs-config/e72.xml',sdk/'epoc32/data/z/resource/apps/GunnyE72.mif']
        return files
    stamp=work/'qmake-cache.json'
    if not force and outputs_match(stamp,inputs,outputs()):
        print('[CACHE] qmake/MMP/resource configuration unchanged',flush=True);return
    stamp.unlink(missing_ok=True)
    subprocess.run([str(qmake),'GunnyOffline.pro']+(['-spec','symbian-sbsv2'] if symbian else []),cwd=work,check=True)
    if symbian and device=='e72':
        # The original S60 SDK lacks the SBS2 mifconv makefile template.
        # Use its own older converter directly (not Anna's SVG encoding),
        # keeping qmake's generated registration and MIF deployment intact.
        sdk=qmake.resolve().parents[1]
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
        write_text(configs/'e72.xml','''<build xmlns="http://symbian.com/xml/build"><var name="e72_runtime">
<set name="USER_STATIC_RUNTIME_LIB" value="usrt2_2.lib"/>
<set name="USER_STATIC_RUNTIME_LIB_NESTED_EXCEPTIONS" value="usrt_nx_2_2.lib"/>
</var></build>''',encoding='ascii')
        makefile=work/'Makefile'
        makefile.write_text(makefile.read_text().replace('-c gcce_urel','--configpath="'+configs.as_posix()+'" -c arm.v5.urel.gcce4_4_1.e72_runtime'))
    write_json(stamp,{'inputs':inputs,'outputs':output_hashes(outputs())})

def main():
    p=argparse.ArgumentParser();p.add_argument('--work-dir',type=Path,required=True);p.add_argument('--jcgo',type=Path,required=True)
    p.add_argument('--seed',type=Path);p.add_argument('--asset-dir',type=Path);p.add_argument('--stage-only',action='store_true');p.add_argument('--javac-check',action='store_true')
    p.add_argument('--tinygc',type=Path);p.add_argument('--qmake',type=Path);p.add_argument('--make',type=Path);p.add_argument('--symbian',action='store_true');p.add_argument('--debug-symbols',action='store_true');p.add_argument('--device',choices=['e6','e72'],default='e6');p.add_argument('--no-cache',action='store_true');p.add_argument('--verbose',action='store_true');p.add_argument('--legacy-qt',action='store_true');a=p.parse_args()
    work=a.work_dir.resolve();work.mkdir(parents=True,exist_ok=True);out=stage(work,a.device)
    if a.seed:assets(a.seed,a.asset_dir if a.asset_dir else work/'assets',a.device,a.no_cache)
    asset_dir=a.asset_dir if a.asset_dir else work/'assets'
    if (asset_dir/'native-assets.json').is_file():print('Indexed PAK:',ensure_pak(asset_dir,asset_dir.parent/'game.pak',force=a.no_cache),flush=True)
    if a.javac_check:
        classes=work/'classes';classes.mkdir(exist_ok=True);args=work/'javac.args'
        args.write_text('\n'.join('"'+str(x).replace('\\','/')+'"' for x in out.rglob('*.java')),encoding='utf-8')
        subprocess.run(['javac','--release','8','-encoding','UTF-8','-d',str(classes),'@'+str(args)],check=True)
    if a.stage_only:return
    generated=work/'generated';generated.mkdir(exist_ok=True)
    # The translator consumes the staged Java (including platform shims), not
    # just the shared game sources. Include its actual tools and runtime files.
    stamp=work/'aot-cache.json'
    aot_inputs={'schema':1,'device':a.device,'symbian':a.symbian,'postprocessor':hashlib.sha256(inspect.getsource(finalize_generated).encode()).hexdigest(),
        'java':tree_hashes(out,'*.java'),'jcgo':str(a.jcgo.resolve()),
        'translator':digest(a.jcgo/'jcgo.jar'),'stdpaths':digest(a.jcgo/'stdpaths.in'),
        'classpath':tree_hashes(a.jcgo/'goclsp/clsp_asc'),
        'include':tree_hashes(a.jcgo/'include'),'native':tree_hashes(a.jcgo/'native'),
        'jdk':subprocess.check_output(['java','-version'],stderr=subprocess.STDOUT,text=True)}
    regenerated=a.no_cache or not cache_matches(stamp,aot_inputs,generated)
    if regenerated:
        stamp.unlink(missing_ok=True)
        # This directory contains only generated compiler output. Stale headers
        # would otherwise register roots for classes removed from the program.
        for old in generated.iterdir():
            if old.is_file() and old.suffix in ('.c','.h'):old.unlink()
        subprocess.run(['java','-Xss16m','-Xmx1536m','-jar',str(a.jcgo/'jcgo.jar'),'-d',str(generated),'-sourcepath',str(out),
            '-sourcepath',str(a.jcgo/'goclsp/clsp_asc'),'NativeGame','@'+str(a.jcgo/'stdpaths.in')],check=True,cwd=a.jcgo)
        finalize_generated(generated)
        write_json(stamp,{'inputs':aot_inputs,'outputs':tree_hashes(generated)})
    else:
        print('[CACHE] AOT generated C/H unchanged',flush=True)
    if a.qmake:
        if not a.tinygc or not a.make:p.error('--qmake needs --tinygc and --make')
        if a.symbian and a.legacy_qt:(work/'pure-native.enabled').unlink(missing_ok=True)
        if a.symbian and not a.legacy_qt:
            from build_pure import build
            build(a,work,generated,asset_dir)
            return
        headers_changed=False
        aot_headers_changed=False
        for src in (HERE/'native').iterdir():
            if src.is_file() and not (a.device=='e72' and src.name=='offline_host.cpp'):
                changed=write_bytes(work/src.name,src.read_bytes())
                if changed and src.suffix=='.h':
                    headers_changed=True
                    if src.name=='host_api.h':aot_headers_changed=True
        if a.device=='e72':
            from software_host import generate
            # Transform a fresh copy without overwriting the existing CPU file
            # before comparing it; otherwise every run changes its timestamp.
            with tempfile.TemporaryDirectory(dir=work) as tmp:
                temp=Path(tmp);shutil.copyfile(HERE/'native/offline_host.cpp',temp/'offline_host.cpp')
                generate(temp);write_bytes(work/'offline_host.cpp',(temp/'offline_host.cpp').read_bytes())
        from native_icon import build as build_icon
        build_icon(asset_dir/'icon.png',work/'app-icon.svg')
        width,height,heap=(320,240,12582912) if a.device=='e72' else (640,480,16777216)
        if write_text(work/'gunny_profile.h','#define GUNNY_WIDTH '+str(width)+'\n#define GUNNY_HEIGHT '+str(height)+'\n#define GUNNY_HEAP '+str(heap)+'\n#define GUNNY_DEVICE "'+a.device+'"\n'+('#define GUNNY_SOFTWARE 1\n' if a.device=='e72' else ''),encoding='ascii'):headers_changed=True;aot_headers_changed=True
        # Qt4's scanner does not track nested generated .c includes. Always
        # recompile the combined AOT translation unit after regeneration.
        if regenerated or a.no_cache or aot_headers_changed:(work/'aot_bridge.c').touch()
        if headers_changed:
            for src in (HERE/'native').iterdir():
                if src.suffix=='.cpp':(work/src.name).touch()
        def q(path):return '"'+str(path.resolve()).replace('\\','/')+'"'
        project='''TEMPLATE = app
TARGET = GunnyOffline
VERSION = 7.9.23
QT += core gui opengl
win32:QT += phonon
CONFIG += release console
CONFIG -= debug debug_and_release
SOURCES += aot_bridge.c offline_host.cpp native_sound.cpp asset_store.cpp native_network.cpp native_gc.cpp armv5_divide.c pow_zoom.cpp symbian_clock.cpp symbian_timer.cpp symbian_audio.cpp symbian_file.cpp symbian_tcp.cpp
HEADERS += offline_host.h host_api.h native_sound.h asset_store.h native_network.h surface.h gunny_profile.h pow_zoom.h platform_clock.h platform_file.h native_keyboard.h counter_math.h symbian_clock.h symbian_timer.h symbian_audio.h symbian_file.h symbian_tcp.h raw_key_bridge.h cpu_blit.h
DEFINES += JCGO_NOCREATJVM JCGO_NOSEGV JCGO_SFTNULLP JCGO_THREADS GC_THREADS GC_NO_THREAD_REDIRECTS THREADSTACKSZ=262144 GC_STACKBOTTOMVAR=gunny_gc_stack_bottom GC_MAXIMUM_HEAP_SIZE=16777216
QMAKE_CFLAGS += -fwrapv -fno-strict-aliasing -fno-optimize-sibling-calls -Wno-unused-function -Wno-unused-variable
symbian {
    ICON = app-icon.svg
    # Qt 4.7's SBS branch skips assigning this before counting its icons.
    ICON_backslashed = $$ICON
    DEFINES += JCGO_UNIX JCGO_UNIFSYS GC_FASTCALL= GC_CLIBDECL= _IEEEFP_H _FPU_CONTROL_H
    TARGET.UID3 = 0xE1247924
    TARGET.CAPABILITY = ReadUserData WriteUserData NetworkServices
    LIBS += -lmediaclientaudio -llibpthread -lhal -lefsrv -lesock -linsock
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
            if generate_runtime(a.jcgo/'include',work):(work/'aot_bridge.c').touch()
        project+='SOURCES += '+q(collector)+'\n'
        if a.device=='e72':
            project=project.replace('QT += core gui opengl','QT += core gui').replace('TARGET = GunnyOffline','TARGET = GunnyE72').replace('0xE1247924','0xE1247925').replace('0x4000000','0x3000000').replace('GC_MAXIMUM_HEAP_SIZE=16777216','GC_MAXIMUM_HEAP_SIZE=12582912')
            # usrt2_2 calls absolute constructor pointers. The newer SBS
            # default --target1-rel produces invalid PC values on S60 FP2.
            project+='symbian:MMP_RULES += "LINKEROPTION GCCE --target1-abs"\n'
            if a.symbian:
                project=project.replace('TARGET.EPOCSTACKSIZE = 0x80000','TARGET.EPOCSTACKSIZE = 0x14000').replace('THREADSTACKSZ=262144','THREADSTACKSZ=65536')
                project+='DEFINES += GUNNY_E72_WORKER_STACK=65536\n'
        version=re.search(r'VERSION\s*=\s*"([\d.]+)"',(CLIENT/'src/GameRelease.java').read_text(encoding='utf-8-sig'))[1]
        project=project.replace('VERSION = 7.9.23','VERSION = '+version)
        project+='INCLUDEPATH += '+q(generated)+' '+q(a.jcgo/'include')+' '+q(a.jcgo/'native')+' '+q(a.tinygc)+'\n'
        if a.debug_symbols:project+='QMAKE_CFLAGS += -g\nQMAKE_CXXFLAGS += -g\nQMAKE_LFLAGS_RELEASE -= -Wl,-s\n'
        pro=work/'GunnyOffline.pro'
        if pro.exists() and compiler_signature(pro.read_text(encoding='ascii'))!=compiler_signature(project):
            for obj in work.glob('*.o'):obj.unlink()
        write_text(pro,project,encoding='ascii')
        configure_project(work,a.qmake,a.symbian,a.device,a.no_cache)
        command=[str(a.make),'release-gcce' if a.symbian else '-j2']
        if a.verbose or os.environ.get('GUNNY_VERBOSE_BUILD')=='1':
            subprocess.run(command,cwd=work,check=True)
        else:
            log=work/'native-build.log';print('[BUILD] '+a.device+' compiler; full log: '+str(log),flush=True)
            with log.open('wb') as stream:
                result=subprocess.run(command,cwd=work,stdout=stream,stderr=subprocess.STDOUT)
            lines=log.read_text(encoding='utf-8',errors='replace').splitlines()
            if result.returncode:
                print('\n'.join(lines[-100:]),flush=True);result.check_returncode()
            else:
                summary=[line for line in lines if re.search(r'errors?\s*[:=]|warnings?\s*[:=]|^\s*(compile|link)\s*:',line,re.I) and 'warning:' not in line.lower()]
                print('\n'.join(summary[-25:]),flush=True)
                print('[OK] Native compiler finished; full warnings remain in '+str(log),flush=True)

if __name__=='__main__':main()
