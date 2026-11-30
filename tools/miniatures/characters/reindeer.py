# The Christmas reindeer: the LCM v1.0 benchmark character.
# A young reindeer modelled over its real skeleton: one continuous sculpted body, rigged with
# bones, coat colours painted on, groomed fur, glossy eyes, velvet antlers, red leather collar
# with gold bells. Animated through the rig.
import bpy, math
from lib import *
from mathutils import Vector, Matrix

R = math.radians
ORTHO = 1.85
FOCUS = (0.06, 0, 0.83)
BODY_ONLY = False  # set True while shaping the anatomy (no fur, quick renders)


HIND = 1.0  # (the reference body is long; kept for tuning)


def shorten(x):
    return x * HIND if x < 0 else x


def joints():
    j = {
        # spine, tail to head (x forward, z up; ground at z = 0)
        "tail_tip": (-0.5, 0, 0.71, 0.05, 0.045),
        "tail": (-0.45, 0, 0.69, 0.08, 0.07),
        "rump": (-0.34, 0, 0.64, 0.2, 0.19),
        "loin": (-0.17, 0, 0.63, 0.205, 0.195),
        "back": (0.02, 0, 0.62, 0.215, 0.21),
        "chest": (0.2, 0, 0.61, 0.215, 0.21),
        "brisket": (0.29, 0, 0.62, 0.17, 0.165),
        "neck0": (0.34, 0, 0.74, 0.14, 0.135),
        "neck1": (0.37, 0, 0.83, 0.11, 0.105),
        "neck2": (0.4, 0, 0.9, 0.1, 0.1),
        "poll": (0.44, 0, 1.0, 0.125, 0.12),
        "face": (0.55, 0, 0.96, 0.115, 0.105),
        "snout": (0.62, 0, 0.94, 0.08, 0.077),
        "muzzle": (0.66, 0, 0.93, 0.065, 0.062),
        "nose": (0.69, 0, 0.93, 0.045, 0.042),
    }
    for s, side in ((1, "L"), (-1, "R")):
        j.update({
            f"sh{side}": (0.24, 0.08 * s, 0.55, 0.095, 0.09),
            f"elb{side}": (0.27, 0.085 * s, 0.4, 0.062, 0.058),
            f"carp{side}": (0.26, 0.085 * s, 0.22, 0.04, 0.038),
            f"ffet{side}": (0.27, 0.085 * s, 0.075, 0.032, 0.031),
            f"fhoof{side}": (0.29, 0.085 * s, 0.024, 0.042, 0.036),
            f"hip{side}": (-0.32, 0.08 * s, 0.57, 0.13, 0.12),
            f"stif{side}": (-0.25, 0.09 * s, 0.42, 0.085, 0.08),
            f"hock{side}": (-0.37, 0.09 * s, 0.25, 0.042, 0.04),
            f"hfet{side}": (-0.34, 0.09 * s, 0.075, 0.032, 0.031),
            f"hhoof{side}": (-0.32, 0.09 * s, 0.024, 0.042, 0.036),
            f"ear{side}": (0.44, 0.08 * s, 1.06, 0.045, 0.016),
            f"eart{side}": (0.37, 0.22 * s, 1.12, 0.025, 0.009),
        })
    return {k: (shorten(v[0]),) + tuple(v[1:]) for k, v in j.items()}


K = 1.45  # clay influence radius / visible radius


