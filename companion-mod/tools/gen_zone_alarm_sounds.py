#!/usr/bin/env python3
"""Génère les deux sons de l'alarme de zone d'air du mod gscore (synthèse numpy, aucun échantillon extérieur).

Usage : python -P tools/gen_zone_alarm_sounds.py

  - oxygen/zone_alarm.ogg   : alerte rouge (fuite d'air, oxygène épuisé), klaxon à deux notes (740 Hz puis 555 Hz) répété
                              deux fois, 1,0 s, plus présent que l'alarme personnelle `oxygen/alarm.ogg` ;
  - oxygen/zone_warning.ogg : alerte orange (oxygène bas), trois bips doux à 990 Hz, 0,62 s, plus discret.
Ogg Vorbis mono 44,1 kHz qualité 4, crête à -2 dBFS (rouge) et -4 dBFS (orange), via ffmpeg (libvorbis).
Les événements de sons et les sous-titres sont dans assets/gscore/sounds.json et les fichiers de langue (écrits à la main,
pour ne pas réordonner ces fichiers partagés).
"""
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import numpy as np

SR = 44100
ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src" / "main" / "resources" / "assets" / "gscore" / "sounds" / "oxygen"


def tone(freq, seconds, harmonics):
    t = np.arange(int(seconds * SR)) / SR
    env = np.minimum(1.0, t / 0.012) * np.minimum(1.0, (seconds - t) / 0.03)
    wave_ = sum(amp * np.sin(2 * np.pi * freq * (k + 1) * t) for k, amp in enumerate(harmonics))
    return wave_ * env


def place(out, start, samples):
    i = int(start * SR)
    out[i:i + len(samples)] += samples


def normalise(x, peak_db):
    return x / max(1e-9, np.max(np.abs(x))) * 10 ** (peak_db / 20)


def zone_alarm():
    out = np.zeros(int(1.0 * SR))
    for repeat in (0.0, 0.5):
        place(out, repeat, tone(740.0, 0.22, (1.0, 0.0, 0.33, 0.0, 0.14)))
        place(out, repeat + 0.24, tone(555.0, 0.22, (1.0, 0.0, 0.33, 0.0, 0.14)))
    return normalise(out, -2.0)


def zone_warning():
    out = np.zeros(int(0.62 * SR))
    for k in range(3):
        place(out, k * 0.2, tone(990.0, 0.11, (1.0, 0.18)))
    return normalise(out, -4.0)


def encode(samples, dst: Path):
    pcm = (np.clip(samples, -1, 1) * 32767).astype("<i2")
    with tempfile.TemporaryDirectory() as tmp:
        wav = Path(tmp) / "x.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(pcm.tobytes())
        r = subprocess.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(wav), "-ac", "1", "-ar", str(SR),
                            "-c:a", "libvorbis", "-q:a", "4", str(dst)], capture_output=True)
        if r.returncode != 0:
            sys.exit(r.stderr.decode("utf-8", "replace"))


if __name__ == "__main__":
    for name, samples in (("zone_alarm", zone_alarm()), ("zone_warning", zone_warning())):
        encode(samples, OUT / f"{name}.ogg")
        print(f"{name}.ogg : {len(samples) / SR:.2f} s")
