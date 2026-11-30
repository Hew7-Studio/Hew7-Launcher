# Splits a cut-out sheet of separate elements (out/<name>/cutout.png, from cutout.py) into one
# image per element, ordered top-to-bottom then left-to-right, and writes them to the app's
# assets as WebP: app/src/main/assets/backdrop/<festival>/<index>.webp, plus index.json (sizes).
#   python tools/miniatures/split.py backdrop_<festival>
import json, os, sys
import numpy as np
from PIL import Image, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
name = sys.argv[1]
festival = name.replace("backdrop_", "")
src = Image.open(os.path.join(HERE, "out", name, "cutout.png")).convert("RGBA")
a = np.asarray(src.getchannel("A")) > 24
# Join the parts of one element (a bat's wing and body, a lantern and its string) before labelling.
joined = np.asarray(Image.fromarray((a * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(15))) > 0
h, w = joined.shape
label = np.zeros((h, w), np.int32)
boxes, n = [], 0
for y0 in range(0, h, 2):
    for x0 in range(0, w, 2):
        if not joined[y0, x0] or label[y0, x0]:
            continue
        n += 1
        st = [(y0, x0)]
        label[y0, x0] = n
        ys, xs = [y0], [x0]
        while st:
            y, x = st.pop()
            for yy, xx in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1)):
                if 0 <= yy < h and 0 <= xx < w and joined[yy, xx] and not label[yy, xx]:
                    label[yy, xx] = n
                    st.append((yy, xx))
                    ys.append(yy); xs.append(xx)
        if len(ys) > 1500:
            boxes.append((n, min(ys), min(xs), max(ys), max(xs)))
# Reading order: rows (by top, grouping elements whose tops are close), then left to right.
boxes.sort(key=lambda b: (b[1] // (h // 5), b[2]))

# --cut Y: the first element is a garland with things hanging from it on chains or strings; cut it
# at row Y (where only the thin chains cross) so each hanging thing becomes its own piece.
if "--cut" in sys.argv:
    cy = int(sys.argv[sys.argv.index("--cut") + 1])
    lab0 = boxes[0][0]
    mask0 = label == lab0
    n += 1
    upper_lab = n
    label[:cy][mask0[:cy]] = upper_lab
    lower = mask0.copy(); lower[:cy] = False
    lower_j = np.asarray(Image.fromarray((lower * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(9))) > 0
    parts = []
    seen = np.zeros_like(lower_j)
    for y0 in range(cy, h, 2):
        for x0 in range(0, w, 2):
            if not lower_j[y0, x0] or seen[y0, x0]:
                continue
            n += 1
            st = [(y0, x0)]; seen[y0, x0] = True; pts = []
            while st:
                y, x = st.pop(); pts.append((y, x))
                for yy, xx in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1)):
                    if cy <= yy < h and 0 <= xx < w and lower_j[yy, xx] and not seen[yy, xx]:
                        seen[yy, xx] = True; st.append((yy, xx))
            ys, xs = zip(*pts)
            m = np.zeros_like(lower); m[list(ys), list(xs)] = True
            m &= lower
            if m.sum() > 1500:
                label[m] = n
                yy, xx = np.nonzero(m)
                parts.append((n, yy.min(), xx.min(), yy.max(), xx.max()))
    uy, ux = np.nonzero(label == upper_lab)
    upper = (upper_lab, uy.min(), ux.min(), uy.max(), ux.max())
    boxes = [upper] + sorted(parts, key=lambda b: b[2]) + boxes[1:]
dst = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "backdrop", festival)
os.makedirs(dst, exist_ok=True)
arr = np.asarray(src)
index = []
for i, (lab, y0, x0, y1, x1) in enumerate(boxes):
    m = label[y0:y1 + 1, x0:x1 + 1] == lab
    piece = arr[y0:y1 + 1, x0:x1 + 1].copy()
    piece[..., 3] = np.where(m, piece[..., 3], 0)
    # --trim I:F keeps only the top fraction F of piece I (something that touched it in the sheet).
    for arg in [a for a in sys.argv if ":" in a and sys.argv[sys.argv.index(a) - 1] == "--trim"]:
        ti, tf = arg.split(":")
        if int(ti) == i:
            keep = int(piece.shape[0] * float(tf))
            piece = piece[:keep]
            y1 = y0 + keep - 1
    img = Image.fromarray(piece, "RGBA")
    # Display size on a 1080p screen is at most ~1/3 of the sheet's; keep files small.
    s = min(1.0, 420 / max(img.size))
    img = img.resize((max(1, int(img.width * s)), max(1, int(img.height * s))), Image.LANCZOS)
    img.save(os.path.join(dst, f"{i}.webp"), "WEBP", quality=85, method=6, alpha_quality=90)
    index.append({"w": img.width, "h": img.height, "x": int(x0), "y": int(y0), "x1": int(x1), "y1": int(y1)})
json.dump(index, open(os.path.join(dst, "index.json"), "w"))
print(festival, [(i, e["x"], e["y"], e["x1"], e["y1"]) for i, e in enumerate(index)])
