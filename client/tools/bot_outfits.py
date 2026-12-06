"""Compose modular bot outfits from existing native layers; preserve hair edges.

Reads the authoritative BotRoster recipes. Both scales keep the body's original
32x40 registration, padded to 48x48 like the runtime hair renderer. No asset is
enlarged from an E72 image, and no existing clothing, weapon or map is rewritten.
"""
from pathlib import Path
import hashlib, io, json, re, zipfile
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
NECK=[29,35,35,35,35,35,35,35,35,35,27,27,27,27,27,27,27,26,26,26,27,27,27,27,27,29,34]

def main():
    source=(ROOT/'src/BotRoster.java').read_text(encoding='utf-8')
    body=re.search(r'NEW_LOOKS=\{(.*?)\};',source,re.S).group(1)
    recipes=[[int(v) for v in row.split(',')] for row in re.findall(r'\{([^{}]+)\}',body)]
    sexes=[int(v) for v in re.search(r'\bSEX=\{([^}]+)\}',source).group(1).split(',')]
    assert len(recipes)==len(sexes)-14 and all(len(p)==6 for p in recipes)
    trim_source=(ROOT/'src/HairArt.java').read_text(encoding='utf-8')
    trim=[[v.strip()=='true' for v in row.split(',')] for row in re.findall(r'\{([^{}]+)\}',re.search(r'TRIM=\{(.*?)\};',trim_source,re.S).group(1))]
    manifest=[]
    for scale,stem in [(1,'Gunny-E72-2009-Online-7923'),(2,'Gunny-E6-Online-7923')]:
        out=ROOT/f'assets{scale}'
        with zipfile.ZipFile(ROOT.parent/'public/downloads'/(stem+'.jar')) as jar:
            def load(name):
                path=out/(name+'.png');raw=path.read_bytes() if path.exists() else jar.read(name+'.png')
                return Image.open(io.BytesIO(raw)).convert('RGBA'),hashlib.sha256(raw).hexdigest()
            for ident,parts in enumerate(recipes,14):
                hashes={};sex=sexes[ident];mask=165 if ident==21 else 253 if ident==22 else 181
                worn=[k for k in range(6) if mask&(1<<(k+2)) and (k!=5 or parts[k]!=0)]
                def layer(prefix,k):
                    hat=k==2 and mask&8 and parts[1]<len(trim[sex]) and trim[sex][parts[1]]
                    name=f'{prefix}{sex}_{k+1}_{parts[k]}'+('-hat' if hat else '')
                    image,digest=load(name);hashes[name]=digest;return image
                layers={k:layer('look',k) for k in worn}
                atlas=Image.new('RGBA',(48*27*scale,48*scale))
                for anim in range(27):
                    cell=anim if scale==2 else 8+anim-16 if anim>=16 else 0 if anim==0 else 1+(anim-1)%5 if anim<10 else 6+anim%2
                    frame=Image.new('RGBA',(48*scale,48*scale))
                    hair=layers.get(2)
                    if hair is not None:
                        wide=hair.height==48*scale;hw=48 if wide else 32;hh=48 if wide else 40
                        hair=hair.crop((cell*hw*scale,0,(cell+1)*hw*scale,hh*scale))
                        hx=0 if wide else 8*scale;hy=0 if wide else 4*scale
                        cut=min(hh,(NECK[anim]+(4 if wide else 0)))*scale
                        frame.alpha_composite(hair.crop((0,cut,hair.width,hair.height)),(hx,hy+cut))
                    for k in [0,3,2,1,4,5]:
                        if k not in layers:continue
                        if k==2:frame.alpha_composite(hair.crop((0,0,hair.width,cut)),(hx,hy))
                        else:frame.alpha_composite(layers[k].crop((cell*32*scale,0,(cell+1)*32*scale,40*scale)),(8*scale,4*scale))
                    atlas.alpha_composite(frame,(anim*48*scale,0))
                atlas.save(out/f'bot-look-{ident}.png',optimize=True)
                for prefix,w,h in [('stand',40,50),('cutin',80,100)]:
                    layers={k:layer(prefix,k) for k in worn}
                    result=Image.new('RGBA',(w*scale,h*scale));hair=layers.get(2);cut=h*scale*3//5
                    if hair is not None:result.alpha_composite(hair.crop((0,cut,hair.width,hair.height)),(0,cut))
                    for k in [0,3,2,1,4,5]:
                        if k not in layers:continue
                        if k==2:result.alpha_composite(hair.crop((0,0,hair.width,cut)))
                        else:result.alpha_composite(layers[k])
                    if prefix=='stand':result.save(out/f'bot-stand-{ident}.png',optimize=True)
                manifest.append(dict(bot=ident,scale=scale,sex=sex,parts=parts,mask=mask,cell=[48,48],frames=27,source_sha256=hashes,
                                     atlas_sha256=hashlib.sha256((out/f'bot-look-{ident}.png').read_bytes()).hexdigest()))
    path=ROOT/'source-assets/bot-outfits/manifest.json';path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
    print('Prepared modular outfits for '+str(len(recipes))+' bots at both native handset scales; other assets unchanged.')

if __name__=='__main__':main()
