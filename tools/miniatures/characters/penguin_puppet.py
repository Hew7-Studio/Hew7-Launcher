# New Year penguin chick with party hat and popper (three-quarter view).
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (190, 690)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.25
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (200, 300), ("oval", (175, 150), (165, 160), 0.2)),
    ("flipFar", "root", (70, 380), ("cap", (75, 380), (50, 540), 32, 14)),
    ("flipNear", "root", (330, 380), ("cap", (325, 370), (350, 420), 45, 18)),
    ("footL", "root", (150, 670), ("cap", (110, 680), (200, 690), 18, 8)),
    ("footR", "root", (280, 670), ("cap", (240, 680), (330, 690), 18, 8)),
]
EYES = [((185, 220), (17, 16)), ((273, 207), (6, 10))]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.012 * sin(4 * pi * k), "sx": 1 - 0.006 * sin(4 * pi * k)},
                "head": {"rot": 2 * sin(2 * pi * k)},
                "flipFar": {"rot": 3 * sin(4 * pi * k)},
                "blink": blink_at(k, 24, (18, 19))}

    def walk(k):  # a waddle: rocks side to side on alternate feet
        a = sin(2 * pi * k)
        return {"root": {"rot": 5 * a, "dy": 3 * abs(cos(2 * pi * k))},
                "footL": {"dy": max(0, 5 * a)}, "footR": {"dy": max(0, -5 * a)},
                "flipFar": {"rot": -8 * a}, "head": {"rot": -2 * a}}

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": 8 * b, "sx": 1 - 0.05 * b}}

    def graze(k):  # preens its chest
        b = ease(min(1, bell(k) * 1.6))
        return {"head": {"rot": -18 * b + 2 * sin(12 * pi * k) * b}, "blink": blink_at(k, 16, (6, 7, 8))}

    def react(k):  # hops and pulls the popper (the app adds the confetti)
        hop = abs(sin(2 * pi * k))
        b = bell(k)
        return {"root": {"dy": 20 * hop, "sy": 1 + 0.03 * hop},
                "flipFar": {"rot": -40 * b}, "flipNear": {"rot": 12 * b},
                "head": {"rot": 6 * b}}

    return {"idle": idle, "walk": walk, "look": look, "graze": graze, "react": react}
