"""Bake the 27 user-selected PC maps, retaining existing map IDs and world size.

Run with --source-root pointing at the directory containing Resource and gunny-main.
Only new maps (12-38) are written; legacy terrain and weapon art are never touched.
"""
from pathlib import Path
import argparse
import hashlib
import json
import struct
import zlib
import xml.etree.ElementTree as ET
from PIL import Image, ImageChops

ROOT = Path(__file__).resolve().parents[1]
IDS = [1002,1007,1009,1010,1012,1030,1029,1023,1028,
       1031,1032,1034,1038,1037,1036,1039,1048,1040,
       1059,1060,1061,1064,1063,1062,1065,1066,1067]
NAMES = ['Đường bay ma quái','Olympus','Ba Tư huyền bí','Dạ đàm','Đèn lồng vàng',
         'U tịch trấn','Halloween','Lễ đường','Động Huyền Vũ','Thành hải tặc',
         'Thành Cổ','Maya hoang tàn','Ưu linh quỷ thành','Cầu vận hà','Cầu không gian',
         'Côn Luân tiên cảnh','U tịch trấn (nhỏ)','Cối xay gió','Vườn yêu','Vườn hoa',
         'Vườn linh thú','Chợ Bến Thành','Hồ Hoàn Kiếm','Vũ trụ','Ngưu lang chức nữ',
         'Hang động ngàn năm','Đại hiệp cốc']

def bits(mask):
    data = mask.tobytes()
    result = bytearray((len(data)+7)//8)
    for i, value in enumerate(data):
        if value: result[i>>3] |= 1 << (i&7)
    return bytes(result)

def pc_mask(path):
    raw = path.read_bytes()
    w,h = struct.unpack('<ii',raw[:8])
    return Image.frombytes('1',(w,h),raw[8:],'raw','1',w//8+1).convert('L')

def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source-root',type=Path,required=True)
    args = parser.parse_args()
    src = args.source_root
    xml = src/'gunny-main/Tank.Request/LoadMapsItems.xml'
    metadata = {int(e.attrib['ID']):e.attrib for e in ET.fromstring(zlib.decompress(xml.read_bytes())).iter() if 'ID' in e.attrib}
    entries = []
    for game,(pc,name) in enumerate(zip(IDS,NAMES),12):
        info = metadata[pc]
        if not info.get('ForePic') or info.get('DeadPic'):
            raise ValueError('Selection must contain only destructible foreground: '+str(pc))
        folder = src/'Resource/image/map'/str(pc)
        image = folder/'fore.png'
        physical = src/'gunny-main/Fighting.Service/bin/Debug/net48/map'/str(pc)/'fore.map'
        fore = Image.open(image).convert('RGBA')
        mask = pc_mask(physical)
        if fore.size != mask.size or ImageChops.difference(mask,fore.getchannel('A').point(lambda a:255 if a>100 else 0)).getbbox():
            raise ValueError('PC image/physics mismatch: '+str(pc))
        mask = mask.resize((600,330),Image.Resampling.NEAREST)
        collision = bits(mask)
        hard = bytes(len(collision))
        background = src/'Resource/image/map'/str(info.get('BackPic') or pc)/'back.jpg'
        if not background.exists(): background = folder/'back.jpg'
        bg = Image.open(background).convert('RGB')
        entry = dict(map=game,pc_id=pc,name=name,world_size=[600,330],pc_size=list(fore.size),diggable=True,
                     source_fore_sha256=sha(image),source_physics_sha256=sha(physical),source_background_sha256=sha(background),
                     collision_sha256=hashlib.sha256(collision).hexdigest())
        for scale in (1,2):
            out = ROOT/f'assets{scale}'
            out.mkdir(exist_ok=True)
            land = fore.resize((600*scale,330*scale),Image.Resampling.LANCZOS)
            land.putalpha(mask.resize(land.size,Image.Resampling.NEAREST))
            land.save(out/f'land{game}.png',optimize=True)
            bg.resize((400*scale,300*scale),Image.Resampling.LANCZOS).crop((40*scale,30*scale,360*scale,270*scale)).save(out/f'bg{game}.png',optimize=True)
            for kind,data in [('collision',collision),('hard',hard)]: (out/f'{kind}{game}.dat').write_bytes(data)
            preview = bg.resize(land.size,Image.Resampling.LANCZOS).convert('RGBA')
            preview.alpha_composite(land)
            # Match the existing room/picker image dimensions and naming convention.
            preview.convert('RGB').resize((88*scale,32*scale),Image.Resampling.LANCZOS).save(out/f'map-banner-{game+1}.png',optimize=True)
            preview.convert('RGB').resize((94*scale,39*scale),Image.Resampling.LANCZOS).save(out/f'room-map{game}.png',optimize=True)
            if scale==1:
                backend = ROOT.parent/'backend/assets'
                (backend/f'land{game}.png').write_bytes((out/f'land{game}.png').read_bytes())
                for kind,data in [('collision',collision),('hard',hard)]: (backend/f'{kind}{game}.dat').write_bytes(data)
        entry['scaled_sha256'] = sha(ROOT/f'assets1/land{game}.png')
        entries.append(entry)
    path = ROOT/'source-assets/maps/manifest.json'
    manifest = json.loads(path.read_text(encoding='utf-8'))
    changed = {e['map'] for e in entries}
    manifest['maps'] = sorted([x for x in manifest['maps'] if x['map'] not in changed]+entries,key=lambda e:e['map'])
    manifest['selected_pc_maps'] = IDS
    path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('Prepared 27 PC maps, IDs 12-38, 600x330 world, E72 1x / E6 2x.')

if __name__=='__main__': main()