def masses():
    """The sculpt: muscle masses of a young reindeer (visible radii, scaled by K for the clay)."""
    m = [
        ("ball", (0.0, 0, 0.6), 0.21 * K, (1.8, 1.0, 1.08)),      # barrel
        ("ball", (0.19, 0, 0.59), 0.17 * K, (1.0, 0.95, 1.12)),   # chest
        ("ball", (0.02, 0, 0.5), 0.14 * K, (1.7, 0.95, 0.68)),    # belly
        ("ball", (-0.29, 0, 0.64), 0.13 * K, (1.1, 1.0, 1.0)),    # rump
        ("ball", (-0.44, 0, 0.71), 0.05 * K, (1.1, 0.9, 1.2)),    # tail (raised)
        ("cap", (0.29, 0, 0.7), (0.4, 0, 0.9), 0.1 * K),         # neck
        ("ball", (0.33, 0, 0.76), 0.12 * K, (1.0, 0.9, 1.15)),    # throat and neck base
        ("ball", (0.455, 0, 0.985), 0.15 * K, (1.0, 0.92, 0.97)),  # skull (young: big, round)
        ("ball", (0.56, 0, 0.955), 0.09 * K, (1.15, 0.78, 0.85)),  # face (slimmer towards the snout)
        ("ball", (0.495, 0, 1.04), 0.1 * K, (1.1, 0.98, 0.85)),    # forehead dome
        ("ball", (0.6, 0, 0.895), 0.045 * K, (1.3, 0.8, 0.6)),     # chin and lower jaw
        ("ball", (0.62, 0, 0.93), 0.06 * K, (1.05, 0.88, 0.85)),   # muzzle (short)
        ("cut", (0.675, 0.02, 0.94), 0.009 * K),                   # nostrils
        ("cut", (0.675, -0.02, 0.94), 0.009 * K),
        ("cut", (0.545, 0.105, 1.0), 0.026 * K),                   # eye sockets
        ("cut", (0.545, -0.105, 1.0), 0.026 * K),
    ]
    for s in (1, -1):
        m += [
            ("ball", (0.2, 0.06 * s, 0.62), 0.11 * K, (1.0, 0.8, 1.15)),        # shoulder
            ("ball", (-0.27, 0.06 * s, 0.6), 0.13 * K, (1.05, 0.85, 1.15)),     # haunch
            ("ball", (0.51, 0.06 * s, 0.94), 0.065 * K, (1.1, 0.9, 0.9)),       # cheek
            ("ball", (0.535, 0.085 * s, 1.035), 0.03 * K, (1.4, 0.8, 0.6)),     # brow ridge
            ("cap", (0.23, 0.075 * s, 0.54), (0.26, 0.08 * s, 0.38), 0.066 * K),  # upper arm
            ("cap", (0.26, 0.08 * s, 0.38), (0.26, 0.08 * s, 0.2), 0.046 * K),    # forearm
            ("cap", (0.26, 0.08 * s, 0.2), (0.27, 0.08 * s, 0.065), 0.034 * K),   # front cannon
            ("ball", (0.27, 0.08 * s, 0.065), 0.04 * K, (1, 1, 1)),             # fetlock
            ("cap", (-0.28, 0.08 * s, 0.56), (-0.24, 0.085 * s, 0.4), 0.085 * K), # thigh
            ("cap", (-0.24, 0.085 * s, 0.4), (-0.36, 0.085 * s, 0.25), 0.054 * K), # gaskin
            ("cap", (-0.36, 0.085 * s, 0.25), (-0.34, 0.085 * s, 0.065), 0.034 * K),  # hind cannon
            ("ball", (-0.34, 0.085 * s, 0.065), 0.04 * K, (1, 1, 1)),           # fetlock
        ]
    sx = lambda c: (shorten(c[0]),) + tuple(c[1:])
    out = []
    for e in m:
        if e[0] == "cap":
            out.append(("cap", sx(e[1]), sx(e[2]), e[3]))
        else:
            out.append((e[0], sx(e[1])) + tuple(e[2:]))
    return out


def links():
    l = [("tail_tip", "tail"), ("tail", "rump"), ("rump", "loin"), ("loin", "back"), ("back", "chest"), ("chest", "brisket"),
         ("brisket", "neck0"), ("neck0", "neck1"), ("neck1", "neck2"), ("neck2", "poll"), ("poll", "face"),
         ("face", "snout"), ("snout", "muzzle"), ("muzzle", "nose")]
    for s in "LR":
        l += [("chest", f"sh{s}"), (f"sh{s}", f"elb{s}"), (f"elb{s}", f"carp{s}"), (f"carp{s}", f"ffet{s}"), (f"ffet{s}", f"fhoof{s}"),
              ("rump", f"hip{s}"), (f"hip{s}", f"stif{s}"), (f"stif{s}", f"hock{s}"), (f"hock{s}", f"hfet{s}"), (f"hfet{s}", f"hhoof{s}"),
              ("poll", f"ear{s}"), (f"ear{s}", f"eart{s}")]
    return l


