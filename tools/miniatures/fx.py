# Seasonal effects in 3D: falling leaves and cherry petals rendered tumbling through a full turn,
# and the glass bulbs of the Christmas lights. Frames go to out/fx/; fx_pack.py packs them.
#   blender -b --factory-startup -P tools/miniatures/fx.py
import bpy, math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import lib

OUT = os.path.join(HERE, "out", "fx")
os.makedirs(OUT, exist_ok=True)
TUMBLE = 24  # frames for a full turn
PX = 96


def outline_mesh(name, width, curl=0.0, cup=0.0, n=100, rings=10):
    """A thin blade (leaf, petal) with a smooth outline. width(t) is the half-width along its
    length (t 0..1, base to tip); the blade is filled with rings shrinking to the midline."""
    outline = [(2 * i / (n - 1) - 1, width(i / (n - 1))) for i in range(n)]
    outline += [(2 * i / (n - 1) - 1, -width(i / (n - 1))) for i in range(n - 2, 0, -1)]
    m = len(outline)
    verts, faces = [], []
    for r in range(rings + 1):
        k = 1 - r / rings
        for x, y in outline:
            verts.append((x, y * max(k, 0.02), 0.0))
    for r in range(rings):
        for i in range(m):
            a, b = r * m + i, r * m + (i + 1) % m
            faces.append((a, b, b + m, a + m))
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts, [], faces)
    for v in me.vertices:
        x, y = v.co.x, v.co.y
        v.co.z = curl * x * x + cup * y * y + 0.04 * math.sin(3 * x) * y
    o = lib.link_obj(bpy.data.objects.new(name, me))
    lib.select_only(o)
    bpy.ops.object.mode_set(mode="EDIT")
    bpy.ops.mesh.select_all(action="SELECT")
    bpy.ops.mesh.remove_doubles(threshold=0.003)
    bpy.ops.object.mode_set(mode="OBJECT")
    so = o.modifiers.new("thick", "SOLIDIFY")
    so.thickness = 0.014
    ss = o.modifiers.new("smooth", "SUBSURF")
    ss.levels = ss.render_levels = 1
    bpy.ops.object.shade_smooth()
    return o


def leaf_material(name, base, edge, vein):
    """A real leaf: colour shading from the middle to the edge, mottled, with a midrib and side
    veins sweeping towards the tip (embossed)."""
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    b = nt.nodes["Principled BSDF"]
    tc = nt.nodes.new("ShaderNodeTexCoord")
    sep = nt.nodes.new("ShaderNodeSeparateXYZ")
    nt.links.new(tc.outputs["Object"], sep.inputs[0])
    ab = nt.nodes.new("ShaderNodeMath"); ab.operation = "ABSOLUTE"
    nt.links.new(sep.outputs["Y"], ab.inputs[0])
    noise = nt.nodes.new("ShaderNodeTexNoise")
    noise.inputs["Scale"].default_value = 6.0
    noise.inputs["Detail"].default_value = 8.0
    nt.links.new(tc.outputs["Object"], noise.inputs["Vector"])
    f = nt.nodes.new("ShaderNodeMath"); f.operation = "MULTIPLY_ADD"
    nt.links.new(ab.outputs[0], f.inputs[0]); f.inputs[1].default_value = 1.4
    nt.links.new(noise.outputs["Fac"], f.inputs[2])
    ramp = nt.nodes.new("ShaderNodeValToRGB")
    ramp.color_ramp.elements[0].position = 0.55; ramp.color_ramp.elements[0].color = (*base, 1)
    ramp.color_ramp.elements[1].position = 1.0; ramp.color_ramp.elements[1].color = (*edge, 1)
    nt.links.new(f.outputs[0], ramp.inputs["Fac"])
    # Side veins: lines where (x - 1.2|y|) crosses a regular spacing; the midrib where |y| is small.
    sv = nt.nodes.new("ShaderNodeMath"); sv.operation = "MULTIPLY_ADD"
    nt.links.new(ab.outputs[0], sv.inputs[0]); sv.inputs[1].default_value = -1.2
    nt.links.new(sep.outputs["X"], sv.inputs[2])
    pp = nt.nodes.new("ShaderNodeMath"); pp.operation = "PINGPONG"; pp.inputs[1].default_value = 0.09
    nt.links.new(sv.outputs[0], pp.inputs[0])
    side = nt.nodes.new("ShaderNodeMath"); side.operation = "LESS_THAN"; side.inputs[1].default_value = 0.008
    nt.links.new(pp.outputs[0], side.inputs[0])
    mid = nt.nodes.new("ShaderNodeMath"); mid.operation = "LESS_THAN"; mid.inputs[1].default_value = 0.022
    nt.links.new(ab.outputs[0], mid.inputs[0])
    vm = nt.nodes.new("ShaderNodeMath"); vm.operation = "MAXIMUM"
    nt.links.new(side.outputs[0], vm.inputs[0]); nt.links.new(mid.outputs[0], vm.inputs[1])
    mix = nt.nodes.new("ShaderNodeMix"); mix.data_type = "RGBA"
    nt.links.new(vm.outputs[0], mix.inputs["Factor"])
    nt.links.new(ramp.outputs["Color"], mix.inputs["A"])
    mix.inputs["B"].default_value = (*vein, 1)
    nt.links.new(mix.outputs["Result"], b.inputs["Base Color"])
    b.inputs["Roughness"].default_value = 0.55
    b.inputs["Coat Weight"].default_value = 0.2
    bump = nt.nodes.new("ShaderNodeBump"); bump.inputs["Strength"].default_value = 0.3; bump.invert = True
    nt.links.new(vm.outputs[0], bump.inputs["Height"])
    nt.links.new(bump.outputs["Normal"], b.inputs["Normal"])
    return m


