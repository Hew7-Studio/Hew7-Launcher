# Shared helpers for building and rendering Hew7's festive visitors in Blender.
import bpy, math, os, json
from mathutils import Vector
from bpy_extras.object_utils import world_to_camera_view


def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)


def mat(name, color, rough=0.6, sheen=0.0, emit=None, emit_k=3.0, spec=0.4, coat=0.0, bump=0.0, metal=0.0, bump_scale=160.0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    b = nt.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*color, 1)
    b.inputs["Roughness"].default_value = rough
    b.inputs["Specular IOR Level"].default_value = spec
    b.inputs["Sheen Weight"].default_value = sheen
    b.inputs["Coat Weight"].default_value = coat
    b.inputs["Metallic"].default_value = metal
    if emit:
        b.inputs["Emission Color"].default_value = (*emit, 1)
        b.inputs["Emission Strength"].default_value = emit_k
    if bump > 0:
        n = nt.nodes.new("ShaderNodeTexNoise")
        n.inputs["Scale"].default_value = bump_scale
        n.inputs["Detail"].default_value = 6.0
        bp = nt.nodes.new("ShaderNodeBump")
        bp.inputs["Strength"].default_value = bump
        nt.links.new(n.outputs["Fac"], bp.inputs["Height"])
        nt.links.new(bp.outputs["Normal"], b.inputs["Normal"])
    return m


def blob(name, loc, scale, material, parent=None, rot=(0, 0, 0), sub=2):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=32, ring_count=16, location=loc)
    o = bpy.context.object
    o.name = name
    o.scale = scale
    o.rotation_euler = rot
    o.data.materials.append(material)
    bpy.ops.object.shade_smooth()
    if sub:
        m = o.modifiers.new("s", "SUBSURF")
        m.levels = sub
        m.render_levels = sub
    if parent:
        o.parent = parent
        o.matrix_parent_inverse = parent.matrix_world.inverted()
    return o


def box(name, loc, size, material, parent=None, rot=(0, 0, 0), bevel=0.02):
    bpy.ops.mesh.primitive_cube_add(location=loc, rotation=rot)
    o = bpy.context.object
    o.name = name
    o.scale = (size[0] / 2, size[1] / 2, size[2] / 2)
    o.data.materials.append(material)
    bv = o.modifiers.new("b", "BEVEL")
    bv.width = bevel
    bv.segments = 4
    bpy.ops.object.shade_smooth()
    if parent:
        o.parent = parent
        o.matrix_parent_inverse = parent.matrix_world.inverted()
    return o


def empty(name, loc, parent=None):
    bpy.ops.object.empty_add(location=loc)
    e = bpy.context.object
    e.name = name
    if parent:
        e.parent = parent
        e.matrix_parent_inverse = parent.matrix_world.inverted()
    return e


def tube(name, pts, radius, material, parent=None, taper=None, origin=(0, 0, 0), order=4):
    """A smooth tube through world points; [origin] is the parent's world location."""
    cu = bpy.data.curves.new(name, "CURVE")
    cu.dimensions = "3D"
    cu.bevel_depth = radius
    cu.bevel_resolution = 6
    cu.use_fill_caps = True
    sp = cu.splines.new("NURBS")
    sp.points.add(len(pts) - 1)
    for i, p in enumerate(pts):
        sp.points[i].co = (p[0] - origin[0], p[1] - origin[1], p[2] - origin[2], 1)
        if taper:
            sp.points[i].radius = taper[i]
    sp.use_endpoint_u = True
    sp.order_u = min(order, len(pts))
    o = bpy.data.objects.new(name, cu)
    bpy.context.collection.objects.link(o)
    o.data.materials.append(material)
    if parent:
        o.parent = parent
    return o


def to_mesh(o):
    bpy.ops.object.select_all(action="DESELECT")
    o.select_set(True)
    bpy.context.view_layer.objects.active = o
    bpy.ops.object.convert(target="MESH")
    return bpy.context.object


def hair(o, length, count, material, kink=0.0, clump=0.0, children=6):
    if isinstance(o, str):
        o = bpy.data.objects[o]
    if o.type == "CURVE":
        o = to_mesh(o)
    bpy.ops.object.select_all(action="DESELECT")
    o.select_set(True)
    bpy.context.view_layer.objects.active = o
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    o.modifiers.new("hair", "PARTICLE_SYSTEM")
    ps = o.particle_systems[-1].settings
    ps.type = "HAIR"
    ps.count = count
    ps.hair_length = length
    ps.render_type = "PATH"
    ps.child_type = "INTERPOLATED"
    ps.rendered_child_count = children
    ps.roughness_2 = 0.03
    ps.clump_factor = clump
    ps.kink = "CURL" if kink else "NO"
    ps.kink_amplitude = kink
    ps.root_radius = 0.6
    ps.radius_scale = 0.004
    ps.material_slot = material.name
    return o


