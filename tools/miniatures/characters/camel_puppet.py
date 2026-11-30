# Eid camel calf in a green and gold saddle cloth (three-quarter view).
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (230, 680)
ANCHOR = (0.48, 0.9)
FRAME_SCALE = 1.2
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("neck", "root", (300, 280), ("cap", (300, 280), (380, 140), 55, 30)),
    ("head", "neck", (380, 130), ("oval", (410, 85), (100, 85), 0.25)),
    ("legRL", "root", (60, 420), ("cap", (60, 430), (65, 670), 30, 10)),
    ("legRR", "root", (150, 420), ("cap", (150, 430), (160, 660), 28, 10)),
    ("legFL", "root", (235, 430), ("cap", (235, 440), (250, 680), 32, 10)),
    ("legFR", "root", (310, 430), ("cap", (310, 440), (315, 670), 28, 10)),
    ("tail", "root", (20, 400), ("cap", (20, 400), (15, 440), 15, 8)),
]
EYES = [((378, 80), (17, 15)), ((470, 60), (6, 9))]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.008 * sin(4 * pi * k)},
                "head": {"rot": 2 * sin(2 * pi * k)}, "neck": {"rot": 1 * sin(2 * pi * k)},
                "tail": {"rot": 10 * sin(4 * pi * k)},
                "blink": blink_at(k, 24, (18, 19))}

    def walk(k):  # camels pace: both legs on one side move together
        a = sin(2 * pi * k)
        return {"root": {"dy": 3 * abs(cos(2 * pi * k)), "rot": 1.5 * a},
                "legRL": {"rot": 6 * a}, "legFL": {"rot": 6 * a},
                "legRR": {"rot": -6 * a}, "legFR": {"rot": -6 * a},
                "neck": {"rot": 3 * a}}

    def graze(k):  # chews, the way camels do
        b = ease(min(1, bell(k) * 1.6))
        return {"head": {"rot": 2 * sin(10 * pi * k) * b, "sy": 1 - 0.015 * abs(sin(10 * pi * k)) * b},
                "neck": {"rot": -6 * b}, "blink": blink_at(k, 16, (8, 9))}

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"neck": {"rot": 5 * b}, "head": {"rot": 8 * b, "sx": 1 - 0.05 * b}}

    def react(k):  # lifts its head high and nods
        b = bell(k)
        return {"neck": {"rot": 10 * b}, "head": {"rot": 6 * sin(6 * pi * k) * b},
                "root": {"dy": 5 * abs(sin(2 * pi * k))}, "tail": {"rot": 20 * sin(8 * pi * k)}}

    return {"idle": idle, "walk": walk, "graze": graze, "look": look, "react": react}
