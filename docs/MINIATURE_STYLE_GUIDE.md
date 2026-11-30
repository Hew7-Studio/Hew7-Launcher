# Miniature Style Guide: Living Cinematic Miniatures (LCM v1.2)

Every miniature character in Hew7 (the festive visitors on the weather pill and the screensaver's
glass box, and any character added later) follows this guide. The machine-readable version is
[`tools/miniatures/miniature_style.json`](../tools/miniatures/miniature_style.json); the render
pipeline reads its settings from there, so the two never disagree. When they seem to, the JSON wins
for numbers and this guide wins for intent.

## The benchmark

The master reference is the **LCM reindeer**: a young reindeer in a three-quarter view facing right,
with a warm brown coat, cream throat and belly, white tail, dark hooves, velvet-textured antlers,
large glossy eyes, and a red leather collar with gold bells. It is kept at
`tools/miniatures/reference/reindeer_lcm_reference.gif`. That folder isn't published, because the
image's rights haven't been confirmed for redistribution.

Hold every new character next to it. If it would look out of place standing beside the reindeer on a
shelf of collectibles, it isn't finished.

## What every miniature must have

**Anatomy.** Real anatomy of the species, made endearingly young (v1.1, after the reindeer review):
- the head about 15–25% larger than an adult's, with a rounder skull and forehead
- a short muzzle or beak and a slightly plump body
- smaller antlers or horns than an adult's
- correct joints, hooves, paws and claws
- a calm, relaxed expression

It must not be cartoon-like: no oversized heads, no rubbery limbs.

**Eyes.** The eyes carry the character's warmth. They are moderately enlarged, about 115–125% of
natural size, and set into the head. They have:
- a warm-coloured iris with a darker pupil
- a soft upper lid resting over the top of the eye
- a few lashes
- a soft sparkle of light and a lid line

Never make them solid black, bulging or bigger than that: in the v1.1 test, eyes like that made the
reindeer look like it was staring, which read as scary rather than cute. The character looks gently
at the world, not straight into the camera.

**Surface.** Highly detailed real fur, feathers, skin or scales:
- groomed hair with direction, clumping and length changes (short on the face and legs, longer on
  the neck, chest and tail)
- layered feathers
- textured skin

Noise on a smooth surface does not count as fur.

**Finish.** A premium collectible figurine: a clean, readable silhouette, crisp sculpted detail and
believable materials. Leather, metal and glass look like leather, metal and glass. No toy plastic,
outlines or flat shading.

**Colour.** Natural species colours, rich but believable. Festive accessories (collars, bells,
hats, lanterns) may be saturated: deep red, warm gold, holly green.

**Lighting.** Soft cinematic light:
- a warm key light from the top left, matching the light on Hew7's glass
- a cool rim light behind, so the figure separates from any wallpaper
- a gentle fill

Every character uses the same three lights. They are defined in the JSON.

**Background.** Transparent: no ground, no scenery and no baked shadow. Hew7 draws the contact
shadow, so it follows the surface the character stands on.

**View.** A three-quarter view facing right, from slightly above, through an orthographic camera.
The app mirrors the frames when the character walks left.

## Movement

Every character breathes, blinks and moves like a living thing.
- **Always:** breathing (a 1–2% chest rise), blinks every 3–6 seconds, small weight shifts.
- **Secondary motion:** ear flicks, tail swishes, and fur, feathers and accessories that follow
  through (a bell swings after the head turns).
- **Required clips:**
  - `idle`: a seamless loop that includes a blink
  - `walk`: a loop
  - `look`: the head turns towards the viewer and back
  - `react`: played when the weather pill is selected
- **Optional clips:**
  - `graze`: eat, sniff, peck or preen
  - `paw`: groom, paw or scratch
  - `fly`

The clip names, frame counts and frame rates are in the JSON. Loops must join without a jump.
One-shot clips start and end close to the idle pose.

## Seasonal effects (falling and drifting things)

