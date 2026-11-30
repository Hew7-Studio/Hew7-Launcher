# Draws a coordinate grid over a cut-out (for placing a character's bones).
import sys
from PIL import Image, ImageDraw
n = sys.argv[1]
c = Image.open(f"out/{n}/cutout.png")
bg = Image.new("RGBA", c.size, (40, 44, 52, 255)); bg.alpha_composite(c)
d = ImageDraw.Draw(bg)
for x in range(0, c.width, 50):
    d.line([(x, 0), (x, c.height)], fill=(255, 255, 0, 110)); d.text((x + 2, 2), str(x), fill=(255, 255, 0, 255))
for y in range(0, c.height, 50):
    d.line([(0, y), (c.width, y)], fill=(0, 255, 255, 110)); d.text((2, y + 2), str(y), fill=(0, 255, 255, 255))
bg.convert("RGB").save(f"out/{n}/grid.png")
