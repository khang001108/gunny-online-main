"""Restore E72 enlarged projectiles/trails/held art from SRC at final pixel size.

Keeps GWC1 tables, every calibrated region/pivot, animation and atlas dimensions.
No runtime scaling and no increase in decoded image memory. E6 is not rewritten.
--calibrate imports the current studio geometry once; later runs use saved maps.
"""
import argparse
import hashlib
import io
import json
import math
from pathlib import Path
import struct

from PIL import Image, ImageChops, ImageFilter, ImageStat
from weapon_combat_assets import ROOT, PAIRS, native_projectiles, render_projectile
from weapon_native_held import fit, rotated, native
from weapon_minotaure_assets import render

CONFIG = ROOT/'config/Weapon-E72-Native.json'
JAVA = 'java'
GUNS = {0: 101, 9: 'electricbar', 11: 'bow', 12: 'gun', 17: 'bazooka'}


def read(path):
    data = path.read_bytes();stream = io.BytesIO(data)
    assert stream.read(5) == b'GWC1\x08'
    sections=[]
    for _ in range(8):
        count, = struct.unpack('>H',stream.read(2))
        sections.append(struct.unpack('>'+'H'*count,stream.read(count*2)))
    count, = struct.unpack('>H',stream.read(2))
    regions=[struct.unpack('>6h',stream.read(12)) for _ in range(count)]
    header=data[:stream.tell()]
    return header,sections,regions,Image.open(io.BytesIO(stream.read())).convert('RGBA')


def crop(atlas,r):
    x,y,w,h,_,_=r
    return atlas.crop((x,y,x+w,y+h))


def score(a,b):
    aa=a.resize((28,28),Image.Resampling.LANCZOS).convert('RGBa')
    bb=b.resize((28,28),Image.Resampling.LANCZOS).convert('RGBa')
    return sum(v*v for v in ImageStat.Stat(ImageChops.difference(aa,bb)).rms)


def raster(source,angle,flip,w,h,opacity=1):
    """One inverse affine from source pixels; premultiplied filtering, crisp output."""
    source=source.crop(source.getbbox())
    if flip:source=source.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    # This image only measures the rotated envelope. Its pixels are never resized.
    guide=source.rotate(angle,Image.Resampling.BICUBIC,expand=True)
    left,top,right,bottom=guide.getbbox()
    angle=math.radians(angle);cs,sn=math.cos(angle),math.sin(angle)
    ss=4;ax=(right-left)/(w*ss);ay=(bottom-top)/(h*ss)
    cx=left-guide.width/2;cy=top-guide.height/2
    matrix=(cs*ax,-sn*ay,cs*cx-sn*cy+source.width/2,
            sn*ax,cs*ay,sn*cx+cs*cy+source.height/2)
    im=source.convert('RGBa').transform((w*ss,h*ss),Image.Transform.AFFINE,
        matrix,Image.Resampling.BICUBIC).resize((w,h),Image.Resampling.LANCZOS).convert('RGBA')
    # Recover small texture edges at E72's physical resolution, without alpha halos.
    sharp=im.convert('RGB').filter(ImageFilter.UnsharpMask(radius=0.65,percent=125,threshold=2))
    alpha=im.getchannel('A');mask=alpha.point(lambda a:255 if a>=128 else 0)
    rgb=Image.composite(sharp,im.convert('RGB'),mask).convert('RGBA')
    rgb.putalpha(alpha if opacity==1 else alpha.point(lambda a:round(a*opacity)))
    return rgb


def sources(resource,ffdec,java,weapon):
    frames=[];metadata=[]
    for number in PAIRS[weapon]:
        if number==671:
            ims,meta=render(resource/'image/bomb/blastout/blastout671.swf','bullet671',3,ffdec,java)
        elif weapon>=10:ims,meta=render_projectile(resource,ffdec,java,number)
        else:ims,meta=native_projectiles(resource,number)
        frames.append([im.crop(im.getbbox()) for im in ims]);metadata.append(meta)
    return frames,metadata


