"""Renders the widget preview images (res/drawable*-xxhdpi/widget_preview_*.webp).

Android 12+ launchers draw android:previewLayout, but many (XOS, HiOS, older ones) only
read android:previewImage. The images are rendered from the same preview layouts by
PreviewExportActivity, so install the debug build on a connected phone first.

    python tools/make_widget_previews.py [path/to/adb]
"""
import io
import subprocess
import sys
import time
from pathlib import Path

from PIL import Image

PKG = "app.project.secondhand"
RES = Path(__file__).resolve().parent.parent / "app/src/main/res"
NAMES = ["ayah", "next_prayer", "schedule", "tasbih", "quote", "goals"]
ADB = sys.argv[1] if len(sys.argv) > 1 else "adb"


def adb(*args: str) -> bytes:
    return subprocess.run([ADB, *args], check=True, capture_output=True, timeout=30).stdout


adb("shell", "run-as", PKG, "rm", "-rf", "files/previews")
adb("shell", "am", "start", "-n", f"{PKG}/id.sunna.app.PreviewExportActivity")
for _ in range(20):
    time.sleep(0.5)
    if b"done" in subprocess.run([ADB, "shell", "run-as", PKG, "ls", "files/previews"], capture_output=True, timeout=30).stdout:
        break
else:
    sys.exit("The phone did not finish rendering.")

for lang, folder in (("id", "drawable-xxhdpi"), ("en", "drawable-en-xxhdpi")):
    (RES / folder).mkdir(exist_ok=True)
    for name in NAMES:
        png = adb("exec-out", "run-as", PKG, "cat", f"files/previews/{lang}_{name}.png")
        out = RES / folder / f"widget_preview_{name}.webp"
        Image.open(io.BytesIO(png)).save(out, "WEBP", lossless=True, method=6)
        print(out.relative_to(RES), out.stat().st_size // 1024, "KB")
