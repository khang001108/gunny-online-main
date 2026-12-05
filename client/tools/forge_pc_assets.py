"""Rebuild the original PC forge bitmaps; no generated or relabelled item icons."""
from pathlib import Path
import hashlib
import json
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'source-assets/forge-pc'

def framed_panel(original, texture, size, scale):
    """Use the function's own PC rim, including its coloured inner edge."""
    width, height = size
    edge = 4 * scale
    out = ImageOps.fit(texture, size, method=Image.Resampling.LANCZOS)
    ow, oh = original.size
    strip = 10
    # The source's left edge has a tab notch. Mirror its intact right rim
    # for a closed panel; all four original corners remain unchanged.
    right = original.crop((ow-strip, strip, ow, oh-strip))
    out.paste(right.resize((edge, height-2*edge), Image.Resampling.LANCZOS), (width-edge, edge))
    out.paste(ImageOps.mirror(right).resize((edge, height-2*edge), Image.Resampling.LANCZOS), (0, edge))
    for src, box in [
        ((strip,0,ow-strip,strip),(edge,0,width-edge,edge)),
        ((strip,oh-strip,ow-strip,oh),(edge,height-edge,width-edge,height)),
        ((0,0,strip,strip),(0,0,edge,edge)),
        ((ow-strip,0,ow,strip),(width-edge,0,width,edge)),
        ((0,oh-strip,strip,oh),(0,height-edge,edge,height)),
        ((ow-strip,oh-strip,ow,oh),(width-edge,height-edge,width,height))]:
        x,y,x2,y2=box
        out.paste(original.crop(src).resize((x2-x,y2-y),Image.Resampling.LANCZOS),(x,y))
    return out

def main():
    manifest = json.loads((SOURCE / 'manifest.json').read_text(encoding='utf-8'))
    for item in manifest['assets']:
        path = SOURCE / 'originals' / item['original']
        if hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
            raise ValueError('Original asset changed: ' + str(path))
        image = Image.open(path).convert('RGBA')
        if item['crop']:
            image = image.crop(item['crop'])
        if item.get('rotate'):
            image = image.rotate(item['rotate'], expand=True)
        width, height = item['logicalSize']
        for scale in (1, 2):
            size=(width * scale, height * scale)
            if item.get('preserveAspect'):
                art=ImageOps.contain(image,size,method=Image.Resampling.LANCZOS)
                output=Image.new('RGBA',size)
                output.paste(art,((size[0]-art.width)//2,(size[1]-art.height)//2))
            else:
                output=image.resize(size,Image.Resampling.LANCZOS)
            output.save(ROOT / ('assets' + str(scale)) / item['asset'])
    for item in manifest.get('panelSkins', []):
        path = SOURCE / 'originals' / item['original']
        if hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
            raise ValueError('Original panel source changed: ' + str(path))
        original = Image.open(path).convert('RGBA')
        image = original.crop(item['crop'])
        width, height = item['logicalSize']
        for scale in (1, 2):
            output=framed_panel(original, image, (width * scale, height * scale),scale)
            if item.get('recipe'):
                recipe=item['recipe'];art=original.crop(recipe['crop'])
                w=recipe['width']*scale;h=round(art.height*w/art.width)
                art=art.resize((w,h),Image.Resampling.LANCZOS)
                output.paste(art,((width*scale-w)//2,recipe['top']*scale))
            output.save(ROOT / ('assets' + str(scale)) / item['asset'])
    print('Verified and rebuilt original PC forge assets at both native pixel sizes.')

if __name__ == '__main__':
    main()