def bones():
    b = [("spine", "rump", "back", None), ("chest", "back", "brisket", "spine"),
         ("tail", "rump", "tail_tip", "spine"),
         ("neck", "brisket", "neck1", "chest"), ("neck2", "neck1", "poll", "neck"), ("head", "poll", "muzzle", "neck2")]
    for s in "LR":
        b += [(f"upperarm{s}", f"sh{s}", f"elb{s}", "chest"), (f"forearm{s}", f"elb{s}", f"carp{s}", f"upperarm{s}"),
              (f"fcannon{s}", f"carp{s}", f"fhoof{s}", f"forearm{s}"),
              (f"thigh{s}", f"hip{s}", f"stif{s}", "spine"), (f"shin{s}", f"stif{s}", f"hock{s}", f"thigh{s}"),
              (f"hcannon{s}", f"hock{s}", f"hhoof{s}", f"shin{s}"),
              (f"ear{s}", f"ear{s}", f"eart{s}", "head")]
    return b


# Coat: warm brown back, cream throat, belly and inner legs, white tail, darker lower legs and
# muzzle, near-black hooves (as in the reference).
BROWN = (0.2, 0.075, 0.02)
WARM = (0.36, 0.14, 0.035)
CREAM = (0.8, 0.66, 0.46)
WHITE = (0.92, 0.9, 0.86)
DARK = (0.09, 0.045, 0.02)
HOOF = (0.012, 0.01, 0.009)


def zones(p, n):
    """How much each coat colour owns a spot: (cream, white, dark). Brown is the rest."""
    under = smoothstep(-0.2, -0.75, n.z) * smoothstep(0.62, 0.5, p.z)
    throat = (smoothstep(-0.1, 0.5, n.x) * smoothstep(0.56, 0.66, p.z) * smoothstep(0.96, 0.88, p.z)) if p.x > 0.27 else 0.0
    eye = max(smoothstep(0.085, 0.05, (p - Vector((0.55, 0.106 * sy, 1.0))).length) for sy in (1, -1))
    chin = smoothstep(0.93, 0.9, p.z) * smoothstep(0.5, 0.6, p.x) if p.x > 0.5 else 0.0
    cream = max(under, throat, eye, chin)
    white = smoothstep(-0.32, -0.375, p.x) * smoothstep(0.55, 0.66, p.z)
    dark = smoothstep(0.2, 0.08, p.z) * 0.6
    return cream, white, dark


def coat(p, n):
    cream, white, dark = zones(p, n)
    c = mix(BROWN, WARM, smoothstep(0.55, 0.7, p.z) * 0.5)
    c = mix(c, CREAM, cream)
    c = mix(c, WHITE, white)
    c = mix(c, DARK, dark)
    c = mix(c, HOOF, smoothstep(0.05, 0.035, p.z))
    if p.x > 0.6 and p.z > 0.93:
        c = mix(c, DARK, smoothstep(0.6, 0.68, p.x) * 0.5)
    return c


def build():
    J = joints()
    body = sculpt_body("body", masses())
    arm = rig("rig", J, bones())
    bind(body, arm)
    paint(body, "coat", coat)
    COAT = coat_material("coat", "coat")
    body.data.materials.append(COAT)
    parts = features(arm, COAT)
    coat_fur = None if BODY_ONLY else fur(body, COAT)
    return {"body": body, "rig": arm, "fur": coat_fur, **parts}


