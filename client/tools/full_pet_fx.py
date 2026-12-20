"""Original activation/status FX used by the complete pet skill/element catalog."""
from pathlib import Path
import concurrent.futures
import json
import struct
import subprocess
import zlib
from PIL import Image
from swf_bitmap import library

ROOT=Path(__file__).resolve().parents[1]
RAW=ROOT/'source-assets/pets/full'
FFDEC=Path('D:/gunny/GunnyNokia/tools/ffdec/ffdec.jar')


def export(code):
    path=RAW/'image/skilleffect'/(code+'.swf');definitions,symbols=library(path)
    name=next(n for n in symbols if n.lower().endswith(code.lower()))
    target=ROOT/'build/full-pet-fx'/code;target.mkdir(parents=True,exist_ok=True)
    if not (target/'complete.json').is_file():
        with (target/'export.log').open('wb') as log:
            subprocess.run(['java','-Xmx256m','-jar',str(FFDEC),'-selectid',str(symbols[name]),'-format','sprite:png','-export','sprite',str(target),str(path)],stdout=log,stderr=subprocess.STDOUT,check=True)
        (target/'complete.json').write_text('{}')
    source=next(target.glob('*_'+name));frames=sorted(source.glob('*.png'),key=lambda p:int(p.stem))
    packed=path.read_bytes();data=zlib.decompress(packed[8:]) if packed[:3]==b'CWS' else packed[8:];offset=(5+4*(data[0]>>3)+7)//8;fps=round(struct.unpack_from('<H',data,offset)[0]/256)
    for scale in [1,2]:
        for first in range(0,len(frames),16):
            atlas=Image.new('RGBA',(256*scale,256*scale))
            for i,p in enumerate(frames[first:first+16]):
                im=Image.open(p).convert('RGBA');im.thumbnail((64*scale,64*scale),Image.Resampling.LANCZOS)
                atlas.alpha_composite(im,(i%4*64*scale+(64*scale-im.width)//2,i//4*64*scale+(64*scale-im.height)//2))
            atlas.save(ROOT/f'assets{scale}'/f'petfull-fx-{code}-{first//16}.png',optimize=True)
    print('Original FX',code,len(frames),'frames',flush=True)
    return dict(code=code,count=len(frames),fps=fps)


def main():
    catalog=json.loads((RAW/'catalog.json').read_text(encoding='utf-8'))
    elements=json.loads((RAW/'element-effects.json').read_text(encoding='utf-8'))['elements']
    codes=sorted({r['EffectPic'] for r in catalog['skills']+elements if r.get('EffectPic')})
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        art=list(pool.map(export,codes))
    (RAW/'fx-art.json').write_text(json.dumps(art,indent=2))
    byid={r['ID']:r for r in elements}
    links=[]
    for skill in catalog['skills']:
        code=skill.get('EffectPic')
        if not code:
            code=next((byid[e]['EffectPic'] for e in skill['ElementIDs'].split(',') if e in byid and byid[e].get('EffectPic')),'')
        links.append(codes.index(code) if code else -1)
    text='/** Original skill and status symbols. Atlas pages are decoded on demand. */\nfinal class PetFullFxData {\n'
    text+=' static final String[] NAME={'+','.join(json.dumps(c) for c in codes)+'};\n'
    text+=' static final int[] COUNT={'+','.join(str(r['count']) for r in art)+'},FPS={'+','.join(str(r['fps']) for r in art)+'};\n'
    text+=' static final int[] SKILL={'+','.join(map(str,links))+'};\n'
    text+=' static int skill(int id){int i=PetPcCatalog.index(id);return i<0?-1:SKILL[i];}\n}\n'
    for base in [ROOT/'src',ROOT.parent/'backend/src']:(base/'PetFullFxData.java').write_text(text)
    print('PASS complete original pet FX:',len(art),flush=True)


if __name__=='__main__':main()
