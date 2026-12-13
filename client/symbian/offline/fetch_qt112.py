from remote_zip import Remote
from pathlib import Path
import urllib.request,concurrent.futures,zipfile,struct,zlib,json,time,os,hashlib
import argparse
parser=argparse.ArgumentParser();parser.add_argument('--workspace',type=Path,required=True);root=parser.parse_args().workspace.resolve();(root/'downloads').mkdir(parents=True,exist_ok=True);(root/'work').mkdir(exist_ok=True);log=(root/'work/sdk112-ranges.log').open('w',buffering=1)
def note(*s):print(*s,file=log,flush=True)
url='https://ia801506.us.archive.org/16/items/symbian_dev/QtSDK_1.1.2.zip';size=3067013188
target=root/'downloads/QtSdk-Win-1.1.2.exe'
if target.is_file() and target.stat().st_size==1907658896:
 h=hashlib.sha256()
 with target.open('rb') as f:
  for b in iter(lambda:f.read(4194304),b''):h.update(b)
 if h.hexdigest()=='ce16cbd7c99e607f51789d857fe8573852a999053a79af1fa20d645457044e30':
  note('Existing verified SDK');raise SystemExit(0)
remote=Remote(url,size)
with zipfile.ZipFile(remote) as z: info=z.getinfo('QtSDK_1.1.2/Qt_SDK_Win_offline_v1_1_2_en.exe')
remote.seek(info.header_offset);header=remote.read(30);n,e=struct.unpack_from('<HH',header,26);base=info.header_offset+30+n+e
parts=root/'downloads/qt112-parts';parts.mkdir(exist_ok=True);chunk=8*1024*1024;total=info.compress_size
def fetch(start):
 p=parts/(str(start)+'.part');count=min(chunk,total-start)
 if p.exists() and p.stat().st_size==count:return p
 for retry in range(4):
  try:
   req=urllib.request.Request(url+'?part='+str(base+start),headers={'Range':f'bytes={base+start}-{base+start+count-1}'})
   with urllib.request.urlopen(req,timeout=60) as response:
    if response.status!=206:raise ValueError('Range not honored')
    b=response.read(count+1)
   if len(b)!=count:raise ValueError('Truncated chunk')
   p.write_bytes(b);return p
  except Exception:
   if retry==3:raise
   time.sleep(1+retry)
started=time.monotonic()
with concurrent.futures.ThreadPoolExecutor(max_workers=8) as executor:
 futures=[executor.submit(fetch,i) for i in range(0,total,chunk)]
 for done,future in enumerate(concurrent.futures.as_completed(futures),1):
  future.result()
  if done%8==0:note('compressed MiB',min(total,done*chunk)//1048576,'elapsed',round(time.monotonic()-started))
target=root/'downloads/QtSdk-Win-1.1.2.exe';temporary=target.with_suffix('.complete');decoder=zlib.decompressobj(-15);crc=0;written=0
with temporary.open('wb') as out:
 for i in range(0,total,chunk):
  data=decoder.decompress((parts/(str(i)+'.part')).read_bytes());out.write(data);crc=zlib.crc32(data,crc);written+=len(data)
 tail=decoder.flush();out.write(tail);crc=zlib.crc32(tail,crc);written+=len(tail)
assert decoder.eof and written==info.file_size and crc==info.CRC,(written,crc,info.CRC)
temporary.replace(target)
(root/'downloads/qt112-source.json').write_text(json.dumps({'url':url,'entry':info.filename,'bytes':written,'zip_crc32':crc},indent=2))
note('VERIFIED',written,'CRC32',crc)
