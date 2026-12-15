"""Canonical ZIP releases plus ignored JAR/JAD pairs for local Java ME use."""
from pathlib import Path
import argparse,hashlib,os,zipfile,sys
from retire_asha import retire_asha
ROOT=Path(__file__).resolve().parents[1]
PROFILES={'e6':'Gunny-E6-Online-7923','e72':'Gunny-E72-2009-Online-7923','640x360':'Gunny-640x360-Online-7923'}
def sha(path):
 h=hashlib.sha256()
 with path.open('rb') as f:
  for b in iter(lambda:f.read(1048576),b''):h.update(b)
 return h.hexdigest()
def verify_pair(folder,stem,version='7.9.23'):
 jar,jad=(folder/(stem+ext) for ext in ('.jar','.jad'))
 with zipfile.ZipFile(jar) as z:
  if z.testzip():raise ValueError('Invalid JAR CRC: '+str(jar))
  manifest=z.read('META-INF/MANIFEST.MF').decode('utf-8')
 props=dict(l.split(': ',1) for l in jad.read_text(encoding='utf-8-sig').splitlines() if ': ' in l)
 if version is None:version=props.get('MIDlet-Version','')
 if not version or props.get('MIDlet-Jar-URL')!=jar.name or props.get('MIDlet-Jar-Size')!=str(jar.stat().st_size) or props.get('MIDlet-Version')!=version or 'MIDlet-Version: '+version not in manifest:raise ValueError('JAD/JAR mismatch: '+stem)
 return jar,jad

def restore_missing(folder, profiles=PROFILES):
 folder=Path(folder);folder.mkdir(parents=True,exist_ok=True)
 retire_asha(ROOT, folder)
 for profile,stem in profiles.items():
  if all((folder/(stem+ext)).is_file() for ext in ('.jar','.jad')):continue
  archive=folder/(profile+'.zip')
  if not archive.is_file():continue
  if archive.open('rb').read(4)!=b'PK\x03\x04':raise ValueError('ZIP is a Git LFS pointer. Run git lfs pull before building: '+str(archive))
  with zipfile.ZipFile(archive) as z:
   sums=dict((name,digest) for digest,name in (l.split() for l in z.read('SHA256SUMS.txt').decode('ascii').splitlines()))
   source_stem=stem
   if stem+'.jar' not in z.namelist():
    # A previous canonical ZIP is a verified asset seed for the next release.
    prefix=stem.rsplit('-',1)[0]+'-'
    candidates=[n[:-4] for n in z.namelist() if n.startswith(prefix) and n.endswith('.jar') and n[len(prefix):-4].isdigit()]
    if len(candidates)!=1:raise ValueError('Missing handset seed in '+str(archive))
    source_stem=candidates[0]
   for ext in ('.jar','.jad'):
    name=source_stem+ext;data=z.read(name)
    if hashlib.sha256(data).hexdigest()!=sums.get(name):raise ValueError('Bad archive checksum: '+name)
    target=folder/name
    if not target.exists():
     temp=target.with_suffix(target.suffix+'.tmp');temp.write_bytes(data);os.replace(temp,target)
  verify_pair(folder,source_stem,None if source_stem!=stem else '7.9.23')

def package(folder, profiles=PROFILES):
 folder=Path(folder);restore_missing(folder, profiles)
 for profile,stem in profiles.items():
  jar,jad=verify_pair(folder,stem);archive=folder/(profile+'.zip');temp=archive.with_suffix('.zip.tmp')
  with zipfile.ZipFile(temp,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
   for p in (jar,jad):
    info=zipfile.ZipInfo(p.name,(1980,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;info._compresslevel=9;info.external_attr=0x20
    with p.open('rb') as src,z.open(info,'w') as dst:
     import shutil;shutil.copyfileobj(src,dst,1048576)
   sums=''.join(sha(p)+'  '+p.name+'\n' for p in (jar,jad))
   z.writestr(zipfile.ZipInfo('SHA256SUMS.txt',(1980,1,1,0,0,0)),sums,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
   z.writestr(zipfile.ZipInfo('HUONG-DAN.txt',(1980,1,1,0,0,0)),'Giải nén toàn bộ ZIP. Giữ JAR và JAD cùng thư mục. Mở JAR bằng giả lập hoặc dùng JAD để cài trên điện thoại tương ứng.\n'.encode('utf-8'))
  with zipfile.ZipFile(temp) as z:
   if z.testzip():raise ValueError('Bad ZIP: '+str(temp))
  os.replace(temp,archive);print(profile+'.zip: '+str(round(archive.stat().st_size/1048576,2))+' MiB; JAR/JAD retained locally')
 (folder/'SHA256SUMS.txt').write_text(''.join(sha(folder/(p+'.zip'))+'  '+p+'.zip\n' for p in profiles),encoding='ascii')
 # Keep old local verification commands and OTA deployment checks working.
 for name,profile_list in [('Gunny-7923-SHA256.txt',list(profiles))]:
  (folder/name).write_text(''.join(sha(folder/(PROFILES[p]+ext))+'  '+PROFILES[p]+ext+'\n' for p in profile_list for ext in ('.jar','.jad')),encoding='ascii')
if __name__=='__main__':
 parser=argparse.ArgumentParser(__doc__);parser.add_argument('--directory',type=Path,default=ROOT/'public/downloads');parser.add_argument('--restore-only',action='store_true');args=parser.parse_args()
 try:restore_missing(args.directory) if args.restore_only else package(args.directory)
 except (OSError,ValueError,zipfile.BadZipFile,KeyError) as e:raise SystemExit(str(e))
