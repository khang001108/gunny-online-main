"""Import verified PC foreground + immutable terrain at the existing world size.

The matching small PC layouts are used for cactus and Mộc Diệp because their
image alpha and server physics agree exactly. Existing map IDs remain stable.
"""
from pathlib import Path
import argparse, hashlib, json, zlib
import xml.etree.ElementTree as ET
from PIL import Image, ImageChops
from selected_pc_maps import ROOT, pc_mask, bits, sha

MAPS=[(4,1053,'Mộc Diệp Trấn'),(39,1072,'Boong tàu'),(40,1003,'Công trường'),
      (41,1050,'Xương rồng viễn tây'),(42,1014,'Bờ biển ngà'),
      (43,1026,'Xe lửa'),(44,1027,'Thần miếu')]

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source-root',type=Path,required=True)
    args=parser.parse_args(); src=args.source_root
    metadata={int(e.attrib['ID']):e.attrib for e in ET.fromstring(zlib.decompress((src/'gunny-main/Tank.Request/LoadMapsItems.xml').read_bytes())).iter() if 'ID' in e.attrib}
    entries=[]
    for game,pc,name in MAPS:
        info=metadata[pc]; folder=src/'Resource/image/map'/str(pc)
        size=(int(info['ForegroundWidth']),int(info['ForegroundHeight']))
        canvas=Image.new('RGBA',size); masks={}; sources={}
        for layer,key in [('dead','DeadPic'),('fore','ForePic')]:
            mask=Image.new('L',size)
            if info.get(key):
                art_path=folder/(info[key]+'.png')
                phy_path=src/'gunny-main/Fighting.Service/bin/Debug/net48/map'/str(pc)/(layer+'.map')
                art=Image.open(art_path).convert('RGBA'); mask=pc_mask(phy_path)
                if art.size!=size or mask.size!=size or ImageChops.difference(mask,art.getchannel('A').point(lambda v:255 if v>100 else 0)).getbbox():
                    raise ValueError('PC image/physics mismatch: '+str(pc)+' '+layer)
                canvas.alpha_composite(art)
                sources[layer]=dict(image_sha256=sha(art_path),physics_sha256=sha(phy_path))
            masks[layer]=mask.resize((600,330),Image.Resampling.NEAREST)
        solid=ImageChops.lighter(masks['fore'],masks['dead'])
        collision=bits(solid); hard=bits(masks['dead'])
        soft=ImageChops.subtract(masks['fore'],masks['dead']).histogram()[255]
        status='no_dig' if not soft else 'mixed' if any(hard) else 'dig'
        bg_path=folder/(info['BackPic']+'.jpg');bg=Image.open(bg_path).convert('RGB')
        for scale in (1,2):
            out=ROOT/f'assets{scale}';land=canvas.resize((600*scale,330*scale),Image.Resampling.LANCZOS)
            land.putalpha(solid.resize(land.size,Image.Resampling.NEAREST))
            land.save(out/f'land{game}.png',optimize=True)
            bg.resize((400*scale,300*scale),Image.Resampling.LANCZOS).crop((40*scale,30*scale,360*scale,270*scale)).save(out/f'bg{game}.png',optimize=True)
            for kind,data in [('collision',collision),('hard',hard)]: (out/f'{kind}{game}.dat').write_bytes(data)
            preview=bg.resize(land.size,Image.Resampling.LANCZOS).convert('RGBA');preview.alpha_composite(land)
            for stem,w,h in [(f'map-banner-{game+1}',88,32),(f'room-map{game}',94,39)]:
                preview.convert('RGB').resize((w*scale,h*scale),Image.Resampling.LANCZOS).save(out/(stem+'.png'),optimize=True)
            if scale==1:
                backend=ROOT.parent/'backend/assets'
                for kind,ext in [('land','png'),('collision','dat'),('hard','dat')]: (backend/f'{kind}{game}.{ext}').write_bytes((out/f'{kind}{game}.{ext}').read_bytes())
        entries.append(dict(map=game,pc_id=pc,name=name,world_size=[600,330],pc_size=list(size),
                            destruction=status,diggable=bool(soft),source_layers=sources,source_background_sha256=sha(bg_path),
                            collision_sha256=hashlib.sha256(collision).hexdigest(),hard_sha256=hashlib.sha256(hard).hexdigest(),
                            scaled_sha256=sha(ROOT/f'assets1/land{game}.png')))
    path=ROOT/'source-assets/maps/manifest.json';manifest=json.loads(path.read_text(encoding='utf-8'))
    changed={e['map'] for e in entries}
    manifest['maps']=sorted([e for e in manifest['maps'] if e['map'] not in changed]+entries,key=lambda e:e['map'])
    path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('Prepared six additional maps and corrected mixed Moc Diep terrain; Halloween already present.')

if __name__=='__main__': main()
