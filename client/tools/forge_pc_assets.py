"""Rebuild the original PC forge bitmaps; no generated or relabelled item icons."""
from pathlib import Path
import hashlib
import json
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'source-assets/forge-pc'

def main():
    manifest = json.loads((SOURCE / 'manifest.json').read_text(encoding='utf-8'))
    for item in manifest['assets']:
        path = SOURCE / 'originals' / item['original']
        if hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
            raise ValueError('Original asset changed: ' + str(path))
        image = Image.open(path).convert('RGBA')
        if item['crop']:
            image = image.crop(item['crop'])
        width, height = item['logicalSize']
        for scale in (1, 2):
            image.resize((width * scale, height * scale), Image.Resampling.LANCZOS).save(
                ROOT / ('assets' + str(scale)) / item['asset'])
    for item in manifest.get('panelSkins', []):
        path = SOURCE / 'originals' / item['original']
        if hashlib.sha256(path.read_bytes()).hexdigest() != item['sha256']:
            raise ValueError('Original panel source changed: ' + str(path))
        image = Image.open(path).convert('RGBA').crop(item['crop'])
        width, height = item['logicalSize']
        for scale in (1, 2):
            ImageOps.fit(image, (width * scale, height * scale),
                         method=Image.Resampling.LANCZOS).save(
                ROOT / ('assets' + str(scale)) / item['asset'])
    print('Verified and rebuilt original PC forge assets at both native pixel sizes.')

if __name__ == '__main__':
    main()
