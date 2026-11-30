# New Year screensaver: two penguin chicks clinking party poppers by a clock at nearly midnight.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (490, 895)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.15
UNIT_PX = 400
ORTHO = 3.3

BONES = [
    ("root", None, FEET, None),
    ("headL", "root", (260, 430), ("oval", (255, 250), (175, 200), 0.2)),
    ("armL", "root", (330, 560), ("cap", (350, 540), (490, 440), 70, 25)),
    ("headR", "root", (770, 480), ("oval", (790, 340), (150, 170), 0.2)),
    ("armR", "root", (690, 600), ("cap", (650, 590), (560, 450), 60, 25)),
    ("minute", "root", (548, 258), ("oval", (540, 205), (22, 55), 0.3)),
]
EYES = [((293, 302), (22, 20)), ((770, 420), (20, 20))]


def clips():
    def idle(k):
        return {"root": {"sy": 1 + 0.008 * sin(4 * pi * k)},
                "headL": {"rot": 2 * sin(2 * pi * k)}, "headR": {"rot": -2 * sin(2 * pi * k + 1)},
                "blink": blink_at(k, 24, (18, 19))}

    def look(k):  # both glance at the clock
        b = ease(min(1, bell(k) * 1.5))
        return {"headL": {"rot": -5 * b}, "headR": {"rot": 6 * b}}

    def react(k):  # clink! the poppers tap together twice; the minute hand ticks to twelve
        c = abs(sin(4 * pi * k))
        return {"armL": {"rot": -8 * c}, "armR": {"rot": 8 * c},
                "headL": {"rot": 3 * c}, "headR": {"rot": -3 * c},
                "root": {"dy": 6 * c}, "minute": {"rot": -6 * min(1, k * 2)}}

    return scene_clips(idle, look, react)
