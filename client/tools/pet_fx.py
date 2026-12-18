from pathlib import Path
from PIL import Image
import subprocess,sys
root=Path(__file__).resolve().parents[1]
for code,count,w,h in [('001',18,48,42),('018',54,48,36),('032',15,72,60)]:
    out=root/'build'/('fx'+code)
    if len(sys.argv)>1:
        subprocess.run(['java','-jar',sys.argv[1],'-format','sprite:png','-export','sprite',str(out),str(root.parent/'pet-reference/raw-swf'/('effect'+code+'.swf'))],check=True)
    src,=out.glob('*_asset.game.skill.effect.effect'+code)
    assert len(list(src.glob('*.png')))==count
    for scale in (1,2):
        atlas=Image.new('RGBA',(6*w*scale,((count+5)//6)*h*scale))
        for i in range(count):
            frame=Image.open(src/f'{i+1}.png').convert('RGBA')
            frame.thumbnail((w*scale,h*scale),Image.Resampling.LANCZOS)
            atlas.paste(frame,((i%6)*w*scale+(w*scale-frame.width)//2,(i//6)*h*scale+(h*scale-frame.height)//2))
        assert atlas.getbbox()
        atlas.save(root/f'assets{scale}'/f'petfx-{code}.png',optimize=True)
