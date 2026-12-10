"""Turn the downloaded Unsplash photos into the app's dark, low-exposure monochrome heroes.

Usage: python tools/make_photos.py <folder with raw1.jpg..raw5.jpg> app/src/main/res/drawable-nodpi
Sources and photographers are listed in assets/SOURCES.txt (Unsplash License).
"""
import sys
from pathlib import Path
from PIL import Image, ImageEnhance, ImageOps

# raw file -> drawable name (order matches the download list in SOURCES.txt)
NAMES = {
    "raw1.jpg": "hero_kaaba_corner",
    "raw2.jpg": "hero_kaaba_arch",
    "raw3.jpg": "hero_nabawi_umbrella",
    "raw4.jpg": "hero_nabawi_dome",
    "raw5.jpg": "hero_haram_night",
}
WIDTH = 1080

src, out = Path(sys.argv[1]), Path(sys.argv[2])
out.mkdir(parents=True, exist_ok=True)
for raw, name in NAMES.items():
    img = Image.open(src / raw).convert("RGB")
    if img.width > WIDTH:
        img = img.resize((WIDTH, round(img.height * WIDTH / img.width)), Image.LANCZOS)
    g = ImageOps.grayscale(img)
    g = ImageEnhance.Contrast(g).enhance(1.18)
    g = ImageEnhance.Brightness(g).enhance(0.55)  # low exposure, keeps highlights readable
    path = out / f"{name}.webp"
    g.save(path, "WEBP", quality=72, method=6)
    print(f"{path.name}: {g.width}x{g.height}, {path.stat().st_size // 1024} KB")
