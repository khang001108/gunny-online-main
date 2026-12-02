"""Add only the new weapon icons/fallbacks."""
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
 print('Generated 10 new weapons only; native red academy cap from core.swf, symbol asset.academyCommon.amademyIcon_big')

if __name__=='__main__':main()
