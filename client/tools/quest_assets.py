"""Pack the chosen native NPCs, task frame and trainer arrow once per phone scale."""
from pathlib import Path
from PIL import Image
import argparse

def pack(source, root):
    npc=[source/'core/images/1_asset.trainer.welcome.npc.png',source/'trainer/images/3_asset.trainer.welcome.girl.png',source/'core/images/2_asset.trainer.question.npc.png']
    arrow_dir=source/'trainer/203/DefineSprite_203_asset.trainer.TrainerArrowAsset'
    frames=[Image.open(arrow_dir/f'{i}.png').convert('RGBA') for i in range(1,20)]
    def fit(im,w,h):
        im=im.copy();im.thumbnail((w,h),Image.Resampling.LANCZOS);return im
    for scale in (1,2):
        dest=root/f'assets{scale}';dest.mkdir(exist_ok=True)
        for i,path in enumerate(npc):
            im=Image.open(path).convert('RGBA');im=im.crop(im.getbbox());fit(im,89*scale,86*scale).save(dest/f'quest-npc{i}.png',optimize=True)
            fit(im,31*scale,34*scale).save(dest/f'quest-head{i}.png',optimize=True)
        book=Image.open(npc[1]).convert('RGBA').crop((107,236,145,282))
        fit(book,22*scale,27*scale).save(dest/'quest-book.png',optimize=True)
        atlas=Image.new('RGBA',(28*19*scale,42*scale))
        for i,im in enumerate(frames):
            im=fit(im,28*scale,42*scale);atlas.paste(im,(i*28*scale+(28*scale-im.width)//2,42*scale-im.height))
        atlas.save(dest/'quest-arrow.png',optimize=True)
        icon=Image.open(source/'quest-icons/28_asset.hall.consortia.task.btn.png').convert('RGBA')
        icon=icon.crop((0,0,icon.width,41));fit(icon,25*scale,23*scale).save(dest/'quest-scroll.png',optimize=True)
        tiles={}
        for f in (source/'task').glob('*.png'):
            tiles[f.stem.rsplit('Image',1)[1]]=Image.open(f).convert('RGBA').resize((16*scale,16*scale),Image.Resampling.LANCZOS)
        for name,w,h in [('quest-frame',320,240),('quest-dialog',310,111)]:
            w*=scale;h*=scale;b=16*scale;out=Image.new('RGBA',(w,h))
            for key,x,y,ww,hh in [('LT',0,0,b,b),('TC',b,0,w-2*b,b),('RT',w-b,0,b,b),('LC',0,b,b,h-2*b),('CC',b,b,w-2*b,h-2*b),('RC',w-b,b,b,h-2*b),('LB',0,h-b,b,b),('BC',b,h-b,w-2*b,b),('RB',w-b,h-b,b,b)]:
                tile=tiles[key]
                for yy in range(y,y+hh,tile.height):
                    for xx in range(x,x+ww,tile.width):
                        part=tile.crop((0,0,min(tile.width,x+ww-xx),min(tile.height,y+hh-yy)))
                        out.paste(part,(xx,yy))
            out.save(dest/f'{name}.png',optimize=True)

if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--source',type=Path,required=True);p.add_argument('--client',type=Path,default=Path(__file__).resolve().parents[1]);a=p.parse_args();pack(a.source,a.client)
