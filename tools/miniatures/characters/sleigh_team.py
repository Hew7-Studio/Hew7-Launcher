# Santa's sleigh with the reindeer harnessed in front, for the screensaver.
# Composites the rendered sleigh and reindeer clips (both rendered at 512 px with puppet.py px:512).
#   python tools/miniatures/characters/sleigh_team.py
import json, os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "out")
STYLE = json.load(open(os.path.join(HERE, "..", "miniature_style.json")))
SIZE = STYLE["render"]["frame_px"]

# Everything is laid out in sleigh-sheet pixels on a square canvas.
CANVAS = 1040
GROUND = int(CANVAS * 0.9)
DEER_SCALE = 0.62  # the reindeer beside Santa, in proportion
SLEIGH_SIDE = 646 * 1.25   # source pixels shown by one sleigh frame (max(W,H) * FRAME_SCALE)
DEER_SIDE = 701 * 1.25
SLEIGH_FEET_X = 40 + 330
DEER_FEET_X = 700 + int(185 * DEER_SCALE)
HANDS = (SLEIGH_FEET_X + (445 - 330), GROUND - (590 - 240))
COLLAR = (DEER_FEET_X + int((270 - 185) * DEER_SCALE), GROUND - int((690 - 335) * DEER_SCALE))
CLIP_FOR_DEER = {"idle": "idle", "walk": "walk", "look": "look", "graze": "graze", "react": "react", "fly": "fly"}


def frame_path(name, clip, i):
    return os.path.join(OUT, name, "frames512", f"{clip}_{i:02d}.png")


def place(canvas, img, side_src, scale, feet_x):
    s = int(side_src * scale)
    im = img.resize((s, s), Image.LANCZOS)
    canvas.alpha_composite(im, (int(feet_x - 0.5 * s), int(GROUND - 0.9 * s)))


fd = os.path.join(OUT, "sleigh", "frames")
os.makedirs(fd, exist_ok=True)
meta = {"ortho": 3.3, "anchor": [(SLEIGH_FEET_X + DEER_FEET_X) / 2 / CANVAS, 0.9], "clips": {},
        "style": STYLE["version"], "prototype": False, "source": "puppet+team"}
deer_meta = json.load(open(os.path.join(OUT, "reindeer", "frames512", "meta.json")))
SKIP = {"graze"}  # keeps the team within the size budget (leaning forward falls back to idle)
for clip, c in json.load(open(os.path.join(OUT, "sleigh", "frames512", "meta.json")))["clips"].items():
    if clip in SKIP:
        continue
    dclip = CLIP_FOR_DEER[clip]
    dn = deer_meta["clips"][dclip]["frames"]
    for i in range(c["frames"]):
        canvas = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
        place(canvas, Image.open(frame_path("sleigh", clip, i)), SLEIGH_SIDE, 1.0, SLEIGH_FEET_X)
        # Reins: a dark leather line from Santa's hands to the reindeer's collar.
        d = ImageDraw.Draw(canvas)
        d.line([HANDS, ((HANDS[0] + COLLAR[0]) / 2, (HANDS[1] + COLLAR[1]) / 2 + 18), COLLAR], fill=(70, 38, 20, 255), width=5, joint="curve")
        place(canvas, Image.open(frame_path("reindeer", dclip, i % dn)), DEER_SIDE, DEER_SCALE, DEER_FEET_X)
        canvas.resize((SIZE, SIZE), Image.LANCZOS).save(os.path.join(fd, f"{clip}_{i:02d}.png"))
    meta["clips"][clip] = c
json.dump(meta, open(os.path.join(fd, "meta.json"), "w"))
print("sleigh team done")
