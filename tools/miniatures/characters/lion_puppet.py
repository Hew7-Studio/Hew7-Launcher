# Lunar New Year lion dancer (three-quarter view).
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (250, 650)
ANCHOR = (0.48, 0.9)
FRAME_SCALE = 1.2
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (290, 260), ("oval", (360, 160), (190, 140), 0.2)),
    ("jaw", "head", (330, 270), ("oval", (420, 320), (90, 90), 0.3)),
    ("legRL", "root", (75, 540), ("cap", (75, 540), (70, 640), 40, 12)),
    ("legRR", "root", (165, 540), ("cap", (165, 540), (170, 640), 40, 12)),
    ("legFL", "root", (275, 540), ("cap", (275, 540), (275, 650), 42, 12)),
    ("legFR", "root", (385, 540), ("cap", (385, 540), (395, 645), 42, 12)),
]
EYES = []  # the costume eyes are glass: no lids (the react clip shakes the head instead)


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.01 * sin(4 * pi * k)},
                "head": {"rot": 3 * sin(2 * pi * k)}, "jaw": {"rot": -4 * bell((frame(k, 24) - 14) / 4)}}

    def walk(k):  # the dancers' steps
        a = sin(2 * pi * k)
        return {"root": {"dy": 4 * abs(cos(2 * pi * k))},
                "legRL": {"dy": max(0, 8 * a)}, "legFR": {"dy": max(0, 8 * a)},
                "legRR": {"dy": max(0, -8 * a)}, "legFL": {"dy": max(0, -8 * a)},
                "head": {"rot": 4 * sin(4 * pi * k)}}

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": 8 * b}}

    def graze(k):  # the lion eats the greens: head dips, jaw chomps
        b = ease(min(1, bell(k) * 1.6))
        return {"head": {"rot": -12 * b}, "jaw": {"rot": -14 * abs(sin(6 * pi * k)) * b}}

    def react(k):  # head toss, jaw snaps, eyelids flutter
        b = bell(k)
        return {"root": {"dy": 12 * abs(sin(2 * pi * k))},
                "head": {"rot": 10 * sin(4 * pi * k)}, "jaw": {"rot": -18 * abs(sin(6 * pi * k)) * b}}

    return {"idle": idle, "walk": walk, "look": look, "graze": graze, "react": react}