def torus(name, loc, major, minor, material, parent=None, rot=(0, 0, 0)):
    bpy.ops.mesh.primitive_torus_add(major_radius=major, minor_radius=minor, location=loc, rotation=rot)
    o = bpy.context.object
    o.name = name
    o.data.materials.append(material)
    bpy.ops.object.shade_smooth()
    if parent:
        o.parent = parent
        o.matrix_parent_inverse = parent.matrix_world.inverted()
    return o


STYLE_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "miniature_style.json")
STYLE = json.load(open(STYLE_PATH))


def stage(target_name, ortho, target):
    """The LCM stage from miniature_style.json: lights, orthographic three-quarter camera, colour."""
    r = STYLE["render"]
    scene = bpy.context.scene
    tgt = bpy.data.objects[target_name]
    for L in r["lights"]:
        d = bpy.data.lights.new(L["name"], L["type"])
        d.energy = L["energy"]
        d.size = L["size"]
        d.color = L["color"]
        o = bpy.data.objects.new(L["name"], d)
        o.location = L["location"]
        bpy.context.collection.objects.link(o)
        tc = o.constraints.new("TRACK_TO")
        tc.target = tgt
    world = bpy.data.worlds.new("w")
    world.use_nodes = True
    bg = world.node_tree.nodes["Background"]
    bg.inputs["Color"].default_value = (*r["world"]["color"], 1)
    bg.inputs["Strength"].default_value = r["world"]["strength"]
    scene.world = world
    c = r["camera"]
    cam = bpy.data.cameras.new("cam")
    cam.type = c["type"]
    cam.ortho_scale = ortho
    co = bpy.data.objects.new("cam", cam)
    bpy.context.collection.objects.link(co)
    th = math.radians(c["yaw_deg"])
    d = Vector((-math.sin(th), math.cos(th), -math.tan(math.radians(c["pitch_deg"])))).normalized()
    co.location = Vector(target) - d * 6.0
    co.rotation_euler = (math.radians(90 - c["pitch_deg"]), 0, th)
    scene.camera = co
    scene.render.engine = r["engine"]
    scene.cycles.samples = r["samples"]
    scene.cycles.use_denoising = r["denoise"]
    scene.cycles.device = "CPU"
    scene.render.film_transparent = r["film_transparent"]
    scene.render.resolution_x = r["frame_px"]
    scene.render.resolution_y = r["frame_px"]
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.view_settings.view_transform = r["view_transform"]
    scene.view_settings.look = r["look"]
    scene.view_settings.exposure = r["exposure"]
    return co


def render_clips(out, clips, ortho, prototype=False):
    """Renders each clip: clips = {name: pose(k) with k in 0..1}; frame counts and fps come from the style."""
    scene = bpy.context.scene
    os.makedirs(out, exist_ok=True)
    spec = STYLE["animation"]["clips"]
    missing = [n for n, c in spec.items() if c["required"] and n not in clips and not os.path.exists(os.path.join(out, f"{n}_00.png"))]
    if missing:
        raise SystemExit(f"missing required clips: {missing}")
    meta = {"ortho": ortho, "clips": {}, "style": STYLE["version"], "prototype": prototype}
    old = os.path.join(out, "meta.json")
    if os.path.exists(old):  # re-rendering some clips keeps the others
        prev = json.load(open(old))
        if prev.get("ortho") == ortho:
            meta["clips"] = prev["clips"]
    # Where the feet (the world origin) land in the frame, as fractions from the top left.
    bpy.context.view_layer.update()
    uv = world_to_camera_view(scene, scene.camera, Vector((0, 0, 0)))
    meta["anchor"] = [uv.x, 1 - uv.y]
    for name, pose in clips.items():
        frames, fps = spec[name]["frames"], STYLE["animation"]["fps"]
        for f in range(frames):
            pose(f / frames)
            bpy.context.view_layer.update()
            scene.render.filepath = os.path.join(out, f"{name}_{f:02d}.png")
            bpy.ops.render.render(write_still=True)
        meta["clips"][name] = {"frames": frames, "fps": fps}
        print("clip", name, frames)
    json.dump(meta, open(os.path.join(out, "meta.json"), "w"))


