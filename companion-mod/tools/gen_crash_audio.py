#!/usr/bin/env python3
"""Génère l'ambiance sonore du crash de la Méridienne (voix de bord, radio, effets) pour le mod gscore.

Usage :
    python -P tools/gen_crash_audio.py <dossier de travail> --env <fichier .env> [--only id,id] [--force] [--excerpt <dossier>]

Source : tools/crash/sequence.json (minutage en secondes, textes FR et EN, prompts des effets, voix des personnages).

Voix : ElevenLabs (modèle eleven_multilingual_v2), une voix de bibliothèque par personnage (annonceuse de bord, pilote,
contrôle), puis un filtre ffmpeg par personnage (haut-parleur de bord, radio brouillée). La voix de VESTA, elle, est
produite par tools/gen_vesta_voice.py (voix de Nicolas). Effets : API sound generation d'ElevenLabs
(eleven_text_to_sound_v3, repli v2), puis découpe, fondus et crête normalisée.

La clé est lue dans ELEVENLABS_API_KEY ou dans le fichier donné par --env ; elle n'est jamais écrite ni affichée.
Les sorties brutes (mp3) sont gardées dans le dossier de travail (cache par texte, voix et prompt : relancer ne redépense
rien tant que la source ne change pas).

Le script écrit :
  - assets/gscore/sounds/intro/<langue>/<id>.ogg (voix) et assets/gscore/sounds/intro/sfx/<id>.ogg (effets) ;
  - assets/gscore/intro/sequence.json (minutage en ticks et durées : lu par le mod au démarrage) ;
  - les événements « intro.<langue>.<id> » et « intro.sfx.<id> » de sounds.json ;
  - les textes « gscore.intro.line.<id> », « gscore.intro.speaker.<personnage> » et les sous-titres des effets dans fr_fr.json
    et en_us.json.
Avec --excerpt <dossier> il écrit aussi extrait-fr.ogg et extrait-en.ogg : la séquence du crash mixée dans l'ordre réel
(voix, effets, descent.ogg, impact.ogg et voix de VESTA comprises) pour une écoute hors du jeu.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gen_vesta_voice as gv  # noqa: E402

ROOT = gv.ROOT
SRC = ROOT / "tools" / "crash" / "sequence.json"
ASSETS = gv.ASSETS
SOUNDS = ASSETS / "sounds" / "intro"
MODEL = "eleven_multilingual_v2"
TICKS_PER_SECOND = 20
# Constantes de IntroCinematic reprises pour l'extrait : le choc, le bruit de chute (9,5 s, 180 ticks avant le choc) et
# le retour de la caméra.
DESCENT_BEFORE_IMPACT_TICKS = 180


def tick(seconds):
    return int(round(seconds * TICKS_PER_SECOND))


def http_post(url, key, body, accept):
    req = urllib.request.Request(url, data=json.dumps(body).encode("utf-8"), method="POST",
                                 headers={"xi-api-key": key, "Content-Type": "application/json", "Accept": accept})
    try:
        return urllib.request.urlopen(req, timeout=180).read()
    except urllib.error.HTTPError as e:
        return e


def tts(text, speaker, key, out: Path):
    data = http_post(f"https://api.elevenlabs.io/v1/text-to-speech/{speaker['voice']}?output_format=mp3_44100_128", key,
                     {"text": text, "model_id": MODEL, "voice_settings": speaker["settings"]}, "audio/mpeg")
    if isinstance(data, urllib.error.HTTPError):
        sys.exit(f"ElevenLabs a refusé la voix (HTTP {data.code}) : {data.read().decode('utf-8', 'replace')[:300]}")
    out.write_bytes(data)


class NoSoundApi(Exception):
    """La clé n'a pas la permission sound_generation (ou l'API refuse tout)."""


def sound_effect(prompt, duration, loop, key, out: Path):
    last = None
    for model in ("eleven_text_to_sound_v3", "eleven_text_to_sound_v2"):
        body = {"text": prompt, "model_id": model, "duration_seconds": duration, "prompt_influence": 0.5}
        if loop:
            body["loop"] = True
        data = http_post("https://api.elevenlabs.io/v1/sound-generation?output_format=mp3_44100_128", key, body, "audio/mpeg")
        if not isinstance(data, urllib.error.HTTPError):
            out.write_bytes(data)
            return model
        body_text = data.read().decode("utf-8", "replace")
        last = f"HTTP {data.code} : {body_text[:300]}"
        if data.code == 401 and "sound_generation" in body_text:
            raise NoSoundApi(last)
        print(f"  {model} refusé ({last})")
    sys.exit(f"ElevenLabs a refusé l'effet : {last}")


def local_effect(cid, duration, out: Path):
    """Repli : effet synthétisé par gen_crash_sfx_local.py, écrit en wav."""
    import wave
    import numpy as np
    import gen_crash_sfx_local as local
    samples = local.EFFECTS[cid](duration)
    with wave.open(str(out), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(local.SR)
        w.writeframes((np.clip(samples, -1, 1) * 32767).astype("<i2").tobytes())


def voice_chain(speaker):
    """Filtre complet d'un personnage, sans normalisation de niveau (faite ensuite par gain mesuré)."""
    head = ("[0:a]aformat=sample_rates=44100:channel_layouts=mono,silenceremove=start_periods=1:start_threshold=-50dB,"
            "areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse")
    if speaker.get("noise"):
        # souffle de radio sous la voix, passé par la même bande étroite
        return (f"{head}[v];[1:a]highpass=f=300,lowpass=f=3200[n];"
                f"[v][n]amix=inputs=2:duration=first:weights=1 {speaker['noise']}:normalize=0,{speaker['chain']}[out]")
    return f"{head},{speaker['chain']}[out]"


