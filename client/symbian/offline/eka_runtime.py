"""Package unchanged Qt 4.6.3 FP2 files for EKA's incomplete SIS interpreter."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import zipfile


def build(workspace:Path):
    runtime=workspace/'sdk112/Symbian/sis/Symbian^1/Qt/4.6.3/qt_installer.sis'
    tool=workspace/'sdk/Symbian/SDKs/Symbian3Qt474/epoc32/tools/dumpsis.exe'
    folder=workspace/'work/eka-qt463';outer=folder/'outer';core=folder/'core'
    outer.mkdir(parents=True,exist_ok=True);core.mkdir(parents=True,exist_ok=True)
    subprocess.run([str(tool),'-x','-d',str(outer),str(runtime)],check=True,stdout=subprocess.DEVNULL)
    subprocess.run([str(tool),'-x','-d',str(core),str(outer/'file3')],check=True,stdout=subprocess.DEVNULL)
    pkg=(core/'file3.pkg').read_text(encoding='utf-16')
    files={}
    for source,dest in re.findall(r'^"(file\d+)"-"([^"]+)"',pkg,re.M):
        if not dest.lower().startswith('c:\\') or source in ('file37','file39'):continue
        relative=dest[3:].replace('\\','/')
        if ':' in relative or '..' in relative.split('/') or not relative.startswith(('sys/bin/','resource/','private/')):
            raise ValueError('Unexpected Qt runtime destination: '+dest)
        data=(core/source).read_bytes()
        if relative in files and files[relative]!=data:raise ValueError('Conflicting Qt runtime payload')
        files[relative]=data
    if len(files)!=38 or 'sys/bin/QtCore.dll' not in files or 'sys/bin/qts60plugin_3_2.dll' not in files:
        raise ValueError('Unexpected pinned Qt 4.6.3 FP2 package')
    manifest={'version':'4.6.3','platform':'S60 FP2','source_sis_sha256':hashlib.sha256(runtime.read_bytes()).hexdigest(),
              'files':{name:hashlib.sha256(data).hexdigest() for name,data in sorted(files.items())}}
    output=workspace/'output/runtime/eka-qt463-fp2.zip';output.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(output,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as archive:
        archive.writestr('manifest.json',json.dumps(manifest,indent=2))
        for name,data in sorted(files.items()):archive.writestr('files/'+name,data)
    return output
