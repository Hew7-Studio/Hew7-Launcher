# Hew7: notes for Claude

## Miniature characters (festive visitors and any future characters)

All miniature work follows **Living Cinematic Miniatures (LCM v1.0)**: read
`docs/MINIATURE_STYLE_GUIDE.md` and `tools/miniatures/miniature_style.json` before creating,
changing or reviewing a character. Don't ask the user to restate the style; it's defined there.

- The visual benchmark is the reindeer reference (`tools/miniatures/reference/`, local only).
- Realistic anatomy with subtly youthful proportions, slightly enlarged glossy eyes, detailed real
  fur, feathers, skin or scales, a premium collectible-figurine finish, natural colours and the
  shared soft cinematic lighting.
- Never ship characters built from primitive shapes or in a cartoon style. Released characters
  come from a sculpted, rigged source model in `tools/miniatures/models/<name>/` with its licence.
- Build with the pipeline, never by hand-tuned one-off scripts: `characters/<name>.py` ->
  `render.py` -> `pack.py` -> `check.py` (must pass), then check on the TV beside the reference.
- Lights, camera, colour management, frame size, frame counts and fps come only from
  `miniature_style.json`. To change the style, change it there and update the guide's version.
- The app plays pre-rendered WebP strips (`app/src/main/assets/minis/<name>/`) through
  `MiniSprites` in `ui/Miniatures.kt`. Don't add real-time 3D or video without discussing the TV's
  CPU and GPU budget with the user first.

## Seasonal effects

Falling and drifting effects (leaves, petals, snow, powder, fireflies) stay subtle and blend into
the background: muted colours, partly see-through, sparse and small. See "Seasonal effects" in
`docs/MINIATURE_STYLE_GUIDE.md` for the values; new effects start from them.

## Project rules

- Commits use `Hew7 Studio <Hew7-Studio@users.noreply.github.com>`; no attribution lines.
- The repository is public: never commit personal data (usernames, IP addresses, Wi-Fi or TV
  names, location, email addresses). Check before every commit and release.
- Ask before publishing a release, installing on the TV or sending it key presses, and don't
  interrupt anything playing on it.
- Before a release: personal-data check, security review, build and tests, then publish.
