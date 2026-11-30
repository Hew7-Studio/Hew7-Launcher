# Halloween screensaver: the black kitten peeking out of a glowing jack-o'-lantern.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (480, 1200)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.12
UNIT_PX = 400
ORTHO = 3.3

BONES = [
    ("root", None, FEET, None),
    ("head", "root", (450, 620), ("oval", (430, 380), (300, 270), 0.18)),
    ("pawL", "root", (360, 690), ("oval", (360, 700), (70, 55), 0.3)),
    ("pawR", "root", (560, 680), ("oval", (560, 690), (70, 55), 0.3)),
]
EYES = [((383, 425), (28, 22)), ((528, 405), (24, 20))]


def clips():
    def idle(k):
        return {"head": {"rot": 1.5 * sin(2 * pi * k), "sy": 1 + 0.006 * sin(4 * pi * k)},
                "blink": blink_at(k, 24, (18, 19, 20))}  # a slow, contented cat blink

    def look(k):
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": 7 * b, "dy": 6 * b}}

    def react(k):  # pops up a little, then ducks back down
        b = bell(k)
        return {"head": {"dy": 22 * b, "rot": 3 * sin(6 * pi * k) * b},
                "pawL": {"dy": 6 * b}, "pawR": {"dy": 6 * b}}

    return scene_clips(idle, look, react)
