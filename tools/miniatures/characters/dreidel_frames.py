# Hanukkah dreidel: frames made straight from its turnaround views (no rig: it's a rigid top).
#   python tools/miniatures/characters/dreidel_frames.py
# idle: stands on its point, rocking gently. walk: slides a little. look: tips towards you.
# react (weather pill selected) and graze: a spin: the faces flick past (shin, nun, gimel, he),
# it wobbles as it slows, then topples onto its side, showing the letter it landed on.
import json, math, os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "out", "dreidel")
STYLE = json.load(open(os.path.join(HERE, "..", "miniature_style.json")))
SIZE = STYLE["render"]["frame_px"]
views = [Image.open(os.path.join(OUT, f"view{i}.png")).convert("RGBA") for i in range(5)]
# view0 shin+nun corner, view1 nun face, view2 nun+gimel corner, view3 he face, view4 lying on its side.
FACES = [views[1], views[2], views[3], views[0]]
H = 637  # standing height in pixels
side = H * 1.25
scale = SIZE / side
ANCHOR = (0.5, 0.9)


def place(img, tilt=0.0, squash=1.0, dx=0.0, dy=0.0):
    """The top standing on its point at the anchor, tilted (degrees) and squashed sideways."""
    w, h = img.size
    im = img.resize((max(1, int(w * scale * squash)), int(h * scale)), Image.LANCZOS)
    # Pivot about the point (bottom centre).
    pad = Image.new("RGBA", (im.width * 3, im.height * 2), (0, 0, 0, 0))
    pad.alpha_composite(im, (im.width, 0))
    rot = pad.rotate(tilt, resample=Image.BICUBIC, center=(pad.width / 2, im.height))
    frame = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px, py = ANCHOR[0] * SIZE + dx, ANCHOR[1] * SIZE + dy
    frame.alpha_composite(rot, (int(px - rot.width / 2), int(py - im.height)))
    return frame


def lying(k=1.0):
    im = views[4]
    s = SIZE * 0.62 / im.width
    im = im.resize((int(im.width * s), int(im.height * s)), Image.LANCZOS)
    frame = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    frame.alpha_composite(im, (int(SIZE / 2 - im.width / 2), int(ANCHOR[1] * SIZE - im.height)))
    return frame


def clip(n, fn):
    return [fn(i / n) for i in range(n)]


def idle(k):
    return place(views[2], tilt=2.5 * math.sin(2 * math.pi * k))


def walk(k):
    return place(views[2], tilt=3 * math.sin(2 * math.pi * k), dx=4 * math.sin(2 * math.pi * k))


def look(k):
    b = math.sin(math.pi * k)
    return place(views[1], tilt=-6 * b)


def spin(k):
    # Fast at first, slowing; wobble grows; the last fifth tips over and lies on its side.
    if k > 0.8:
        return lying()
    speed = 1 - k / 0.8
    turns = 9 * (k - 0.5 * k * k / 0.8)
    face = FACES[int(turns * 4) % 4]
    frac = (turns * 4) % 1
    squash = 0.55 + 0.45 * abs(math.cos(math.pi * frac))
    wob = (4 + 16 * (1 - speed)) * math.sin(2 * math.pi * k * 6)
    return place(face, tilt=wob, squash=squash)


clips = {
    "idle": clip(STYLE["animation"]["clips"]["idle"]["frames"], idle),
    "walk": clip(STYLE["animation"]["clips"]["walk"]["frames"], walk),
    "look": clip(STYLE["animation"]["clips"]["look"]["frames"], look),
    "graze": clip(STYLE["animation"]["clips"]["graze"]["frames"], spin),
    "react": clip(STYLE["animation"]["clips"]["react"]["frames"], spin),
}
fd = os.path.join(OUT, "frames")
os.makedirs(fd, exist_ok=True)
meta = {"ortho": side / 400, "anchor": list(ANCHOR), "clips": {}, "style": STYLE["version"], "prototype": False, "source": "views"}
for name, frames in clips.items():
    for i, f in enumerate(frames):
        f.save(os.path.join(fd, f"{name}_{i:02d}.png"))
    meta["clips"][name] = {"frames": len(frames), "fps": STYLE["animation"]["fps"]}
json.dump(meta, open(os.path.join(fd, "meta.json"), "w"))
print("dreidel frames done")
