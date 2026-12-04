#!/usr/bin/env python3
"""Génère les deux sons de l'alarme de zone d'air du mod gscore (synthèse numpy, aucun échantillon extérieur).

Usage : python -P tools/gen_zone_alarm_sounds.py

  - oxygen/zone_alarm.ogg   : alerte rouge (fuite d'air, oxygène épuisé), klaxon de vaisseau sci-fi en boucle (une unité de 1,1 s :
                              montée rapide puis longue plainte descendante 880 -> 440 Hz, dents de scie désaccordées, écho
                              circulaire), rejoué à chaque unité par le jeu, plus présent que l'alarme personnelle `oxygen/alarm.ogg` ;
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


ALARM_SECONDS = 1.1


def saw_bank(phase, fc, partials=40):
    """Band limited saw: the partials fall as 1/k and are rolled off above the (moving) cutoff fc, so the filter can sweep."""
    out = np.zeros_like(phase)
    for k in range(1, partials + 1):
        out += np.sin(k * phase) / k / (1.0 + (k * FUNDAMENTAL_HZ / np.maximum(fc, 1.0)) ** 4)
    return out


FUNDAMENTAL_HZ = 600.0


def zone_alarm():
    """Sci-fi ship klaxon, one loop unit of ALARM_SECONDS: a fast rise then a long falling wail (880 -> 440 Hz) on two detuned
    saws and a sub, a filter that closes with the pitch, a light digital tremolo and a circular echo, so that the tail wraps
    around the unit and the siren repeats without a seam (the game plays it again every unit)."""
    n = int(ALARM_SECONDS * SR)
    t = np.arange(n) / SR
    rise, fall = 0.10, 0.80
    freq = np.where(t < rise, 700.0 + (880.0 - 700.0) * (t / rise),
                    880.0 * (440.0 / 880.0) ** np.clip((t - rise) / fall, 0.0, 1.0))
    phase = 2 * np.pi * np.cumsum(freq) / SR
    cutoff = 900.0 + 2600.0 * (freq - 440.0) / 440.0
    global FUNDAMENTAL_HZ
    FUNDAMENTAL_HZ = 600.0
    voice = saw_bank(phase, cutoff) + 0.8 * saw_bank(phase * 1.006, cutoff) + 0.9 * np.sin(phase * 0.5)
    env = np.minimum(1.0, t / 0.008) * np.where(t < rise + fall, 1.0, np.exp(-(t - rise - fall) / 0.035))
    env *= 1.0 - 0.10 * np.sin(2 * np.pi * 16.0 * t) ** 2
    dry = voice * env
    # a short thump on the downbeat, like a bulkhead hum
    thump = np.sin(2 * np.pi * 70.0 * t) * np.exp(-t / 0.09) * 0.55
    dry += thump
    out = dry.copy()
    for delay, gain in ((0.19, 0.34), (0.37, 0.18), (0.55, 0.09)):
        out += gain * np.roll(dry, int(delay * SR))
    out = np.tanh(1.7 * out / max(1e-9, np.max(np.abs(out))))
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
