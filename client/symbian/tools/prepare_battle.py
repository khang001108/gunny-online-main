"""Lossless E6 map strips and GPU pages from existing weapon/hero resources."""
import hashlib
import io
import struct
from PIL import Image

MAPS=(0,1,40)
WEAPONS=tuple(w for w in range(20) if w!=6)

def build_assets(jar,out,manifest):
    def save(name,data,source=None):
        (out/name).write_bytes(data)
        info={'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
        if source:info['source']=source
        if name.endswith('.png'):
            image=Image.open(io.BytesIO(data));info.update(width=image.width,height=image.height)
        manifest['files'][name]=info
    def png(name,image,source):
        buffer=io.BytesIO();image.save(buffer,format='PNG')
        encoded=buffer.getvalue()
        if Image.open(io.BytesIO(encoded)).convert('RGBA').tobytes()!=image.convert('RGBA').tobytes():
            raise ValueError('Lossless pixel verification failed: '+name)
        save(name,encoded,source)
    for map_id in MAPS:
        for name in (f'bg{map_id}.png',f'collision{map_id}.dat',f'hard{map_id}.dat',f'spawn{map_id}.dat'):
            save(name,jar.read(name))
        name=f'land{map_id}.png';image=Image.open(io.BytesIO(jar.read(name))).convert('RGBA')
        if image.size!=(1200,660):raise ValueError('Unexpected E6 terrain dimensions')
        for tile in range(10):png(f'land{map_id}-{tile}.png',image.crop((tile*120,0,(tile+1)*120,660)),name)
    for sex in (0,1):
        name=f'hero{sex}.png';image=Image.open(io.BytesIO(jar.read(name))).convert('RGBA')
        if image.size!=(1728,80):raise ValueError('Unexpected E6 hero atlas')
        page=Image.new('RGBA',(1024,160))
        for frame in range(27):page.paste(image.crop((frame*64,0,(frame+1)*64,80)),(frame%16*64,frame//16*80))
        png(f'hero-native-{sex}.png',page,name)
        png(f'hero-idle-{sex}.png',image.crop((0,0,64,80)),name)
    for weapon in WEAPONS:
        name=f'weapon-combat-{weapon}.dat';data=jar.read(name);pos=5
        if data[:5]!=b'GWC1\x08':raise ValueError('Invalid weapon pack')
        sections=[]
        for unused in range(8):
            count=struct.unpack_from('>H',data,pos)[0];pos+=2
            sections.append(list(struct.unpack_from('>'+str(count)+'H',data,pos)));pos+=count*2
        count=struct.unpack_from('>H',data,pos)[0];pos+=2
        regions=[struct.unpack_from('>6h',data,pos+i*12) for i in range(count)];pos+=count*12
        atlas=Image.open(io.BytesIO(data[pos:])).convert('RGBA')
        page_names=[];native_regions=[];native_sections=[None]*8
        for mode in range(2):
            indices=sorted({region for section in range(mode,8,2) for region in sections[section]})
            page=Image.new('RGBA',(1024,1024));page_id=len(page_names);x=y=row_h=used_w=used_h=0;remap={}
            def finish():
                page_name=f'weapon{weapon}-{mode}-{len(page_names)}'
                page_names.append(page_name)
                png(page_name+'.png',page.crop((0,0,max(1,used_w),max(1,used_h))),name)
            for index in indices:
                sx,sy,w,h,dx,dy=(v*2 for v in regions[index])
                if w<0 or h<0 or w>1024 or h>1024:raise ValueError('Oversized weapon region')
                if x+w>1024:x=0;y+=row_h+2;row_h=0
                if y+h>1024:
                    finish();page=Image.new('RGBA',(1024,1024));page_id=len(page_names);x=y=row_h=used_w=used_h=0
                remap[index]=len(native_regions)
                native_regions.append((page_id,x,y,w,h,dx,dy))
                if w and h:
                    crop=atlas.crop((sx,sy,sx+w,sy+h));page.paste(crop,(x,y))
                    if page.crop((x,y,x+w,y+h)).tobytes()!=crop.tobytes():raise ValueError('Weapon crop changed')
                used_w=max(used_w,x+w);used_h=max(used_h,y+h);row_h=max(row_h,h);x+=w+2
            finish()
            for section in range(mode,8,2):native_sections[section]=[remap[v] for v in sections[section]]
        metadata=bytearray(b'GNA1'+struct.pack('>H',len(page_names)))
        for page_name in page_names:
            encoded=page_name.encode('ascii');metadata+=struct.pack('>H',len(encoded))+encoded
        for section in native_sections:metadata+=struct.pack('>H',len(section))+struct.pack('>'+str(len(section))+'H',*section)
        metadata+=struct.pack('>H',len(native_regions))
        for region in native_regions:metadata+=struct.pack('>5H2h',*region)
        save(f'weapon-native-{weapon}.dat',metadata,name)
    manifest['battle']={'maps':MAPS,'weapons':WEAPONS,'scale':2,'world':[600,330],
                        'note':'Lossless crops/repacking only; all source region pixels retained.'}
