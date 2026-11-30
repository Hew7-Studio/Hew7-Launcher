# Rigged cut-out animation of an approved turnaround view (the "puppet" path of the LCM pipeline).
#   blender -b --factory-startup -P tools/miniatures/puppet.py -- <name> [still | pose:<clip>:<k> ...]
# Reads out/<name>/cutout.png (from cutout.py) and characters/<name>_puppet.py, which defines:
#   FEET (px), BONES [(name, parent, pivot(px), region)], EYES [(centre px, (rx, ry) px)],
#   UNIT_PX (pixels per model unit, for the app's scale) and clips(k) -> {bone: pose}.
# A region is ("cap", a, b, radius, falloff) or ("oval", centre, (rx, ry), falloff) in px.
# A pose is a dict: rot (degrees, + = counter-clockwise on screen), dx, dy (px, + = right/up),
# sx, sy (scale about the pivot); "blink": 0..1 closes the eyelids.
import bpy, importlib.util, json, math, os, sys
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import lib

argv = sys.argv[sys.argv.index("--") + 1:]
name = argv[0]
spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, "characters", f"{name}_puppet.py"))
C = importlib.util.module_from_spec(spec)
spec.loader.exec_module(C)
out = os.path.join(HERE, "out", name)
img_path = os.path.join(out, "cutout.png")
STYLE = lib.STYLE

lib.reset()
scene = bpy.context.scene
image = bpy.data.images.load(img_path)
W, H = image.size
fx, fy = C.FEET
S = 1000.0  # pixels per Blender unit