def petal_material(name, base):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*base, 1)
    b.inputs["Roughness"].default_value = 0.45
    b.inputs["Subsurface Weight"].default_value = 0.15
    b.inputs["Sheen Weight"].default_value = 0.3
    return m


def stage(target):
    scene = bpy.context.scene
    for name, loc, e in (("key", (1.2, -1.8, 2.4), 260), ("rim", (-1.5, 1.4, 1.6), 160), ("under", (0, 0, -3), 50)):
        d = bpy.data.lights.new(name, "AREA"); d.energy = e; d.size = 2.0
        lo = lib.link_obj(bpy.data.objects.new(name, d)); lo.location = loc
        lo.constraints.new("TRACK_TO").target = target
    w = bpy.data.worlds.new("w"); w.use_nodes = True
    w.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.4
    scene.world = w
    cam = bpy.data.cameras.new("cam"); cam.type = "ORTHO"; cam.ortho_scale = 2.25
    co = lib.link_obj(bpy.data.objects.new("cam", cam)); co.location = (0, 0, 6)
    scene.camera = co
    scene.render.engine = "CYCLES"; scene.cycles.samples = 48; scene.cycles.use_denoising = True
    scene.render.film_transparent = True
    scene.render.resolution_x = scene.render.resolution_y = PX
    scene.render.image_settings.file_format = "PNG"; scene.render.image_settings.color_mode = "RGBA"
    scene.view_settings.view_transform = "Standard"; scene.view_settings.look = "Medium High Contrast"


def retarget(obj):
    for lo in bpy.data.objects:
        for c in lo.constraints:
            c.target = obj


def tumble(obj, name):
    """Turns the object about a tilted axis (both faces and the edge come round, as a falling
    leaf does) and renders each step."""
    obj.rotation_mode = "AXIS_ANGLE"
    for f in range(TUMBLE):
        obj.rotation_axis_angle = (2 * math.pi * f / TUMBLE, 0.85, 0.45, 0.28)
        bpy.context.scene.render.filepath = os.path.join(OUT, f"{name}_{f:02d}.png")
        bpy.ops.render.render(write_still=True)
    print("fx", name)


def leaf_width(t):
    # Beech-like leaf: short stalk, rounded base, widest a third of the way, pointed tip, toothed.
    if t < 0.06:
        return 0.025
    u = (t - 0.06) / 0.94
    w = 0.5 * math.sin(math.pi * u) ** 0.75 * (1.15 - 0.55 * u)
    return max(0.004, w * (1 + 0.04 * math.sin(u * 42)))


def petal_width(t):
    # Cherry petal: narrow base, broad rounded outer end, the little notch.
    w = 0.62 * math.sin(math.pi * (0.04 + 0.9 * t)) ** 0.45 * (0.45 + 0.55 * t)
    if t > 0.97:
        w *= 0.8  # the notch
    return max(0.004, w)


def polar_mesh(name, radius, curl=0.0, cup=0.0, n=220, rings=10):
    """A blade whose outline is radius(angle) around a centre (palmate leaves like the maple),
    filled with rings shrinking to the middle. The stalk points to -x."""
    outline = [(radius(2 * math.pi * i / n) * math.cos(2 * math.pi * i / n), radius(2 * math.pi * i / n) * math.sin(2 * math.pi * i / n)) for i in range(n)]
    verts, faces = [], []
    for r in range(rings + 1):
        k = max(1 - r / rings, 0.02)
        verts += [(x * k, y * k, 0.0) for x, y in outline]
    for r in range(rings):
        for i in range(n):
            a, b = r * n + i, r * n + (i + 1) % n
            faces.append((a, b, b + n, a + n))
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts, [], faces)
    for v in me.vertices:
        x, y = v.co.x, v.co.y
        v.co.z = curl * x * x + cup * (x * x + y * y) * 0.5
    o = lib.link_obj(bpy.data.objects.new(name, me))
    lib.select_only(o)
    bpy.ops.object.mode_set(mode="EDIT")
    bpy.ops.mesh.select_all(action="SELECT")
    bpy.ops.mesh.remove_doubles(threshold=0.003)
    bpy.ops.object.mode_set(mode="OBJECT")
    so = o.modifiers.new("thick", "SOLIDIFY"); so.thickness = 0.014
    ss = o.modifiers.new("smooth", "SUBSURF"); ss.levels = ss.render_levels = 1
    bpy.ops.object.shade_smooth()
    return o