def ease(k):
    return 0.5 - 0.5 * math.cos(math.pi * k)


def bell(k):
    return math.sin(math.pi * k)


MODELS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "models")


def load_model(name):
    """Brings in the sculpted, rigged source model from models/<name>/ (.blend, .glb or .fbx).
    Returns the imported objects. LCM releases must start from one of these, never from primitives."""
    d = os.path.join(MODELS, name)
    files = sorted(f for f in os.listdir(d) if f.lower().endswith((".blend", ".glb", ".gltf", ".fbx"))) if os.path.isdir(d) else []
    if not files:
        raise SystemExit(f"no source model in {d}: see docs/MINIATURE_STYLE_GUIDE.md")
    if not any(f.lower().startswith("licen") for f in os.listdir(d)):
        raise SystemExit(f"no licence file beside the model in {d}")
    path = os.path.join(d, files[0])
    before = set(bpy.data.objects)
    if path.lower().endswith(".blend"):
        with bpy.data.libraries.load(path) as (src, dst):
            dst.objects = src.objects
        for o in dst.objects:
            if o is not None:
                bpy.context.collection.objects.link(o)
    elif path.lower().endswith((".glb", ".gltf")):
        bpy.ops.import_scene.gltf(filepath=path)
    else:
        bpy.ops.import_scene.fbx(filepath=path)
    return [o for o in bpy.data.objects if o not in before]


# ---------------- sculpted, rigged bodies ----------------
from mathutils import Matrix


def link_obj(o):
    bpy.context.collection.objects.link(o)
    return o


def select_only(o):
    bpy.ops.object.select_all(action="DESELECT")
    o.select_set(True)
    bpy.context.view_layer.objects.active = o


def skinned_body(name, joints, links, smooth=2, branch_smoothing=0.6):
    """One continuous organic mesh grown over an anatomical skeleton.
    joints = {name: (x, y, z, rx, ry)}: position and cross-section radii; links = [(a, b)]: bones.
    The first joint is the root. Returns the finished (applied) mesh object."""
    names = list(joints)
    me = bpy.data.meshes.new(name)
    me.from_pydata([joints[n][:3] for n in names], [(names.index(a), names.index(b)) for a, b in links], [])
    o = link_obj(bpy.data.objects.new(name, me))
    select_only(o)
    sk = o.modifiers.new("skin", "SKIN")
    sk.branch_smoothing = branch_smoothing
    sk.use_smooth_shade = True
    for i, n in enumerate(names):
        j = joints[n]
        me.skin_vertices[0].data[i].radius = (j[3], j[4])
    me.skin_vertices[0].data[0].use_root = True
    ss = o.modifiers.new("smooth", "SUBSURF")
    ss.levels = smooth
    ss.render_levels = smooth
    bpy.ops.object.modifier_apply(modifier="skin")
    bpy.ops.object.modifier_apply(modifier="smooth")
    # Relax it a little more, like a sculptor's smooth brush.
    sm = o.modifiers.new("relax", "SMOOTH")
    sm.factor = 0.5
    sm.iterations = 3
    bpy.ops.object.modifier_apply(modifier="relax")
    bpy.ops.object.shade_smooth()
    return o


def rig(name, joints, bones):
    """An armature: bones = [(bone, head_joint, tail_joint, parent_bone_or_None)]."""
    arm = bpy.data.armatures.new(name)
    ao = link_obj(bpy.data.objects.new(name, arm))
    select_only(ao)
    bpy.ops.object.mode_set(mode="EDIT")
    for b, h, t, parent in bones:
        eb = arm.edit_bones.new(b)
        eb.head = joints[h][:3]
        eb.tail = joints[t][:3]
        if parent:
            eb.parent = arm.edit_bones[parent]
    bpy.ops.object.mode_set(mode="OBJECT")
    for pb in ao.pose.bones:
        pb.rotation_mode = "XYZ"
    return ao


def bind(mesh, armature):
    """Weights the mesh to the bones automatically (heat weighting), as a rigger would start."""
    bpy.ops.object.select_all(action="DESELECT")
    mesh.select_set(True)
    armature.select_set(True)
    bpy.context.view_layer.objects.active = armature
    bpy.ops.object.parent_set(type="ARMATURE_AUTO")


