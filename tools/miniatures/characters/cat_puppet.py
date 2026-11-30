# Halloween black kitten in a witch's hat (three-quarter view, sitting).
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (200, 700)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.25
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (240, 290), ("oval", (220, 170), (210, 170), 0.2)),
    ("earNear", "head", (335, 110), ("cap", (335, 110), (360, 65), 22, 12)),
    ("tail", "root", (60, 650), ("cap", (30, 650), (200, 690), 35, 15)),
    ("pawNear", "root", (280, 620), ("cap", (280, 620), (275, 690), 30, 12)),
]
EYES = [((240, 213), (24, 18)), ((330, 208), (17, 16))]


def clips():
    def idle(k):
        f = frame(k, 24)
        return {"root": {"sy": 1 + 0.01 * sin(4 * pi * k)},
                "head": {"rot": 1.5 * sin(2 * pi * k)},
                "tail": {"rot": 5 * sin(4 * pi * k)},
                "earNear": {"rot": 15 * bell((f - 8) / 3) if 8 <= f <= 11 else 0},
                "blink": blink_at(k, 24, (18, 19, 20))}  # a slow, contented cat blink

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": 10 * b, "sx": 1 - 0.05 * b}}

    def walk(k):  # shifts its weight on its paws
        a = sin(2 * pi * k)
        return {"root": {"rot": 2 * a}, "pawNear": {"dy": max(0, 6 * a)}, "tail": {"rot": 8 * a}}

    def graze(k):  # washes: the head dips to the paw
        b = ease(min(1, bell(k) * 1.6))
        return {"head": {"rot": -9 * b + 3 * sin(14 * pi * k) * b}, "pawNear": {"dy": 10 * b},
                "blink": blink_at(k, 16, (5, 6, 7, 8, 9, 10))}

    def react(k):  # a startled little hop, tail up
        b = bell(k)
        return {"root": {"dy": 14 * abs(sin(2 * pi * k)), "sy": 1 + 0.03 * b},
                "tail": {"rot": -20 * b}, "earNear": {"rot": -12 * b}, "head": {"rot": 4 * b}}

    return {"idle": idle, "look": look, "walk": walk, "graze": graze, "react": react}
