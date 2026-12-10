"""Play Store icon (512x512) and feature graphic (1024x500) from the app's own icon geometry, fonts and hero photo.

Usage: python tools/make_store_graphics.py store/graphics
"""
import math, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
INK, PAPER, EMERALD = (8, 9, 11), (237, 238, 240), (140, 194, 172)
out = Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)


def circle_center(p1, p2, r, pick):
    """Center of the radius-r circle through p1 and p2; pick chooses the side."""
    (x1, y1), (x2, y2) = p1, p2
    mx, my = (x1 + x2) / 2, (y1 + y2) / 2
    d = math.dist(p1, p2); h = math.sqrt(r * r - (d / 2) ** 2)
    ux, uy = (y1 - y2) / d, (x2 - x1) / d
    return (mx + pick * h * ux, my + pick * h * uy)


def crescent(size, bg=INK, scale_from=108):
    """Same shapes as ic_launcher_foreground.xml: circle r22 minus circle r19 through the same two tips, plus the emerald dot."""
    ss = 4; S = size * ss; k = S / scale_from
    a, b = (50.26, 32.32), (74.86, 61.0)
    c_out = (54.0, 54.0)
    # the inner circle sits toward the dot (upper right), away from the outer center
    cands = [circle_center(a, b, 19, s) for s in (1, -1)]
    c_in = max(cands, key=lambda c: math.dist(c, c_out))
    img = Image.new("RGB", (S, S), bg)
    m = Image.new("L", (S, S), 0); d = ImageDraw.Draw(m)
    d.ellipse([(c_out[0] - 22) * k, (c_out[1] - 22) * k, (c_out[0] + 22) * k, (c_out[1] + 22) * k], fill=255)
    d.ellipse([(c_in[0] - 19) * k, (c_in[1] - 19) * k, (c_in[0] + 19) * k, (c_in[1] + 19) * k], fill=0)
    img.paste(PAPER, mask=m)
    ImageDraw.Draw(img).ellipse([(72 - 3) * k, (38 - 3) * k, (72 + 3) * k, (38 + 3) * k], fill=EMERALD)
    return img.resize((size, size), Image.LANCZOS)


# Play masks the icon itself, so zoom in a little past the adaptive-icon safe zone (central 84 of 108 units).
big = crescent(658)
big.crop((73, 73, 585, 585)).save(out / "icon-512.png")

# Feature graphic: dark hero photo on the right, wordmark on the left.
W, H = 1024, 500
fg = Image.new("RGB", (W, H), INK)
photo = Image.open(RES / "drawable-nodpi/hero_haram_night.webp").convert("RGB")
photo = ImageOps.fit(photo, (620, H), centering=(0.5, 0.35))
fade = Image.linear_gradient("L").rotate(90).resize((620, H))  # left dark -> right clear
fade = fade.point(lambda v: min(255, int(v * 1.6)))
fg.paste(photo, (W - 620, 0), fade)
d = ImageDraw.Draw(fg)
geist = lambda w, s: ImageFont.truetype(str(RES / f"font/geist_{w}.ttf"), s)
mark = crescent(96, bg=INK)
fg.paste(mark, (64, 96))
x, y = 72, 214
for ch in "SUNNA":
    d.text((x, y), ch, font=geist(500, 40), fill=PAPER); x += d.textlength(ch, font=geist(500, 40)) + 18
d.text((72, 282), "Ayat harian, jadwal salat,", font=geist(300, 34), fill=PAPER)
d.text((72, 324), "dan tasbih di home screen.", font=geist(300, 34), fill=(154, 157, 163))
fg.save(out / "feature-graphic-1024x500.png")
print("ok")
