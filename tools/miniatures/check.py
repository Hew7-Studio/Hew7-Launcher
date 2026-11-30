# Checks a packed miniature against the LCM rules in miniature_style.json. Exit code 1 on failure.
#   python tools/miniatures/check.py <name> [--allow-prototype]
import json, os, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
STYLE = json.load(open(os.path.join(HERE, "miniature_style.json")))
name = sys.argv[1]
allow_proto = "--allow-prototype" in sys.argv
d = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "minis", name)
problems = []
meta = json.load(open(os.path.join(d, "meta.json")))
spec = STYLE["animation"]["clips"]
for clip, c in spec.items():
    if c["required"] and clip not in meta["clips"]:
        problems.append(f"missing required clip '{clip}'")
for clip, c in meta["clips"].items():
    if clip not in spec:
        problems.append(f"unknown clip '{clip}'")
        continue
    if c["frames"] != spec[clip]["frames"]:
        problems.append(f"'{clip}' has {c['frames']} frames, style says {spec[clip]['frames']}")
    img = Image.open(os.path.join(d, f"{clip}.webp")).convert("RGBA")
    size = meta["size"]
    cols = c.get("cols", c["frames"])
    rows = -(-c["frames"] // cols)
    if img.size != (size * cols, size * rows):
        problems.append(f"'{clip}' sheet is {img.size}, expected {(size * cols, size * rows)}")
    if img.width > 2048:
        problems.append(f"'{clip}' sheet is {img.width} px wide: TV graphics chips may not draw it (max 2048)")
    a = img.getchannel("A")
    for f in range(c["frames"]):
        x0, y0 = (f % cols) * size, (f // cols) * size
        box = a.crop((x0, y0, x0 + size, y0 + size))
        edge = [box.getpixel((x, y)) for x in range(0, size, 8) for y in (0,)] + [box.getpixel((x, size - 1)) for x in range(0, size, 8)]
        if max(edge) > 40:
            problems.append(f"'{clip}' frame {f} touches the frame edge (cut off or background baked in)")
            break
if meta["size"] != STYLE["render"]["frame_px"]:
    problems.append(f"frame size {meta['size']} px, style says {STYLE['render']['frame_px']}")
ax, ay = meta["anchor"]
if not (0.2 < ax < 0.8 and 0.7 < ay < 1.0):
    problems.append(f"feet anchor {meta['anchor']} looks wrong (feet should be near the bottom middle)")
kb = sum(os.path.getsize(os.path.join(d, f)) for f in os.listdir(d)) // 1024
if kb > STYLE["app"]["budget_kb_per_character"]:
    problems.append(f"{kb} KB, over the {STYLE['app']['budget_kb_per_character']} KB budget")
if meta.get("prototype", True) and not allow_proto:
    problems.append("prototype build (primitive shapes or no source model): not releasable under LCM")
if meta.get("style") != STYLE["version"]:
    problems.append(f"rendered for style {meta.get('style')}, current is {STYLE['version']}")
print(f"{name}: " + ("OK" if not problems else "\n  - " + "\n  - ".join(problems)))
sys.exit(1 if problems else 0)
