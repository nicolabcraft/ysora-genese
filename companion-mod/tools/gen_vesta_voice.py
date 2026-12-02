#!/usr/bin/env python3
"""Génère la voix de VESTA (assets/gscore/sounds/vesta/<langue>/<id>.ogg) pour le mod gscore.

Usage :
    python -P tools/gen_vesta_voice.py <dossier de travail> [--backend elevenlabs|piper] [--only id,id] [--force]

Source des répliques : tools/vesta/lines.json (texte FR et EN, règles de diffusion).

Voix :
  - elevenlabs (défaut) : voix « Voix Sci fi AI » de Nicolas (xMloHcUQTRpj8okKm4wz, voix conçue dans son compte),
    modèle eleven_multilingual_v2, la même voix pour le français et l'anglais (ancienne voix : Sarah, EXAVITQu4vr4xnSDxMaL,
    à passer avec --voice). La clé est lue dans la variable d'environnement ELEVENLABS_API_KEY, ou dans le fichier
    donné par --env (ligne ELEVENLABS_API_KEY=...). Elle n'est jamais écrite ni affichée.
  - piper (repli hors ligne, sans clé) : voix fr_FR-siwis-medium et en_GB-alba-medium (CC BY 4.0), moteur piper-tts
    (pip install piper-tts), modèles dans <dossier de travail>/voices (python -m piper.download_voices).
Dans les deux cas la sortie du moteur passe par le même filtre « robot » ffmpeg : un ring modulator léger mélangé à la
voix, un bitcrush discret, un chorus étroit, un filtre passe-bande, puis normalisation et limiteur.

Le script écrit :
  - companion-mod/src/main/resources/assets/gscore/sounds/vesta/<langue>/<id>.ogg (mono 44,1 kHz, Vorbis qualité 4) ;
  - assets/gscore/vesta/lines.json (id, règles, durées et textes par langue : lu par le mod au démarrage) ;
  - les événements « vesta.<langue>.<id> » de assets/gscore/sounds.json ;
  - les sous-titres « gscore.vesta.line.<id> » des fichiers de langue fr_fr.json et en_us.json.
Les textes bruts du moteur sont gardés dans le dossier de travail (cache par texte et par voix : relancer ne redépense
rien tant que le texte ne change pas). Nécessite ffmpeg (libvorbis) et ffprobe.
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LINES = ROOT / "tools" / "vesta" / "lines.json"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "gscore"

ELEVEN_VOICE = "xMloHcUQTRpj8okKm4wz"  # « Voix Sci fi AI » (voix de Nicolas, conçue sur ElevenLabs) ; avant : Sarah, EXAVITQu4vr4xnSDxMaL
ELEVEN_MODEL = "eleven_multilingual_v2"
PIPER_VOICES = {"fr": "fr_FR-siwis-medium", "en": "en_GB-alba-medium"}

# Filtre robot LÉGER (la voix de Nicolas est déjà « IA sci-fi » : elle doit rester reconnaissable) : voix sèche + un peu
# de voix passée dans un ring modulator (porteuse 62 Hz) en parallèle, bitcrush très discret, chorus étroit, bande
# large, normalisation et limiteur au même niveau qu'avant (moyenne -17 dB, crête -1 dB).
ROBOT = (
    "[0:a]aformat=sample_rates=44100:channel_layouts=mono,silenceremove=start_periods=1:start_threshold=-50dB,"
    "areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse,asplit=2[dry][wet];"
    "[wet][1:a]amultiply[ring];[dry]volume=1.0[d];[ring]volume=0.3[r];"
    "[d][r]amix=inputs=2:duration=first:normalize=0,"
    "acrusher=bits=13:mode=lin:aa=1:mix=0.12,"
    "chorus=0.8:0.9:24|36:0.16|0.12:0.2|0.3:1.6|2.0,"
    "highpass=f=110,lowpass=f=8200,equalizer=f=2800:t=q:w=1.1:g=1.5,"
    "loudnorm=I=-19:TP=-3:LRA=6,alimiter=limit=0.79,"
    "afade=t=in:d=0.02,areverse,afade=t=in:d=0.06,areverse,apad=pad_dur=0.08[out]"
)


def run(cmd, **kw):
    r = subprocess.run(cmd, capture_output=True, **kw)
    if r.returncode != 0:
        sys.exit(f"échec : {' '.join(map(str, cmd[:3]))}\n{r.stderr.decode('utf-8', 'replace')[-1500:]}")
    return r


def load_key(env_file):
    key = os.environ.get("ELEVENLABS_API_KEY")
    if not key and env_file:
        text = Path(env_file).read_text(encoding="utf-8")
        m = re.search(r'^\s*ELEVENLABS_API_KEY\s*=\s*"?([^"\r\n]+)"?', text, re.M)
        key = m.group(1).strip() if m else None
    if not key:
        sys.exit("pas de clé ElevenLabs (variable ELEVENLABS_API_KEY ou --env <fichier>), ou utiliser --backend piper")
    return key


def eleven_tts(text, key, voice, out: Path):
    body = json.dumps({
        "text": text,
        "model_id": ELEVEN_MODEL,
        "voice_settings": {"stability": 0.62, "similarity_boost": 0.8, "style": 0.0, "use_speaker_boost": True, "speed": 0.95},
    }).encode("utf-8")
    req = urllib.request.Request(
        f"https://api.elevenlabs.io/v1/text-to-speech/{voice}?output_format=mp3_44100_128",
        data=body, headers={"xi-api-key": key, "Content-Type": "application/json", "Accept": "audio/mpeg"})
    try:
        out.write_bytes(urllib.request.urlopen(req, timeout=120).read())
    except urllib.error.HTTPError as e:
        sys.exit(f"ElevenLabs a refusé la requête (HTTP {e.code}) : {e.read().decode('utf-8', 'replace')[:300]}")


def piper_tts(text, lang, work: Path, out: Path):
    model = work / "voices" / f"{PIPER_VOICES[lang]}.onnx"
    if not model.exists():
        sys.exit(f"modèle Piper absent : {model} (python -m piper.download_voices --download-dir {work / 'voices'} {PIPER_VOICES[lang]})")
    run([sys.executable, "-m", "piper", "-m", str(model), "-f", str(out), "--length-scale", "1.08"], input=text.encode("utf-8"))


def process(raw: Path, dst: Path):
    dst.parent.mkdir(parents=True, exist_ok=True)
    run(["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-i", str(raw),
         "-f", "lavfi", "-i", "sine=frequency=62:sample_rate=44100:duration=40",
         "-filter_complex", ROBOT, "-map", "[out]", "-ac", "1", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "4", str(dst)])


def duration_ms(path: Path) -> int:
    r = run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)])
    return int(round(float(r.stdout.decode().strip()) * 1000))


def read_json(path: Path):
    raw = path.read_bytes().decode("utf-8")
    return json.loads(raw), "\r\n" if "\r\n" in raw else "\n"


def write_json(path: Path, data, newline):
    text = json.dumps(data, ensure_ascii=False, indent=2).replace("\n", newline) + newline
    path.write_bytes(text.encode("utf-8"))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("work", type=Path, help="dossier de travail (sorties brutes du moteur, modèles Piper)")
    ap.add_argument("--backend", choices=("elevenlabs", "piper"), default="elevenlabs")
    ap.add_argument("--env", help="fichier contenant ELEVENLABS_API_KEY=...")
    ap.add_argument("--voice", default=ELEVEN_VOICE, help="identifiant de voix ElevenLabs")
    ap.add_argument("--only", help="ids séparés par des virgules (les autres gardent leurs fichiers)")
    ap.add_argument("--force", action="store_true", help="ignorer le cache du dossier de travail")
    args = ap.parse_args()

    src = json.loads(LINES.read_text(encoding="utf-8"))
    langs = src["languages"]
    only = set(args.only.split(",")) if args.only else None
    key = load_key(args.env) if args.backend == "elevenlabs" else None
    voice = args.voice if args.backend == "elevenlabs" else "piper"

    durations = {}
    for line in src["lines"]:
        # une réplique peut avoir sa propre voix ElevenLabs (champ « voice » de tools/vesta/lines.json)
        line_voice = line.get("voice", voice) if args.backend == "elevenlabs" else voice
        for lang in langs:
            text = line[lang]
            dst = ASSETS / "sounds" / "vesta" / lang / f"{line['id']}.ogg"
            if only is None or line["id"] in only or not dst.exists():
                tag = hashlib.sha1(f"{args.backend}|{line_voice}|{lang}|{text}".encode("utf-8")).hexdigest()[:10]
                ext = "mp3" if args.backend == "elevenlabs" else "wav"
                raw = args.work / "raw" / args.backend / lang / f"{line['id']}.{tag}.{ext}"
                raw.parent.mkdir(parents=True, exist_ok=True)
                if args.force or not raw.exists():
                    print(f"synthèse {args.backend} {lang}/{line['id']}")
                    if args.backend == "elevenlabs":
                        eleven_tts(text, key, line_voice, raw)
                    else:
                        piper_tts(text, lang, args.work, raw)
                process(raw, dst)
            durations.setdefault(line["id"], {})[lang] = duration_ms(dst)
            print(f"{lang}/{line['id']}: {durations[line['id']][lang]} ms")

    # registre lu par le mod
    registry = {"languages": langs, "lines": [
        {"id": l["id"], "once": l["once"], "cooldown": l["cooldown"], "priority": l["priority"],
         "durationMs": durations[l["id"]], "text": {lang: l[lang] for lang in langs}} for l in src["lines"]]}
    (ASSETS / "vesta").mkdir(parents=True, exist_ok=True)
    write_json(ASSETS / "vesta" / "lines.json", registry, "\n")

    # sounds.json
    sounds, nl = read_json(ASSETS / "sounds.json")
    for k in [k for k in sounds if k.startswith("vesta.")]:
        del sounds[k]
    for line in src["lines"]:
        for lang in langs:
            sounds[f"vesta.{lang}.{line['id']}"] = {
                "subtitle": "subtitles.gscore.vesta.voice",
                "sounds": [{"name": f"gscore:vesta/{lang}/{line['id']}", "volume": 1.0, "stream": False}]}
    write_json(ASSETS / "sounds.json", sounds, nl)

    # sous-titres
    for lang_file, lang, voice_label in (("fr_fr.json", "fr", "VESTA parle"), ("en_us.json", "en", "VESTA speaks")):
        path = ASSETS / "lang" / lang_file
        data, nl = read_json(path)
        for k in [k for k in data if k.startswith("gscore.vesta.line.") or k == "subtitles.gscore.vesta.voice"]:
            del data[k]
        data["subtitles.gscore.vesta.voice"] = voice_label
        for line in src["lines"]:
            data[f"gscore.vesta.line.{line['id']}"] = line[lang]
        write_json(path, data, nl)
    print("terminé")


if __name__ == "__main__":
    main()
