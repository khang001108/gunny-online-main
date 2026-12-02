"""Bake original Minotaure BPOW animation and launch slash, without gameplay changes."""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import zlib

from PIL import Image
from swf_bitmap import library, tags
from weapon_combat_assets import ROOT, pack, projectiles, trails
from weapon_native_held import unpack


def tag(kind, body):
    return (struct.pack('<H', kind << 6 | len(body)) if len(body) < 63
            else struct.pack('<HI', kind << 6 | 63, len(body))) + body


def render(path, symbol, duration, ffdec, java):
    definitions, symbols = library(path)
    sid = symbols[symbol]
    packed = path.read_bytes()
    raw = zlib.decompress(packed[8:]) if packed[:3] == b'CWS' else packed[8:]
    start = (5 + 4 * (raw[0] >> 3) + 7) // 8 + 4
    output = []
    for kind, body in tags(raw[start:]):
        if kind == 39 and struct.unpack_from('<H', body)[0] == sid:
            count = struct.unpack_from('<H', body, 2)[0]
            if count < duration:
                # The exported one-frame parent contains an animated child.
                # Repeat ShowFrame on the parent, so FFDec advances that child.
                assert count == 1
                contents = [(k, b) for k, b in tags(body[4:]) if k not in (0, 1)]
                body = (body[:2] + struct.pack('<H', duration)
                        + b''.join(tag(k, b) for k, b in contents)
                        + tag(1, b'') * duration + tag(0, b''))
        output.append(tag(kind, body))
    body = raw[:start] + b''.join(output)
    digest = hashlib.sha256(packed).hexdigest()
    folder = ROOT / f'build/minotaure-native/{symbol}-{digest[:12]}-{duration}'
    folder.mkdir(parents=True, exist_ok=True)
    swf = folder / 'timeline.swf'
    swf.write_bytes(b'FWS' + packed[3:4] + struct.pack('<I', len(body)+8) + body)
    dest = folder / 'frames'
    files = sorted(dest.rglob('*.png'), key=lambda p: int(p.stem)) if dest.exists() else []
    if len(files) != duration:
        result = subprocess.run([java, '-Djava.awt.headless=true', '-jar', str(ffdec),
            '-onerror', 'abort', '-selectid', str(sid), '-zoom', '1', '-ignorebackground',
            '-format', 'sprite:png', '-export', 'sprite', str(dest), str(swf)],
            capture_output=True, text=True, timeout=90)
        if result.returncode:
            raise RuntimeError(result.stdout+result.stderr)
        files = sorted(dest.rglob('*.png'), key=lambda p: int(p.stem))
    assert len(files) == duration
    return [Image.open(p).convert('RGBA') for p in files], dict(
        source=path.as_posix(), sha256=digest, symbol=symbol, rendered_frames=duration,
        renderer='Complete native timeline, nested animation advanced at SRC resolution')


def main():
    parser = argparse.ArgumentParser(__doc__)
    parser.add_argument('--resource', type=Path, required=True)
    parser.add_argument('--ffdec', type=Path, required=True)
    parser.add_argument('--java', default='java')
    args = parser.parse_args()
    source = args.resource / 'image/bomb/blastout/blastout671.swf'
    shots, shot_meta = render(source, 'bullet671', 3, args.ffdec, args.java)
    launch, launch_meta = render(source, 'shootMovie671', 12, args.ffdec, args.java)
    impact, impact_meta = render(args.resource / 'image/bomb/bullet/bullet671.swf',
                                  'blastOutMovie671', 51, args.ffdec, args.java)
    visible = [i for i, im in enumerate(impact) if im.getbbox()]
    chosen = [round(i*min(len(impact)-1, visible[-1]+1)/24) for i in range(25)]
    result = dict(projectile=shot_meta, launch=launch_meta, impact=impact_meta,
                  impact_source_frames=[i+1 for i in chosen], profiles={})
    for scale in (1, 2):
        path = ROOT / f'assets{scale}/weapon-combat-19.dat'
        _, _, _, cells = unpack(path, scale)
        cells[1] = projectiles(shots, 19, True, scale)
        cells[3] = trails(cells[1])
        # Full SRC-resolution explosion, visibly larger POW head, same 25 ticks.
        factor = min(124/impact[0].width, 124/impact[0].height) * scale
        cells[7] = []
        for n in chosen:
            im = impact[n].resize((round(impact[n].width*factor), round(impact[n].height*factor)), Image.Resampling.LANCZOS)
            cell = Image.new('RGBA', (128*scale, 128*scale))
            cell.alpha_composite(im, ((cell.width-im.width)//2, (cell.height-im.height)//2))
            cells[7].append(cell)
        result['profiles'][str(scale)] = pack(cells, scale, path)
        # Keep native coordinates across frames: never crop/centre each pose.
        frames = []
        for im in launch:
            im = im.resize((round(im.width*0.45*scale), round(im.height*0.45*scale)), Image.Resampling.LANCZOS)
            cell = Image.new('RGBA', (80*scale, 64*scale))
            cell.alpha_composite(im, ((cell.width-im.width)//2, (cell.height-im.height)//2))
            frames.append(cell)
        result['profiles'][str(scale)]['launch'] = pack([frames]*8, scale,
            ROOT / f'assets{scale}/minotaure-launch.dat')
    (ROOT/'source-assets/weapon-combat/minotaure-bpow.json').write_text(
        json.dumps(result, indent=2)+'\n', encoding='utf-8')
    print('Minotaure: 3 native bullet frames, 12 launch slash frames, 25 full-resolution explosion ticks')


if __name__ == '__main__':
    main()
