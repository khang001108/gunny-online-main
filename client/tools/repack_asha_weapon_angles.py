from pathlib import Path
from PIL import Image
import io,struct
root=Path(__file__).resolve().parents[1]
def parse(path):
 f=io.BytesIO(path.read_bytes());assert f.read(5)==b'GWC1\x08'; sections=[]
 for i in range(8):
  n=struct.unpack('>H',f.read(2))[0];sections.append(struct.unpack('>'+str(n)+'H',f.read(2*n)))
 n=struct.unpack('>H',f.read(2))[0];records=[struct.unpack('>6h',f.read(12)) for _ in range(n)]
 atlas=Image.open(io.BytesIO(f.read())).convert('RGBA');return sections,records,atlas
def cell(pack,sec,i):
 a,r,im=pack;x,y,w,h,dx,dy=r[a[sec][i]];assert w and h;return im.crop((x,y,x+w,y+h)),dx,dy
def pack(sections,path):
 records=[]; imgs=[];keys={};ids=[]
 for section in sections:
  indices=[]
  for im,dx,dy in section:
   key=(im.size,dx,dy,im.tobytes())
   if key not in keys:
    keys[key]=len(records);records.append([0,0,im.width,im.height,dx,dy]);imgs.append(im)
   indices.append(keys[key])
  ids.append(indices)
 # choose a compact shelf width that minimizes actual decoded memory
 best=None
 for width in (96,112,128,144,160,192,224,256):
  shelves=[];height=0;pos={}
  for i in sorted(range(len(records)),key=lambda i:(-records[i][3],-records[i][2])):
   w,h=records[i][2:4];assert w<=width
   candidates=[s for s in shelves if s[0]+w<=width and s[2]>=h]
   if candidates:s=min(candidates,key=lambda s:(s[2]-h,width-s[0]-w))
   else:s=[0,height,h];shelves.append(s);height+=h
   pos[i]=(s[0],s[1]);s[0]+=w
  used=max(s[0] for s in shelves)
  if best is None or used*height<best[0]:best=(used*height,used,height,pos)
 _,w,h,pos=best;atlas=Image.new('RGBA',(w,h))
 for i,im in enumerate(imgs):
  records[i][:2]=pos[i];atlas.alpha_composite(im,pos[i])
 buf=io.BytesIO();atlas.save(buf,format='PNG',optimize=True)
 with path.open('wb') as f:
  f.write(b'GWC1\x08')
  for v in ids:f.write(struct.pack('>H',len(v)));f.write(struct.pack('>'+str(len(v))+'H',*v))
  f.write(struct.pack('>H',len(records)))
  for r in records:f.write(struct.pack('>6h',*r))
  f.write(buf.getvalue())
 return w*h*4
old_total=new_total=0
for path in sorted((root/'assets-asha').glob('weapon-combat-*.dat')):
 w=int(path.stem.split('-')[-1]);old=parse(path);original=parse(root/'assets1'/path.name);old_total+=old[2].width*old[2].height*4
 sections=[]
 for s in range(8):
  directional=(w in (2,9) or (w==8 and s==0) or (w==0 and s==1))
  if s<2 and directional:
   sections.append([cell(original,s,i) for i in range(16)])
  elif s in (4,5) and w in (1,2,3,4,5,7,8):
   sections.append([cell(original,s,i) for i in range(8)])
  else:sections.append([cell(old,s,0)])
 new_total+=pack(sections,path)
 result=parse(path)
 for i,section in enumerate(sections):
  for j,(im,dx,dy) in enumerate(section):
   out,ox,oy=cell(result,i,j);assert (ox,oy,out.size,out.tobytes())==(dx,dy,im.size,im.tobytes())
 print(path.name,[len(x) for x in sections], result[2].size)
print('Atlas RGBA total',old_total,new_total,'delta',new_total-old_total)