# ---- the image as a fine mesh ----
nx, ny = max(40, W // 5), max(40, H // 5)
verts, faces, uvs = [], [], []
for j in range(ny + 1):
    for i in range(nx + 1):
        u, v = i / nx, j / ny
        verts.append((u * W, v * H))  # px, y down
for j in range(ny):
    for i in range(nx):
        a = j * (nx + 1) + i
        faces.append((a, a + 1, a + nx + 2, a + nx + 1))
base = np.array(verts, dtype=np.float64)
me = bpy.data.meshes.new("cut")
me.from_pydata([((x - fx) / S, -(y - fy) / S, 0) for x, y in verts], [], faces)
uv = me.uv_layers.new(name="uv")
for poly in me.polygons:
    for li in poly.loop_indices:
        vx, vy = base[me.loops[li].vertex_index]
        uv.data[li].uv = (vx / W, 1 - vy / H)
cut = lib.link_obj(bpy.data.objects.new("cut", me))


def flat_material(name):
    """Shows the art exactly as painted: emission from the image, transparent where it's cut away."""
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    for n in list(nt.nodes):
        if n.type != "OUTPUT_MATERIAL":
            nt.nodes.remove(n)
    tex = nt.nodes.new("ShaderNodeTexImage")
    tex.image = image
    tex.interpolation = "Cubic"
    em = nt.nodes.new("ShaderNodeEmission")
    tr = nt.nodes.new("ShaderNodeBsdfTransparent")
    mx = nt.nodes.new("ShaderNodeMixShader")
    nt.links.new(tex.outputs["Color"], em.inputs["Color"])
    nt.links.new(tex.outputs["Alpha"], mx.inputs["Fac"])
    nt.links.new(tr.outputs[0], mx.inputs[1])
    nt.links.new(em.outputs[0], mx.inputs[2])
    nt.links.new(mx.outputs[0], nt.nodes["Material Output"].inputs["Surface"])
    m.blend_method = "BLEND" if hasattr(m, "blend_method") else None
    return m


MAT = flat_material("art")
me.materials.append(MAT)

# ---- eyelids: the fur just above each eye, which sweeps down over it to blink ----
lids = []
for k, ((ex, ey), (rx, ry)) in enumerate(C.EYES):
    n = 24
    lv = [(ex + rx * math.cos(2 * math.pi * t / n), ey + ry * math.sin(2 * math.pi * t / n)) for t in range(n)]
    lme = bpy.data.meshes.new(f"lid{k}")
    lme.from_pydata([((x - fx) / S, -(y - fy) / S, 0.001) for x, y in lv], [], [list(range(n))])
    luv = lme.uv_layers.new(name="uv")
    for li, loop in enumerate(lme.loops):
        x, y = lv[loop.vertex_index]
        luv.data[li].uv = (x / W, 1 - (y - 2.2 * ry) / H)  # fur from above the eye
    lme.materials.append(MAT)
    lo = lib.link_obj(bpy.data.objects.new(f"lid{k}", lme))
    lids.append((lo, np.array(lv), (ex, ey - ry)))

# ---- the skeleton: soft regions of influence, parent chain ----
def seg_dist(p, a, b):
    a, b = np.array(a, float), np.array(b, float)
    ab = b - a
    t = np.clip(((p - a) @ ab) / (ab @ ab + 1e-9), 0, 1)
    return np.linalg.norm(p - (a + t[:, None] * ab), axis=1)


def region_weight(p, region):
    if region is None:
        return np.zeros(len(p))
    if region[0] == "cap":
        _, a, b, r, f = region
        d = seg_dist(p, a, b)
        return np.clip((r + f - d) / f, 0, 1)
    if region[0] == "oval":
        _, c, (rx, ry), f = region
        d = np.sqrt(((p[:, 0] - c[0]) / rx) ** 2 + ((p[:, 1] - c[1]) / ry) ** 2)
        return np.clip((1 + f - d) / f, 0, 1)
    raise ValueError(region)


bones = {b[0]: {"parent": b[1], "pivot": np.array(b[2], float), "region": b[3]} for b in C.BONES}
order = [b[0] for b in C.BONES]  # parents come before children


def weights_for(points):
    w = np.stack([region_weight(points, bones[b]["region"]) for b in order], 1)
    # A child's region takes over from its parent where they overlap.
    for i, b in enumerate(order):
        par = bones[b]["parent"]
        if par:
            w[:, order.index(par)] *= 1 - w[:, i]
    root = order[0]
    w[:, 0] = np.maximum(0, 1 - w[:, 1:].sum(1)) if bones[root]["region"] is None else w[:, 0]
    w /= np.maximum(w.sum(1, keepdims=True), 1e-9)
    return w


WV = weights_for(base)


def local_matrix(pose, pivot):
    a = math.radians(pose.get("rot", 0.0))
    c, s = math.cos(a), math.sin(a)
    sx, sy = pose.get("sx", 1.0), pose.get("sy", 1.0)
    # y points down in the image: a positive (counter-clockwise on screen) angle uses -s.
    Rm = np.array([[c * sx, s * sy, 0], [-s * sx, c * sy, 0], [0, 0, 1]])
    T1 = np.array([[1, 0, -pivot[0]], [0, 1, -pivot[1]], [0, 0, 1]])
    T2 = np.array([[1, 0, pivot[0] + pose.get("dx", 0.0)], [0, 1, pivot[1] - pose.get("dy", 0.0)], [0, 0, 1]])
    return T2 @ Rm @ T1


def deform(poses):
    world = {}
    for b in order:
        m = local_matrix(poses.get(b, {}), bones[b]["pivot"])
        par = bones[b]["parent"]
        world[b] = (world[par] @ m) if par else m
    P = np.hstack([base, np.ones((len(base), 1))])
    acc = np.zeros((len(base), 2))
    for i, b in enumerate(order):
        acc += WV[:, i:i + 1] * (P @ world[b].T)[:, :2]
    co = np.zeros((len(base), 3))
    co[:, 0] = (acc[:, 0] - fx) / S
    co[:, 1] = -(acc[:, 1] - fy) / S
    me.vertices.foreach_set("co", co.ravel())
    me.update()
    # Eyelids ride on their eye's bones; "blink" closes them from the top.
    close = poses.get("blink", 0.0)
    for lo, lv, top in lids:
        pts = lv.copy()
        pts[:, 1] = top[1] + (pts[:, 1] - top[1]) * close
        lw = weights_for(pts)
        Pl = np.hstack([pts, np.ones((len(pts), 1))])
        la = np.zeros((len(pts), 2))
        for i, b in enumerate(order):
            la += lw[:, i:i + 1] * (Pl @ world[b].T)[:, :2]
        lco = np.zeros((len(pts), 3))
        lco[:, 0] = (la[:, 0] - fx) / S
        lco[:, 1] = -(la[:, 1] - fy) / S
        lco[:, 2] = 0.001
        lo.data.vertices.foreach_set("co", lco.ravel())
        lo.data.update()
        lo.hide_render = close < 0.05


# ---- camera and render: a square frame, the feet near the bottom middle ----
r = STYLE["render"]
side = max(W, H) * C.FRAME_SCALE
cam = bpy.data.cameras.new("cam")
cam.type = "ORTHO"
cam.ortho_scale = side / S
co = lib.link_obj(bpy.data.objects.new("cam", cam))
ax, ay = C.ANCHOR  # where the feet sit in the frame (fractions from the top left)
co.location = ((0.5 - ax) * side / S, (ay - 0.5) * side / S, 5)
co.rotation_euler = (0, 0, 0)
scene.camera = co
scene.render.engine = "CYCLES"
scene.cycles.samples = 24
scene.cycles.use_denoising = False
scene.cycles.device = "CPU"
scene.cycles.max_bounces = 0
scene.cycles.transparent_max_bounces = 8
scene.cycles.filter_width = 1.2
scene.render.film_transparent = True
PX = next((int(a[3:]) for a in argv if a.startswith("px:")), r["frame_px"])
scene.render.resolution_x = scene.render.resolution_y = PX
scene.render.image_settings.file_format = "PNG"
scene.render.image_settings.color_mode = "RGBA"
scene.view_settings.view_transform = "Standard"  # the art's own colours, untouched
scene.view_settings.look = "None"

clips = C.clips()
tests = [a[5:] for a in argv if a.startswith("pose:")]
if tests:
    os.makedirs(out, exist_ok=True)
    for t in tests:
        clip, k = t.split(":")
        deform(clips[clip](float(k)))
        scene.render.filepath = os.path.join(out, f"test_{clip}_{k}.png")
        bpy.ops.render.render(write_still=True)
elif "still" in argv:
    deform(clips["idle"](0.1))
    scene.render.filepath = os.path.join(out, "still.png")
    bpy.ops.render.render(write_still=True)
else:
    fd = os.path.join(out, "frames" if PX == r["frame_px"] else f"frames{PX}")
    os.makedirs(fd, exist_ok=True)
    spec_ = STYLE["animation"]["clips"]
    meta = {"ortho": getattr(C, "ORTHO", None) or side / C.UNIT_PX, "anchor": [ax, ay], "clips": {}, "style": STYLE["version"], "prototype": False, "source": "puppet"}
    for clip, fn in clips.items():
        n = spec_[clip]["frames"]
        for f in range(n):
            deform(fn(f / n))
            scene.render.filepath = os.path.join(fd, f"{clip}_{f:02d}.png")
            bpy.ops.render.render(write_still=True)
        meta["clips"][clip] = {"frames": n, "fps": STYLE["animation"]["fps"]}
        print("clip", clip, n)
    json.dump(meta, open(os.path.join(fd, "meta.json"), "w"))
print("done", name)
