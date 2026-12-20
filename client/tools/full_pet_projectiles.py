"""Export all referenced PC projectiles and explosions into bounded pages."""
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


def export(job):
    kind,ident=job
    path=RAW/('image/bomb/blastout/blastout'+ident+'.swf' if kind=='flight' else 'image/bomb/bullet/bullet'+ident+'.swf')
    definitions,symbols=library(path)
    suffix=('bullet' if kind=='flight' else 'blastOutMovie')+ident
    names=[name for name in symbols if name.lower().endswith(suffix.lower())]
    if not names:
        raise ValueError(('Source symbol missing',str(path),list(symbols)))
    name=names[0];char=symbols[name]
    target=ROOT/'build/full-pet-projectiles'/(kind+'-'+ident);target.mkdir(parents=True,exist_ok=True)
    if not (target/'complete.json').is_file():
        with (target/'export.log').open('wb') as log:
            subprocess.run(['java','-Xmx256m','-jar',str(FFDEC),'-selectid',str(char),'-format','sprite:png','-export','sprite',str(target),str(path)],stdout=log,stderr=subprocess.STDOUT,check=True)
        (target/'complete.json').write_text('{}')
    source=next(target.glob('*_'+name));frames=sorted(source.glob('*.png'),key=lambda p:int(p.stem))
    data=path.read_bytes();data=zlib.decompress(data[8:]) if data[:3]==b'CWS' else data[8:];offset=(5+4*(data[0]>>3)+7)//8;fps=round(struct.unpack_from('<H',data,offset)[0]/256)
    tile=24 if kind=='flight' else 64;columns=256//tile;per_page=columns*columns
    for scale in [1,2]:
        for first in range(0,len(frames),per_page):
            atlas=Image.new('RGBA',(256*scale,256*scale))
            for i,path in enumerate(frames[first:first+per_page]):
                im=Image.open(path).convert('RGBA');box=im.getbbox()
                if box:
                    im.thumbnail((tile*scale,tile*scale),Image.Resampling.LANCZOS)
                    atlas.alpha_composite(im,((i%columns*tile)*scale+(tile*scale-im.width)//2,(i//columns*tile)*scale+(tile*scale-im.height)//2))
            atlas.save(ROOT/f'assets{scale}'/f'petfull-{kind}-{ident}-{first//per_page}.png',optimize=True)
    print('Original',kind,ident,len(frames),'frames',flush=True)
    return dict(kind=kind,id=int(ident),count=len(frames),fps=fps,tile=tile,perPage=per_page)


def main():
    balls=json.loads((RAW/'balls.json').read_text())
    jobs={('flight',b['ID']) for b in balls}
    jobs.update(('impact',b['BombPartical']) for b in balls if b['BombPartical'])
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        art=list(pool.map(export,sorted(jobs)))
    (RAW/'projectile-art.json').write_text(json.dumps(art,indent=2))
    skills=json.loads((RAW/'catalog.json').read_text(encoding='utf-8'))['skills']
    lines=['/** Exact source ball links and exported frame counts. */','final class PetFullProjectileData {',' static int ball(int skill){switch(skill){']
    for b in balls:
        keys=[s['ID'] for s in skills if s['NewBallID']==b['ID']]
        if keys:lines+=[''.join('case '+k+':' for k in keys)+'return '+b['ID']+';']
    lines+=['default:return -1;}}',' static final int[] IDS={'+','.join(b['ID'] for b in balls)+'};',
            ' static final int[] BLAST={'+','.join(b['BombPartical'] or '-1' for b in balls)+'};',
            ' static final int[] SHOOT={'+','.join(str(200+int(b['ShootSound'])) for b in balls)+'};',
            ' static final int[] SOUND={'+','.join(str(400+int(b['BombSound'])) for b in balls)+'};',
            ' static int index(int skill){int id=ball(skill);for(int i=0;i<IDS.length;i++)if(IDS[i]==id)return i;return -1;}',
            ' static int count(int id,boolean impact){switch(id){']
    for ident in sorted({r['id'] for r in art}):
        a=next((r for r in art if r['id']==ident and r['kind']=='flight'),None);b=next((r for r in art if r['id']==ident and r['kind']=='impact'),None)
        lines+=['case '+str(ident)+':return impact?'+str(b['count'] if b else 0)+':'+str(a['count'] if a else 0)+';']
    lines+=['default:return 0;}}',' static int fps(int id,boolean impact){switch(id){']
    for ident in sorted({r['id'] for r in art}):
        a=next((r for r in art if r['id']==ident and r['kind']=='flight'),None);b=next((r for r in art if r['id']==ident and r['kind']=='impact'),None)
        lines+=['case '+str(ident)+':return impact?'+str(b['fps'] if b else 25)+':'+str(a['fps'] if a else 25)+';']
    lines+=['default:return 25;}}','}']
    for folder in [ROOT/'src',ROOT.parent/'backend/src']:
        (folder/'PetFullProjectileData.java').write_text('\n'.join(lines)+'\n')


if __name__=='__main__':
    main()
