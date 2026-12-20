"""Render original pet timelines with their labels, frame rates and sounds retained.

Intermediate exports stay in build. Retained SWFs make every export reproducible.
"""
import argparse
import concurrent.futures
import json
from pathlib import Path
import struct
import subprocess
import zlib
from swf_bitmap import library, tags

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / 'source-assets/pets/full/image/gameasset'
OUT = ROOT / 'build/full-pet-export'


def inspect(path):
    definitions, symbols = library(path)
    name = 'pet.asset.game.' + path.stem
    ident = symbols[name]
    kind, body = definitions[ident]
    if kind != 39:
        raise ValueError('Missing source root sprite: ' + name)
    frame, labels, sounds = 1, [], []
    for kind, data in tags(body[4:]):
        if kind == 1:
            frame += 1
        elif kind == 43:
            labels.append(dict(frame=frame, name=data.split(b'\0')[0].decode()))
        elif kind == 15:
            sounds.append(dict(frame=frame, id=struct.unpack_from('<H', data)[0]))
    data = path.read_bytes()
    data = zlib.decompress(data[8:]) if data[:3] == b'CWS' else data[8:]
    offset = (5 + 4 * (data[0] >> 3) + 7) // 8
    rate = struct.unpack_from('<H', data, offset)[0] / 256
    return dict(movie=path.stem, symbol=name, id=ident, count=frame - 1, fps=rate, labels=labels, sounds=sounds)


def export(path, ffdec):
    info = inspect(path)
    target = OUT / path.stem
    target.mkdir(parents=True, exist_ok=True)
    stamp = target / 'timeline.json'
    existing = list(target.glob('*_' + info['symbol']))
    complete = bool(existing and len(list(existing[0].glob('*.png'))) == info['count'])
    log = target / 'export.log'
    with log.open('wb') as output:
        if not complete:
            subprocess.run(['java', '-Xmx512m', '-jar', str(ffdec), '-selectid', str(info['id']),
                            '-format', 'sprite:png', '-export', 'sprite', str(target), str(path)],
                           stdout=output, stderr=subprocess.STDOUT, check=True)
        audio = target / 'audio'
        if not (audio / 'complete.json').is_file():
            audio.mkdir(exist_ok=True)
            subprocess.run(['java', '-Xmx256m', '-jar', str(ffdec), '-format', 'sound:wav',
                            '-export', 'sound', str(audio), str(path)],
                           stdout=output, stderr=subprocess.STDOUT, check=True)
            (audio / 'complete.json').write_text('{}')
    stamp.write_text(json.dumps(info, indent=2), encoding='utf-8')
    print('Original timeline', path.stem, info['count'], 'frames', flush=True)
    return info


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--ffdec', type=Path, required=True)
    parser.add_argument('--workers', type=int, default=2)
    args = parser.parse_args()
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        movies = list(pool.map(lambda p: export(p, args.ffdec), sorted(RAW.glob('*.swf'))))
    (OUT / 'timelines.json').write_text(json.dumps(movies, indent=2), encoding='utf-8')
    print('PASS complete original timelines:', len(movies), flush=True)


if __name__ == '__main__':
    main()