def attach(obj, armature, bone):
    """Makes [obj] follow [bone], keeping where it is now."""
    bpy.context.view_layer.update()
    pb = armature.pose.bones[bone]
    world = obj.matrix_world.copy()
    obj.parent = armature
    obj.parent_type = "BONE"
    obj.parent_bone = bone
    bm = armature.matrix_world @ pb.matrix @ Matrix.Translation((0, pb.bone.length, 0))
    obj.matrix_parent_inverse = bm.inverted()
    obj.matrix_world = world


def paint(mesh, layer, rule):
    """Paints a colour attribute: rule(position, normal) -> (r, g, b)."""
    me = mesh.data
    a = me.color_attributes.new(layer, "FLOAT_COLOR", "POINT")
    for v in me.vertices:
        c = rule(v.co, v.normal)
        a.data[v.index].color = (*c, 1.0)
    return a


def weights(mesh, group, rule):
    """A vertex group: rule(position, normal) -> weight 0..1 (for fur density and length)."""
    g = mesh.vertex_groups.new(name=group)
    for v in mesh.data.vertices:
        w = rule(v.co, v.normal)
        if w > 0:
            g.add([v.index], min(1.0, w), "REPLACE")
    return g


def coat_material(name, layer, rough=0.7, sheen=0.6):
    """A furry surface whose colour comes from the painted coat."""
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    b = nt.nodes["Principled BSDF"]
    ca = nt.nodes.new("ShaderNodeVertexColor")
    ca.layer_name = layer
    nt.links.new(ca.outputs["Color"], b.inputs["Base Color"])
    b.inputs["Roughness"].default_value = rough
    b.inputs["Sheen Weight"].default_value = sheen
    return m


def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(a[i] + (b[i] - a[i]) * k for i in range(3))


def smoothstep(e0, e1, x):
    t = max(0.0, min(1.0, (x - e0) / (e1 - e0)))
    return t * t * (3 - 2 * t)


def sculpt_body(name, masses, resolution=0.012, voxel=0.007, relax=4):
    """Digital clay: overlapping muscle masses fused into one smooth surface, remeshed and relaxed.
    masses: list of ("ball", centre, radius, (sx, sy, sz)) or ("cap", p1, p2, radius) or
    ("cut", centre, radius) (carves a hollow, e.g. eye sockets)."""
    mb = bpy.data.metaballs.new(name)
    mb.resolution = resolution
    mb.render_resolution = resolution
    mb.threshold = 0.6
    for m in masses:
        if m[0] == "ball":
            _, c, r, s = m[:4]
            e = mb.elements.new(type="ELLIPSOID")
            e.co = c
            e.radius = r
            e.size_x, e.size_y, e.size_z = s
            if len(m) > 4:
                e.rotation = m[4]  # a quaternion, for masses not aligned with the axes
        elif m[0] == "cap":
            _, a, b, r = m
            a, b = Vector(a), Vector(b)
            e = mb.elements.new(type="CAPSULE")
            e.co = (a + b) / 2
            e.radius = r
            e.size_x = (b - a).length / 2
            e.rotation = Vector((1, 0, 0)).rotation_difference((b - a).normalized())
        elif m[0] == "cut":
            _, c, r = m
            e = mb.elements.new(type="BALL")
            e.co = c
            e.radius = r
            e.use_negative = True
        e.stiffness = 2.0
    o = link_obj(bpy.data.objects.new(name + "_clay", mb))
    select_only(o)
    bpy.ops.object.convert(target="MESH")
    body = bpy.context.object
    body.name = name
    rm = body.modifiers.new("remesh", "REMESH")
    rm.mode = "VOXEL"
    rm.voxel_size = voxel
    bpy.ops.object.modifier_apply(modifier="remesh")
    sm = body.modifiers.new("relax", "SMOOTH")
    sm.factor = 0.5
    sm.iterations = relax
    bpy.ops.object.modifier_apply(modifier="relax")
    bpy.ops.object.shade_smooth()
    return body



def groom(mesh, name, material, length, count, length_group=None, density_group=None,
          clump=0.3, children=7, rough=0.006):
    """Groomed fur: strands from the skin with lengths and density from vertex groups, clumped and
    slightly irregular like a real coat. (Simple hair mode: Blender ignores hair length in the
    advanced mode, so strands stand along the surface normal and lie down through clumping.)"""
    select_only(mesh)
    mesh.modifiers.new(name, "PARTICLE_SYSTEM")
    psys = mesh.particle_systems[-1]
    ps = psys.settings
    ps.name = name
    ps.type = "HAIR"
    ps.count = count
    ps.hair_length = length
    ps.render_type = "PATH"
    ps.child_type = "INTERPOLATED"
    ps.rendered_child_count = children
    ps.clump_factor = clump
    ps.roughness_1 = rough
    ps.roughness_endpoint = rough * 0.5
    ps.root_radius = 1.0
    ps.tip_radius = 0.15
    ps.radius_scale = 0.0035
    ps.material_slot = material.name
    if length_group:
        psys.vertex_group_length = length_group
    if density_group:
        psys.vertex_group_density = density_group
    return psys


