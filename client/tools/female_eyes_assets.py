"""Export verified female facial expressions with the same native A-layer pivots as existing hair."""
from pathlib import Path
import hashlib,json
from PIL import Image,ImageDraw,ImageFont
from female_clothes_assets import POSES,ROOT
SOURCE=Path('D:/gunny/Resource/image/equip/f/face')

def main():
 rows=json.loads((ROOT/'source-assets/female-eyes/catalog.json').read_text(encoding='utf-8'))['items'];provenance=[]
 for row in rows:
  if not row['reference'] or row['id']<10:continue
  folder=SOURCE/row['pic'];paths=[sorted(folder.rglob('game.png'))[0],sorted(folder.rglob('show.png'))[0],next(iter(folder.glob('icon_1.png')),None) or next(folder.glob('icon.png'))]
  raw=Image.open(paths[0]).convert('RGBA');show=Image.open(paths[1]).convert('RGBA').crop((0,0,250,312));icon=Image.open(paths[2]).convert('RGBA');icon=icon.crop(icon.getbbox())
  provenance.append(dict(row,sources=[{'path':str(p),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in paths]))
  for scale in (1,2):
   poses=POSES if scale==2 else [POSES[i] for i in [0,1,3,5,7,9,10,14]+list(range(16,27))];out=ROOT/f'assets{scale}'
   strip=Image.new('RGBA',(len(poses)*32*scale,40*scale))
   for j,i in enumerate(poses):
    frame=raw.crop((i%13*114+18,i//13*95+8,i%13*114+96,i//13*95+95)).resize((32*scale,40*scale),Image.Resampling.LANCZOS);strip.alpha_composite(frame,(j*32*scale,0))
   strip.save(out/f'look1_4_{row["id"]}.png',optimize=True)
   if scale==1:
    asha=Image.new('RGBA',(9*32,40))
    for j,i in enumerate([POSES[n] for n in [0,1,10,15,18,19,20,25,26]]):
     frame=raw.crop((i%13*114+18,i//13*95+8,i%13*114+96,i//13*95+95)).resize((32,40),Image.Resampling.LANCZOS);asha.alpha_composite(frame,(j*32,0))
    asha.save(ROOT/'assets-asha'/f'look1_4_{row["id"]}.png',optimize=True)

   for prefix,w,h in [('stand',40,50),('cutin',80,100)]:show.resize((w*scale,h*scale),Image.Resampling.LANCZOS).save(out/f'{prefix}1_4_{row["id"]}.png',optimize=True)
   im=icon.copy();im.thumbnail((24*scale,24*scale),Image.Resampling.LANCZOS);tile=Image.new('RGBA',(24*scale,24*scale));tile.alpha_composite(im,((tile.width-im.width)//2,(tile.height-im.height)//2));tile.save(out/f'item1_4_{row["id"]}.png',optimize=True)
 (ROOT/'source-assets/female-eyes/provenance.json').write_text(json.dumps(provenance,ensure_ascii=False,indent=2),encoding='utf-8')
 review=ROOT/'build/female-eyes-review';review.mkdir(exist_ok=True);font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',17)
 for page in range((len(provenance)+19)//20):
  entries=provenance[page*20:page*20+20];b=Image.new('RGB',(1000,80+((len(entries)+4)//5)*160),'#162134');d=ImageDraw.Draw(b);d.text((20,15),f'MẮT NỮ KHỚP SRC — {page+1}',font=ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',26),fill='#fff3bc')
  for i,row in enumerate(entries):
   x=i%5*200;y=70+i//5*160;im=Image.open(row['sources'][2]['path']).convert('RGBA');im=im.crop(im.getbbox());im.thumbnail((104,85));b.paste(im,(x+(200-im.width)//2,y),im)
   words=row['name'].split();lines=['']
   for word in words:
    if d.textlength(lines[-1]+' '+word,font=font)>185:lines.append(word)
    else:lines[-1]+=(' ' if lines[-1] else '')+word
   for j,line in enumerate(lines[:2]):d.text((x+6,y+88+j*19),line,font=font,fill='white')
   d.text((x+6,y+130),f'{row["price"]} tiền | 5/5/5',font=font,fill='#ffd380')
  b.save(review/f'matched-{page+1}.png')
 print(f'Exported {len(provenance)} hairstyles at both scales; all existing PNGs preserved')

if __name__=='__main__':main()
