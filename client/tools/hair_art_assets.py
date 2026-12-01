"""Export all 59 hairstyles with full B / native hat A variants and fixed body pivots."""
from pathlib import Path
import json,hashlib,re,zlib,xml.etree.ElementTree as ET
from PIL import Image
from female_clothes_assets import ROOT,POSES
SOURCE=Path('D:/gunny/Resource/image/equip')
# Original 78x87 crop maps to 32x40 at body origin. Add 8 left / 4 top;
# retain that exact affine scale and pivot while including all 114x95 pixels.
EXTENT=(-1.5,-.7,115.5,103.7)
def main():
 report=[];hats=[];data=Path('D:/gunny/gunny-main/Tank.Request/TemplateAlllist.xml').read_bytes()
 try:tree=ET.fromstring(data)
 except ET.ParseError:tree=ET.fromstring(zlib.decompress(data))
 for sex,label,folder,catalog in [(0,'male','m','MaleHatCatalog'),(1,'female','f','HatCatalog')]:
  rows=json.loads((ROOT/f'source-assets/{label}-hair/catalog.json').read_text(encoding='utf-8'))['items']
  text=(ROOT/f'src/{catalog}.java').read_text(encoding='utf-8');pics=re.search(r'PICS=\{([^}]+)\}',text)[1];pics=re.findall(r'"([^"]+)"',pics);trim=[]
  for pic in pics:
   matches=[e for e in tree.iter() if e.get('CategoryID')=='1' and e.get('Pic')==pic and e.get('NeedSex')==str(sex+1)]
   types={e.get('Property1') for e in matches};assert len(types)<=1,(sex,pic,types);trim.append(not types or next(iter(types))!='1')
  hats.append(trim)
  for row in rows:
   entry=dict(sex=sex,**row,variants={})
   for variant,suffix in [('B',''),('A','-hat')]:
    src=SOURCE/folder/'hair'/row['pic']/'1'/variant;raw=Image.open(src/'game.png').convert('RGBA');show=Image.open(src/'show.png').convert('RGBA');assert show.size==(250,312)
    sources=[{'path':str(src/n),'sha256':hashlib.sha256((src/n).read_bytes()).hexdigest()} for n in ['game.png','show.png']]
    clipped=[]
    for pose in set(POSES):
     frame=raw.crop((pose%13*114,pose//13*95,pose%13*114+114,pose//13*95+95));b=frame.getbbox()
     if b and (b[0]<18 or b[1]<8 or b[2]>96):clipped.append(pose)
    entry['variants'][variant]=dict(sources=sources,oldCropClippedPoses=sorted(clipped))
    for profile,scale,poses in [('assets1',1,[POSES[i] for i in [0,1,3,5,7,9,10,14]+list(range(16,27))]),('assets2',2,POSES),('assets-asha',1,[POSES[i] for i in [0,1,10,15,18,19,20,25,26]])]:
     strip=Image.new('RGBA',(len(poses)*48*scale,48*scale))
     for j,pose in enumerate(poses):
      frame=raw.crop((pose%13*114,pose//13*95,pose%13*114+114,pose//13*95+95));frame=frame.transform((48*scale,48*scale),Image.Transform.EXTENT,EXTENT,Image.Resampling.BICUBIC);strip.alpha_composite(frame,(j*48*scale,0))
     strip.save(ROOT/profile/f'look{sex}_3_{row["id"]}{suffix}.png',optimize=True)
     if profile!='assets-asha':
      for prefix,w,h in [('stand',40,50),('cutin',80,100)]:show.resize((w*scale,h*scale),Image.Resampling.LANCZOS).save(ROOT/profile/f'{prefix}{sex}_3_{row["id"]}{suffix}.png',optimize=True)
   report.append(entry)
 java='''/** Native head Property1 chooses full B hair (1) or hat A hair (otherwise). */
final class HairArt {
 static final boolean[][] TRIM={%s};
 static boolean trimmed(int sex,int mask,int hat){return (mask&8)!=0&&sex>=0&&sex<2&&hat>=0&&hat<TRIM[sex].length&&TRIM[sex][hat];}
}
'''%(','.join('{'+','.join(str(v).lower() for v in row)+'}' for row in hats))
 (ROOT/'src/HairArt.java').write_text(java,encoding='utf-8')
 dest=ROOT/'source-assets/hair-art';dest.mkdir(exist_ok=True);(dest/'manifest.json').write_text(json.dumps(dict(frame=[48,48],bodyOffset=[8,4],sourceExtent=EXTENT,hatsTrim=hats,items=report),ensure_ascii=False,indent=2),encoding='utf-8')
 print('Exported',len(report),'styles; full/hat variants; 19/27/9 poses, no icon/price/ownership changes')
if __name__=='__main__':main()