def hair_material(name, layer, rough=0.45):
    """Material for groomed strands that takes its colour from the emitter's painted coat."""
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    nt.nodes.remove(nt.nodes["Principled BSDF"])
    h = nt.nodes.new("ShaderNodeBsdfHairPrincipled")
    h.parametrization = "COLOR"
    at = nt.nodes.new("ShaderNodeAttribute")
    at.attribute_name = layer
    nt.links.new(at.outputs["Color"], h.inputs["Color"])
    h.inputs["Roughness"].default_value = rough
    h.inputs["Radial Roughness"].default_value = 0.7
    h.inputs["Coat"].default_value = 0.05
    nt.links.new(h.outputs[0], nt.nodes["Material Output"].inputs["Surface"])
    return m


from mathutils import Quaternion


def turn(armature, bone, axis, degrees, rest=False):
    """Rotates a pose bone about a world axis ("x", "y" or "z"), on top of what it already has.
    rest=True starts from its rest pose. World axes keep animation code readable whatever way
    the bone points: y swings legs fore and aft, z turns the head, x tilts sideways."""
    pb = armature.pose.bones[bone]
    pb.rotation_mode = "QUATERNION"
    w = {"x": Vector((1, 0, 0)), "y": Vector((0, 1, 0)), "z": Vector((0, 0, 1))}[axis]
    local = (armature.matrix_world.to_3x3() @ pb.bone.matrix_local.to_3x3()).inverted() @ w
    q = Quaternion(local.normalized(), math.radians(degrees))
    pb.rotation_quaternion = q if rest else q @ pb.rotation_quaternion


def rest_pose(armature):
    for pb in armature.pose.bones:
        pb.rotation_mode = "QUATERNION"
        pb.rotation_quaternion = (1, 0, 0, 0)
        pb.location = (0, 0, 0)
        pb.scale = (1, 1, 1)


# ---------------- combed fur (real hair curves) ----------------
import numpy as np