def fur(body, COAT):
    """The coat as combed hair: flows back and down the body, down the legs, a longer ruff falling
    from the throat, short hair running back from the nose, a fluffy white tail. Each strand takes
    the painted coat colour at its root."""
    def length(p, n):
        w = 0.42
        if p.x > 0.22 and 0.6 < p.z < 0.9 and p.x < 0.5:
            w = 1.0 if n.x > 0.1 else 0.7          # throat and chest ruff
        if p.z < 0.42:
            w = 0.3 if p.z > 0.12 else 0.15         # legs
        if p.x > 0.42 and p.z > 0.86:
            w = 0.2                                 # face
        if p.x < -0.32 and p.z > 0.6:
            w = 1.0                                 # tail
        if n.z < -0.6 and 0.42 < p.z < 0.62:
            w = max(w, 0.55)                        # belly
        return 0.095 * w

    def comb(p, n):
        if p.x < -0.32 and p.z > 0.6:
            return Vector((-0.5, 0, 0.8))           # tail: fluffs up and back
        if p.x > 0.42 and p.z > 0.86:
            return Vector((-1, 0, 0.15))            # face: back from the nose
        if p.x > 0.22 and 0.55 < p.z < 0.95:
            return Vector((0.15, 0, -1))            # throat ruff falls down
        if p.z < 0.45 and n.z > -0.5:
            return Vector((0, 0, -1))               # legs: down to the hooves
        return Vector((-1, 0, -0.45))               # body: back and down

    c0, axis = Vector((0.315, 0, 0.735)), Vector((math.sin(math.radians(34)), 0, math.cos(math.radians(34))))

    def density(p, n):
        under_collar = abs((p - c0).dot(axis)) < 0.035 and (p - c0).length < 0.3
        if p.z < 0.045 or (p.x > 0.64 and p.z < 0.97) or under_collar:
            return 0.0
        return 1.0

    return CombedFur(body, "coat_fur", 110000, length, density, comb, coat, lift=0.45)


