"""Synthesises the prayer-time notification chime (res/raw/salat_chime.wav).

A short soft-bell "ting-nong" whose melody walks the Hijaz scale on D
(D Eb F# G), the colour many adhan openings carry, without being an adhan
or any recording. Everything here is generated, so no licence is involved.

    python tools/make_chime.py
"""
import wave
from pathlib import Path

import numpy as np

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / "app/src/main/res/raw/salat_chime.wav"

# (note, start second, length the bell rings)
D5, EB5, FS5, G5 = 587.33, 622.25, 739.99, 783.99
MELODY = [
    (D5, 0.00, 1.4),
    (EB5, 0.30, 1.4),
    (FS5, 0.60, 1.8),
    (EB5, 1.15, 1.4),
    (D5, 1.45, 2.4),
]
TOTAL = 3.6

# Soft bell: fundamental, octave, a slightly stretched twelfth and a faint high shimmer.
PARTIALS = [(1.0, 1.0, 1.6), (2.0, 0.35, 2.6), (3.01, 0.12, 4.0), (4.2, 0.05, 6.0)]


def bell(freq: float, length: float) -> np.ndarray:
    t = np.arange(int(length * RATE)) / RATE
    tone = np.zeros_like(t)
    for ratio, amp, decay in PARTIALS:
        tone += amp * np.exp(-decay * t) * np.sin(2 * np.pi * freq * ratio * t)
    attack = np.minimum(1.0, t / 0.008)  # 8 ms, no click
    return tone * attack


def main() -> None:
    out = np.zeros(int(TOTAL * RATE))
    for i, (freq, start, length) in enumerate(MELODY):
        s = int(start * RATE)
        note = bell(freq, length) * (0.8 if i in (1, 3) else 1.0)
        end = min(len(out), s + len(note))
        out[s:end] += note[: end - s]
    fade = int(0.4 * RATE)
    out[-fade:] *= np.linspace(1, 0, fade)
    out = out / np.abs(out).max() * 0.7
    OUT.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes((out * 32767).astype("<i2").tobytes())
    print(OUT, f"{OUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
