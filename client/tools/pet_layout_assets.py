"""Separate the original SWF wheel from the compressed mobile panel.

Retained bitmap 457 is the input. No invented frames: preserve the original
wheel's aspect ratio at runtime; fill its former location with source texture.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]

def main():
    source = Image.open(ROOT/'source-assets/pets/layout/panel457.png').convert('RGBA')
    for density in (1, 2):
        target = ROOT/('assets%d' % density)
        source.crop((266, 332, 434, 440)).save(target/'pcpet-wheel-original.png', optimize=True)
        for suffix in ('', '-wide'):
            panel = Image.open(target/('pcpet-panel%s.png' % suffix)).convert('RGBA')
            x = (266*panel.width+437)//438
            y = (333*panel.height+444)//445
            right, bottom = panel.width-2*density, panel.height-2*density
            texture = source.crop((268, 380, 274, 390)).resize((right-x, bottom-y), Image.Resampling.NEAREST)
            panel.alpha_composite(texture, (x, y))
            panel.save(target/('pcpet-panel-clear%s.png' % suffix), optimize=True)

if __name__ == '__main__':
    main()
