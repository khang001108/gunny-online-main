"""Bake safe spawn floors, including cavities, from the shipped collision masks.

No map artwork or destruction masks are changed. Run after changing map geometry.
"""
from pathlib import Path
import json
import struct

ROOT = Path(__file__).resolve().parents[2]
W, H = 600, 330


def generate(map_id):
    data = (ROOT / 'client/assets1' / f'collision{map_id}.dat').read_bytes()
    rows = [[(data[(y * W + x) >> 3] >> ((y * W + x) & 7)) & 1
             for x in range(W)] for y in range(H)]
    sums = [[0] * (W + 1)]
    for row in rows:
        last, running = sums[-1], 0
        current = [0]
        for x, value in enumerate(row):
            running += value
            current.append(last[x + 1] + running)
        sums.append(current)

    def occupied(x0, y0, x1, y1):
        return sums[y1][x1] - sums[y0][x1] - sums[y1][x0] + sums[y0][x0]

    buckets = {}
    for x in range(16, W - 15, 4):
        for y in range(40, H - 12):
            if not (rows[y][x - 2] or rows[y][x + 2]):
                continue
            if not (rows[y + 1][x - 2] or rows[y + 1][x + 2]):
                continue
            # Free head/body and feet. Slopes may rise beside the boots by 5 px.
            if occupied(x - 14, y - 38, x + 15, y - 5):
                continue
            if occupied(x - 8, max(0, y - 46), x + 9, y - 38):
                continue
            if occupied(x - 2, y - 5, x + 3, y):
                continue
            if not any(rows[yy][x - 4] for yy in range(y - 4, min(y + 5, H))):
                continue
            if not any(rows[yy][x + 4] for yy in range(y - 4, min(y + 5, H))):
                continue
            inside = bool(occupied(x - 2, 0, x + 3, max(0, y - 50)))
            bucket = (x >= W // 2, inside, y // 83)
            buckets.setdefault(bucket, []).append((x, y, inside))
    points = []
    for bucket in sorted(buckets):
        entries = buckets[bucket]
        # Uniformly retain each side, height band and cavity type, at <= 2 KiB/map.
        count = min(32, len(entries))
        points += [entries[i * len(entries) // count] for i in range(count)]
    if not points:
        raise ValueError(f'Map {map_id} has no safe spawn')
    packed = b'GSP1' + struct.pack('>H', len(points))
    packed += b''.join(struct.pack('>I', x | (y << 10) | (int(inside) << 19))
                       for x, y, inside in points)
    for directory in ('client/assets1', 'client/assets2', 'backend/assets'):
        (ROOT / directory / f'spawn{map_id}.dat').write_bytes(packed)
    return {'map': map_id, 'points': len(points),
            'inside': sum(p[2] for p in points), 'bytes': len(packed)}


if __name__ == '__main__':
    report = [generate(map_id) for map_id in range(45)]
    output = ROOT / 'client/source-assets/maps/spawns.json'
    output.write_text(json.dumps({'format': 'GSP1', 'body': [29, 38], 'hair_top': [17, 46], 'maps': report},
                                 indent=2) + '\n', encoding='utf-8')
    print(f'Baked {sum(m["points"] for m in report)} safe floors across {len(report)} maps; '
          f'{sum(m["bytes"] for m in report)} bytes per handset.')

