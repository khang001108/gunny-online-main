"""Pack extracted PC bullet64/blastOutMovie64; tint variants for the four angels."""
from pathlib import Path
from PIL import Image
import json

ROOT=Path(__file__).resolve().parents[1]
SOURCE=Path('D:/gunny/output/angel-review')
def sequence(folder):
 return [Image.open(p).convert('RGBA') for p in sorted(folder.glob('*.png'),key=lambda p:int(p.stem))]
bullet=sequence(SOURCE/'projectile/DefineSprite_23_bullet64')[0]
impact=sequence(SOURCE/'impact/DefineSprite_47_blastOutMovie64')
colors=((110,235,255),(190,130,255),(255,105,95),(255,125,245))
def tint(im,color):
 a=im.getchannel('A');gray=im.convert('L');rgb=Image.merge('RGB',tuple(gray.point(lambda v,c=c:v*c//255) for c in color)).convert('RGBA');rgb.putalpha(a);return rgb
for scale in (1,2):
 out=ROOT/f'assets{scale}'
 cell=32*scale;atlas=Image.new('RGBA',(16*cell,4*cell))
 for kind,color in enumerate(colors):
  for direction in range(16):
   a=tint(bullet.crop(bullet.getbbox()),color).rotate(direction*22.5,Image.Resampling.BICUBIC,expand=True);a.thumbnail((28*scale,28*scale),Image.Resampling.LANCZOS)
   atlas.alpha_composite(a,(direction*cell+(cell-a.width)//2,kind*cell+(cell-a.height)//2))
 atlas.save(out/'angel-bullet.png')
 cell=64*scale;atlas=Image.new('RGBA',(6*cell,16*cell))
 boxes=[a.getbbox() for a in impact if a.getbbox()];box=(min(b[0] for b in boxes),min(b[1] for b in boxes),max(b[2] for b in boxes),max(b[3] for b in boxes))
 for kind,color in enumerate(colors):
  for frame in range(24):
   a=tint(impact[frame*(len(impact)-1)//23].crop(box),color);a.thumbnail((cell,cell),Image.Resampling.LANCZOS)
   atlas.alpha_composite(a,(frame%6*cell+(cell-a.width)//2,(kind*4+frame//6)*cell+(cell-a.height)//2))
 atlas.save(out/'angel-impact.png')
 # User-supplied resurrection icon; remove only edge-connected white matte.
 icon=Image.open(ROOT/'source-assets/battle-props/revive-icon-source.png').convert('RGBA')
 from collections import deque
 pixels=icon.load();w,h=icon.size;queue=deque([(x,0) for x in range(w)]+[(x,h-1) for x in range(w)]+[(0,y) for y in range(h)]+[(w-1,y) for y in range(h)]);seen=set()
 while queue:
  x,y=queue.popleft()
  if (x,y) in seen or x<0 or y<0 or x>=w or y>=h:continue
  seen.add((x,y));r,g,b,alpha=pixels[x,y]
  if min(r,g,b)<245:continue
  pixels[x,y]=(r,g,b,0);queue.extend(((x-1,y),(x+1,y),(x,y-1),(x,y+1)))
 icon.thumbnail((24*scale,24*scale),Image.Resampling.LANCZOS)
 a=Image.new('RGBA',(24*scale,24*scale));a.alpha_composite(icon,((24*scale-icon.width)//2,(24*scale-icon.height)//2));a.save(out/'kit-item14.png')
 gray=a.convert('L').convert('RGBA');gray.putalpha(a.getchannel('A'));gray.save(out/'kit-item14-gray.png')
(ROOT/'source-assets/battle-props/angels.json').write_text(json.dumps({'native':['bullet64','blastOutMovie64','user-provided revive-icon-source.png'],'variants':'Tints distinguish Holy, Purity, Slay and Revive; these are shared PC effects, not claimed as four separate recovered animations.'},indent=2)+'\n')
print('Prepared angel projectile, impact and resurrection icons for E72/E6.')