def process_voice(raw: Path, dst: Path, speaker):
    """Filtre du personnage dans un wav, gain mesuré pour que la moyenne atteigne la cible (loudness, en dB), limiteur et
    fondus, puis ogg. Le gain mesuré évite les écarts de loudnorm sur les phrases courtes très compressées."""
    dst.parent.mkdir(parents=True, exist_ok=True)
    wav = dst.with_suffix(".tmp.wav")
    cmd = ["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(raw)]
    if speaker.get("noise"):
        cmd += ["-f", "lavfi", "-i", "anoisesrc=color=pink:amplitude=0.5:sample_rate=44100:duration=30"]
    gv.run(cmd + ["-filter_complex", voice_chain(speaker), "-map", "[out]", "-ac", "1", "-ar", "44100", str(wav)])
    mean, _ = peak_db(wav)
    gain = speaker["loudness"] - mean
    fade_out = speaker.get("fadeOut", 0.06)
    end = (f"volume={gain:.2f}dB,alimiter=limit=0.79:level=0,afade=t=in:d=0.02,areverse,afade=t=in:d={fade_out},areverse,"
           "apad=pad_dur=0.06")
    gv.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(wav), "-af", end, "-ac", "1", "-ar", "44100",
            "-c:a", "libvorbis", "-q:a", "4", str(dst)])
    wav.unlink()


def peak_db(path: Path):
    r = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(path), "-af", "volumedetect", "-f", "null", "-"],
                       capture_output=True)
    text = r.stderr.decode("utf-8", "replace")
    mean = re.search(r"mean_volume: (-?[\d.]+) dB", text)
    peak = re.search(r"max_volume: (-?[\d.]+) dB", text)
    return float(mean.group(1)), float(peak.group(1))


