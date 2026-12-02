#!/usr/bin/env python3
"""Effets sonores du crash synthétisés localement (numpy + scipy), repli de gen_crash_audio.py quand la clé ElevenLabs
n'a pas la permission « sound_generation ». Propres au projet, aucun échantillon extérieur.

Chaque fonction renvoie un tableau float mono 44,1 kHz ; gen_crash_audio.py l'écrit en wav puis passe par le même
traitement ffmpeg que les effets ElevenLabs (découpe, fondus, crête à -2 dBFS).
"""
import numpy as np
from scipy import signal

SR = 44100
RNG = np.random.default_rng(20261203)


def t_axis(seconds):
    return np.arange(int(seconds * SR)) / SR


def noise(seconds):
    return RNG.standard_normal(int(seconds * SR))


def butter(x, kind, cutoff, order=2):
    sos = signal.butter(order, cutoff, btype=kind, fs=SR, output="sos")
    return signal.sosfilt(sos, x)


def band(x, low, high, order=2):
    return butter(butter(x, "highpass", low, order), "lowpass", high, order)


def norm(x):
    return x / max(1e-9, np.max(np.abs(x)))


def klaxon(duration):
    """Sirène lente à deux tons (480 et 640 Hz) qui alterne toutes les 0,75 s, étouffée comme dans un couloir de métal."""
    t = t_axis(duration)
    step = (np.floor(t / 0.75).astype(int) % 2)
    freq = np.where(step == 0, 480.0, 640.0)
    phase = 2 * np.pi * np.cumsum(freq) / SR
    tone = np.sign(np.sin(phase)) * 0.6 + np.sin(phase) * 0.4  # carrée adoucie
    local = (t % 0.75) / 0.75
    env = np.clip(local / 0.04, 0, 1) * np.clip((1 - local) / 0.12, 0, 1)
    out = butter(tone * env, "lowpass", 2200)
    out = out + 0.25 * np.roll(out, int(0.09 * SR))  # petit écho de couloir
    return norm(out)


def hull_groan(duration):
    """Métal sous contrainte : bruit passé dans des résonances qui glissent, grincements graves."""
    t = t_axis(duration)
    n = noise(duration)
    out = np.zeros_like(n)
    for base, sweep, amp in ((110.0, 40.0, 1.0), (173.0, -55.0, 0.7), (262.0, 90.0, 0.4)):
        freq = base + sweep * np.sin(2 * np.pi * (0.35 * t + base / 300.0))
        phase = 2 * np.pi * np.cumsum(freq) / SR
        wobble = 0.55 + 0.45 * np.sin(2 * np.pi * (3.1 + base / 200.0) * t)
        out += amp * np.sin(phase + 0.9 * np.sin(phase * 0.5)) * wobble
    out += 0.35 * band(n, 90, 700)
    env = np.sin(np.pi * np.clip(t / duration, 0, 1)) ** 0.8
    return norm(butter(out * env, "lowpass", 1800))


def boom(duration, seed_shift=0.0):
    """Explosion sourde : choc grave qui retombe, claque étouffée, ferraille qui vibre ensuite."""
    t = t_axis(duration)
    freq = 28.0 + (62.0 + seed_shift) * np.exp(-t / 0.09)
    thump = np.sin(2 * np.pi * np.cumsum(freq) / SR) * np.exp(-t / 0.45)
    crack = butter(noise(duration), "lowpass", 900) * np.exp(-t / 0.07)
    rumble = butter(noise(duration), "lowpass", 160) * np.exp(-t / 0.9)
    rattle = (RNG.random(len(t)) < 0.0015) * RNG.standard_normal(len(t))
    rattle = band(rattle, 700, 4200) * np.exp(-t / 0.7) * 5.0
    return norm(thump * 1.0 + crack * 0.8 + rumble * 0.6 + rattle * 0.35)


