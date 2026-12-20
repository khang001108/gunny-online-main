from pathlib import Path
import re,xml.etree.ElementTree as ET,urllib.request,json,hashlib,concurrent.futures
root=Path('.')
text=Path('client/src/PetPcCatalog.java').read_text(encoding='utf-8')
ids=set(map(int,re.search(r'SKILL_ID=\{([^}]+)',text).group(1).split(',')))
rows=[e.attrib for e in ET.parse('client/source-assets/pets/reference/petskillinfo.xml').getroot().iter('item') if int(e.get('ID','0')) in ids]
out=Path('client/source-assets/pets/skills');out.mkdir(parents=True,exist_ok=True)
paths=set('image/petskill/'+r['Pic']+'/icon.png' for r in rows)
paths.update('image/skilleffect/'+r['EffectPic']+'.swf' for r in rows if r.get('EffectPic'))
balls=json.loads((out/'ball-links.json').read_text(encoding='utf-8'))['balls']
paths.update('image/bomb/blastout/blastout'+r['ID']+'.swf' for r in balls)
paths.update('image/bomb/bullet/bullet'+r['BombPartical']+'.swf' for r in balls)

def fetch(path):
 dest=out/path
 try:
  with urllib.request.urlopen('https://gunny.vcdn.vn/'+path,timeout=20) as r:b=r.read(8*1024*1024)
  assert (path.endswith('.png') and b.startswith(b'\x89PNG')) or (path.endswith('.swf') and b[:3] in (b'FWS',b'CWS',b'ZWS'))
  dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(b)
  return dict(path=path,bytes=len(b),sha256=hashlib.sha256(b).hexdigest(),ok=True)
 except Exception as e:return dict(path=path,ok=False,error=str(e))
with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:result=list(pool.map(fetch,sorted(paths)))
(out/'manifest.json').write_text(json.dumps(dict(origin='https://gunny.vcdn.vn/',skills=rows,balls=balls,files=result),ensure_ascii=False,indent=2),encoding='utf-8')
print('Downloaded',sum(r['ok'] for r in result),'/',len(result))
for r in result:
 if not r['ok']:print(r['path'],r.get('error'))