def process_sfx(raw: Path, dst: Path, loop):
    dst.parent.mkdir(parents=True, exist_ok=True)
    tmp = dst.with_suffix(".tmp.ogg")
    base = ("aformat=sample_rates=44100:channel_layouts=mono" if loop else
            "aformat=sample_rates=44100:channel_layouts=mono,silenceremove=start_periods=1:start_threshold=-60dB,"
            "areverse,silenceremove=start_periods=1:start_threshold=-60dB,areverse,afade=t=in:d=0.01")
    gv.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(raw), "-af", base, "-ac", "1", "-ar", "44100",
            "-c:a", "libvorbis", "-q:a", "5", str(tmp)])
    _, peak = peak_db(tmp)
    gain = -2.0 - peak  # crête à -2 dBFS
    fade_out = "" if loop else ",afade=t=out:st=%f:d=0.08" % max(gv.duration_ms(tmp) / 1000.0 - 0.08, 0)
    gv.run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(raw), "-af", base + f",volume={gain:.2f}dB" + fade_out,
            "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "5", str(dst)])
    tmp.unlink()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("work", type=Path)
    ap.add_argument("--env")
    ap.add_argument("--only", help="ids séparés par des virgules (les autres gardent leurs fichiers)")
    ap.add_argument("--force", action="store_true", help="ignorer le cache du dossier de travail")
    ap.add_argument("--sfx-backend", choices=("auto", "elevenlabs", "local"), default="auto",
                    help="effets : API ElevenLabs (permission sound_generation), synthèse locale, ou auto (API puis repli local)")
    ap.add_argument("--excerpt", type=Path, help="dossier où écrire extrait-fr.ogg et extrait-en.ogg")
    args = ap.parse_args()

    src = json.loads(SRC.read_text(encoding="utf-8"))
    speakers = src["speakers"]
    langs = ["fr", "en"]
    only = set(args.only.split(",")) if args.only else None
    key = gv.load_key(args.env)

    durations = {}   # id -> {langue: ms} pour les voix, id -> ms pour les effets
    sfx_info = {}
    defs = {}
    skipped = set()
    backends = {}
    no_api = False
    for cue in src["cues"]:
        if cue["type"] == "again":
            continue
        defs[cue["id"]] = cue
        wanted = only is None or cue["id"] in only
        if cue["type"] == "voice":
            speaker = speakers[cue["speaker"]]
            for lang in langs:
                # "byLang" remplace des champs pour une langue (ex. une autre voix en français)
                speaker = {**speakers[cue["speaker"]], **speakers[cue["speaker"]].get("byLang", {}).get(lang, {})}
                dst = SOUNDS / lang / f"{cue['id']}.ogg"
                if wanted or not dst.exists():
                    tag = hashlib.sha1(f"{speaker['voice']}|{json.dumps(speaker['settings'], sort_keys=True)}|{cue[lang]}".encode()).hexdigest()[:10]
                    raw = args.work / "raw" / "crash" / lang / f"{cue['id']}.{tag}.mp3"
                    raw.parent.mkdir(parents=True, exist_ok=True)
                    if args.force or not raw.exists():
                        print(f"voix {cue['speaker']} {lang}/{cue['id']}")
                        tts(cue[lang], speaker, key, raw)
                    process_voice(raw, dst, speaker)
                durations.setdefault(cue["id"], {})[lang] = gv.duration_ms(dst)
        else:
            dst = SOUNDS / "sfx" / f"{cue['id']}.ogg"
            use_api = args.sfx_backend in ("auto", "elevenlabs") and not no_api
            if cue.get("requires") == "elevenlabs" and not use_api:
                if dst.exists():
                    dst.unlink()
                skipped.add(cue["id"])
                print(f"effet {cue['id']} : ignoré (demande l'API ElevenLabs, absente avec cette clé)")
                continue
            if wanted or not dst.exists():
                loop = cue.get("loop", False)
                tag = hashlib.sha1(f"{cue['prompt']}|{cue['duration']}|{loop}".encode()).hexdigest()[:10]
                raw = args.work / "raw" / "crash" / "sfx" / f"{cue['id']}.{tag}.mp3"
                raw.parent.mkdir(parents=True, exist_ok=True)
                done = False
                if use_api:
                    if args.force or not raw.exists():
                        print(f"effet {cue['id']} (ElevenLabs)")
                        try:
                            sound_effect(cue["prompt"], cue["duration"], loop, key, raw)
                        except NoSoundApi as e:
                            if args.sfx_backend == "elevenlabs":
                                sys.exit(f"la clé n'a pas la permission sound_generation : {e}")
                            print("  permission sound_generation absente : repli sur la synthèse locale")
                            no_api = True
                    done = raw.exists()
                if done:
                    process_sfx(raw, dst, loop)
                    backends[cue["id"]] = "ElevenLabs"
                else:
                    if cue.get("requires") == "elevenlabs":
                        skipped.add(cue["id"])
                        continue
                    wav = args.work / "raw" / "crash" / "sfx" / f"{cue['id']}.local.wav"
                    print(f"effet {cue['id']} (synthèse locale)")
                    local_effect(cue["id"], cue["duration"], wav)
                    process_sfx(wav, dst, loop)
                    backends[cue["id"]] = "synthèse locale"
            durations[cue["id"]] = gv.duration_ms(dst)
            sfx_info[cue["id"]] = peak_db(dst)

    src["cues"] = [c for c in src["cues"] if c["id"] not in skipped]
    for cid in skipped:
        defs.pop(cid, None)

    # --- contrôle du chevauchement des voix (VESTA comprise) dans les deux langues
    vesta_lines = json.loads((ASSETS / "vesta" / "lines.json").read_text(encoding="utf-8"))["lines"]
    vesta_ms = {l["id"]: l["durationMs"] for l in vesta_lines}
    problems = []
    for lang in langs:
        spans = []
        for cue in src["cues"]:
            if cue["type"] == "voice":
                spans.append((cue["t"], cue["t"] + durations[cue["id"]][lang] / 1000.0, cue["id"]))
        for v in src["vesta"]:
            spans.append((v["t"], v["t"] + vesta_ms[v["id"]][lang] / 1000.0, "vesta:" + v["id"]))
        spans.sort()
        print(f"--- voix {lang}")
        for a, b, name in spans:
            print(f"  {a:5.2f} -> {b:5.2f}  {name}")
        for (a1, b1, n1), (a2, b2, n2) in zip(spans, spans[1:]):
            if a2 < b1 + 0.15 and not (n1.startswith("vesta:wake") or n2.startswith("vesta:wake")):
                problems.append(f"{lang}: {n1} ({a1:.2f}-{b1:.2f}) chevauche ou touche {n2} ({a2:.2f})")
        last_voice_end = max(b for a, b, n in spans if not n.startswith("vesta:wake"))
        if last_voice_end > src["impactSeconds"] + 0.05:
            problems.append(f"{lang}: une voix dépasse l'impact ({last_voice_end:.2f} s)")
    for p in problems:
        print("ATTENTION", p)

    # --- registre lu par le mod
    cues = []
    for cue in src["cues"]:
        base = defs[cue["id"]]
        entry = {"id": cue["id"], "type": base["type"], "tick": tick(cue["t"]), "volume": cue.get("volume", base.get("volume", 1.0))}
        if base["type"] == "voice":
            entry["speaker"] = base["speaker"]
            entry["durationMs"] = durations[cue["id"]]
            entry["text"] = {lang: base[lang] for lang in langs}
        else:
            entry["loop"] = base.get("loop", False)
            entry["durationMs"] = durations[cue["id"]]
            if base.get("stop"):
                entry["stop"] = base["stop"]
        cues.append(entry)
    cues.sort(key=lambda c: c["tick"])
    registry = {"impactTick": tick(src["impactSeconds"]), "cues": cues}
    (ASSETS / "intro").mkdir(parents=True, exist_ok=True)
    gv.write_json(ASSETS / "intro" / "sequence.json", registry, "\n")

    # --- sounds.json
    sounds, nl = gv.read_json(ASSETS / "sounds.json")
    for k in [k for k in sounds if k.startswith("intro.fr.") or k.startswith("intro.en.") or k.startswith("intro.sfx.")]:
        del sounds[k]
    for cid, base in defs.items():
        if base["type"] == "voice":
            for lang in langs:
                sounds[f"intro.{lang}.{cid}"] = {
                    "subtitle": f"subtitles.gscore.intro.speaker.{base['speaker']}",
                    "sounds": [{"name": f"gscore:intro/{lang}/{cid}", "volume": 1.0, "stream": False}]}
        else:
            sounds[f"intro.sfx.{cid}"] = {
                "subtitle": f"subtitles.gscore.intro.sfx.{cid}",
                "sounds": [{"name": f"gscore:intro/sfx/{cid}", "volume": 1.0, "stream": False}]}
    gv.write_json(ASSETS / "sounds.json", sounds, nl)

    # --- langues
    for lang_file, lang in (("fr_fr.json", "fr"), ("en_us.json", "en")):
        path = ASSETS / "lang" / lang_file
        data, nl = gv.read_json(path)
        for k in [k for k in data if k.startswith("gscore.intro.line.") or k.startswith("gscore.intro.speaker.")
                  or k.startswith("subtitles.gscore.intro.speaker.") or k.startswith("subtitles.gscore.intro.sfx.")]:
            del data[k]
        for name, sp in speakers.items():
            data[f"gscore.intro.speaker.{name}"] = sp["label"][lang]
            data[f"subtitles.gscore.intro.speaker.{name}"] = sp["subtitle"][lang]
        for cid, base in defs.items():
            if base["type"] == "voice":
                data[f"gscore.intro.line.{cid}"] = base[lang]
            else:
                data[f"subtitles.gscore.intro.sfx.{cid}"] = base["subtitle"][lang]
        gv.write_json(path, data, nl)

    # --- tableau des niveaux
    print("--- niveaux (moyenne / crête, dB) et durées")
    for cid, base in defs.items():
        if base["type"] == "voice":
            for lang in langs:
                mean, peak = peak_db(SOUNDS / lang / f"{cid}.ogg")
                print(f"  voix {lang}/{cid}: {mean} / {peak}  {durations[cid][lang]} ms")
        else:
            mean, peak = sfx_info.get(cid) or peak_db(SOUNDS / "sfx" / f"{cid}.ogg")
            print(f"  effet {cid}: {mean} / {peak}  {durations[cid]} ms  [{backends.get(cid, 'déjà en place')}]")

    if args.excerpt:
        excerpt(src, defs, durations, args.excerpt)
    if problems:
        sys.exit("chevauchements de voix à corriger dans tools/crash/sequence.json")
    print("terminé")


