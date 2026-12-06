"""Resize original Gunny PC box icons for bag and quest cells; no redrawn art."""
from pathlib import Path
import hashlib
import json
from PIL import Image

CLIENT = Path(__file__).resolve().parents[1]
SOURCE = CLIENT / "source-assets/gift-boxes"
manifest = json.loads((SOURCE / "manifest.json").read_text(encoding="utf-8"))
for entry in manifest:
    original = SOURCE / entry["file"]
    assert hashlib.sha256(original.read_bytes()).hexdigest() == entry["sha256"]
    for scale in (1, 2):
        image = Image.open(original).convert("RGBA")
        image.thumbnail((22 * scale, 22 * scale), Image.Resampling.LANCZOS)
        canvas = Image.new("RGBA", (22 * scale, 22 * scale))
        canvas.alpha_composite(image, ((canvas.width-image.width)//2, (canvas.height-image.height)//2))
        canvas.save(CLIENT / f"assets{scale}" / f"gift-box-{entry['id']}.png", optimize=True)
print("Verified original art and generated four box icons for E72/E6.")