def features(arm, COAT):
    """Eyes, eyelids, nose, ears, antlers, hooves, collar and bells, each following its bone."""
    eye_m = mat("eye", (0.05, 0.02, 0.006), rough=0.04, spec=0.9, coat=1.0)   # warm brown iris
    pupil_m = mat("pupil", (0.004, 0.003, 0.002), rough=0.03, spec=0.9, coat=1.0)
    nose_m = mat("nose", (0.012, 0.01, 0.01), rough=0.18, coat=0.8, bump=0.3, bump_scale=600)
    hoof_m = mat("hoof", (0.035, 0.032, 0.03), rough=0.45, coat=0.3)
    inner_m = mat("inner_ear", (0.75, 0.58, 0.45), rough=0.7, sheen=0.5)
    velvet_m = mat("velvet", (0.22, 0.11, 0.04), rough=0.85, sheen=0.8, bump=0.3)
    leather_m = mat("leather", (0.62, 0.075, 0.016), rough=0.42, coat=0.3, bump=0.15, bump_scale=300)
    gold_m = mat("gold", (1.0, 0.72, 0.28), rough=0.18, spec=1.0, metal=1.0)
    slot_m = mat("slot", (0.03, 0.02, 0.01), rough=0.5)
    lidfur_m = mat("lidfur", (0.2, 0.085, 0.026), rough=0.8, sheen=0.4)
    glint_m = mat("glint", (1, 1, 1), emit=(1, 1, 1), emit_k=3.0)
    lash_m = mat("lash", (0.02, 0.012, 0.008), rough=0.5)
    fur_m = mat("fur", (0.25, 0.11, 0.036), rough=0.75, sheen=0.7)
    out = {"eyes": [], "lids": [], "ears": [], "bells": []}
    for s in (1, -1):
        # A big glossy eye in its socket, and a lid (coat-coloured) that closes for a blink.
        e = blob(f"eye{s}", (0.553, 0.1 * s, 1.0), (0.051, 0.037, 0.05), eye_m, sub=1)
        look = Vector((0.38, 0.925 * s, 0.0)).normalized()  # the way the eye faces: out and a little forward
        ec = Vector((0.553, 0.1 * s, 1.0))
        pupil = blob(f"pupil{s}", tuple(ec + look * 0.026), (0.026, 0.026, 0.024), pupil_m, sub=1)
        attach(pupil, arm, "head")
        # A soft upper lid resting over the top of the eye (a calm, gentle look), with a few lashes.
        upper = blob(f"upper{s}", (0.553, 0.103 * s, 1.04), (0.05, 0.036, 0.016), lidfur_m, sub=1)
        groom(upper, "lidfur", lidfur_m, 0.006, 300, children=4)
        attach(upper, arm, "head")
        for j, t in enumerate((-0.6, -0.2, 0.2, 0.6)):
            base = ec + Vector((0.032 * t + 0.004, 0, 0)) + look * 0.03 + Vector((0, 0, 0.024 - 0.006 * abs(t)))
            lash = tube(f"lash{s}{j}", [tuple(base), tuple(base + look * 0.008 + Vector((0.004, 0, 0.006))), tuple(base + look * 0.012 + Vector((0.01, 0, 0.012)))], 0.0018, lash_m)
            attach(lash, arm, "head")
        attach(e, arm, "head")
        lid = blob(f"lid{s}", (0.553, 0.102 * s, 1.0), (0.048, 0.037, 0.048), fur_m, sub=1)
        lid.scale.z = 0.001
        attach(lid, arm, "head")
        out["eyes"].append(e)
        glint = blob(f"glint{s}", tuple(ec + look * 0.038 + Vector((0.006, 0, 0.012))), (0.012, 0.006, 0.012), glint_m, sub=1)
        attach(glint, arm, "head")
        out.setdefault("glints", []).append(glint)
        lidline = torus(f"lidline{s}", (0.553, 0.101 * s, 1.0), 0.045, 0.004, lash_m, rot=(math.radians(90), 0, 0))
        lidline.scale = (1.0, 1.0, 0.85)
        attach(lidline, arm, "head")
        mouth = tube(f"mouth{s}", [(0.655, 0.03 * s, 0.905), (0.625, 0.05 * s, 0.902), (0.59, 0.06 * s, 0.905)], 0.0035, lash_m)
        attach(mouth, arm, "head")
        out["lids"].append(lid)
        # Ears: long leaves held out to the side, cupped forward, with a pale inside.
        a = Vector((0.445, 0.075 * s, 1.065))
        d = Vector((-0.6, 0.7 * s, 0.32)).normalized()
        fwd = Vector((1, 0, 0.25))
        zt = (fwd - d * fwd.dot(d)).normalized()
        yt = zt.cross(d)
        q = Matrix((d, yt, zt)).transposed().to_quaternion()
        P = lambda t, side=0.0: tuple(a + d * t + zt * side)
        ear = sculpt_body(f"ear{s}", [
            ("ball", P(0.04), 0.042 * K, (1.3, 1.0, 0.42), q),
            ("ball", P(0.13), 0.074 * K, (1.55, 1.0, 0.3), q),
            ("ball", P(0.23), 0.032 * K, (1.5, 0.75, 0.3), q),
            ("cut", P(0.135, 0.036), 0.042 * K),
        ], resolution=0.006, voxel=0.004, relax=3)
        ear.data.materials.append(fur_m)
        inner = blob(f"earin{s}", P(0.13, 0.008), (0.09, 0.042, 0.012), inner_m, rot=q.to_euler())
        attach(ear, arm, f"ear{'L' if s > 0 else 'R'}")
        attach(inner, arm, f"ear{'L' if s > 0 else 'R'}")
        out["ears"].append(ear)
        # Velvet antlers: a branching beam grown like the body.
        A = {
            "base": (0.43, 0.05 * s, 1.1, 0.022, 0.022), "a1": (0.42, 0.09 * s, 1.17, 0.019, 0.019),
            "a2": (0.4, 0.13 * s, 1.24, 0.017, 0.017), "a3": (0.38, 0.17 * s, 1.31, 0.015, 0.015),
            "a4": (0.39, 0.2 * s, 1.38, 0.013, 0.013), "a5": (0.42, 0.22 * s, 1.44, 0.011, 0.011),
            "brow": (0.49, 0.08 * s, 1.2, 0.012, 0.012), "browf": (0.54, 0.065 * s, 1.24, 0.008, 0.008),
            "brow2": (0.53, 0.11 * s, 1.27, 0.008, 0.008),
            "t2": (0.47, 0.14 * s, 1.31, 0.009, 0.009), "t3": (0.31, 0.2 * s, 1.36, 0.009, 0.009),
            "t3b": (0.45, 0.19 * s, 1.38, 0.008, 0.008), "t4": (0.33, 0.24 * s, 1.43, 0.008, 0.008),
            "t5": (0.48, 0.25 * s, 1.5, 0.007, 0.007), "t6": (0.39, 0.27 * s, 1.51, 0.007, 0.007),
        }
        tree = [("base", "a1"), ("a1", "a2"), ("a2", "a3"), ("a3", "a4"), ("a4", "a5"), ("a1", "brow"), ("brow", "browf"),
                ("brow", "brow2"), ("a2", "t2"), ("a3", "t3"), ("a3", "t3b"), ("a4", "t4"), ("a5", "t5"), ("a5", "t6")]
        b0 = A["base"]
        A = {k: (b0[0] + (v[0] - b0[0]) * 1.05, b0[1] + (v[1] - b0[1]) * 1.45, b0[2] + (v[2] - b0[2]) * 1.0, v[3] * 1.6, v[4] * 1.6) for k, v in A.items()}
        ant = skinned_body(f"antler{s}", A, tree, smooth=2, branch_smoothing=1.0)
        ant.data.materials.append(velvet_m)
        groom(ant, "velvet", velvet_m, 0.006, 2500, clump=0.0, children=4)
        groom(ear, "earfur", fur_m, 0.012, 600, children=5)
        groom(inner, "innerfur", inner_m, 0.016, 500, children=5)
        attach(ant, arm, "head")
        out[f"antler{s}"] = ant
    nose = blob("nose", (0.666, 0, 0.94), (0.04, 0.05, 0.034), nose_m, sub=1)
    attach(nose, arm, "head")
    for side in "LR":
        s = 1 if side == "L" else -1
        for name, pos, bone in ((f"fh{side}", (0.29, 0.085 * s, 0.02), f"fcannon{side}"), (f"hh{side}", (shorten(-0.32), 0.09 * s, 0.02), f"hcannon{side}")):
            for k_, dy in enumerate((-0.017, 0.017)):  # two toes
                h = blob(f"{name}{k_}", (pos[0] + 0.01, pos[1] + dy, 0.022), (0.034, 0.017, 0.024), hoof_m, sub=1)
                attach(h, arm, bone)
    # Collar as in the reference: a wide orange-red leather strap with stitching, worn low on the
    # neck, with four gold jingle bells.
    stitch_m = mat("stitch", (0.85, 0.62, 0.38), rough=0.6)
    c0 = Vector((0.315, 0, 0.735))
    tilt = math.radians(34)
    strap = torus("collar", tuple(c0), 0.165, 0.016, leather_m, rot=(0, tilt, 0))
    strap.scale = (1, 1, 2.5)
    attach(strap, arm, "neck")
    axis = Vector((math.sin(tilt), 0, math.cos(tilt)))
    for k_, off in enumerate((-0.026, 0.026)):
        st = torus(f"stitch{k_}", tuple(c0 + axis * off), 0.1815, 0.0022, stitch_m, rot=(0, tilt, 0))
        attach(st, arm, "neck")
    u = Vector((math.cos(tilt), 0, -math.sin(tilt)))
    for i, ang in enumerate((-20, 20, 62, -62)):
        a_ = math.radians(ang)
        pos = c0 + (u * math.cos(a_) + Vector((0, 1, 0)) * math.sin(a_)) * 0.19 + Vector((0, 0, -0.035))
        bell = blob(f"bell{i}", tuple(pos), (0.036, 0.036, 0.036), gold_m, sub=2)
        torus(f"slot{i}", tuple(pos + Vector((0, 0, -0.005))), 0.031, 0.0045, slot_m)
        attach(bell, arm, "neck")
        attach(bpy.data.objects[f"slot{i}"], arm, "neck")
        out["bells"].append(bell)
    return out