def excerpt(src, defs, durations, outdir: Path):
    """Mixe la séquence du crash dans l'ordre réel (mêmes minutages et volumes que le jeu) pour l'écoute hors du jeu."""
    outdir.mkdir(parents=True, exist_ok=True)
    impact = src["impactSeconds"]
    sounds_dir = ASSETS / "sounds"
    sounds_json, _ = gv.read_json(ASSETS / "sounds.json")
    vol_of = {k: v["sounds"][0].get("volume", 1.0) for k, v in sounds_json.items()}
    for lang in ("fr", "en"):
        inputs = []   # (fichier, début s, volume, arrêt s ou None, boucle)
        inputs.append((sounds_dir / "intro" / "descent.ogg", impact - DESCENT_BEFORE_IMPACT_TICKS / TICKS_PER_SECOND, 1.0, impact, False))
        inputs.append((sounds_dir / "intro" / "impact.ogg", impact, 1.0, None, False))
        for cue in src["cues"]:
            base = defs[cue["id"]]
            volume = cue.get("volume", base.get("volume", 1.0))
            if base["type"] == "voice":
                inputs.append((SOUNDS / lang / f"{cue['id']}.ogg", cue["t"], volume, None, False))
            else:
                stop = impact if base.get("stop") == "impact" else None
                inputs.append((SOUNDS / "sfx" / f"{cue['id']}.ogg", cue["t"], volume, stop, base.get("loop", False)))
        for v in src["vesta"]:
            inputs.append((sounds_dir / "vesta" / lang / f"{v['id']}.ogg", v["t"], 1.0, None, False))
        cmd = ["ffmpeg", "-y", "-hide_banner", "-loglevel", "error"]
        graph = []
        for i, (path, start, volume, stop, loop) in enumerate(inputs):
            cmd += (["-stream_loop", "-1"] if loop else []) + ["-i", str(path)]
            chain = f"[{i}:a]aformat=sample_rates=44100:channel_layouts=stereo"
            if stop is not None:
                chain += f",atrim=0:{stop - start:.3f},afade=t=out:st={max(stop - start - 0.05, 0):.3f}:d=0.05"
            chain += f",volume={volume},adelay={int(round(start * 1000))}:all=1[a{i}]"
            graph.append(chain)
        mix = "".join(f"[a{i}]" for i in range(len(inputs)))
        graph.append(f"{mix}amix=inputs={len(inputs)}:normalize=0:duration=longest,alimiter=limit=0.95:level=0[out]")
        out = outdir / f"extrait-{lang}.ogg"
        gv.run(cmd + ["-filter_complex", ";".join(graph), "-map", "[out]", "-c:a", "libvorbis", "-q:a", "5", str(out)])
        mean, peak = peak_db(out)
        print(f"extrait {lang}: {out} ({gv.duration_ms(out)} ms, moyenne {mean} dB, crête {peak} dB)")


if __name__ == "__main__":
    main()
