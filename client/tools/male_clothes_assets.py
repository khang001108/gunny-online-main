"""Extract only verified additional male garments; keep old item IDs/art intact."""
from pathlib import Path
import json,hashlib
from PIL import Image,ImageDraw,ImageFont

ROOT=Path(__file__).resolve().parents[1]
SOURCE=Path('D:/gunny/Resource/image/equip/m/cloth')
POSES=[19,0,1,2,3,4,5,6,7,8,20,21,22,23,22,21,30,31,32,33,34,35,26,27,29,28,36]

def main():
 catalog=json.loads((ROOT/'source-assets/male-clothes/catalog.json').read_text(encoding='utf-8'));provenance=[]
 for row in catalog['items']:
  if not row['reference'] or row['id']<10:continue
  folder=SOURCE/row['pic'];game=sorted(folder.rglob('game.png'))[0];show=sorted(folder.rglob('show.png'))[0];icon=next(iter(folder.glob('icon_1.png')),None) or next(folder.glob('icon.png'))
  raw=Image.open(game).convert('RGBA');standing=Image.open(show).convert('RGBA').crop((0,0,250,312));art=Image.open(icon).convert('RGBA');art=art.crop(art.getbbox())
  provenance.append(dict(row,sources=[{'path':str(p),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in [game,show,icon]]))
  for scale in (1,2):
   out=ROOT/f'assets{scale}';poses=POSES if scale==2 else [POSES[i] for i in [0,1,3,5,7,9,10,14]+list(range(16,27))]
   strip=Image.new('RGBA',(32*len(poses)*scale,40*scale))
   for j,idx in enumerate(poses):
    cell=raw.crop((idx%13*114+18,idx//13*95+8,idx%13*114+96,idx//13*95+95)).resize((32*scale,40*scale),Image.Resampling.LANCZOS);strip.alpha_composite(cell,(j*32*scale,0))
   strip.save(out/f'look0_1_{row["id"]}.png',optimize=True)
   for prefix,w,h in [('stand',40,50),('cutin',80,100)]:standing.resize((w*scale,h*scale),Image.Resampling.LANCZOS).save(out/f'{prefix}0_1_{row["id"]}.png',optimize=True)
   im=art.copy();im.thumbnail((24*scale,24*scale),Image.Resampling.LANCZOS);tile=Image.new('RGBA',(24*scale,24*scale));tile.alpha_composite(im,((tile.width-im.width)//2,(tile.height-im.height)//2));tile.save(out/f'item0_1_{row["id"]}.png',optimize=True)
 review=ROOT/'build/male-clothes-review';review.mkdir(exist_ok=True)
 (ROOT/'source-assets/male-clothes/provenance.json').write_text(json.dumps(provenance,ensure_ascii=False,indent=2),encoding='utf-8')
 font=ImageFont.truetype('C:/Windows/Fonts/arial.ttf',17)
 for page in range((len(provenance)+19)//20):
  rows=provenance[page*20:page*20+20];board=Image.new('RGB',(1000,80+((len(rows)+4)//5)*160),'#162134');draw=ImageDraw.Draw(board);draw.text((20,15),f'ÁO NAM KHỚP SRC — {page+1}',font=ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',26),fill='#fff3bc')
  for i,row in enumerate(rows):
   x=i%5*200;y=70+i//5*160;im=Image.open(row['sources'][2]['path']).convert('RGBA');im=im.crop(im.getbbox());im.thumbnail((104,88));board.paste(im,(x+(200-im.width)//2,y),im)
   text=row['name'];words=text.split();lines=['']
   for word in words:
    if draw.textlength(lines[-1]+' '+word,font=font)>185:lines.append(word)
    else:lines[-1]+=(' ' if lines[-1] else '')+word
   for j,line in enumerate(lines[:2]):draw.text((x+7,y+89+j*19),line,font=font,fill='white')
   draw.text((x+7,y+130),f'{row["price"]} tiền | {row["base"]}/{row["base"]}/{row["base"]}',font=font,fill='#ffd380')
  board.save(review/f'matched-{page+1}.png')
 print(f'Extracted {len(provenance)} verified male garments, two handset scales; old assets untouched')

if __name__=='__main__':main()
