# Diwali barn owl beside a lit diya (three-quarter view).
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (200, 640)
ANCHOR = (0.42, 0.9)
FRAME_SCALE = 1.25
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (215, 215), ("oval", (220, 115), (165, 125), 0.2)),
    ("wing", "root", (140, 260), ("cap", (130, 280), (70, 560), 70, 25)),
    ("flame", "root", (372, 560), ("oval", (372, 525), (22, 45), 0.3)),
]
EYES = [((245, 118), (27, 24)), ((335, 115), (13, 20))]


def flicker(k, n):
    return {"rot": 3 * sin(2 * pi * k * n * 0.7) + 2 * sin(2 * pi * k * n * 1.3), "sy": 1 + 0.07 * sin(2 * pi * k * n * 1.1)}


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.01 * sin(4 * pi * k)},
                "head": {"rot": 3 * sin(2 * pi * k)},
                "flame": flicker(k, 6),
                "blink": blink_at(k, 24, (17, 18, 19))}  # a slow owl blink

    def look(k):  # the owl head turn
        b = ease(min(1, bell(k) * 1.4))
        return {"head": {"rot": -14 * b, "sx": 1 - 0.1 * b, "dx": -6 * b}, "flame": flicker(k, 5)}

    def walk(k):  # a side-step shuffle
        a = sin(2 * pi * k)
        return {"root": {"rot": 3 * a, "dy": 2 * abs(cos(2 * pi * k))}, "flame": flicker(k, 2)}

    def graze(k):  # preens under the wing
        b = ease(min(1, bell(k) * 1.6))
        return {"head": {"rot": 22 * b, "dy": -10 * b}, "wing": {"rot": -6 * b}, "flame": flicker(k, 4),
                "blink": blink_at(k, 16, (5, 6, 7, 8, 9))}

    def react(k):  # ruffles and half-opens its wing
        b = bell(k)
        return {"root": {"dy": 8 * abs(sin(2 * pi * k)), "sx": 1 + 0.03 * b},
                "wing": {"rot": 22 * b, "dx": -8 * b}, "head": {"rot": 4 * sin(8 * pi * k) * b},
                "flame": flicker(k, 4)}

    return {"idle": idle, "look": look, "walk": walk, "graze": graze, "react": react}
