# Eid screensaver: the camel calf on a red rug beside a crescent-moon stand with a glowing fanoos.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (560, 950)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.12
UNIT_PX = 400
ORTHO = 3.3

BONES = [
    ("root", None, FEET, None),
    ("neck", "root", (640, 400), ("cap", (640, 380), (760, 200), 90, 30)),
    ("head", "neck", (760, 190), ("oval", (790, 140), (160, 120), 0.25)),
    ("tail", "root", (175, 450), ("cap", (175, 460), (150, 580), 25, 12)),
    ("lantern", "root", (965, 455), ("cap", (965, 480), (965, 805), 75, 15)),
]
EYES = [((750, 140), (24, 22))]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.006 * sin(4 * pi * k)}, "head": {"rot": 2 * sin(2 * pi * k)},
                "tail": {"rot": 10 * sin(4 * pi * k)}, "lantern": {"rot": 2 * sin(2 * pi * k)},
                "blink": blink_at(k, 24, (18, 19))}

    def look(k):  # gazes up at the crescent moon
        b = ease(min(1, bell(k) * 1.5))
        return {"neck": {"rot": 5 * b}, "head": {"rot": 8 * b}, "lantern": {"rot": 2 * sin(2 * pi * k)}}

    def graze(k):  # chews contentedly
        b = ease(min(1, bell(k) * 1.6))
        return {"head": {"rot": 2 * sin(10 * pi * k) * b}, "blink": blink_at(k, 16, (8, 9)),
                "lantern": {"rot": 2 * sin(2 * pi * k)}}

    def react(k):  # nods happily; the lantern swings
        b = bell(k)
        return {"neck": {"rot": 6 * b}, "head": {"rot": 6 * sin(6 * pi * k) * b},
                "tail": {"rot": 20 * sin(8 * pi * k)}, "lantern": {"rot": 6 * sin(4 * pi * k) * b}}

    return scene_clips(idle, look, react)  # graze dropped: keeps the scene within the size budget
