# Shared timing helpers for puppet characters.
import math

sin, cos, pi = math.sin, math.cos, math.pi


def bell(k):
    return math.sin(math.pi * max(0.0, min(1.0, k)))


def ease(k):
    return 0.5 - 0.5 * math.cos(math.pi * max(0.0, min(1.0, k)))


def frame(k, n):
    return int(k * n + 1e-6)


def blink_at(k, n, frames):
    return 1.0 if frame(k, n) in frames else 0.0


def flicker(k, n=6, seed=0.0):
    """A candle or diya flame: sways and stretches irregularly (pose for a flame bone)."""
    t = 2 * pi * k * n
    return {"rot": 3 * sin(t * 0.7 + seed) + 2 * sin(t * 1.3 + seed * 2),
            "sy": 1 + 0.08 * sin(t * 1.1 + seed * 3), "sx": 1 - 0.04 * sin(t * 0.9 + seed)}


def flames(names, k, n=6):
    return {f: flicker(k, n, i * 1.7) for i, f in enumerate(names)}


def scene_clips(idle, look, react, graze=None):
    """Scenes stay put on the glass box: walk is a gentle idle variant."""
    out = {"idle": idle, "walk": lambda k: idle((k * 0.5) % 1), "look": look, "react": react}
    if graze:
        out["graze"] = graze
    return out