def maple_radius(a):
    # Five pointed lobes (the top three larger), deep notches between, a notch where the stalk joins.
    a = (a + math.pi) % (2 * math.pi) - math.pi  # -pi..pi, 0 = tip (+x)
    c = abs(math.cos(2.5 * a))
    lobe = c ** 6 * 0.45 + c ** 1.2 * 0.55  # broad lobes that end in a point
    size = 0.6 + 0.4 * math.cos(a * 0.6)
    r = (0.6 + 0.4 * lobe) * size
    r *= 1 + 0.05 * math.sin(a * 22)  # small teeth
    if abs(abs(a) - math.pi) < 0.25:
        r = min(r, 0.25)  # where the stalk joins
    return r


def oak_width(t):
    # Oak: rounded lobes along both sides, narrowing to the stalk.
    if t < 0.05:
        return 0.03
    u = (t - 0.05) / 0.95
    env = 0.5 * math.sin(math.pi * u) ** 0.6 * (0.7 + 0.5 * u)
    return max(0.004, env * (0.62 + 0.38 * abs(math.sin(u * math.pi * 4.5))))


def birch_width(t):
    # Birch: small, broad at the base, pointed tip, finely toothed.
    if t < 0.07:
        return 0.022
    u = (t - 0.07) / 0.93
    w = 0.55 * math.sin(math.pi * u) ** 0.6 * (1.3 - 0.95 * u)
    return max(0.004, w * (1 + 0.07 * math.sin(u * 70)))


lib.reset()
leaf = outline_mesh("leaf", leaf_width, curl=0.1, cup=0.3)
stage(leaf)
for name, base, edge, vein in (("leaf_orange", (0.8, 0.28, 0.03), (0.5, 0.12, 0.02), (0.38, 0.12, 0.02)),
                               ("leaf_red", (0.62, 0.08, 0.03), (0.32, 0.03, 0.02), (0.25, 0.04, 0.02)),
                               ("leaf_gold", (0.85, 0.55, 0.05), (0.62, 0.25, 0.03), (0.5, 0.3, 0.05)),
                               ("leaf_brown", (0.4, 0.17, 0.05), (0.22, 0.09, 0.03), (0.15, 0.07, 0.03))):
    leaf.data.materials.clear()
    leaf.data.materials.append(leaf_material(name, base, edge, vein))
    tumble(leaf, name)
bpy.data.objects.remove(leaf)
for shape, make, colours in (
        ("maple", lambda: polar_mesh("maple", maple_radius, curl=0.05, cup=0.25),
         (("leaf_maple_red", (0.72, 0.06, 0.03), (0.4, 0.03, 0.02), (0.35, 0.04, 0.02)),
          ("leaf_maple_orange", (0.9, 0.38, 0.03), (0.65, 0.12, 0.02), (0.45, 0.15, 0.02)))),
        ("oak", lambda: outline_mesh("oak", oak_width, curl=0.12, cup=0.2),
         (("leaf_oak", (0.5, 0.25, 0.06), (0.3, 0.14, 0.04), (0.2, 0.1, 0.03)),)),
        ("birch", lambda: outline_mesh("birch", birch_width, curl=0.06, cup=0.25),
         (("leaf_birch", (0.95, 0.72, 0.08), (0.75, 0.45, 0.04), (0.6, 0.42, 0.05)),)),
        ("curl", lambda: outline_mesh("curl", leaf_width, curl=0.15, cup=1.1),
         (("leaf_curl", (0.42, 0.2, 0.06), (0.25, 0.11, 0.04), (0.18, 0.08, 0.03)),))):
    blade = make()
    retarget(blade)
    for name, base, edge, vein in colours:
        blade.data.materials.clear()
        blade.data.materials.append(leaf_material(name, base, edge, vein))
        tumble(blade, name)
    bpy.data.objects.remove(blade)
petal = outline_mesh("petal", petal_width, curl=0.05, cup=0.5)
retarget(petal)
bpy.context.scene.view_settings.exposure = -1.2  # pale petals would otherwise burn out to white
for name, base in (("petal_pink", (0.92, 0.38, 0.55)), ("petal_white", (0.96, 0.66, 0.75))):
    petal.data.materials.clear()
    petal.data.materials.append(petal_material(name, base))
    tumble(petal, name)
