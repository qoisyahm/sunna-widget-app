"""Cleans tools/salat_source.wav and writes the prayer-time sound in five volumes (res/raw/salat_1..5.wav).

The recording has a steady hiss under the voice and deep bass that makes phone speakers rattle.
A notification channel always plays its file at full level, so each volume needs its own file.

    python tools/make_salat_sound.py
"""
import wave
from pathlib import Path

import numpy as np
from scipy import signal
from scipy.ndimage import uniform_filter

ROOT = Path(__file__).resolve().parent.parent
RAW = ROOT / "app/src/main/res/raw"
OUT_RATE = 22050
VOICE = (1.25, 2.9)  # seconds where the hiss is present
LEVELS = {1: -20, 2: -14, 3: -9, 4: -4, 5: 0}  # dB, one per slider step


def load(path):
    with wave.open(str(path)) as w:
        return np.frombuffer(w.readframes(w.getnframes()), "<i2") / 32768, w.getframerate()


def x_drum(x, rate):
    return signal.sosfiltfilt(signal.butter(2, 140, "highpass", fs=rate, output="sos"), x)


def clean(x, rate):
    hop, size = 256, 1024
    f, t, z = signal.stft(x, rate, nperseg=size, noverlap=size - hop)
    power = np.abs(z) ** 2
    voiced = power[:, (t > VOICE[0]) & (t < VOICE[1])]
    # Hiss = what stays in each band even when the voice doesn't use it. Below 1.5 kHz that would be the voice itself.
    noise = np.percentile(voiced, 25, axis=1) * 1.6
    noise = np.where(f < 1500, np.median(noise[(f > 4000) & (f < 9000)]), noise)[:, None]
    # Wide smoothing: a jumpy gain would turn the hiss into bubbling.
    smooth = uniform_filter(power, (5, 9))
    gain = np.maximum(1 - 3 * noise / (smooth + 1e-12), 0.05)
    gain = uniform_filter(gain, (3, 7))
    _, y = signal.istft(z * gain, rate, nperseg=size, noverlap=size - hop)
    y = y[: len(x)]
    y = signal.sosfiltfilt(signal.butter(2, 140, "highpass", fs=rate, output="sos"), y)
    # The voice stops around 4 kHz, so everything above it is hiss. The drum before it is clean and keeps its attack.
    dull = signal.sosfiltfilt(signal.butter(4, 4600, "lowpass", fs=rate, output="sos"), y)
    drum = signal.sosfiltfilt(signal.butter(3, 9000, "lowpass", fs=rate, output="sos"), x_drum(x, rate))
    fade = np.clip((np.arange(len(y)) / rate - 1.05) / 0.08, 0, 1)
    y = drum * (1 - fade) + dull * fade
    y = signal.resample_poly(y, OUT_RATE, rate)
    edge = int(0.004 * OUT_RATE)
    y[:edge] *= np.linspace(0, 1, edge)
    tail = int(0.15 * OUT_RATE)
    y[-tail:] *= np.linspace(1, 0, tail)
    return y


def even_out(y):
    """Brings quiet and loud parts closer together with a slow gain, so it can be louder without clipping."""
    env = np.sqrt(uniform_filter(y**2, int(0.12 * OUT_RATE)))
    ref = env.max()
    gain = (np.maximum(env, ref * 0.12) / ref) ** -0.35
    y = y * gain
    return y / np.abs(y).max() * 0.95


def main():
    x, rate = load(ROOT / "tools/salat_source.wav")
    y = even_out(clean(x, rate))
    for name, db in LEVELS.items():
        pcm = np.round(y * 10 ** (db / 20) * 32767).astype("<i2")
        with wave.open(str(RAW / f"salat_{name}.wav"), "wb") as w:
            w.setnchannels(1), w.setsampwidth(2), w.setframerate(OUT_RATE)
            w.writeframes(pcm.tobytes())


if __name__ == "__main__":
    main()
