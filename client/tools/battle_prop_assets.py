"""Compile original PC item icons / visible nuclear and cure frames for E72/E6."""
from pathlib import Path
from PIL import Image
import hashlib,json,subprocess
from swf_bitmap import library,bitmap

ROOT=Path(__file__).resolve().parents[1]
SOURCE=Path('D:/gunny/Resource')
UI=Path('D:/gunny/gunny-main/Source Flash/FlashSV1/ui/vietnam/swf')
EXPORT=ROOT/'build/battle-props'
EXPORT.mkdir(parents=True,exist_ok=True)
FFDEC=Path('D:/gunny/GunnyNokia/tools/ffdec/ffdec-cli.jar')

def export(source,ids,name):
 out=EXPORT/name
 subprocess.run(['java','-Djava.awt.headless=true','-jar',str(FFDEC),'-ignorebackground','-selectid',ids,'-export','sprite',str(out),str(source)],check=True,stdout=subprocess.DEVNULL)
 return out

def frames(root,pattern):
 folder=next(root.glob(pattern))
 return [Image.open(p).convert('RGBA') for p in sorted(folder.glob('*.png'),key=lambda p:int(p.stem))]

def sheet(seq,w,h,cols):
 boxes=[im.getbbox() for im in seq if im.getbbox()]
 box=(min(b[0] for b in boxes),min(b[1] for b in boxes),max(b[2] for b in boxes),max(b[3] for b in boxes))
 ratio=min(w/(box[2]-box[0]),h/(box[3]-box[1]))
 size=(max(1,round((box[2]-box[0])*ratio)),max(1,round((box[3]-box[1])*ratio)))
 atlas=Image.new('RGBA',(cols*w,((len(seq)+cols-1)//cols)*h))
 for i,im in enumerate(seq):
  a=im.crop(box).resize(size,Image.Resampling.LANCZOS)
  atlas.alpha_composite(a,((i%cols)*w+(w-a.width)//2,(i//cols)*h+(h-a.height)//2))
 return atlas

defs,symbols=library(UI/'corei.swf')
props={7:24,8:3,9:22,10:29,11:34,12:33,13:31}
icons={i:bitmap(defs[symbols['game.crazyTank.view.Prop'+str(pic)+'Asset']]) for i,pic in props.items()}
nuke=frames(export(SOURCE/'image/bomb/bullet/bullet4.swf','53','nuclear'),'DefineSprite_53_*')
bullet=frames(export(SOURCE/'image/bomb/blastout/blastOut4.swf','9','bullet'),'DefineSprite_9_*')[0]
heal=frames(export(UI/'gameii.swf','780','heal'),'DefineSprite_780_*')
for scale in (1,2):
 out=ROOT/('assets'+str(scale))
 for item,im in icons.items():
  a=im.copy();a.thumbnail((24*scale,24*scale),Image.Resampling.LANCZOS)
  icon=Image.new('RGBA',(24*scale,24*scale));icon.alpha_composite(a,((24*scale-a.width)//2,(24*scale-a.height)//2));icon.save(out/('kit-item'+str(item)+'.png'))
  gray=icon.convert('L').convert('RGBA');gray.putalpha(icon.getchannel('A'));gray.save(out/('kit-item'+str(item)+'-gray.png'))
 # Native impact has transparent trailing frames; keep its complete visible sequence.
 sheet(nuke[:25],96*scale,96*scale,5).save(out/'prop-nuclear-impact.png')
 sheet([heal[i*(len(heal)-1)//23] for i in range(24)],56*scale,64*scale,6).save(out/'prop-heal.png')
 a=bullet.crop(bullet.getbbox());a.thumbnail((28*scale,28*scale),Image.Resampling.LANCZOS)
 atlas=Image.new('RGBA',(32*scale*16,32*scale))
 for i in range(16):
  rotated=a.rotate(i*22.5,Image.Resampling.BICUBIC,expand=True);rotated.thumbnail((32*scale,32*scale),Image.Resampling.LANCZOS)
  atlas.alpha_composite(rotated,(i*32*scale+(32*scale-rotated.width)//2,(32*scale-rotated.height)//2))
 atlas.save(out/'prop-nuclear-bullet.png')
manifest={'native_icons':props,'native_fx':['blastOutMovie4','bullet4','AttackEffect2'],
 'additional_fx':'Armor / attack auras are drawn in PropCombatArt.java; not claimed as recovered PC effects.',
 'sources':[{ 'path':str(p),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in [UI/'corei.swf',UI/'gameii.swf',SOURCE/'image/bomb/bullet/bullet4.swf',SOURCE/'image/bomb/blastout/blastOut4.swf']]}
dest=ROOT/'source-assets/battle-props';dest.mkdir(exist_ok=True)
(dest/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print('Prepared 7 native icons, gray states and 3 effect atlases for both scales.')
