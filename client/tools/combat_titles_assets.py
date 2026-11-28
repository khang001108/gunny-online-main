"""Export original Flash title bitmaps; bake handset sizes before packaging."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
TITLES = [(1, 65, 7, 'Đòn chí mạng'), (2, 157, 3, 'Siêu chuẩn'),
          (3, 200, 1, 'Vua bắn ngược'), (4, 282, 2, 'Hạt nhân thần chưởng'),
          (5, 38, 4, 'Tức nước vỡ bờ'), (6, 185, 5, 'Kỹ thuật siêu phàm')]

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--swf', type=Path, required=True)
    parser.add_argument('--ffdec', type=Path, required=True)
    parser.add_argument('--exported', type=Path, help='Optional existing JPEXS exports')
    args = parser.parse_args()
    manifest = {'source': 'Source Flash/FlashSV1/ui/vietnam/swf/game.swf',
                'source_sha256': hashlib.sha256(args.swf.read_bytes()).hexdigest(),
                'note': 'Original achiev7 artwork spells Đòn trí mạng; preserved unchanged.', 'titles': []}
    with tempfile.TemporaryDirectory() as temporary:
        exported = args.exported or Path(temporary)
        if not args.exported:
            subprocess.run(['java', '-Djava.awt.headless=true', '-jar', str(args.ffdec),
                            '-onerror', 'abort', '-selectid', ','.join(str(row[1]) for row in TITLES),
                            '-format', 'image:png', '-export', 'image', str(exported), str(args.swf)], check=True)
        for title, bitmap, symbol, name in TITLES:
            source = exported / f'{bitmap}_asset.game.achiev{symbol}.png'
            original = Image.open(source).convert('RGBA')
            item = {'id': title, 'name': name, 'symbol': f'asset.game.achiev{symbol}',
                    'bitmap': bitmap, 'original_size': original.size,
                    'export_sha256': hashlib.sha256(source.read_bytes()).hexdigest(), 'assets': []}
            for scale in (1, 2):
                width = 176 * scale
                height = round(original.height * width / original.width)
                image = original.resize((width, height), Image.Resampling.LANCZOS)
                target = ROOT / f'assets{scale}' / f'combat-title-{title}.png'
                image.save(target, optimize=True)
                item['assets'].append({'path': str(target.relative_to(ROOT)).replace('\\', '/'),
                                       'size': image.size, 'sha256': hashlib.sha256(target.read_bytes()).hexdigest()})
            manifest['titles'].append(item)
    target = ROOT / 'source-assets/combat-titles/manifest.json'
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print('Prepared six native titles for E72/E6.')

if __name__ == '__main__':
    main()
