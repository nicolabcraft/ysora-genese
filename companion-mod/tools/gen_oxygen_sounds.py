#!/usr/bin/env python3
"""Génère les sons du manque d'air (assets/gscore/sounds/oxygen/*.ogg) pour le mod gscore.

Usage : python -P tools/gen_oxygen_sounds.py <dossier de travail> [dossier de sortie]

Sons de respiration : extraits de sons Freesound sous licence CC0 (aperçu haute qualité du site, téléchargé sans compte),
découpés, fondus, normalisés (crête à -2 dBFS), mono, Ogg Vorbis. Sons de VESTA (carillon, bip, alarme) : synthétisés
ici même (sinus et harmoniques, enveloppes), donc propres au projet. Les sources et licences sont notées dans
docs/credits-sons.md. Nécessite ffmpeg (libvorbis) et numpy.
"""
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

import numpy as np

SR = 44100
PEAK = 10 ** (-2 / 20)
UA = {"User-Agent": "Mozilla/5.0"}

# nom, id Freesound, auteur, début (s), durée (s), fondu d'entrée (s), fondu de sortie (s)
CUTS = [
    ("breath_short", 386573, "ShaneF91", 0.22, 0.80, 0.02, 0.10),
    ("pant", 386573, "ShaneF91", 0.28, 1.00, 0.02, 0.08),
    ("gasp", 204606, "pikachu09", 0.20, 1.25, 0.03, 0.12),
    ("suffocate_1", 515794, "Wildersound", 15.20, 2.40, 0.03, 0.15),
    ("suffocate_2", 515794, "Wildersound", 19.30, 2.10, 0.03, 0.15),
    ("breath_deep", 717167, "rrehl", 0.00, 3.00, 0.02, 0.20),
]


def fetch_preview(sound_id: int, user: str, work: Path) -> Path:
    target = work / f"{sound_id}.ogg"
    if target.exists():
        return target
    page = urllib.request.urlopen(urllib.request.Request(
        f"https://freesound.org/people/{user}/sounds/{sound_id}/", headers=UA), timeout=60).read().decode("utf-8")
    if "Creative Commons 0" not in page:
        raise SystemExit(f"le son {sound_id} n'est pas annoncé CC0 : arrêt")
    url = re.search(r'data-ogg="([^"]+)"', page).group(1).replace("-lq.ogg", "-hq.ogg")
    target.write_bytes(urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120).read())
    return target


def decode(path: Path) -> np.ndarray:
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)


def finish(x: np.ndarray, fade_in: float, fade_out: float) -> np.ndarray:
    x = x - np.mean(x)
    n_in = max(1, int(fade_in * SR))
    n_out = max(1, int(fade_out * SR))
    x[:n_in] *= np.linspace(0, 1, n_in)
    x[-n_out:] *= np.linspace(1, 0, n_out)
    return x * (PEAK / max(1e-9, np.max(np.abs(x))))


def encode(x: np.ndarray, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", str(path)], input=x.astype(np.float32).tobytes(), check=True)


def tone(freq: float, length: float, decay: float, harmonics=((1, 1.0), (2, 0.25), (3, 0.08))) -> np.ndarray:
    t = np.arange(int(length * SR)) / SR
    wave = sum(a * np.sin(2 * np.pi * freq * k * t) for k, a in harmonics)
    return wave * np.exp(-t * decay) * np.minimum(1.0, t / 0.006)


def silence(length: float) -> np.ndarray:
    return np.zeros(int(length * SR))


def vesta_sounds() -> dict:
    # deux notes douces, la seconde démarre sur la fin de la première
    first, second = tone(740, 0.34, 9), tone(988, 0.50, 7)
    chime = np.zeros(int(0.16 * SR) + len(second))
    chime[:len(first)] += first
    chime[int(0.16 * SR):int(0.16 * SR) + len(second)] += second
    beep = tone(880, 0.16, 18, ((1, 1.0), (2, 0.15)))
    pulse = tone(520, 0.22, 5, ((1, 1.0), (2, 0.5), (3, 0.3), (5, 0.15)))
    alarm = np.concatenate([pulse, silence(0.10), pulse])
    return {"vesta_chime": chime, "vesta_beep": beep, "vesta_alarm": alarm}


def main() -> None:
    work = Path(sys.argv[1]).resolve()
    out = Path(sys.argv[2]).resolve() if len(sys.argv) > 2 else (
        Path(__file__).resolve().parent.parent / "src/main/resources/assets/gscore/sounds/oxygen")
    work.mkdir(parents=True, exist_ok=True)
    for name, sound_id, user, start, length, fade_in, fade_out in CUTS:
        samples = decode(fetch_preview(sound_id, user, work))
        clip = samples[int(start * SR):int((start + length) * SR)]
        encode(finish(clip, fade_in, fade_out), out / f"{name}.ogg")
        print(f"{name}: {len(clip) / SR:.2f} s depuis Freesound {sound_id} ({user})")
    for name, samples in vesta_sounds().items():
        encode(finish(samples, 0.004, 0.06), out / f"{name}.ogg")
        print(f"{name}: {len(samples) / SR:.2f} s synthétisé")


if __name__ == "__main__":
    main()
