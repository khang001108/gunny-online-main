"""Restore pinned AOT compiler/runtime sources outside the repository."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import shutil
import subprocess
import tarfile
import urllib.request
import zipfile

HERE=Path(__file__).resolve().parent

def safe_path(root,name):
    path=PurePosixPath(name)
    if path.is_absolute() or '..' in path.parts or ':' in name or '\\' in name:raise ValueError('Unsafe archive member')
    result=root.joinpath(*path.parts)
    result.resolve().relative_to(root.resolve())
    return result

def get_archive(downloads,entry,offline):
    path=downloads/entry['file']
    if not path.exists():
        if offline:raise SystemExit('Missing cached source archive: '+str(path))
        print('Downloading pinned source:',entry['file'],flush=True)
        temporary=path.with_suffix(path.suffix+'.part')
        with urllib.request.urlopen(entry['url'],timeout=60) as response,temporary.open('wb') as out:shutil.copyfileobj(response,out)
        temporary.replace(path)
    if 'sha256' in entry and hashlib.sha256(path.read_bytes()).hexdigest()!=entry['sha256']:raise ValueError('Source archive checksum mismatch: '+entry['file'])
    return path

def unzip_verified(archive,dest,entry):
    with zipfile.ZipFile(archive) as z:
        if z.comment.decode('ascii')!=entry['commit']:raise ValueError('Source commit mismatch')
        files=sorted((i for i in z.infolist() if not i.is_dir()),key=lambda i:i.filename.split('/',1)[1]);digest=hashlib.sha256()
        for info in files:
            rel=info.filename.split('/',1)[1];data=z.read(info);digest.update(rel.encode()+b'\0'+hashlib.sha256(data).digest())
        if digest.hexdigest()!=entry['tree_sha256']:raise ValueError('Pinned source tree mismatch')
        for info in files:
            path=safe_path(dest,info.filename.split('/',1)[1]);path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(z.read(info))

def main():
    p=argparse.ArgumentParser();p.add_argument('--workspace',type=Path,required=True);p.add_argument('--offline',action='store_true');a=p.parse_args()
    workspace=a.workspace.resolve();downloads=workspace/'downloads';downloads.mkdir(parents=True,exist_ok=True);tools=workspace/'tools/aot';tools.mkdir(parents=True,exist_ok=True)
    lock=json.loads((HERE/'toolchain.lock.json').read_text())
    for key in ('jcgo','tinygc'):unzip_verified(get_archive(downloads,lock[key],a.offline),tools/lock[key]['directory'],lock[key])
    jcgo=tools/lock['jcgo']['directory'];classpath=get_archive(downloads,lock['classpath'],a.offline)
    with tarfile.open(classpath,'r:gz') as tar:
        for item in tar:
            if item.isfile():
                path=safe_path(jcgo,item.name);path.parent.mkdir(parents=True,exist_ok=True)
                with tar.extractfile(item) as source,path.open('wb') as out:shutil.copyfileobj(source,out)
    classes=jcgo/'.build_tmp/jtr/bin';classes.mkdir(parents=True,exist_ok=True);args=jcgo/'.build_tmp/jtr/sources.txt'
    args.write_text('\n'.join('"'+str(x).replace('\\','/')+'"' for x in sorted((jcgo/'jtrsrc').rglob('*.java'))),encoding='utf-8')
    subprocess.run(['javac','--release','8','-encoding','UTF-8','-d',str(classes),'@'+str(args)],check=True)
    with zipfile.ZipFile(jcgo/'jcgo.jar','w',zipfile.ZIP_DEFLATED) as jar:
        jar.writestr('META-INF/MANIFEST.MF','Manifest-Version: 1.0\nMain-Class: com.ivmaisoft.jcgo.Main\n\n')
        for file in sorted(classes.rglob('*.class')):jar.write(file,file.relative_to(classes).as_posix())
    (jcgo/'rflg_out').mkdir(exist_ok=True)
    print('Pinned AOT sources and host compiler ready:',tools)

if __name__=='__main__':main()
