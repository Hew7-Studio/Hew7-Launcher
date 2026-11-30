# Holi elephant calf, splashed with colour (three-quarter view).
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (240, 635)
ANCHOR = (0.47, 0.9)
FRAME_SCALE = 1.2
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (300, 230), ("oval", (360, 160), (130, 130), 0.25)),
    ("trunk", "head", (450, 210), ("cap", (455, 230), (500, 30), 45, 20)),
    ("ear", "head", (240, 150), ("oval", (215, 210), (80, 100), 0.25)),
    ("legRL", "root", (90, 450), ("cap", (90, 460), (85, 625), 45, 12)),
    ("legRR", "root", (160, 450), ("cap", (160, 460), (160, 610), 38, 12)),
    ("legFL", "root", (250, 460), ("cap", (250, 470), (250, 635), 48, 12)),
    ("legFR", "root", (360, 450), ("cap", (360, 460), (365, 625), 40, 12)),
    ("tail", "root", (30, 450), ("cap", (30, 450), (25, 510), 15, 8)),
]
EYES = [((365, 157), (16, 14))]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.01 * sin(4 * pi * k)},
                "trunk": {"rot": 5 * sin(2 * pi * k)}, "ear": {"rot": 4 * sin(4 * pi * k)},
                "tail": {"rot": 10 * sin(4 * pi * k)},
                "blink": blink_at(k, 24, (18, 19))}

    def walk(k):
        a = sin(2 * pi * k)
        return {"root": {"dy": 3 * abs(cos(2 * pi * k)), "rot": 1 * a},
                "legRL": {"rot": 5 * a}, "legFR": {"rot": 5 * a},
                "legRR": {"rot": -5 * a}, "legFL": {"rot": -5 * a},
                "trunk": {"rot": 6 * a}, "ear": {"rot": 3 * a}}

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": 4 * b}, "trunk": {"rot": -8 * b}}

    def graze(k):  # the trunk swings down to sniff
        b = ease(min(1, bell(k) * 1.6))
        return {"trunk": {"rot": -40 * b + 4 * sin(8 * pi * k) * b}, "head": {"rot": -4 * b}}

    def paw(k):  # fans its ear
        return {"ear": {"rot": 14 * abs(sin(4 * pi * k))}, "trunk": {"rot": 3 * sin(4 * pi * k)}}

    def react(k):  # trunk up, ready to spray (the app adds the powder)
        b = bell(k)
        return {"trunk": {"rot": 10 * b + 4 * sin(10 * pi * k) * b}, "head": {"rot": 5 * b},
                "ear": {"rot": 12 * b}, "root": {"dy": 6 * abs(sin(2 * pi * k))}}

    return {"idle": idle, "walk": walk, "look": look, "graze": graze, "paw": paw, "react": react}
