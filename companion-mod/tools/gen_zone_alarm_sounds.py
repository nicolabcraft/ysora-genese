#!/usr/bin/env python3
"""Génère les deux sons de l'alarme de zone d'air du mod gscore (synthèse numpy, aucun échantillon extérieur).

Usage : python -P tools/gen_zone_alarm_sounds.py

Modèles donnés par Nicolas (#17) : l'alerte bleue et l'alerte rouge de Star Trek Voyager. Ces sons sont protégés, aucun n'est
repris : ce sont des sons synthétisés dans le même esprit.
  - oxygen/zone_alarm.ogg   : fuite d'air (niveau 2), façon alerte bleue : deux pulsations graves et chaudes qui ondulent
                              (tremolo rapide), une unité de 2,0 s rejouée par le jeu ;
  - oxygen/zone_out.ogg     : plus d'oxygène (niveau 3), façon alerte rouge : un klaxon qui monte (« whoop ») 420 -> 950 Hz,
                              dents de scie désaccordées, écho, une unité de 1,5 s rejouée par le jeu ;
  - oxygen/zone_warning.ogg : alerte orange (oxygène bas), trois bips doux à 990 Hz, 0,62 s, plus discret.
Les durées sont celles de AirAlarmHud.PERIOD_MS (une unité par période).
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



def saw_bank(phase, fc, partials=40):
    """Band limited saw: the partials fall as 1/k and are rolled off above the (moving) cutoff fc, so the filter can sweep."""
    out = np.zeros_like(phase)
    for k in range(1, partials + 1):
        out += np.sin(k * phase) / k / (1.0 + (k * FUNDAMENTAL_HZ / np.maximum(fc, 1.0)) ** 4)
    return out


FUNDAMENTAL_HZ = 600.0


def echo(dry, taps):
    out = dry.copy()
    for delay, gain in taps:
        out += gain * np.roll(dry, int(delay * SR))
    return out


def zone_alarm():
    """Fuite d'air, façon alerte bleue : deux pulsations de 0,62 s sur un ton grave (330 Hz qui glisse vers 300 Hz), sinus et
    harmoniques impaires douces, tremolo de 11 Hz qui fait onduler le son, écho court ; 2,0 s par unité."""
    n = int(2.0 * SR)
    out = np.zeros(n)
    for start in (0.0, 0.8):
        d = 0.62
        t = np.arange(int(d * SR)) / SR
        freq = 330.0 * (300.0 / 330.0) ** (t / d)
        phase = 2 * np.pi * np.cumsum(freq) / SR
        voice = np.sin(phase) + 0.35 * np.sin(3 * phase) + 0.12 * np.sin(5 * phase) + 0.25 * np.sin(2 * phase * 1.003)
        env = np.minimum(1.0, t / 0.05) * np.minimum(1.0, (d - t) / 0.12)
        env *= 0.62 + 0.38 * np.sin(2 * np.pi * 11.0 * t) ** 2
        place(out, start, voice * env)
    out = echo(out, ((0.12, 0.30), (0.24, 0.14)))
    out = np.tanh(1.4 * out / max(1e-9, np.max(np.abs(out))))
    return normalise(out, -3.0)


def zone_out():
    """Plus d'oxygène, façon alerte rouge : un klaxon qui monte de 420 à 950 Hz en 0,85 s, tient 0,15 s puis s'éteint, sur deux
    scies désaccordées et une sous-octave, filtre qui s'ouvre avec la note, écho circulaire ; 1,5 s par unité."""
    global FUNDAMENTAL_HZ
    FUNDAMENTAL_HZ = 600.0
    n = int(1.5 * SR)
    t = np.arange(n) / SR
    rise, hold = 0.85, 0.15
    freq = np.where(t < rise, 420.0 * (950.0 / 420.0) ** (t / rise), 950.0)
    phase = 2 * np.pi * np.cumsum(freq) / SR
    cutoff = 800.0 + 3000.0 * (freq - 420.0) / 530.0
    voice = saw_bank(phase, cutoff) + 0.8 * saw_bank(phase * 1.007, cutoff) + 0.7 * np.sin(phase * 0.5)
    env = np.minimum(1.0, t / 0.02) * np.where(t < rise + hold, 1.0, np.exp(-(t - rise - hold) / 0.05))
    out = echo(voice * env, ((0.21, 0.30), (0.42, 0.15)))
    out = np.tanh(1.8 * out / max(1e-9, np.max(np.abs(out))))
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
    for name, samples in (("zone_alarm", zone_alarm()), ("zone_out", zone_out()), ("zone_warning", zone_warning())):
        encode(samples, OUT / f"{name}.ogg")
        print(f"{name}.ogg : {len(samples) / SR:.2f} s")
