# Lunar New Year screensaver: the lion dancer and a young drummer, lanterns on a bamboo pole.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (800, 860)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.08
UNIT_PX = 400
ORTHO = 3.3

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (560, 450), ("oval", (690, 250), (280, 210), 0.2)),
    ("jaw", "head", (650, 410), ("oval", (800, 430), (110, 90), 0.3)),
    ("lanterns", "root", (1075, 65), ("cap", (1075, 100), (1075, 470), 60, 20)),
    ("kid", "root", (1420, 840), ("oval", (1420, 250), (120, 120), 0.25)),
    ("stickUp", "root", (1330, 340), ("cap", (1290, 320), (1200, 220), 45, 15)),
    ("stickLow", "root", (1350, 470), ("cap", (1310, 480), (1185, 430), 40, 15)),
]
EYES = []


def clips():
    def beat(k, n):
        return abs(sin(pi * k * n))

    def idle(k):  # the drummer keeps a slow beat; the lion breathes and the lanterns sway
        d = beat(k, 4)
        return {"stickUp": {"rot": -14 * d}, "stickLow": {"rot": 10 * beat(k + 0.12, 4)},
                "kid": {"rot": 2 * sin(2 * pi * k)}, "head": {"rot": 2 * sin(2 * pi * k)},
                "lanterns": {"rot": 2.5 * sin(2 * pi * k)}, "root": {"sy": 1 + 0.006 * sin(4 * pi * k)}}

    def look(k):  # the lion turns to the drummer and blinks its lashes
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": -6 * b}, "jaw": {"rot": -6 * b}, "lanterns": {"rot": 2 * sin(2 * pi * k)},
                "stickUp": {"rot": -14 * beat(k, 4)}}

    def react(k):  # drum roll, the lion tosses its head and snaps its jaw
        b = bell(k)
        return {"stickUp": {"rot": -16 * beat(k, 12)}, "stickLow": {"rot": 12 * beat(k + 0.04, 12)},
                "head": {"rot": 8 * sin(4 * pi * k)}, "jaw": {"rot": -14 * abs(sin(6 * pi * k)) * b},
                "lanterns": {"rot": 5 * sin(4 * pi * k)}, "root": {"dy": 6 * abs(sin(2 * pi * k))}}

    return scene_clips(idle, look, react)
