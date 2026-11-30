# Holi screensaver: the elephant calf dipping its trunk into a brass bowl of coloured powder.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (620, 960)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.1
UNIT_PX = 400
ORTHO = 3.3

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (640, 260), ("oval", (790, 250), (230, 200), 0.2)),
    ("trunk", "head", (870, 420), ("cap", (880, 440), (1010, 620), 55, 20)),
    ("ear", "head", (560, 170), ("oval", (500, 250), (110, 150), 0.25)),
    ("tail", "root", (80, 420), ("cap", (70, 450), (45, 640), 30, 12)),
    ("cloud", "root", (1020, 720), ("oval", (1110, 620), (120, 100), 0.4)),
]
EYES = [((760, 265), (24, 22))]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.008 * sin(4 * pi * k)}, "trunk": {"rot": 3 * sin(2 * pi * k)},
                "ear": {"rot": 4 * sin(4 * pi * k)}, "tail": {"rot": 10 * sin(4 * pi * k)},
                "cloud": {"sx": 1 + 0.08 * sin(2 * pi * k), "sy": 1 + 0.08 * sin(2 * pi * k), "dy": 6 * sin(2 * pi * k)},
                "blink": blink_at(k, 24, (18, 19))}

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": 4 * b}, "trunk": {"rot": 6 * b}, "ear": {"rot": 4 * b}}

    def react(k):  # blows a puff of colour: the cloud billows up
        b = bell(k)
        return {"trunk": {"rot": 4 * sin(10 * pi * k) * b}, "ear": {"rot": 10 * b},
                "cloud": {"sx": 1 + 0.35 * b, "sy": 1 + 0.35 * b, "dy": 30 * b}, "root": {"dy": 4 * b}}

    return scene_clips(idle, look, react)
