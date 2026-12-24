"""Reject mixed/stale Java and native releases before reporting build success."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import zipfile
from package_downloads import PROFILES

CLIENT=Path(__file__).resolve().parent
REPO=CLIENT.parent
NATIVE=CLIENT/'symbian/offline'
RECEIPT='META-INF/gunny-build.json'

def digest(path):
    h=hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda:f.read(1048576),b''):h.update(block)
    return h.hexdigest()

def class_hashes(archive):
    return {n:hashlib.sha256(archive.read(n)).hexdigest() for n in archive.namelist() if n.endswith('.class')}

def check_java(archive,sources,screen,classes):
    receipt=json.loads(archive.read(RECEIPT))
    if receipt.get('format')!=1 or receipt.get('sources')!=sources:
        raise ValueError('Java sources changed or source receipt is stale')
    if archive.read('screen.dat')!=bytes([screen]):
        raise ValueError('Wrong handset asset profile')
    actual=class_hashes(archive)
    if not actual or actual!=classes:
        raise ValueError('Mixed or stale Java classes')
    return len(actual)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--target',choices=('all','jar','sisx'),default='all')
    p.add_argument('--device',choices=('both','e6','e72','640x360'),default='both')
    p.add_argument('--workspace',type=Path,default=Path('D:/gunny/e6-native'))
    args=p.parse_args()
    if args.device=='640x360':
        if args.target=='sisx': p.error('640x360 currently supports Java JAR only')
        args.target='jar'
    sources={f.name:digest(f) for f in sorted((CLIENT/'src').glob('*.java'))}
    result={}
    releases=CLIENT/'build/releases'/('640x360' if args.device=='640x360' else '')
    downloads=CLIENT/'build/640x360-java' if args.device=='640x360' else REPO/'public/downloads'
    profiles={'640x360':PROFILES['640x360']} if args.device=='640x360' else PROFILES
    (releases/'release-parity.json').unlink(missing_ok=True)
    if args.target!='sisx':
        with zipfile.ZipFile(CLIENT/'build/preverified.jar') as code:classes=class_hashes(code)
        for profile,stem in profiles.items():
            jar=downloads/(stem+'.jar')
            with zipfile.ZipFile(jar) as z:
                count=check_java(z,sources,{'e6':2,'e72':1,'640x360':3}[profile],classes)
            with zipfile.ZipFile(downloads/(profile+'.zip')) as z:
                with zipfile.ZipFile(io.BytesIO(z.read(stem+'.jar'))) as packed:
                    check_java(packed,sources,{'e6':2,'e72':1,'640x360':3}[profile],classes)
            for name in (stem+'.jar',stem+'.jad',profile+'.zip'):
                if digest(downloads/name)!=digest(releases/name):
                    raise ValueError('Collected Java release is stale: '+name)
            result[profile+'-jar']={'classes':count,'sources_match':True,'collected_match':True}
            print('PASS '+profile+' JAR: '+str(count)+' current shared classes, correct assets and collected files')
    if args.target!='jar':
        native_sources={f.relative_to(NATIVE).as_posix():digest(f) for f in sorted(NATIVE.rglob('*'))
                        if f.is_file() and f.suffix in ('.cpp','.c','.h','.java','.py','.ps1','.json') and '__pycache__' not in f.parts}
        for device in (('e6','e72') if args.device=='both' else (args.device,)):
            output=args.workspace/'output'
            name='manifest-native-e72.json' if device=='e72' else 'manifest-native.json'
            m=json.loads((output/name).read_text(encoding='utf-8'))
            if m['sources']!=sources or m['native_sources']!=native_sources:
                raise ValueError(device+' SISX source receipt is stale; rebuild this native target')
            sis='GunnyE72.sisx' if device=='e72' else 'GunnyE6Offline.sisx'
            bundle='e72-native.zip' if device=='e72' else 'e6-native-offline.zip'
            if digest(releases/sis)!=m['sisx_sha256']:
                raise ValueError(device+' SISX does not match its manifest')
            if digest(releases/bundle)!=digest(output/bundle):
                raise ValueError(device+' collected native ZIP is stale')
            with zipfile.ZipFile(releases/bundle) as z:
                if hashlib.sha256(z.read(sis)).hexdigest()!=m['sisx_sha256']:
                    raise ValueError(device+' native ZIP contains a different SISX')
                if not m.get('pak_embedded',True):
                    pak_path=m['pak_archive_path']
                    with z.open(pak_path) as f:
                        pak_hash=hashlib.sha256()
                        for block in iter(lambda:f.read(1048576),b''):pak_hash.update(block)
                    if pak_hash.hexdigest()!=m['pak']['sha256']:
                        raise ValueError(device+' native ZIP contains a different PAK')

            result[device+'-sisx']={'sources_match':True,'collected_match':True}
            print('PASS '+device+' SISX: current Java/native sources, matching installer and ZIP')
    (releases/'release-parity.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')

if __name__=='__main__':
    try:main()
    except (ValueError,KeyError,OSError,zipfile.BadZipFile) as e:raise SystemExit('RELEASE PARITY FAILED: '+str(e))