def depressurize(duration):
    """Fuite d'air : souffle large qui s'éteint, avec des objets qui cliquettent."""
    t = t_axis(duration)
    air = band(noise(duration), 900, 9000)
    env = (1 - np.exp(-t / 0.08)) * np.exp(-t / (duration * 0.38))
    rattle = (RNG.random(len(t)) < 0.0012) * RNG.standard_normal(len(t))
    rattle = band(rattle, 500, 5000) * 4.0 * np.exp(-t / (duration * 0.5))
    return norm(air * env + 0.18 * rattle)


def reentry(duration):
    """Rentrée atmosphérique : grondement de plasma qui monte, bruit de plus en plus clair, turbulences."""
    t = t_axis(duration)
    x = t / duration
    n = noise(duration)
    low = butter(n, "lowpass", 300)
    mid = band(n, 300, 2500)
    high = band(n, 2000, 8000)
    turbulence = 0.7 + 0.3 * np.sin(2 * np.pi * (1.3 + 3.0 * x) * t) * np.sin(2 * np.pi * 0.37 * t)
    out = (low * (0.5 + 0.8 * x) + mid * (0.2 + 1.0 * x ** 1.5) + high * 0.9 * x ** 2.2) * turbulence
    out += 0.5 * np.sin(2 * np.pi * np.cumsum(46.0 + 20.0 * x) / SR) * x
    return norm(out * (0.25 + 0.75 * x ** 0.9) * np.clip(t / 0.8, 0, 1))


def squelch(duration):
    """Clic de radio puis brève rafale de parasites."""
    t = t_axis(duration)
    click = (np.abs(t - 0.02) < 0.004) * 1.0
    burst = band(noise(duration), 400, 3400) * np.exp(-np.clip(t - 0.03, 0, None) / 0.12) * (t > 0.03)
    return norm(click * 0.9 + burst * 0.8)


def metal_tear(duration):
    """Tôle qui se déchire : grincement aigu qui glisse, salves de bruit métallique."""
    t = t_axis(duration)
    x = t / duration
    freq = 900.0 + 1800.0 * np.sin(np.pi * np.clip(x, 0, 1)) ** 1.2 + 90.0 * np.sin(2 * np.pi * 17.0 * t)
    phase = 2 * np.pi * np.cumsum(freq) / SR
    saw = 2 * ((phase / (2 * np.pi)) % 1.0) - 1.0
    bursts = band(noise(duration), 1500, 9000) * (0.4 + 0.6 * (np.sin(2 * np.pi * 23.0 * t) > 0.2))
    out = (saw * 0.6 + bursts * 0.7) * np.sin(np.pi * np.clip(x, 0, 1)) ** 0.7
    return norm(band(out, 600, 9500))


def radio_fade(duration):
    """Canal radio mort : souffle, craquements, qui s'éteint."""
    t = t_axis(duration)
    hiss = band(noise(duration), 500, 3600)
    pops = (RNG.random(len(t)) < 0.0007) * RNG.standard_normal(len(t))
    pops = band(pops, 400, 3500) * 6.0
    env = np.exp(-t / (duration * 0.55)) * np.clip(t / 0.15, 0, 1)
    return norm((hiss * 0.7 + pops * 0.6) * env)


def wake_beep(duration):
    """Un bip de moniteur : sinus à 1 kHz, attaque nette, extinction douce."""
    t = t_axis(duration)
    env = np.clip(t / 0.008, 0, 1) * np.exp(-np.clip(t - 0.30, 0, None) / 0.05) * (t < 0.55)
    return norm((np.sin(2 * np.pi * 1000.0 * t) + 0.12 * np.sin(2 * np.pi * 2000.0 * t)) * env)


EFFECTS = {
    "klaxon": lambda d: klaxon(d),
    "hull_groan": lambda d: hull_groan(d),
    "boom_a": lambda d: boom(d, 0.0),
    "boom_b": lambda d: boom(d, -12.0),
    "depressurize": lambda d: depressurize(d),
    "reentry": lambda d: reentry(d),
    "squelch": lambda d: squelch(d),
    "metal_tear": lambda d: metal_tear(d),
    "radio_fade": lambda d: radio_fade(d),
    "wake_beep": lambda d: wake_beep(d),
}
