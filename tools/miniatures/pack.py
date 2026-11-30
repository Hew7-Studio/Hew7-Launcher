# Packs a rendered miniature into the app: one WebP strip per clip, plus meta.json.
#   python tools/miniatures/pack.py <name>
import json, os, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
STYLE = json.load(open(os.path.join(HERE, "miniature_style.json")))
name = sys.argv[1]
src = os.path.join(HERE, "out", name, "frames")
dst = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "minis", name)
os.makedirs(dst, exist_ok=True)
meta = json.load(open(os.path.join(src, "meta.json")))
total = 0
for clip, c in meta["clips"].items():
    frames = [Image.open(os.path.join(src, f"{clip}_{i:02d}.png")).convert("RGBA") for i in range(c["frames"])]
    w, h = frames[0].size
    # A grid at most 2048 px wide: many TV graphics chips can't take pictures wider than 4096 px.
    cols = max(1, min(len(frames), 2048 // w))
    rows = -(-len(frames) // cols)
    strip = Image.new("RGBA", (w * cols, h * rows))
    for i, f in enumerate(frames):
        strip.paste(f, ((i % cols) * w, (i // cols) * h))
    c["cols"] = cols
    path = os.path.join(dst, f"{clip}.webp")
    strip.save(path, "WEBP", quality=82, method=6, alpha_quality=90)
    meta["size"] = w
    total += os.path.getsize(path)
json.dump(meta, open(os.path.join(dst, "meta.json"), "w"))
print(f"packed {name}: {len(meta['clips'])} clips, {total // 1024} KB")
