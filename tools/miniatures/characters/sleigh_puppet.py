# Santa in his sleigh (three-quarter view). sleigh_team.py puts the reindeer in front.
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from _anim import *

FEET = (330, 590)
ANCHOR = (0.5, 0.9)
FRAME_SCALE = 1.25
UNIT_PX = 400

BONES = [
    ("root", None, FEET, None),
    ("santa", "root", (300, 330), ("oval", (300, 220), (120, 150), 0.25)),
    ("head", "santa", (285, 160), ("oval", (280, 90), (85, 90), 0.2)),
    ("armNear", "santa", (360, 200), ("cap", (380, 215), (445, 240), 30, 14)),
]
EYES = []


def clips():
    def idle(k):  # a jolly chuckle: belly and head bob
        return {"santa": {"sy": 1 + 0.012 * abs(sin(4 * pi * k))},
                "head": {"rot": 2 * sin(2 * pi * k)}}

    def walk(k):  # the sleigh glides; Santa sways with it
        return {"root": {"dy": 2 * abs(cos(2 * pi * k))}, "santa": {"rot": 1.5 * sin(2 * pi * k)}}

    def look(k):  # turns to the viewer
        b = ease(min(1, bell(k) * 1.5))
        return {"head": {"rot": -6 * b, "sx": 1 - 0.04 * b}}

    def graze(k):  # checks on the team: leans forward
        b = ease(min(1, bell(k) * 1.6))
        return {"santa": {"rot": -4 * b}, "head": {"rot": -4 * b}}

    def react(k):  # waves
        b = bell(k)
        return {"armNear": {"rot": 35 * b + 10 * sin(8 * pi * k) * b}, "head": {"rot": -5 * b},
                "santa": {"sy": 1 + 0.015 * abs(sin(6 * pi * k))}}

    def fly(k):
        return {"root": {"rot": 3}, "santa": {"rot": 2 * sin(2 * pi * k)}}

    return {"idle": idle, "walk": walk, "look": look, "graze": graze, "react": react, "fly": fly}
