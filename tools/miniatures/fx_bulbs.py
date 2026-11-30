# Christmas lights: real C9-style glass bulbs in the string's five colours, lit from inside, on a
# green ribbed socket. Frames go to out/fx/bulb_<colour>_00.png (fx_pack.py packs them).
#   blender -b --factory-startup -P tools/miniatures/fx_bulbs.py
import bpy, math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import lib

OUT = os.path.join(HERE, "out", "fx")
os.makedirs(OUT, exist_ok=True)
# Amber, red, green, warm white, blue: the same order as Bulbs in SeasonalLayer.kt.
COLOURS = [("amber", (1.0, 0.42, 0.04)), ("red", (0.95, 0.04, 0.02)), ("green", (0.04, 0.7, 0.12)),
           ("white", (1.0, 0.8, 0.5)), ("blue", (0.06, 0.3, 1.0))]

lib.reset()
scene = bpy.context.scene
socket = lib.mat("socket", (0.03, 0.1, 0.04), rough=0.35, coat=0.6)
fil = lib.mat("filament", (1, 0.9, 0.7), emit=(1.0, 0.85, 0.6), emit_k=60.0)
glass = bpy.data.materials.new("glass")
glass.use_nodes = True
gb = glass.node_tree.nodes["Principled BSDF"]
gb.inputs["Roughness"].default_value = 0.08
gb.inputs["Transmission Weight"].default_value = 0.25
gb.inputs["IOR"].default_value = 1.45
gb.inputs["Coat Weight"].default_value = 1.0
gb.inputs["Emission Strength"].default_value = 1.1

# The bulb: a teardrop hanging down (narrow at the socket, round at the bottom, slightly pointed).
bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=24, location=(0, 0, 0))
b = bpy.context.object
for v in b.data.vertices:
    z = v.co.z
    k = 1.0 - 0.5 * max(0.0, z)
    v.co.x *= k
    v.co.y *= k
    v.co.z = z * 1.45 - 0.08 * max(0.0, -z) ** 3
b.data.materials.append(glass)
bpy.ops.object.shade_smooth()
b.modifiers.new("s", "SUBSURF").render_levels = 2
lib.blob("filament", (0, 0, 0.15), (0.06, 0.06, 0.3), fil, sub=1)
bpy.ops.mesh.primitive_cylinder_add(radius=0.4, depth=0.5, location=(0, 0, 1.55))
s = bpy.context.object
s.data.materials.append(socket)
bv = s.modifiers.new("b", "BEVEL"); bv.width = 0.08; bv.segments = 4
bpy.ops.object.shade_smooth()
for i in range(3):
    lib.torus(f"rib{i}", (0, 0, 1.38 + i * 0.13), 0.4, 0.03, socket)

for name, loc, e in (("key", (1.5, -2.5, 3.0), 120), ("rim", (-2.0, 2.0, 1.0), 80)):
    d = bpy.data.lights.new(name, "AREA"); d.energy = e; d.size = 2.0
    lo = lib.link_obj(bpy.data.objects.new(name, d)); lo.location = loc
    lo.constraints.new("TRACK_TO").target = b
w = bpy.data.worlds.new("w"); w.use_nodes = True
w.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.3
scene.world = w
cam = bpy.data.cameras.new("cam"); cam.type = "ORTHO"; cam.ortho_scale = 3.6
co = lib.link_obj(bpy.data.objects.new("cam", cam))
co.location = (0, -8, 0.4); co.rotation_euler = (math.radians(90), 0, 0)
scene.camera = co
scene.render.engine = "CYCLES"; scene.cycles.samples = 96; scene.cycles.use_denoising = True
scene.render.film_transparent = True
scene.render.resolution_x = scene.render.resolution_y = 72
scene.render.image_settings.file_format = "PNG"; scene.render.image_settings.color_mode = "RGBA"
scene.view_settings.view_transform = "Standard"; scene.view_settings.look = "High Contrast"
for name, c in COLOURS:
    gb.inputs["Base Color"].default_value = (*c, 1)
    gb.inputs["Emission Color"].default_value = (*c, 1)
    scene.render.filepath = os.path.join(OUT, f"bulb_{name}_00.png")
    bpy.ops.render.render(write_still=True)
    print("bulb", name)