def main():
    parser=argparse.ArgumentParser(__doc__)
    parser.add_argument('--resource',type=Path,required=True)
    parser.add_argument('--ffdec',type=Path,required=True)
    parser.add_argument('--java',default=JAVA)
    parser.add_argument('--calibrate',action='store_true')
    args=parser.parse_args()
    config={'format':'e72-native/1','weapons':{}} if args.calibrate else json.loads(CONFIG.read_text())
    for weapon in PAIRS:
        path=ROOT/f'assets1/weapon-combat-{weapon}.dat'
        header,sections,regions,atlas=read(path)
        shots,meta=sources(args.resource,args.ffdec,args.java,weapon)
        candidates=[];candidate_meta=[]
        if weapon in GUNS:
            im,info=native(args.resource,GUNS[weapon]);candidates.append(im);candidate_meta.append(info)
        else:
            for mode,images in enumerate(shots):
                candidates.append(images[0]);candidate_meta.append({'mode':mode,'frame':0,'source':meta[mode]})
        entry=config['weapons'].setdefault(str(weapon),{'sources':meta,'held_sources':candidate_meta,'transforms':{}})
        assert entry['sources']==meta and entry['held_sources']==candidate_meta,'SRC changed; inspect before rebuilding'
        transforms=entry['transforms']
        if args.calibrate:
            for mode in (0,1):
                indices=sections[mode];assert len(indices)==len(shots[mode])*16,(weapon,mode,len(indices),len(shots[mode]))
                source=shots[mode][0];base=fit(source,crop(atlas,regions[indices[0]]))
                target=crop(atlas,regions[indices[1]])
                step=min((score(rotated(source,base['angle']+d,base['flip']),target),d) for d in (22.5,-22.5))[1]
                for frame,index in enumerate(indices):
                    transforms[str(index)]={'section':mode,'frame':frame//16,
                        'angle':(base['angle']+frame%16*step)%360,'flip':base['flip']}
                for frame,index in enumerate(sections[mode+2]):
                    # Fading keeps the studio's existing frame extents and opacity.
                    target=crop(atlas,regions[index]);original=crop(atlas,regions[indices[frame%16]])
                    ratio=target.getchannel('A').getextrema()[1]/max(1,original.getchannel('A').getextrema()[1])
                    transforms[str(index)]={'section':mode,'frame':0,'angle':(base['angle']+frame%16*step)%360,
                        'flip':base['flip'],'opacity':round(min(1,ratio),6)}
            for section in (4,5):
                if weapon==8 and section==4:continue # Preserve the native 32-direction staff/grip.
                for index in set(sections[section]):
                    if str(index) in transforms:continue
                    target=crop(atlas,regions[index])
                    if not target.getbbox():continue
                    best=min((dict(fit(im,target),candidate=i) for i,im in enumerate(candidates)),key=lambda v:v['fit_error'])
                    transforms[str(index)]={'held':best['candidate'],'angle':best['angle'],'flip':best['flip']}
            entry['geometry_sha256']=hashlib.sha256(header).hexdigest()
        assert hashlib.sha256(header).hexdigest()==entry['geometry_sha256'],'Studio geometry changed; re-import explicitly'
        protected=set(sections[6]+sections[7]+(sections[4] if weapon==8 else ()))
        replacements={}
        for key,t in transforms.items():
            index=int(key);r=regions[index];x,y,w,h,dx,dy=r
            if not w or not h:continue
            assert index not in protected,'Shared immutable region; must split before replacing'
            source=candidates[t['held']] if 'held' in t else shots[t['section']][t['frame']]
            replacements[index]=raster(source,t['angle'],t['flip'],w,h,t.get('opacity',1))
        for index,image in replacements.items():
            x,y,w,h,_,_=regions[index];atlas.paste(image,(x,y))
        data=io.BytesIO();atlas.save(data,format='PNG',optimize=True)
        path.write_bytes(header+data.getvalue())
        print(f'E72 native weapon {weapon}: {len(replacements)} regions; geometry and decoded RAM unchanged',flush=True)
    if args.calibrate:CONFIG.write_text(json.dumps(config,separators=(',',':'))+'\n',encoding='utf-8')


if __name__=='__main__':main()
