"""Reproduce the arena island caption using the existing cream/brown label style.

Writes resource overlays only, never installers. Other island labels are preserved.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]

def prepare(font_path="C:/Windows/Fonts/arialbd.ttf"):
    for device, overlay, size in (("E72", "assets1", 10), ("E6", "assets2", 20), ("N8", "assets2", 15)):
        labels = ROOT / "ui-studio" / "assets" / device / "labels"
        with Image.open(labels / "achievement.png") as reference:
            height = reference.height
        scale = 4
        font = ImageFont.truetype(font_path, size * scale)
        left, top, right, bottom = font.getbbox("Lôi đài")
        padding = 3 * scale
        image = Image.new("RGBA", (right - left + padding * 2, bottom - top + padding * 2))
        ImageDraw.Draw(image).text((padding - left, padding - top), "Lôi đài", font=font,
                                  fill="#fff0b7", stroke_width=3 * scale, stroke_fill="#38200c")
        image = image.resize((max(1, image.width * height // image.height), height), Image.Resampling.LANCZOS)
        image.save(labels / "arena.png")
        image.save(ROOT / overlay / ("studio-" + device.lower() + "-label-arena.png"))

if __name__ == "__main__":
    prepare()