Leaves, petals, snow, colour powder, fireflies and pollen are atmosphere: they blend into the picture
and never overpower it. They follow these rules (set after reviewing the autumn leaves on the TV):
- **Softened colours:** about 60% saturation and slightly darker than the source art (the `Muted`
  filter in `SeasonalLayer.kt`).
- **See-through:** about 70% opacity for the main layer, about 35% for the large near-camera layer,
  and about 75% for pieces resting on the dock or the weather pill.
- **Sparse:** about 9–11 pieces in the main layer and 2 near ones, with snow and powder kept light.
- **Small:** near pieces are no more than about twice the main size.

New effects start from these values.

## How it fits the app (architecture)

- **On the TV:** `Miniatures.kt` decides what the character does (a small behaviour simulation:
  idle, walk, look, react…) and where it stands. `MiniSprites` then plays the matching rendered
  clip. The app adds position, hops, the shadow, shivers, sparkles and mirroring. Drawing a frame is
  one bitmap draw, so it costs almost nothing.
- **Asset format:** `app/src/main/assets/minis/<name>/`, with one lossy WebP strip with alpha per
  clip, plus `meta.json` (frame size, frame height in model units, where the feet are, and the
  clips). The budget is about 900 KB per character.
- **Fallback:** a character without rendered assets is drawn with simple vector shapes. That is a
  fallback only; nothing ships on purpose that way.

The formats I considered and rejected for the TV:
- **Real-time 3D** (Filament or SceneView): adds several MB to the app and real GPU and CPU load on
  TVs whose screensaver already uses 35–60% of a core.
- **Video:** no reliable transparency on Android TV.
- **Lottie and other vectors:** can't hold realistic fur.

## The pipeline (`tools/miniatures/`)

1. **Source model**: a sculpted, rigged body with groomed fur or feathers. It's built in house in
   the character script, the way the reindeer is:
   - **Anatomy:** joint positions from the species' real skeleton, with the youthful adjustments.
   - **Sculpt:** muscle masses (`sculpt_body`) fused into one continuous surface, then voxel-remeshed
     and relaxed. Eye sockets are carved in.
   - **Rig:** an armature on the same joints (`rig`), weighted automatically (`bind`).
     Accessories follow their bones (`attach`).
   - **Coat:** colours painted by zone (`paint`), then groomed fur per colour zone with length maps
     (`weights`, `groom`).

   A model from an artist or a marketplace (in `models/<name>/`, loaded with `load_model`, licence
   beside it) is equally fine. **Bodies assembled from separate primitive shapes (spheres and tubes)
   are only layout prototypes.** They are marked `PROTOTYPE = True` and are never released.
2. **Character script** `characters/<name>.py`: loads the source model, adds the festive
   accessories, and defines each clip as poses of the rig over time. It never sets its own lights,
   camera or colour management; those come from the style config.
3. **Render:**

   ```
   blender -b --factory-startup -P tools/miniatures/render.py -- <name>
   ```

   It applies the LCM stage from the JSON, renders every clip, and writes the frames and
   `meta.json`.
4. **Pack:**

   ```
   python tools/miniatures/pack.py <name>
   ```

   It writes the WebP strips into the app's assets.
5. **Check:**

   ```
   python tools/miniatures/check.py <name>
   ```

   It confirms the required clips, the frame size, transparent edges, the feet anchor, the size
   budget, and that it isn't a prototype. Fix any failure before building the app.
6. **Review by eye** next to the reference, on the TV, at home-screen size and on the screensaver.

## Adding a new miniature (checklist)

- [ ] A source model meeting the requirements above, with its licence.
- [ ] A character script with every required clip.
- [ ] Rendered with `render.py` (no custom lighting), packed and checked.
- [ ] Wired in `miniFor()` in `Miniatures.kt` (which festival or occasion it belongs to).
- [ ] Checked on the TV beside the reindeer: anatomy, eyes, fur, lighting, motion.
- [ ] A line in `CHANGELOG.md`.
