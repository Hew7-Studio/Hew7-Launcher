# Renders one miniature in the LCM style. Usage:
#   blender -b --factory-startup -P tools/miniatures/render.py -- <name> [still]
# Runs characters/<name>.py, which defines ORTHO (frame height in model units), FOCUS (the point the
# camera centres on), build() -> dict with at least "body", and poses(built) -> {clip: pose(k)}.
# Lights, camera, colour, frame size, frame counts and fps all come from miniature_style.json.
import bpy, importlib.util, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import lib

argv = sys.argv[sys.argv.index("--") + 1:]
name = argv[0]
still = len(argv) > 1 and argv[1] == "still"
quick = "quick" in argv  # fewer samples while shaping
hq = "hq" in argv  # full samples at 512 px, for showing
lib.reset()
spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, "characters", f"{name}.py"))
char = importlib.util.module_from_spec(spec)
spec.loader.exec_module(char)
c = char.build()
clips = char.poses(c)
lib.stage(c["body"].name, char.ORTHO, char.FOCUS)
if hq:
    bpy.context.scene.render.resolution_x = bpy.context.scene.render.resolution_y = 512
if quick:
    bpy.context.scene.cycles.samples = 16
    bpy.context.scene.render.resolution_x = bpy.context.scene.render.resolution_y = 512
out = os.path.join(HERE, "out", name)
only = [a[5:] for a in argv if a.startswith("only:")]  # only:<clip> re-renders just that clip
if only:
    clips = {k: v for k, v in clips.items() if k in only}
tests = [a[5:] for a in argv if a.startswith("pose:")]  # pose:<clip>:<k> renders single test frames
if tests:
    os.makedirs(out, exist_ok=True)
    for t in tests:
        clip, k = t.split(":")
        clips[clip](float(k))
        bpy.context.view_layer.update()
        bpy.context.scene.render.filepath = os.path.join(out, f"test_{clip}_{k}.png")
        bpy.ops.render.render(write_still=True)
elif still:
    os.makedirs(out, exist_ok=True)
    clips["idle"](0.1)
    bpy.context.scene.render.filepath = os.path.join(out, "still.png")
    bpy.ops.render.render(write_still=True)
else:
    lib.render_clips(os.path.join(out, "frames"), clips, char.ORTHO, getattr(char, "PROTOTYPE", False))
print("done", name)
