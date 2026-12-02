#!/usr/bin/env python3
"""Génère les sons synthétiques de l'introduction et de l'alarme d'oxygène pour le mod gscore.

Usage : python -P tools/gen_intro_sounds.py

Sons (tous synthétisés ici avec numpy, donc propres au projet, aucune source externe) :
  - oxygen/alarm.ogg      : alarme discrète de VESTA, deux impulsions douces (660 Hz puis 520 Hz), 0,55 s ;
  - intro/descent.ogg     : rugissement de la Méridienne qui tombe, 9,5 s, en crescendo (bruit filtré qui monte, grondement) ;
  - intro/impact.ogg      : impact, 5 s (claque, chute de basse, grondement, éboulis).
Ogg Vorbis mono 44,1 kHz qualité 4, crête normalisée à -2 dBFS, via ffmpeg (libvorbis). Déclare aussi les événements dans
assets/gscore/sounds.json et leurs sous-titres dans les fichiers de langue.
"""
import json
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import numpy as np

SR = 44100
PEAK = 10 ** (-2 / 20)
ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "gscore"
RNG = np.random.default_rng(20261202)


def lowpass(x, cutoff):
    """Passe-bas un pôle, cutoff en Hz (scalaire ou tableau échantillon par échantillon)."""
    a = 1.0 - np.exp(-2.0 * np.pi * np.asarray(cutoff) / SR)
    a = np.broadcast_to(a, x.shape)
    y = np.empty_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc += a[i] * (x[i] - acc)
        y[i] = acc
    return y


def t_axis(seconds):
    return np.arange(int(seconds * SR)) / SR


def normalise(x):
    return x / max(1e-9, np.max(np.abs(x))) * PEAK


def fade(x, fade_in, fade_out):
    n_in, n_out = int(fade_in * SR), int(fade_out * SR)
    if n_in:
        x[:n_in] *= np.linspace(0, 1, n_in)
    if n_out:
        x[-n_out:] *= np.linspace(1, 0, n_out)
    return x


def alarm():
    out = np.zeros(int(0.55 * SR))
    for start, freq in ((0.0, 660.0), (0.26, 520.0)):
        t = t_axis(0.22)
        env = np.sin(np.pi * np.clip(t / 0.22, 0, 1)) ** 1.5
        tone = (np.sin(2 * np.pi * freq * t) + 0.25 * np.sin(2 * np.pi * freq * 2 * t)) * env
        i = int(start * SR)
        out[i:i + len(tone)] += tone
    return fade(normalise(out), 0.005, 0.02)


def descent():
    n = int(9.5 * SR)
    t = np.arange(n) / SR
    swell = (t / 9.5) ** 2.2
    white = RNG.standard_normal(n)
    # le bruit s'éclaircit à mesure que la Méridienne descend
    cutoff = 250.0 + 5200.0 * (t / 9.5) ** 1.5
    roar = lowpass(white, cutoff)
    roar /= np.max(np.abs(roar))
    rumble = np.sin(2 * np.pi * np.cumsum(38.0 + 22.0 * (t / 9.5)) / SR) * 0.55
    crackle = (RNG.random(n) < 0.0009 + 0.004 * (t / 9.5)) * RNG.standard_normal(n)
    crackle = lowpass(crackle, 3500.0) * 6.0
    x = (roar * 0.9 + rumble + crackle * 0.35) * (0.08 + swell)
    return fade(normalise(x), 0.4, 0.08)


def impact():
    n = int(5.0 * SR)
    t = np.arange(n) / SR
    white = RNG.standard_normal(n)
    click = lowpass(white, 4500.0) * np.exp(-t / 0.05)
    boom_freq = 28.0 + 70.0 * np.exp(-t / 0.35)
    boom = np.sin(2 * np.pi * np.cumsum(boom_freq) / SR) * np.exp(-t / 1.4)
    tail = lowpass(white, 220.0) * 3.5 * np.exp(-t / 1.9)
    debris_gate = (RNG.random(n) < 0.0007) * (np.exp(-t / 2.4))
    debris = lowpass(debris_gate * RNG.standard_normal(n), 2600.0) * 12.0
    x = click * 1.2 + boom * 1.1 + tail * 0.8 + debris * 0.5
    return fade(normalise(x), 0.001, 0.4)


def encode(samples, dst: Path):
    dst.parent.mkdir(parents=True, exist_ok=True)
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


def read_json(path: Path):
    raw = path.read_bytes().decode("utf-8")
    return json.loads(raw), "\r\n" if "\r\n" in raw else "\n"


def write_json(path: Path, data, newline):
    path.write_bytes((json.dumps(data, ensure_ascii=False, indent=2).replace("\n", newline) + newline).encode("utf-8"))


def main():
    sounds = {
        "oxygen.alarm": ("oxygen/alarm", alarm(), 0.5, "VESTA : alarme d'air", "VESTA: air alarm"),
        "intro.descent": ("intro/descent", descent(), 1.0, "La Méridienne tombe", "The Meridian falls"),
        "intro.impact": ("intro/impact", impact(), 1.0, "Impact de la Méridienne", "The Meridian crashes"),
    }
    for event, (path, samples, _volume, _fr, _en) in sounds.items():
        encode(samples, ASSETS / "sounds" / f"{path}.ogg")
        print(f"{path}.ogg : {len(samples) / SR:.2f} s")
    data, nl = read_json(ASSETS / "sounds.json")
    for event, (path, _s, volume, _fr, _en) in sounds.items():
        data[event] = {"subtitle": f"subtitles.gscore.{event}",
                       "sounds": [{"name": f"gscore:{path}", "volume": volume, "stream": False}]}
    write_json(ASSETS / "sounds.json", data, nl)
    for lang_file, index in (("fr_fr.json", 3), ("en_us.json", 4)):
        lang, nl = read_json(ASSETS / "lang" / lang_file)
        for event, entry in sounds.items():
            lang[f"subtitles.gscore.{event}"] = entry[index]
        write_json(ASSETS / "lang" / lang_file, lang, nl)


if __name__ == "__main__":
    main()
