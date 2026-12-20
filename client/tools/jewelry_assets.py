from pathlib import Path
import json,math
from PIL import Image
root=Path('client');base=root/'source-assets/jewelry';data=json.loads((base/'catalog.json').read_text(encoding='utf-8'));items=data['items']
icons=sorted({(x['category'],r['Pic']) for x in items for r in x['levels'].values()})
iconids={v:i for i,v in enumerate(icons)}
for (cat,pic),i in iconids.items():
 folder={8:'armlet',9:'ring',14:'necklace'}[cat];im=Image.open(base/'raw'/folder/(pic+'.png')).convert('RGBA')
 for scale in (1,2):
  tile=Image.new('RGBA',(22*scale,22*scale));small=im.copy();small.thumbnail(tile.size,Image.Resampling.LANCZOS);tile.paste(small,((tile.width-small.width)//2,(tile.height-small.height)//2));tile.save(root/f'assets{scale}'/f'jewelry-{i}.png',optimize=True)
rows=[];picrows=[]
for x in items:
 levels={int(k):v for k,v in x['levels'].items()};stats=[];pics=[];prev=None;previousPic=None;anchor=None;anchorRank=0
 for rank in range(16):
  if rank in levels:
   r=levels[rank];prev=[int(r[k]) for k in ['Attack','Defence','Agility','Luck']]+[int(r['Property1']) if x['category']==14 else 0];previousPic=iconids[(x['category'],r['Pic'])];anchor=prev[:];anchorRank=rank
  else:prev=[v*110**(rank-anchorRank)//100**(rank-anchorRank) for v in anchor]
  stats.extend(prev);pics.append(previousPic)
 rows.append(stats);picrows.append(pics)
def arr(a):return '{'+','.join(map(str,a))+'}'
lines=['/** Original SRC jewelry. Higher missing ranks grow 10% per rank for the Java +15 rule. */','final class JewelryCatalog {',' static final int COUNT='+str(len(items))+';']
for name,a in [('IDS',[int(x['TemplateID']) for x in items]),('CAT',[x['category'] for x in items]),('PRICE',[x['price'] for x in items]),('LEVEL',[int(x['NeedLevel']) for x in items])]:lines.append(' static final int[] '+name+'='+arr(a)+';')
lines+=[' static final String[] NAMES={'+','.join(json.dumps(x['Name'].strip(),ensure_ascii=False) for x in items)+'};',' static final int[][] ICON={'+','.join(arr(x) for x in picrows)+'};',' static int index(int id){for(int i=0;i<COUNT;i++)if(IDS[i]==id)return i;return -1;}',' static int stat(int item,int rank,int s){if(item<0||item>=COUNT||rank<0||rank>15||s<0||s>4)return 0;int n=(item%10)*80+rank*5+s;switch(item/10){']
for i in range((len(items)+9)//10):lines.append(' case '+str(i)+':return JewelryStats'+str(i)+'.DATA[n];')
lines+=[' default:return 0;}}','}']
text='\n'.join(lines)+'\n'
for d in [root/'src',Path('backend/src')]:
 (d/'JewelryCatalog.java').write_text(text,encoding='utf-8')
 for start in range(0,len(items),10):
  values=sum(rows[start:start+10],[]);i=start//10
  (d/f'JewelryStats{i}.java').write_text('final class JewelryStats'+str(i)+' {static final int[] DATA='+arr(values)+';}\n')
sqlitems=[dict(id=int(x['TemplateID']),cat=x['category'],price=x['price'],level=int(x['NeedLevel'])) for x in items]
function="CREATE OR REPLACE FUNCTION public.gunny_jewelry_item(p_id integer) RETURNS jsonb LANGUAGE sql IMMUTABLE SET search_path=public,pg_temp AS $$ SELECT value FROM jsonb_array_elements('"+json.dumps(sqlitems,separators=(',',':'))+"'::jsonb) WHERE (value->>'id')::int=p_id $$;\n"
p=Path('supabase/GUNNY-ALL.sql');s=p.read_text(encoding='utf-8');marker='-- JEWELRY CATALOG BEGIN'
if marker in s:s=s[:s.index(marker)]+s[s.index('-- JEWELRY CATALOG END')+len('-- JEWELRY CATALOG END'):]
pos=s.rfind('-- Revalidate the current bodies');assert pos>=0
s=s[:pos]+marker+'\n'+function+'-- JEWELRY CATALOG END\n'+s[pos:];p.write_text(s,encoding='utf-8')
print(len(items),'families;',len(icons),'original icons; generated ranks +0..+15')
