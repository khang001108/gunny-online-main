"""Add only the new weapon icons/fallbacks and compact Asha combat packs."""
from pathlib import Path
import io,struct,hashlib,json
from PIL import Image
from swf_bitmap import library,bitmap
from weapon_combat_assets import ROOT,PAIRS,render_projectile,tile

PICS={10:'axe',11:'bow',12:'gun',13:'closestool',14:'Football',15:'boomerang',16:'keris',17:'bazooka',18:'slingshot',19:'ghostaxe'}
RESOURCE=Path('D:/gunny/Resource')

def atlas(cells):
 out=Image.new('RGBA',(sum(im.width for im in cells),max(im.height for im in cells)));x=0
 for im in cells:out.alpha_composite(im,(x,0));x+=im.width
 return out

def compact(path,target):
 f=io.BytesIO(path.read_bytes());assert f.read(5)==b'GWC1\x08';sections=[]
 for _ in range(8):
  n=struct.unpack('>H',f.read(2))[0];sections.append(struct.unpack('>'+str(n)+'H',f.read(n*2)))
 n=struct.unpack('>H',f.read(2))[0];regions=[struct.unpack('>6h',f.read(12)) for _ in range(n)];image=Image.open(io.BytesIO(f.read())).convert('RGBA')
 chosen=[]
 for sec,indices in enumerate(sections):
  if sec<2:chosen.append(indices[:16])
  elif sec in (4,5):chosen.append(indices[:8])
  elif sec>=6:chosen.append((max(indices,key=lambda n:regions[n][2]*regions[n][3]),))
  else:chosen.append(indices[:1])
 used=sorted(set(v for indices in chosen for v in indices));mapping={n:i for i,n in enumerate(used)}
 x=y=h=0;new=[];sprites=[]
 for n in used:
  sx,sy,w,hh,dx,dy=regions[n]
  if x+w>256:x=0;y+=h;h=0
  new.append((x,y,w,hh,dx,dy));sprites.append(image.crop((sx,sy,sx+w,sy+hh)));x+=w;h=max(h,hh)
 out=Image.new('RGBA',(256,max(1,y+h)))
 for im,r in zip(sprites,new):out.alpha_composite(im,(r[0],r[1]))
 b=io.BytesIO();out.save(b,format='PNG',optimize=True)
 with target.open('wb') as f:
  f.write(b'GWC1\x08')
  for section in chosen:f.write(struct.pack('>H',len(section)));f.write(struct.pack('>'+'H'*len(section),*(mapping[n] for n in section)))
  f.write(struct.pack('>H',len(new)))
  for r in new:f.write(struct.pack('>6h',*r))
  f.write(b.getvalue())

def main():
 core=Path('D:/gunny/gunny-main/Source Flash/FlashSV1/ui/vietnam/swf/core.swf');defs,symbols=library(core)
 cap=bitmap(defs[symbols['asset.academyCommon.amademyIcon_big']]);cap=cap.crop(cap.getbbox())
 for scale in (1,2):
  dest=ROOT/f'assets{scale}';native=cap.copy();native.thumbnail((20*scale,18*scale),Image.Resampling.LANCZOS);canvas=Image.new('RGBA',(20*scale,18*scale));canvas.alpha_composite(native,((canvas.width-native.width)//2,(canvas.height-native.height)//2));canvas.save(dest/'achievement-cap.png')
  for w,pic in PICS.items():
   source=Image.open(RESOURCE/f'image/arm/{pic}/1/icon.png').convert('RGBA');tile(source,24*scale,23*scale).save(dest/f'weapon{w}.png')
   shots,_=render_projectile(RESOURCE,Path('D:/gunny/GunnyNokia/tools/ffdec/ffdec.jar'),'java',PAIRS[w][0]);im=shots[0]
   atlas([tile(im,16*scale,14*scale,a*45) for a in range(8)]).save(dest/f'bullet{w}.png')
   atlas([tile(im,16*scale,10*scale,a*45) for a in range(8)]).save(dest/f'trail{w}.png')
   thrown=w in (10,13,14,15,18,19)
   held=im if thrown else Image.open(RESOURCE/f'image/arm/{pic}/1/0/show.png').convert('RGBA')
   side=(32 if thrown else 24)*scale
   atlas([tile(held,side,(22 if thrown else 18)*scale,a*90/7-(0 if thrown else 45)) for a in range(8)]).save(dest/f'carry{w}.png')
   # Use the same native body origin/crop as the existing equipped weapons.
   source=Image.open(RESOURCE/f'image/arm/{pic}/1/1/game.png').convert('RGBA');poses=[]
   for pose in range(9):
    cell=source.crop((pose*114,0,(pose+1)*114,95)).crop((18,8,96,95))
    poses.append(cell.resize((32*scale,40*scale),Image.Resampling.LANCZOS))
   atlas(poses).save(dest/f'back{w}.png')
 for w in PICS:compact(ROOT/f'assets1/weapon-combat-{w}.dat',ROOT/f'assets-asha/weapon-combat-{w}.dat')
 print('Generated 10 new weapons only; native red academy cap from core.swf, symbol asset.academyCommon.amademyIcon_big')

if __name__=='__main__':main()
