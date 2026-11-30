# Diwali screensaver: the barn owl on a brass lamp stand, three lit diyas on a marigold rangoli.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (427, 990)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.15
UNIT_PX = 400
ORTHO = 3.3

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (470, 225), ("oval", (470, 110), (140, 115), 0.2)),
    ("wing", "root", (310, 260), ("cap", (300, 280), (220, 560), 70, 25)),
    ("f1", "root", (243, 805), ("oval", (243, 770), (24, 42), 0.3)),
    ("f2", "root", (430, 820), ("oval", (430, 780), (24, 46), 0.3)),
    ("f3", "root", (617, 805), ("oval", (617, 770), (24, 42), 0.3)),
]
EYES = [((432, 123), (24, 22)), ((533, 108), (14, 18))]
F = ["f1", "f2", "f3"]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.006 * sin(4 * pi * k)}, "head": {"rot": 3 * sin(2 * pi * k)},
                "blink": blink_at(k, 24, (17, 18, 19)), **flames(F, k)}

    def look(k):  # the owl head turn
        b = ease(min(1, bell(k) * 1.4))
        return {"head": {"rot": -12 * b, "sx": 1 - 0.08 * b}, **flames(F, k, 5)}

    def react(k):  # ruffles its feathers
        b = bell(k)
        return {"wing": {"rot": 12 * b, "dx": -6 * b}, "head": {"rot": 4 * sin(8 * pi * k) * b},
                "root": {"sx": 1 + 0.01 * b}, **flames(F, k, 5)}

    return scene_clips(idle, look, react)
