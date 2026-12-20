from pathlib import Path
from PIL import Image
import json
root=Path('client')
# Prefer the complete retained 27-pet source when rebuilding this checkout.
if (root/'source-assets/pets/full/catalog.json').is_file():
 from full_pet_support_assets import icons
 icons(json.loads((root/'source-assets/pets/full/catalog.json').read_text(encoding='utf-8')))
 raise SystemExit(0)
manifest=json.loads((root/'source-assets/pets/skills/manifest.json').read_text(encoding='utf-8'))
pics=sorted({int(r['Pic']) for r in manifest['skills']})
lines=['/** Original skill-to-Pic mapping from petskillinfo.xml. */','final class PetUiSkillIcons {',' static int index(int skill){switch(skill){']
for i,pic in enumerate(pics):
 for row in manifest['skills']:
  if int(row['Pic'])==pic:lines.append(' case '+row['ID']+':')
 lines.append('  return '+str(i)+';')
lines+=[' default:return -1;}}',' static final int[] PIC={'+','.join(map(str,pics))+'};','}']
(root/'src/PetUiSkillIcons.java').write_text('\n'.join(lines)+'\n',encoding='utf-8')
for pic in pics:
 source=root/'source-assets/pets/skills/image/petskill'/str(pic)/'icon.png'
 im=Image.open(source).convert('RGBA')
 for scale in (1,2):
  out=Image.new('RGBA',(14*scale,14*scale));body=im.copy();body.thumbnail(out.size,Image.Resampling.LANCZOS);out.paste(body,((out.width-body.width)//2,(out.height-body.height)//2))
  out.save(root/f'assets{scale}'/f'petui-skill-{pic}.png',optimize=True)
print('Mapped',len(manifest['skills']),'skills to',len(pics),'source icons')
