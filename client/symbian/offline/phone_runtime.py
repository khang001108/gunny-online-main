"""Extract original signed Qt/Open C SIS packages with their controllers intact."""
from pathlib import Path
import hashlib,re,subprocess,json,shutil

def prepare(workspace,names=None):
    sdk=workspace/'sdk/Symbian/SDKs/Symbian3Qt474/epoc32/tools'
    original=workspace/'sdk112/Symbian/sis/Symbian^1/Qt/4.6.3/qt_installer.sis'
    out=workspace/'work/phone-qt463';out.mkdir(parents=True,exist_ok=True)
    subprocess.run([str(sdk/'dumpsis.exe'),'-x','-d',str(out),str(original)],check=True,stdout=subprocess.DEVNULL)
    # The SDK wrapper copies these installers and runs an EXE afterwards. Embed
    # the real packages instead, so the phone's installer sees Qt's UID before
    # checking Gunny's dependency. Never copy Qt DLLs into our own package.
    entries=[]
    for index,uid,name in [(0,0x20013851,'pips'),(1,0x200110cb,'openc-ssl'),(2,0x2000f866,'stdcpp'),(3,0x2001e61c,'qt')]:
        if names is not None and name not in names:continue
        src=out/('file'+str(index));dest=out/(name+'.sis');shutil.copyfile(src,dest)
        inspect=out/(name+'-inspect');inspect.mkdir(exist_ok=True)
        subprocess.run([str(sdk/'dumpsis.exe'),'-x','-d',str(inspect),str(dest)],check=True,stdout=subprocess.DEVNULL)
        text=next(inspect.glob('*.pkg')).read_text(encoding='utf-16')
        got=int(re.search(r'^#.*?\(0x([\da-f]+)\)',text,re.I|re.M)[1],16)
        if got!=uid:raise ValueError('Unexpected original runtime package UID: '+name)
        entries.append({'uid':uid,'name':name,'path':dest,'sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
    return entries

def pkg_lines(entries):
    lines=['; Original signed Qt/Open C components for physical E72.']
    for item in entries:
        uid='0x%08X'%item['uid']
        lines+=['IF NOT(package('+uid+'))','@"'+str(item['path'].resolve()).replace('/','\\')+'",('+uid+')','ENDIF']
    return '\n'.join(lines)+'\n'
