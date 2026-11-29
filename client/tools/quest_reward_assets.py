"""Pack the selected native EXP, envelopes, chests and toolbar switch for both phones/admin."""
from pathlib import Path
from PIL import Image
import argparse

ART = ['exp'+str(n) for n in range(1,6)] + ['RedPackage'] + ['redpackage'+str(n) for n in range(1,6)] + ['haidao'] + ['package'+str(n) for n in range(1,15)] + ['rollout']

def pack(resource, switch, root):
    admin=root/'public/admin/art/quests';admin.mkdir(parents=True,exist_ok=True)
    images=[Image.open(resource/name/'icon.png').convert('RGBA') for name in ART]
    mode=Image.open(switch).convert('RGBA')
    for name,im in zip(ART,images):im.save(admin/(name+'.png'),optimize=True)
    for scale in (1,2):
        atlas=Image.new('RGBA',(22*len(images)*scale,22*scale))
        for i,src in enumerate(images):
            im=src.copy();im.thumbnail((22*scale,22*scale),Image.Resampling.LANCZOS)
            atlas.alpha_composite(im,(i*22*scale+(22*scale-im.width)//2,(22*scale-im.height)//2))
        atlas.save(root/f'client/assets{scale}/quest-gifts.png',optimize=True)
        im=mode.copy();im.thumbnail((19*scale,19*scale),Image.Resampling.LANCZOS)
        out=Image.new('RGBA',(19*scale,19*scale));out.alpha_composite(im,((19*scale-im.width)//2,(19*scale-im.height)//2))
        out.save(root/f'client/assets{scale}/mode-switch.png',optimize=True)

if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--resource',type=Path,required=True);p.add_argument('--switch',type=Path,required=True)
    a=p.parse_args();pack(a.resource,a.switch,Path(__file__).resolve().parents[2])
