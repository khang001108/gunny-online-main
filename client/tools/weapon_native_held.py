"""Restore enlarged held weapons directly from SRC, retaining calibrated poses.

First import: --calibrate records the current pose bounds and finds the source
orientation. Subsequent runs use the saved transforms, never upscale old atlases.
Only HELD sections are replaced; projectile, trail and impact pixels are retained.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import struct

from PIL import Image, ImageChops, ImageStat
from swf_bitmap import library, bitmap_refs, bitmap
from weapon_combat_assets import ROOT, pack

WEAPONS = {2: 341, 9: 'electricbar', 10: 20, 11: 'bow',
           13: 361, 17: 'bazooka', 19: 661}
CONFIG = ROOT / 'config/Weapon-Native-Held.json'


def unpack(path, scale):
    stream = io.BytesIO(path.read_bytes())
    assert stream.read(5) == b'GWC1\x08'
    sections = []
    for _ in range(8):
        n, = struct.unpack('>H', stream.read(2))
        sections.append(struct.unpack('>' + 'H' * n, stream.read(n * 2)))
    n, = struct.unpack('>H', stream.read(2))
    regions = [struct.unpack('>6h', stream.read(12)) for _ in range(n)]
    atlas = Image.open(io.BytesIO(stream.read())).convert('RGBA')
    # A common canvas keeps each original pivot, including off-centre gun grips.
    side = 256 * scale
    cells = []
    for section in sections:
        frames = []
        for index in section:
            x, y, w, h, dx, dy = regions[index]
            cell = Image.new('RGBA', (side, side))
            if w and h:
                assert -128 <= dx and -128 <= dy and dx+w <= 128 and dy+h <= 128
                cell.alpha_composite(atlas.crop((x*scale, y*scale, (x+w)*scale, (y+h)*scale)),
                                     ((128+dx)*scale, (128+dy)*scale))
            frames.append(cell)
        cells.append(frames)
    return sections, regions, atlas, cells


def native(resource, value):
    if isinstance(value, int):
        path = resource / f'image/bomb/blastout/blastout{value}.swf'
        defs, symbols = library(path)
        refs = bitmap_refs(symbols[f'bullet{value}'], defs)
        image = bitmap(defs[refs[0]])
        meta = dict(source=path.relative_to(resource).as_posix(), bitmap_id=refs[0])
    else:
        path = resource / f'image/arm/{value}/1/0/show.png'
        image = Image.open(path).convert('RGBA')
        meta = dict(source=path.relative_to(resource).as_posix())
    meta['sha256'] = hashlib.sha256(path.read_bytes()).hexdigest()
    return image.crop(image.getbbox()), meta


def rotated(source, angle, flip):
    if flip:
        source = source.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    image = source.rotate(angle, Image.Resampling.BICUBIC, expand=True)
    return image.crop(image.getbbox())


def comparable(image):
    return image.resize((28, 28), Image.Resampling.LANCZOS).convert('RGBa')


def fit(source, target):
    expected = comparable(target)
    def score(angle, flip):
        actual = comparable(rotated(source, angle, flip))
        diff = ImageStat.Stat(ImageChops.difference(actual, expected))
        return sum(v*v for v in diff.rms)
    # Fit colour and alpha together, so a symmetric blade cannot flip the grip.
    best = min((score(a, f), a, f) for f in (False, True) for a in range(0, 360, 3))
    best = min((score(a % 360, best[2]), a % 360, best[2]) for a in range(best[1]-3, best[1]+4))
    return dict(angle=best[1], flip=best[2], fit_error=round(best[0], 2))


def main():
    parser = argparse.ArgumentParser(__doc__)
    parser.add_argument('--resource', type=Path, required=True)
    parser.add_argument('--calibrate', action='store_true')
    args = parser.parse_args()
    config = dict(format='native-held/1', weapons={}) if args.calibrate else json.loads(CONFIG.read_text())
    for weapon, value in WEAPONS.items():
        source, meta = native(args.resource, value)
        entry = config['weapons'].setdefault(str(weapon), dict(native=meta, profiles={}))
        assert entry['native'] == meta, 'SRC changed; inspect before regenerating'
        for scale in (1, 2):
            path = ROOT / f'assets{scale}/weapon-combat-{weapon}.dat'
            sections, regions, atlas, cells = unpack(path, scale)
            if args.calibrate:
                records, cache = [], {}
                for section in sections[4:6]:
                    frames = []
                    for index in section:
                        if index not in cache:
                            x, y, w, h, dx, dy = regions[index]
                            target = atlas.crop((x*scale, y*scale, (x+w)*scale, (y+h)*scale))
                            box = target.getbbox()
                            assert box
                            # Retain the exact existing logical grip and extent.
                            transform = fit(source, target)
                            transform.update(bounds=[w, h, dx, dy])
                            cache[index] = transform
                        frames.append(cache[index])
                    records.append(frames)
                entry['profiles'][str(scale)] = records
            for section, records in zip((4, 5), entry['profiles'][str(scale)]):
                assert len(records) == len(cells[section])
                for i, transform in enumerate(records):
                    w, h, dx, dy = transform['bounds']
                    image = rotated(source, transform['angle'], transform['flip'])
                    # Rotation happens at SRC resolution, then one final downsample.
                    image = image.resize((w*scale, h*scale), Image.Resampling.LANCZOS)
                    cell = Image.new('RGBA', (256*scale, 256*scale))
                    cell.alpha_composite(image, ((128+dx)*scale, (128+dy)*scale))
                    cells[section][i] = cell
            pack(cells, scale, path)
            print(f'Native held weapon {weapon}, scale {scale}; original {len(cells[4])}/{len(cells[5])} poses retained', flush=True)
    if args.calibrate:
        CONFIG.write_text(json.dumps(config, ensure_ascii=False, separators=(',', ':'))+'\n', encoding='utf-8')


if __name__ == '__main__':
    main()
