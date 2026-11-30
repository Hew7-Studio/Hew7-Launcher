# Hanukkah screensaver: the dreidel beside a lit menorah, with gold-foil gelt.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (600, 940)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.12
UNIT_PX = 400
ORTHO = 3.3

CANDLES = [540, 607, 670, 733, 897, 960, 1022, 1085]
BONES = [("root", None, FEET, None),
         ("dreidel", "root", (390, 860), ("oval", (350, 560), (215, 335), 0.15)),
         ("shamash", "root", (818, 130), ("oval", (818, 80), (22, 48), 0.3))]
BONES += [(f"c{i}", "root", (x, 188), ("oval", (x, 145), (20, 42), 0.3)) for i, x in enumerate(CANDLES)]
EYES = []
F = ["shamash"] + [f"c{i}" for i in range(len(CANDLES))]


def clips():
    def idle(k):  # candles flicker; the dreidel rests, rocking very slightly
        return {"dreidel": {"rot": 1.2 * sin(2 * pi * k)}, **flames(F, k)}

    def look(k):
        b = bell(k)
        return {"dreidel": {"rot": -3 * b}, **flames(F, k, 5)}

    def react(k):  # the dreidel wobbles as if just spun, then settles
        d = 1 - k
        return {"dreidel": {"rot": 9 * d * sin(2 * pi * k * 5), "dy": 4 * d * abs(sin(2 * pi * k * 5))}, **flames(F, k, 8)}

    return scene_clips(idle, look, react)  # no separate graze: keeps the scene within the size budget