def poses(c):
    """The clips, through the rig. Angles in degrees about world axes (see lib.turn)."""
    arm = c["rig"]
    lids, ears, bells = c["lids"], c["ears"], c["bells"]
    sin, pi = math.sin, math.pi

    def rest():
        rest_pose(arm)
        turn(arm, "neck2", "y", -8)   # head held up and looking out, as in the reference
        turn(arm, "head", "y", -14)
        turn(arm, "neck2", "z", -6)   # and turned a little towards the viewer
        turn(arm, "head", "z", -10)
        arm.location = (0, 0, 0)
        for l in lids:
            l.scale.z = 0.001
        for b in bells:
            b.rotation_euler = (0, 0, 0)

    def blink(on):
        for l in lids:
            l.scale.z = 0.048 if on else 0.001
        for g in c.get("glints", []):
            g.hide_render = on

    def breathe(k, cycles=1):
        s_ = 1 + 0.012 * sin(2 * pi * k * cycles)
        arm.pose.bones["chest"].scale = (s_, 1, s_)

    def jingle(k, amount):
        for i, b in enumerate(bells):
            b.rotation_euler = (math.radians(amount * sin(2 * pi * (k * 3 + i * 0.3))), 0, 0)

    def leg(side, front, swing, bend=0.0):
        """swing: + backwards, - forwards (degrees); bend folds the joint below."""
        if front:
            turn(arm, f"upperarm{side}", "y", swing)
            turn(arm, f"forearm{side}", "y", bend)
            turn(arm, f"fcannon{side}", "y", -bend * 0.4)
        else:
            turn(arm, f"thigh{side}", "y", swing)
            turn(arm, f"shin{side}", "y", -bend)
            turn(arm, f"hcannon{side}", "y", bend * 0.6)

    def idle(k):
        rest(); breathe(k, 2)
        f = round(k * 24)
        blink(f in (18, 19))
        if 6 <= f <= 9:
            turn(arm, "earR", "x", -25 * bell((f - 6) / 3))
        turn(arm, "tail", "z", 14 * sin(2 * pi * k * 2))
        turn(arm, "head", "y", 3 * sin(2 * pi * k))
        jingle(k, 4)

    def walk(k):
        rest()
        a = sin(2 * pi * k)
        for side, front, sgn in (("L", True, 1), ("R", False, 1), ("R", True, -1), ("L", False, -1)):
            sw = 22 * a * sgn
            leg(side, front, sw, bend=max(0.0, -sw) * 1.4)
        arm.location.z = 0.012 * abs(math.cos(2 * pi * k))
        turn(arm, "head", "y", 4 * sin(4 * pi * k))
        jingle(k, 12)

    def graze(k):
        rest(); breathe(k)
        b = ease(min(1.0, bell(k) * 1.6))
        turn(arm, "neck", "y", 30 * b)
        turn(arm, "neck2", "y", 18 * b)
        turn(arm, "head", "y", 25 * b + 3 * sin(2 * pi * k * 6) * b)
        blink(round(k * 16) in (7, 8))

    def look(k):
        rest(); breathe(k)
        b = ease(min(1.0, bell(k) * 1.5))
        turn(arm, "neck2", "z", -16 * b)
        turn(arm, "head", "z", -18 * b)
        turn(arm, "head", "x", -8 * b)

    def paw(k):
        rest(); breathe(k)
        lift = 0.5 + 0.5 * sin(2 * pi * k * 2 - pi / 2)
        leg("R", True, -18 - 22 * lift, bend=55 * lift)
        turn(arm, "head", "y", 10)

    def react(k):
        rest()
        b = bell(k)
        turn(arm, "spine", "y", -8 * b)
        arm.location.z = 0.04 * abs(sin(2 * pi * k))
        for side in "LR":
            leg(side, True, -40 * b, bend=75 * b)
        turn(arm, "head", "z", -14 * b)
        turn(arm, "head", "y", -10 * b)
        jingle(k, 35 * b + 5)

    def fly(k):
        rest()
        a = sin(2 * pi * k)
        for side in "LR":
            leg(side, True, -55 - 10 * a, bend=40)
            leg(side, False, 55 - 12 * a, bend=20)
        turn(arm, "head", "y", -10)
        jingle(k, 20)

    clips = {"idle": idle, "walk": walk, "graze": graze, "look": look, "paw": paw, "react": react, "fly": fly}

    def with_fur(f):
        def posed(k):
            f(k)
            if c["fur"]:
                bpy.context.view_layer.update()
                c["fur"].update()
        return posed

    return {name: with_fur(f) for name, f in clips.items()}
