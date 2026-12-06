"""Bake 125% native map geometry for both server and handset clients."""
from pathlib import Path
import hashlib
import io
import json
import zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
NATIVE = ROOT / 'source-assets/maps/native'
NATIVE.mkdir(parents=True, exist_ok=True)
WIDTH, HEIGHT = 600, 330

def bits(image):
    data = image.tobytes()
    result = bytearray((len(data) + 7) // 8)
    for i, value in enumerate(data):
        if value > 96:
            result[i >> 3] |= 1 << (i & 7)
    return bytes(result)

def mask(data):
    return Image.frombytes('L', (480, 264), bytes(255 if data[i >> 3] & (1 << (i & 7)) else 0 for i in range(480 * 264)))

manifest = {'scale_percent': 125, 'native_size': [480, 264], 'world_size': [WIDTH, HEIGHT],
            'characters': 'Unchanged sizes; original sprites and HUD.', 'maps': []}
manifest_path = NATIVE.parent / 'manifest.json'
overrides = {}
if manifest_path.exists():
    overrides = {m['map']:m for m in json.loads(manifest_path.read_text(encoding='utf-8'))['maps'] if m['map']<12 and 'source_layers' in m}
archives = [zipfile.ZipFile(ROOT.parent / 'public/downloads' / name) for name in
            ('Gunny-E72-2009-Online-7923.jar', 'Gunny-E6-Online-7923.jar')]
try:
    for number in range(12):
        if number in overrides:
            manifest['maps'].append(overrides[number])
            continue
        for scale, archive in enumerate(archives, 1):
            for kind in ('land', 'bg'):
                path = NATIVE / f'{kind}{number}-{scale}.png'
                if not path.exists():
                    path.write_bytes(archive.read(f'{kind}{number}.png'))
        hard_source = NATIVE / f'hard{number}.dat'
        if not hard_source.exists():
            original = (ROOT.parent / 'backend/assets' / f'hard{number}.dat').read_bytes()
            if len(original) != 15840:
                raise ValueError('Native source must be the original 480x264 map')
            hard_source.write_bytes(original)
        native = Image.open(NATIVE / f'land{number}-1.png').convert('RGBA')
        if native.size != (480, 264):
            raise ValueError('Do not enlarge an already enlarged source')
        terrain = native.resize((WIDTH, HEIGHT), Image.Resampling.LANCZOS)
        collision = bits(terrain.getchannel('A'))
        hard = bits(mask(hard_source.read_bytes()).resize((WIDTH, HEIGHT), Image.Resampling.NEAREST))
        terrain.save(ROOT.parent / 'backend/assets' / f'land{number}.png', optimize=True)
        (ROOT.parent / 'backend/assets' / f'collision{number}.dat').write_bytes(collision)
        (ROOT.parent / 'backend/assets' / f'hard{number}.dat').write_bytes(hard)
        for scale in (1, 2):
            folder = ROOT / f'assets{scale}'
            if scale == 1:
                art = terrain
            else:
                art = Image.open(NATIVE / f'land{number}-2.png').convert('RGBA').resize((WIDTH*2, HEIGHT*2), Image.Resampling.LANCZOS)
                art.putalpha(terrain.getchannel('A').resize(art.size, Image.Resampling.NEAREST))
            art.save(folder / f'land{number}.png', optimize=True)
            (folder / f'collision{number}.dat').write_bytes(collision)
            (folder / f'hard{number}.dat').write_bytes(hard)
            bg = Image.open(NATIVE / f'bg{number}-{scale}.png').convert('RGB')
            bg = bg.resize((400*scale, 300*scale), Image.Resampling.LANCZOS)
            bg.crop((40*scale, 30*scale, 360*scale, 270*scale)).save(folder / f'bg{number}.png', optimize=True)
        manifest['maps'].append({'map': number, 'native_sha256': hashlib.sha256((NATIVE / f'land{number}-1.png').read_bytes()).hexdigest(),
                                 'scaled_sha256': hashlib.sha256((ROOT / 'assets1' / f'land{number}.png').read_bytes()).hexdigest(),
                                 'collision_sha256': hashlib.sha256(collision).hexdigest()})
finally:
    for archive in archives:
        archive.close()
manifest_path = NATIVE.parent / 'manifest.json'
if manifest_path.exists():
    previous = json.loads(manifest_path.read_text(encoding='utf-8'))
    manifest['maps'] += [m for m in previous['maps'] if m['map'] >= 12]
    if 'selected_pc_maps' in previous: manifest['selected_pc_maps'] = previous['selected_pc_maps']
(NATIVE.parent / 'manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
print('Prepared all twelve 600x330 maps; characters, projectiles and HUD unchanged.')
