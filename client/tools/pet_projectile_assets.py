from pathlib import Path
import json,zlib
from PIL import Image
import sys,subprocess
root=Path('client')
if len(sys.argv)>1:
 for code in ['10005','10006','10007','10008','10009']:
  subprocess.run(['java','-jar',sys.argv[1],'-format','sprite:png','-export','sprite',str(root/'build'/('pet-flight-'+code)),str(root/'source-assets/pets/skills/image/bomb/blastout'/('blastout'+code+'.swf'))],check=True)
 for code in ['10002','10003','10004','10005']:
  subprocess.run(['java','-jar',sys.argv[1],'-format','sprite:png','-export','sprite',str(root/'build'/('skill-'+code)),str(root/'source-assets/pets/skills/image/bomb/bullet'/('bullet'+code+'.swf'))],check=True)
m=json.loads((root/'source-assets/pets/skills/manifest.json').read_text(encoding='utf-8'))
def fps(path):
 b=path.read_bytes();b=zlib.decompress(b[8:]) if b[:3]==b'CWS' else b[8:]
 o=((b[0]>>3)*4+12)//8;return int.from_bytes(b[o:o+2],'little')//256
counts=[];rates=[]
for code in ['10002','10003','10004','10005']:
 p,=list((root/'build'/('skill-'+code)).glob('*_blastOutMovie'+code))
 frames=sorted(p.glob('*.png'),key=lambda q:int(q.stem));counts.append(len(frames));rates.append(fps(root/'source-assets/pets/skills/image/bomb/bullet'/('bullet'+code+'.swf')))
 for scale in (1,2):
  side=48*scale;atlas=Image.new('RGBA',(8*side,((len(frames)+7)//8)*side))
  for i,f in enumerate(frames):
   im=Image.open(f).convert('RGBA');im.thumbnail((side,side),Image.Resampling.LANCZOS);atlas.paste(im,((i%8)*side+(side-im.width)//2,(i//8)*side+(side-im.height)//2))
  atlas.save(root/f'assets{scale}'/('petblast-'+code+'.png'),optimize=True)
for code in ['10005','10006','10007','10008','10009']:
 p,=list((root/'build'/('pet-flight-'+code)).glob('*_bullet'+code))
 for scale in (1,2):
  im=Image.open(p/'1.png').convert('RGBA');im.thumbnail((24*scale,24*scale),Image.Resampling.LANCZOS)
  tile=Image.new('RGBA',(24*scale,24*scale));tile.paste(im,((tile.width-im.width)//2,(tile.height-im.height)//2));tile.save(root/f'assets{scale}'/('petbullet-'+code+'.png'),optimize=True)
lines=['/** Ball and impact links from original BallList.xml and petskillinfo.xml. */','final class PetProjectileData {',' static int ball(int skill){switch(skill){']
for ball in m['balls']:
 for r in m['skills']:
  if r['NewBallID']==ball['ID']:lines.append(' case '+r['ID']+':')
 lines.append(' return '+ball['ID']+';')
lines+=[' default:return -1;}}',' static int impact(int skill){switch(ball(skill)){case 10006:return 0;case 10007:case 10009:return 1;case 10008:return 2;case 10005:return 3;default:return -1;}}',
' static final int[] COUNT={'+','.join(map(str,counts))+'}, FPS={'+','.join(map(str,rates))+'};',
' static int lifetime(int skill){int i=impact(skill);return i<0?24:(COUNT[i]*30+FPS[i]-1)/FPS[i];}','}']
for tree in ['client/src','backend/src']:Path(tree+'/PetProjectileData.java').write_text('\n'.join(lines)+'\n')
print(counts,rates)
