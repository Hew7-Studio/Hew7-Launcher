# The Christmas reindeer, animated from its approved turnaround (three-quarter view).
# Coordinates are pixels in out/reindeer/cutout.png (y down). See puppet.py for the format.
import math

FEET = (185, 690)          # between the hooves, on the ground
ANCHOR = (0.5, 0.9)        # where the feet sit in the square frame
FRAME_SCALE = 1.25         # frame side = 1.25 x the cut-out's longest side (room for hops)
UNIT_PX = 425              # pixels per model unit (keeps the app's size the same as before)

BONES = [
    ("root", None, FEET, None),
    ("tail", "root", (100, 320), ("cap", (100, 320), (30, 300), 40, 20)),
    ("hindNear", "root", (75, 470), ("cap", (75, 480), (60, 690), 26, 10)),
    ("hindFar", "root", (140, 480), ("cap", (140, 490), (140, 670), 19, 8)),
    ("frontFar", "root", (225, 480), ("cap", (225, 490), (225, 680), 18, 8)),
    ("frontNear", "root", (290, 470), ("cap", (285, 480), (305, 690), 26, 10)),
    ("neck", "root", (255, 345), ("cap", (255, 345), (300, 250), 55, 30)),
    ("head", "neck", (295, 255), ("oval", (290, 120), (210, 135), 0.2)),
    ("earFar", "head", (210, 165), ("cap", (205, 160), (160, 125), 22, 12)),
    ("earNear", "head", (345, 160), ("cap", (348, 158), (385, 128), 20, 12)),
]

EYES = [((288, 190), (20, 17)), ((365, 183), (8, 12))]


def bell(k):
    return math.sin(math.pi * max(0.0, min(1.0, k)))


def ease(k):
    return 0.5 - 0.5 * math.cos(math.pi * max(0.0, min(1.0, k)))


def clips():
    sin, pi = math.sin, math.pi

    def idle(k):
        f = int(k * 24 + 1e-6)
        return {
            "root": {"sy": 1 + 0.008 * sin(4 * pi * k)},
            "head": {"rot": 1.5 * sin(2 * pi * k)},
            "tail": {"rot": 10 * sin(4 * pi * k)},
            "earNear": {"rot": 18 * bell((f - 6) / 3) if 6 <= f <= 9 else 0},
            "blink": 1.0 if f in (18, 19) else 0.0,
        }

    def walk(k):
        a = sin(2 * pi * k)
        return {
            "root": {"dy": 3 * abs(math.cos(2 * pi * k))},
            "hindNear": {"rot": 7 * a}, "frontFar": {"rot": 6 * a},
            "hindFar": {"rot": -6 * a}, "frontNear": {"rot": -7 * a},
            "head": {"rot": 2 * sin(4 * pi * k)},
            "tail": {"rot": 6 * a},
        }

    def graze(k):
        b = ease(min(1.0, bell(k) * 1.6))
        f = int(k * 16 + 1e-6)
        sniff = 1.5 * sin(2 * pi * k * 6) * b
        return {"neck": {"rot": -8 * b}, "head": {"rot": -9 * b + sniff}, "blink": 1.0 if f in (7, 8) else 0.0}

    def look(k):
        b = ease(min(1.0, bell(k) * 1.5))
        return {"neck": {"rot": 3 * b}, "head": {"rot": 6 * b, "sx": 1 - 0.06 * b}}

    def paw(k):
        lift = 0.5 + 0.5 * sin(4 * pi * k - pi / 2)
        return {"frontNear": {"rot": 14 * lift, "dy": 4 * lift}, "head": {"rot": -6}}

    def react(k):
        b = bell(k)
        hop = abs(sin(2 * pi * k))
        return {
            "root": {"rot": 2.5 * b, "dy": 16 * hop, "sy": 1 + 0.03 * hop},
            "frontNear": {"rot": 6 * hop}, "frontFar": {"rot": 5 * hop},
            "hindNear": {"rot": -4 * hop}, "hindFar": {"rot": -4 * hop},
            "head": {"rot": 5 * b}, "tail": {"rot": 15 * sin(8 * pi * k)},
            "earNear": {"rot": 15 * b}, "earFar": {"rot": -10 * b},
        }

    def fly(k):
        a = sin(2 * pi * k)
        return {
            "root": {"rot": 4},
            "frontNear": {"rot": 12 + 3 * a}, "frontFar": {"rot": 10 + 3 * a},
            "hindNear": {"rot": -12 - 3 * a}, "hindFar": {"rot": -10 - 3 * a},
            "head": {"rot": 4},
        }

    return {"idle": idle, "walk": walk, "graze": graze, "look": look, "paw": paw, "react": react, "fly": fly}
