# Packs the rendered effect strips (out/fx) into app/src/main/assets/fx/ as WebP strips.
#   python tools/miniatures/fx_pack.py
import glob, json, os, re
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
src = os.path.join(HERE, "out", "fx")
dst = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "fx")
os.makedirs(dst, exist_ok=True)
names = sorted({re.sub(r"_\d+\.png$", "", os.path.basename(p)) for p in glob.glob(os.path.join(src, "*_??.png"))})
meta, total = {}, 0
for n in names:
    frames = [Image.open(p).convert("RGBA") for p in sorted(glob.glob(os.path.join(src, f"{n}_??.png")))]
    w, h = frames[0].size
    strip = Image.new("RGBA", (w * len(frames), h))
    for i, f in enumerate(frames):
        strip.paste(f, (i * w, 0))
    path = os.path.join(dst, f"{n}.webp")
    strip.save(path, "WEBP", quality=85, method=6, alpha_quality=90)
    meta[n] = {"frames": len(frames), "size": w}
    total += os.path.getsize(path)
json.dump(meta, open(os.path.join(dst, "meta.json"), "w"))
print(f"packed {len(names)} effects, {total // 1024} KB")
