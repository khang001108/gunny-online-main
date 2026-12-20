from pathlib import Path
import json,urllib.request,hashlib,concurrent.futures
base=Path('client/source-assets/jewelry');catalog=json.loads((base/'catalog.json').read_text(encoding='utf-8'))
paths=sorted({('armlet' if x['category']==8 else 'ring' if x['category']==9 else 'necklace',r['Pic']) for x in catalog['items'] for r in x['levels'].values()})
def fetch(v):
 folder,pic=v;path='image/equip/'+folder+'/'+pic+'/icon.png';dest=base/'raw'/folder/(pic+'.png')
 try:
  try:
   with urllib.request.urlopen('https://gunny.vcdn.vn/'+path,timeout=15) as r:b=r.read(1000000)
  except urllib.error.HTTPError:
   path=path.lower()
   with urllib.request.urlopen('https://gunny.vcdn.vn/'+path,timeout=15) as r:b=r.read(1000000)
  assert b.startswith(b'\x89PNG');dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(b)
  return dict(folder=folder,pic=pic,path=path,sha256=hashlib.sha256(b).hexdigest(),bytes=len(b),ok=True)
 except Exception as e:return dict(folder=folder,pic=pic,path=path,ok=False,error=str(e))
with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:files=list(pool.map(fetch,paths))
(base/'assets.json').write_text(json.dumps({'origin':'https://gunny.vcdn.vn/','files':files},ensure_ascii=False,indent=2),encoding='utf-8')
print('Source icons',sum(x['ok'] for x in files),'/',len(files))
for x in files:
 if not x['ok']:print(x['path'])
