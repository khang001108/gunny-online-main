#!/usr/bin/env python3
"""Block loose installers and oversized Git blobs; ZIP releases must use Git LFS."""
from pathlib import Path
import subprocess,sys,re
ROOT=Path(__file__).resolve().parents[1];MAX=100*1024*1024
PROFILES=['public/downloads/'+p+'.zip' for p in ['e6','e72','640x360']]
def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT)
def fail(message):raise SystemExit(message)
def check_ref(ref=None):
 if ref:
  lines=git('ls-tree','-r','-l','-z',ref).decode().split('\0');items=[(l.split('\t',1)[0].split()[2],int(l.split('\t',1)[0].split()[3]),l.split('\t',1)[1]) for l in lines if l and l.split('\t',1)[0].split()[1]=='blob']
 else:
  lines=git('ls-files','-s','-z').decode().split('\0');staged=[]
  for l in lines:
   if l:
    meta,path=l.split('\t',1);staged.append((meta.split()[1],path))
  proc=subprocess.run(['git','cat-file','--batch-check=%(objectname) %(objectsize)'],input=('\n'.join(oid for oid,path in staged)+'\n').encode(),stdout=subprocess.PIPE,check=True,cwd=ROOT)
  sizes={l.split()[0]:int(l.split()[1]) for l in proc.stdout.decode().splitlines()};items=[(oid,sizes[oid],path) for oid,path in staged]
 for oid,size,path in items:
  if path.lower().endswith(('.jar','.jad')):fail('Blocked loose installer: '+path+'; keep it local and publish ZIP only.')
  if size>MAX:fail('Oversized Git blob: '+path+'; use Git LFS for release ZIPs.')
  if path in PROFILES:
   if size>512:fail('Release ZIP must be stored with Git LFS: '+path)
   pointer=git('cat-file','blob',oid).decode('ascii','replace')
   if not re.fullmatch(r'version https://git-lfs.github.com/spec/v1\noid sha256:[0-9a-f]{64}\nsize [0-9]+\n',pointer):fail('Invalid LFS pointer: '+path)
 if any(p not in {x[2] for x in items} for p in PROFILES):fail('Missing canonical ZIP release')
def check_history(start,end):
 args=['rev-list','--objects',start]
 if end!='0'*40:args+=['^'+end]
 else:args+=['--not','--remotes']
 lines=git(*args).decode().splitlines()
 if not lines:return
 oids='\n'.join(l.split(' ',1)[0] for l in lines)+'\n';r=subprocess.run(['git','cat-file','--batch-check=%(objectname) %(objecttype) %(objectsize)'],input=oids.encode(),stdout=subprocess.PIPE,check=True,cwd=ROOT)
 paths={l.split(' ',1)[0]:l.split(' ',1)[1] for l in lines if ' ' in l}
 for l in r.stdout.decode().splitlines():
  oid,kind,size=l.split()
  if kind=='blob' and (int(size)>MAX or paths.get(oid,'').lower().endswith(('.jar','.jad'))):fail('Push blocked: unpublished history still contains '+paths.get(oid,oid))
if __name__=='__main__':
 if '--push' in sys.argv:
  for l in sys.stdin:
   parts=l.split()
   if len(parts)==4 and parts[1]!='0'*40:check_ref(parts[1]);check_history(parts[1],parts[3])
 else:check_ref(sys.argv[sys.argv.index('--tree')+1] if '--tree' in sys.argv else None)
 print('Repository guard passed: ZIP/LFS releases only; no loose installers or large Git blobs.')