class CombedFur:
    """Fur as real hair curves that lie along the coat instead of standing out from the skin.

    Strands are scattered over the body by area and density, combed in a direction, and coloured
    from the painted coat at the root (with natural variation and lighter tips). update() rebuilds
    them on the posed (deformed) body, so the fur follows the rig in every frame."""

    def __init__(self, body, name, count, length, density, comb, colour, lift=0.3, radius=0.0022, points=5, seed=1):
        self.body, self.lift, self.points = body, lift, points
        rng = np.random.default_rng(seed)
        me = body.data
        me.calc_loop_triangles()
        n = len(me.vertices)
        co = np.empty(n * 3); me.vertices.foreach_get("co", co); co = co.reshape(n, 3)
        nt = len(me.loop_triangles)
        tri = np.empty(nt * 3, dtype=np.int64); me.loop_triangles.foreach_get("vertices", tri); tri = tri.reshape(nt, 3)
        a, b, c = co[tri[:, 0]], co[tri[:, 1]], co[tri[:, 2]]
        area = 0.5 * np.linalg.norm(np.cross(b - a, c - a), axis=1)
        cen = (a + b + c) / 3
        nrm = np.empty(n * 3); me.vertices.foreach_get("normal", nrm); nrm = nrm.reshape(n, 3)
        tn = nrm[tri].mean(axis=1)
        dens = np.array([density(Vector(p), Vector(q)) for p, q in zip(cen, tn)])
        w = area * dens
        pick = rng.choice(nt, size=count, p=w / w.sum())
        r1, r2 = rng.random(count), rng.random(count)
        s = np.sqrt(r1)
        self.bary = np.stack([1 - s, s * (1 - r2), s * r2], axis=1)
        self.tri = tri[pick]
        root = (co[self.tri] * self.bary[:, :, None]).sum(axis=1)
        rn = (nrm[self.tri] * self.bary[:, :, None]).sum(axis=1)
        self.len = np.array([length(Vector(p), Vector(q)) for p, q in zip(root, rn)]) * (0.75 + 0.5 * rng.random(count))
        self.comb = np.array([tuple(comb(Vector(p), Vector(q))) for p, q in zip(root, rn)])
        self.jit = rng.normal(0, 1, (count, 3)) * 0.3
        cols = np.array([tuple(colour(Vector(p), Vector(q))) for p, q in zip(root, rn)])
        # The hair shader lightens colours; deepen and enrich them so the coat keeps its warmth.
        cols *= (0.85 + 0.3 * rng.random(count))[:, None]  # strand-to-strand variation
        hc = bpy.data.hair_curves.new(name)
        hc.add_curves([points] * count)
        self.hc = hc
        ca = hc.attributes.new("strand_colour", "FLOAT_COLOR", "CURVE")
        ca.data.foreach_set("color", np.hstack([np.clip(cols, 0, 1), np.ones((count, 1))]).ravel())
        t = np.linspace(0, 1, points)
        rad = np.tile(radius * (1 - 0.85 * t), count)
        hc.attributes["radius"].data.foreach_set("value", rad) if "radius" in hc.attributes else \
            hc.attributes.new("radius", "FLOAT", "POINT").data.foreach_set("value", rad)
        self.obj = link_obj(bpy.data.objects.new(name, hc))
        # Shaded with the standard surface material: it keeps the painted colours true (the
        # physical hair shader washed them out), with sheen for the soft fur highlight.
        m = bpy.data.materials.new(name + "_hair")
        m.use_nodes = True
        ntree = m.node_tree
        pb = ntree.nodes["Principled BSDF"]
        at = ntree.nodes.new("ShaderNodeAttribute")
        at.attribute_type = "GEOMETRY"
        at.attribute_name = "strand_colour"
        info = ntree.nodes.new("ShaderNodeHairInfo")
        tip = ntree.nodes.new("ShaderNodeMix")
        tip.data_type = "RGBA"
        tip.inputs["B"].default_value = (1.0, 0.8, 0.5, 1.0)
        mul = ntree.nodes.new("ShaderNodeMath"); mul.operation = "MULTIPLY"; mul.inputs[1].default_value = 0.1
        ntree.links.new(info.outputs["Intercept"], mul.inputs[0])
        ntree.links.new(mul.outputs[0], tip.inputs["Factor"])
        ntree.links.new(at.outputs["Color"], tip.inputs["A"])
        ntree.links.new(tip.outputs["Result"], pb.inputs["Base Color"])
        pb.inputs["Roughness"].default_value = 0.55
        pb.inputs["Sheen Weight"].default_value = 0.5
        pb.inputs["Specular IOR Level"].default_value = 0.35
        hc.materials.append(m)
        self.update()

    def update(self):
        """Grows the strands on the body as it is posed right now."""
        dg = bpy.context.evaluated_depsgraph_get()
        ev = self.body.evaluated_get(dg)
        me = ev.to_mesh()
        n = len(me.vertices)
        co = np.empty(n * 3); me.vertices.foreach_get("co", co); co = co.reshape(n, 3)
        nr = np.empty(n * 3); me.vertices.foreach_get("normal", nr); nr = nr.reshape(n, 3)
        ev.to_mesh_clear()
        mw = np.array(self.body.matrix_world)
        root = (co[self.tri] * self.bary[:, :, None]).sum(axis=1)
        nrm = (nr[self.tri] * self.bary[:, :, None]).sum(axis=1)
        nrm /= np.linalg.norm(nrm, axis=1, keepdims=True) + 1e-9
        root = root @ mw[:3, :3].T + mw[:3, 3]
        nrm = nrm @ mw[:3, :3].T
        c = self.comb + self.jit
        tan = c - nrm * (c * nrm).sum(axis=1, keepdims=True)
        tan /= np.linalg.norm(tan, axis=1, keepdims=True) + 1e-9
        P = self.points
        pts = np.empty((len(root), P, 3))
        L = self.len[:, None]
        pos = root - nrm * 0.002
        pts[:, 0] = pos
        step = L / (P - 1)
        for i in range(1, P):
            # Rises a little from the skin, then lies along the comb and droops slightly at the tip.
            k = i / (P - 1)
            d = tan * (0.55 + 0.45 * k) + nrm * self.lift * (1 - k) + np.array([0, 0, -0.25]) * k * k
            d /= np.linalg.norm(d, axis=1, keepdims=True) + 1e-9
            pos = pos + d * step
            pts[:, i] = pos
        self.hc.attributes["position"].data.foreach_set("vector", pts.ravel())
        self.hc.update_tag()
