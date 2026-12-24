"""Rebuild growth, timings, skill/form icons and original WAV cues for all 27 pets.
Run after full_pet_animation_assets.py and pack_full_pet_atlases.py.
No web/runtime dependency: retained PC XML/PNG/SWF are the inputs.
"""
import argparse, audioop, io, json, re, subprocess, wave
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
RAW=ROOT/'source-assets/pets/full'
EXPORT=ROOT/'build/full-pet-export'
def ar(v):return '{'+','.join(ar(x) if isinstance(x,list) else str(x) for x in v)+'}'
def shared(name,text):
 for folder in ((ROOT/'src',) if name=='PetFullSounds.java' else (ROOT/'src',ROOT.parent/'backend/src')):(folder/name).write_text(text,encoding='utf-8')
def growth(cat):
 legacy=(ROOT/'src/PetGrowth.java').read_text(encoding='utf-8')
 saved={key:json.loads(re.search(key+r'=(.*?);',legacy)[1].replace('{','[').replace('}',']')) for key in ('BASE','GROW')}
 result={key:[] for key in saved}
 for i,f in enumerate(cat['families']):
  for key in result:
   stars=[]
   for star in range(1,6):
    choices=[p for p in f['templates'] if int(p['StarLevel'])==star and int(p['TemplateID'])%100==1]
    row=choices[0] if choices else f['forms'][0];actual=int(row['StarLevel']);stats=[]
    for prop in ('Blood','Attack','Defence','Agility','Luck'):
     high=int(row['High'+prop+('Grow' if key=='GROW' else '')]);low=int(high/(1.7-actual*.1));upper=high-int(high/17.1)-1;stats.append((low+upper)//2)
    if i<4 and star in (3,4):stats=saved[key][i][star-3]
    stars.append(stats)
   result[key].append(stars)
 shared('PetFullGrowth.java','/** Source midpoint properties; original four-pet rolls are preserved. */\nfinal class PetFullGrowth {\n'+''.join(' static final int[][][] '+k+'='+ar(v)+';\n' for k,v in result.items())+'}\n')
def timings(cat):
 text=(ROOT/'src/PetFullMovieData.java').read_text(encoding='utf-8')
 duration=re.search(r' static final int\[\]\[\] DURATION=.*?;',text,re.S)[0]
 actions=re.search(r' static final String\[\]\[\] ACTIONS=.*?;',text,re.S)[0]
 movies=[[int(p['GameAssetUrl'][3:])-1 for p in f['forms']] for f in cat['families']]
 shared('PetFullTimings.java','/** Source timeline durations shared by UI and authority. */\nfinal class PetFullTimings {\n static final int[][] MOVIES='+ar(movies)+';\n'+duration+'\n'+actions+'\n static int attackAction(int movie){if(ACTIONS[movie][2].startsWith("stand"))for(int i=0;i<ACTIONS[movie].length;i++)if(ACTIONS[movie][i].equals("beatA"))return i;return 2;}\n}\n')
def fit(path,size,scale):
 im=Image.open(path).convert('RGBA');im.thumbnail((size*scale,size*scale),Image.Resampling.LANCZOS);out=Image.new('RGBA',(size*scale,size*scale));out.alpha_composite(im,((out.width-im.width)//2,(out.height-im.height)//2));return out
def icons(cat):
 pics=sorted({int(s['Pic']) for s in cat['skills']});lines=['/** Original icons for all 380 source skill IDs. */','final class PetUiSkillIcons {',' static int index(int id){switch(id){']
 for n,pic in enumerate(pics):
  lines.extend(' case '+s['ID']+':' for s in cat['skills'] if int(s['Pic'])==pic);lines.append(' return '+str(n)+';')
  files=[RAW/'image/petskill'/str(pic)/'icon.png']
  if len(files)!=1:raise ValueError(('Skill source icon',pic,files))
  for scale in (1,2):fit(files[0],14,scale).save(ROOT/f'assets{scale}'/f'petui-skill-{pic}.png',optimize=True)
 lines+=[' default:return -1;}}',' static final int[] PIC='+ar(pics)+';','}']
 (ROOT/'src/PetUiSkillIcons.java').write_text('\n'.join(lines)+'\n',encoding='utf-8')
 for i,f in enumerate(cat['families']):
  if i<4:continue
  path=RAW/'image/pet'/f['forms'][0]['Pic']/'icon1.png'
  if not path.is_file():path=next(p for p in (RAW/'image/pet').rglob('icon1.png') if p.parent.name.lower()==f['forms'][0]['Pic'].lower())
  for scale in (1,2):
   for name in ('pcpet-icon-','petui-icon-'):fit(path,22,scale).save(ROOT/f'assets{scale}'/(name+str(i)+'.png'),optimize=True)
def audio():
 links=json.loads((RAW/'audio-links.json').read_text());events=[0]*65;durations={}
 for item in links['files']:
  src=ROOT.parent/Path(item['source'].replace(chr(92),'/'));dest=item['output']
  if not src.is_file():raise ValueError('Export original WAV first: '+str(src))
  with wave.open(str(src),'rb') as w:rate,channels,width,frames=w.getframerate(),w.getnchannels(),w.getsampwidth(),w.readframes(w.getnframes())
  if width==1:frames=audioop.bias(frames,1,-128)
  if width!=2:frames=audioop.lin2lin(frames,width,2)
  if channels==2:frames=audioop.tomono(frames,2,.5,.5)
  elif channels!=1:raise ValueError('Unsupported source channels')
  if rate!=22050:frames,_=audioop.ratecv(frames,2,1,rate,22050,None)
  out=io.BytesIO()
  with wave.open(out,'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(22050);w.writeframes(frames)
  for scale in (1,2):(ROOT/f'assets{scale}'/dest).write_bytes(out.getvalue())
  if dest.startswith('sfx-'):
   event=int(dest[4:-4]);events[event-600]=event;durations[event]=item['milliseconds']
 shared('PetFullSounds.java','/** Embedded source audio; silent source movies use explicit shared-game SFX fallback. */\nfinal class PetFullSounds {\n static final int[] EVENTS='+ar(events)+';\n static int event(int species,int level){if(species<4&&level<40)return PetPcCatalog.ATTACK_AUDIO[species];return EVENTS[PetFullTimings.MOVIES[species][PetPcCatalog.form(level)]];}\n static int event(int species,int level,int skill){\n  int original=event(species,level);if(original>0)return original;\n  // Silent source movies use existing game SFX, not invented pet voices.\n  if(PetCombat.basic(skill))return PetPcCatalog.ATTACK_AUDIO[0];\n  int[] elements=PetFullCombat.elements(skill);\n  for(int i=0;i<elements.length;i++)if(PetFullCombat.category(PetFullCombat.kind(PetFullCombat.spec(elements[i])))==4)return WeaponSound.SUPPORT_IMPACT;\n  return WeaponSound.PROP_ACTIVATE;\n }\n static int duration(int event){switch(event){'+''.join('case '+str(e)+':return '+str(d)+';' for e,d in sorted(durations.items()))+'default:return 200;}}\n}\n')
 from pet_attack_audio import apply
 apply()

def main():
 p=argparse.ArgumentParser();p.add_argument('--part',choices=['all','growth','timings','icons','audio'],default='all');args=p.parse_args();cat=json.loads((RAW/'catalog.json').read_text(encoding='utf-8'))
 for name,fn in [('growth',lambda:growth(cat)),('timings',lambda:timings(cat)),('icons',lambda:icons(cat)),('audio',audio)]:
  if args.part in ('all',name):fn();print('Generated',name,flush=True)
if __name__=='__main__':main()
