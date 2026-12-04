"""Pack native PC shield hit / UP Armor / UP Power frames, preserving all frame edges."""
from pathlib import Path
from PIL import Image
import hashlib, json, subprocess
from swf_bitmap import library, bitmap

ROOT = Path(__file__).resolve().parents[1]
UI = Path('D:/gunny/gunny-main/Source Flash/FlashSV1/ui/vietnam/swf')
EXPORT = ROOT / 'build/aegis-effects'
EXPORT.mkdir(parents=True, exist_ok=True)
FFDEC = Path('D:/gunny/GunnyNokia/tools/ffdec/ffdec-cli.jar')
subprocess.run(['java', '-Djava.awt.headless=true', '-jar', str(FFDEC),
                '-ignorebackground', '-selectid', '707,723,791', '-export', 'sprite',
                str(EXPORT), str(UI / 'gameii.swf')], check=True, stdout=subprocess.DEVNULL)

def frames(number, upright=False):
    folder = next(EXPORT.glob('DefineSprite_' + str(number) + '_*'))
    images = [Image.open(p).convert('RGBA') for p in sorted(folder.glob('*.png'), key=lambda p: int(p.stem))]
    # The exported UP labels are mirrored in the raw child movie. Keep original pixels,
    # mirror the entire sequence upright for the actor overlay, then use one shared crop.
    if upright:
        images = [im.transpose(Image.Transpose.FLIP_LEFT_RIGHT) for im in images]
    boxes = [im.getbbox() for im in images if im.getbbox()]
    box = (min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes))
    return [im.crop(box) for im in images]

sequences = [('prop-aegis', frames(791), 3), ('prop-up-armor', frames(723, True), 6), ('prop-up-power', frames(707, True), 6)]
defs, symbols = library(UI / 'game.swf')
guard = bitmap(defs[symbols['asset.game.guardAsset']])
icon_path = ROOT / 'source-assets/battle-props/aegis-icon-source.png'
for scale in (1, 2):
    out = ROOT / ('assets' + str(scale))
    icon = Image.open(icon_path).convert('RGBA'); icon.thumbnail((24*scale, 24*scale), Image.Resampling.LANCZOS)
    a = Image.new('RGBA', (24*scale, 24*scale)); a.alpha_composite(icon, ((a.width-icon.width)//2, (a.height-icon.height)//2))
    a.save(out / 'kit-item15.png')
    gray = a.convert('L').convert('RGBA'); gray.putalpha(a.getchannel('A')); gray.save(out / 'kit-item15-gray.png')
    g = guard.copy(); g.thumbnail((52*scale, 22*scale), Image.Resampling.LANCZOS); g.save(out / 'prop-guard.png')
    for name, seq, cols in sequences:
        cell = 64*scale
        atlas = Image.new('RGBA', (cols*cell, ((len(seq)+cols-1)//cols)*cell))
        for i, im in enumerate(seq):
            a = im.copy(); a.thumbnail((cell, cell), Image.Resampling.LANCZOS)
            atlas.alpha_composite(a, ((i%cols)*cell+(cell-a.width)//2, (i//cols)*cell+(cell-a.height)//2))
        atlas.save(out / (name+'.png'))
manifest = {'sequences': {name: {'frames': len(seq), 'columns': cols} for name, seq, cols in sequences},
            'up_labels': 'Original mirrored child frames flipped horizontally to read correctly; no redrawn lettering.',
            'sources': [{'path': str(p), 'sha256': hashlib.sha256(p.read_bytes()).hexdigest()} for p in (UI/'game.swf', UI/'gameii.swf', icon_path)]}
(ROOT/'source-assets/battle-props/aegis.json').write_text(json.dumps(manifest, indent=2)+'\n', encoding='utf-8')
print('Packed native Aegis / UP Armor / UP Power, Guard and supplied Aegis icon for both handsets.')
