# Cuts one view out of a turnaround sheet: transparent background, no floor shadow, clean edges.
#   python tools/miniatures/cutout.py <name> [panel] [views]   (panel 0..3; default 2 = three-quarter view)
# Writes tools/miniatures/out/<name>/cutout.png (RGBA) and a contact sheet preview.
import os, sys
import numpy as np
from PIL import Image, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
name = sys.argv[1]
panel = int(sys.argv[2]) if len(sys.argv) > 2 else 2
SINGLE = False
src = os.path.join(HERE, "reference", f"{name}_turnaround.png")
if not os.path.exists(src):  # a single-view scene (reference/<name>.png)
    src = os.path.join(HERE, "reference", f"{name}.png")
    panel, SINGLE = 0, True
sheet = np.asarray(Image.open(src).convert("RGB")).astype(np.float32)
H, W, _ = sheet.shape

# 1. The background: a smooth light grey. Estimate it from the sheet's edges and fit a gentle
#    quadratic (vignette) so it can be predicted anywhere.
yy, xx = np.mgrid[0:H, 0:W]
band = np.zeros((H, W), bool)
band[:12, :] = band[-12:, :] = band[:, :12] = band[:, -12:] = True
def basis(x, y):
    x, y = x / W - 0.5, y / H - 0.5
    return np.stack([np.ones_like(x), x, y, x * x, y * y, x * y], -1)
A = basis(xx[band], yy[band])
coef = np.linalg.lstsq(A, sheet[band], rcond=None)[0]
bg = basis(xx, yy) @ coef

# 2. Which pixels differ from the background, and the views (columns of character).
d = np.linalg.norm(sheet - bg, axis=2)
# The sheets are evenly spaced views (four; the dreidel has a fifth, tilted one).
views = 1 if SINGLE else (int(sys.argv[3]) if len(sys.argv) > 3 else 4)
# Cut between views at the emptiest column near each nominal boundary (characters can reach a
# little past an equal split, like the lion's beard or the sleigh's runner).
occupancy = (d > 22).sum(axis=0)
def gap(i):
    if i <= 0:
        return 0
    if i >= views:
        return W
    c = int(W * i / views)
    lo, hi = c - int(W * 0.07), c + int(W * 0.07)
    return lo + int(np.argmin(occupancy[lo:hi]))
x0, x1 = gap(panel), gap(panel + 1)
img, bgp, dp = sheet[:, x0:x1], bg[:, x0:x1], d[:, x0:x1]
h, w = dp.shape

# 3. Background = everything connected to the panel's border through background-like pixels.
#    Floor shadows (grey, low saturation, darker than the background, near the feet) count as
#    background too, so the app can draw its own shadow.
lum = img.mean(axis=2)
sat = (img.max(axis=2) - img.min(axis=2)) / (img.max(axis=2) + 1)
shadow = (sat < 0.15) & (lum < bgp.mean(axis=2) - 2) & (lum > 75) & (np.arange(h)[:, None] > h * 0.8)
passable = (dp < 16) | shadow
bgmask = np.zeros((h, w), bool)
stack = [(y, x) for y in range(h) for x in (0, w - 1)] + [(y, x) for x in range(w) for y in (0, h - 1)]
while stack:
    y, x = stack.pop()
    if bgmask[y, x] or not passable[y, x]:
        continue
    bgmask[y, x] = True
    if y > 0: stack.append((y - 1, x))
    if y < h - 1: stack.append((y + 1, x))
    if x > 0: stack.append((y, x - 1))
    if x < w - 1: stack.append((y, x + 1))

# 3b. Background enclosed by the character (between the legs, under the belly): plain, smooth,
#     grey patches that look like floor. Textured grey (fur, skin) is kept.
loose = (dp < 26) & (sat < 0.12) & ~bgmask
seen = np.zeros((h, w), bool)
for sy in range(0, h, 3):
    for sx in range(0, w, 3):
        if not loose[sy, sx] or seen[sy, sx]:
            continue
        comp, st = [], [(sy, sx)]
        while st:
            y, x = st.pop()
            if seen[y, x] or not loose[y, x]:
                continue
            seen[y, x] = True
            comp.append((y, x))
            if y > 0: st.append((y - 1, x))
            if y < h - 1: st.append((y + 1, x))
            if x > 0: st.append((y, x - 1))
            if x < w - 1: st.append((y, x + 1))
        if len(comp) < 400:
            continue
        cy, cx = np.array(comp).T
        vals = dp[cy, cx]
        if vals.mean() < 16 and vals.std() < 7:
            bgmask[cy, cx] = True

# 4. Soft edges: in a thin band along the outline, alpha follows how different a pixel is from
#    the background (fur tips fade out); inside it is solid. Then remove the grey the soft edge
#    carried (colour decontamination).
fg = ~bgmask
fgimg = Image.fromarray((fg * 255).astype(np.uint8))
inner = np.asarray(fgimg.filter(ImageFilter.MinFilter(5))) > 0
alpha = np.where(inner, 1.0, np.clip((dp - 6) / 30, 0, 1) * fg)
alpha = np.where(shadow & ~inner, 0, alpha)
a = alpha[..., None]
col = np.where(a > 0.02, (img - (1 - a) * bgp) / np.maximum(a, 0.02), 0)
# Light glows (round flames, lanterns) come out of the grey background as pale grey haze. Far
# from the solid object they're glow, not fur edge: make them a soft warm light instead.
near = np.asarray(fgimg.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.MinFilter(5)).filter(ImageFilter.MaxFilter(17))) > 0
csat = (col.max(axis=2) - col.min(axis=2)) / (col.max(axis=2) + 1)
halo = (alpha > 0) & (alpha < 0.98) & ~(inner & near & (dp > 40)) & (csat < 0.18) & (col.mean(axis=2) > 140) & ~np.asarray(Image.fromarray((inner * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(9)))
col = np.where(halo[..., None], np.array([255, 196, 120], float), col)
alpha = np.where(halo, alpha * 0.55, alpha)
out = np.dstack([np.clip(col, 0, 255), alpha * 255]).astype(np.uint8)
# Trim to the character, with a small margin.
ys, xs = np.nonzero(alpha > 0.05)
pad = 8
crop = out[max(0, ys.min() - pad):ys.max() + pad, max(0, xs.min() - pad):xs.max() + pad]
od = os.path.join(HERE, "out", name)
os.makedirs(od, exist_ok=True)
Image.fromarray(crop, "RGBA").save(os.path.join(od, "cutout.png"))
# Preview on dark and light backgrounds, to check edges.
c = Image.fromarray(crop, "RGBA")
pv = Image.new("RGBA", (c.width * 2 + 10, c.height), (255, 255, 255, 255))
dark = Image.new("RGBA", c.size, (25, 28, 36, 255)); dark.alpha_composite(c)
light = Image.new("RGBA", c.size, (235, 225, 205, 255)); light.alpha_composite(c)
pv.paste(dark, (0, 0)); pv.paste(light, (c.width + 10, 0))
pv.convert("RGB").save(os.path.join(od, "cutout_preview.png"))
print(name, "panel", panel, "cut", crop.shape[1], "x", crop.shape[0])
