#!/usr/bin/env python3
"""Outil de build du pack Ysora : Genèse.

Commandes :
  resolve   lit pack/mods.toml, résout chaque mod vers un fichier CurseForge
            NeoForge 1.21.1 et écrit pack/mods.lock.json
  fetch     télécharge les jars verrouillés dans build/cache/mods
  deps      vérifie les dépendances obligatoires déclarées dans chaque jar
  server    assemble un serveur de test dans run/server (NeoForge + mods + overrides)
  boot      démarre le serveur de test, attend "Done", l'arrête, analyse les logs
  export    produit build/<nom>-<version>.zip (format CurseForge) et le pack serveur
  list      écrit docs/liste-des-mods.md depuis le lock
  prism     crée ou met à jour une instance Prism Launcher (test client)

Aucune dépendance externe : Python 3.11+ (tomllib).
"""
from __future__ import annotations

import argparse
import concurrent.futures as cf
import hashlib
import io
import json
import os
import re
import shutil
import subprocess
import sys
import threading
import time
import tomllib
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACK = ROOT / "pack"
# local.toml (non versionné) peut déplacer les sorties lourdes sur un autre disque :
#   build_dir = "G:/dev-tmp/galactic/build"
#   run_dir = "G:/dev-tmp/galactic/run"
_LOCAL = tomllib.loads((ROOT / "local.toml").read_text(encoding="utf-8")) if (ROOT / "local.toml").exists() else {}
BUILD = Path(_LOCAL["build_dir"]) if "build_dir" in _LOCAL else ROOT / "build"
CACHE = BUILD / "cache"
RUN = Path(os.environ["GS_RUN"]) if os.environ.get("GS_RUN") else Path(_LOCAL.get("run_dir", ROOT / "run"))
UA = {"User-Agent": "ysora-genese-packtool/1.0"}

MC_VERSION = "1.21.1"
LOADER = "NeoForge"


def load_pack() -> dict:
    with open(PACK / "pack.toml", "rb") as f:
        return tomllib.load(f)


def load_mods() -> list[dict]:
    with open(PACK / "mods.toml", "rb") as f:
        data = tomllib.load(f)
    mods = data.get("mod", [])
    seen = set()
    for m in mods:
        if m["id"] in seen:
            sys.exit(f"mods.toml : id en double : {m['id']}")
        seen.add(m["id"])
        m.setdefault("side", "both")
        if "cf" not in m and "mr" not in m:
            sys.exit(f"mods.toml : ni cf ni mr pour {m['id']}")
        m.setdefault("cf", None)
        if m["side"] not in ("both", "client", "server"):
            sys.exit(f"mods.toml : side invalide pour {m['id']}")
    return mods


def http_json(url: str, retries: int = 4):
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=60) as r:
                return json.load(r)
        except Exception as e:  # réseau instable, cfwidget lent
            last = e
            time.sleep(2 + i * 3)
    raise RuntimeError(f"{url}: {last}")


def http_download(url: str, dest: Path, retries: int = 4) -> None:
    tmp = dest.with_suffix(dest.suffix + ".part")
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=120) as r, open(tmp, "wb") as f:
                shutil.copyfileobj(r, f)
            tmp.replace(dest)
            return
        except Exception as e:
            last = e
            time.sleep(2 + i * 3)
    raise RuntimeError(f"téléchargement {url}: {last}")


# ---------------------------------------------------------------- resolve

def cf_project(slug_or_id) -> dict:
    if isinstance(slug_or_id, int) or str(slug_or_id).isdigit():
        return http_json(f"https://api.cfwidget.com/{slug_or_id}")
    return http_json(f"https://api.cfwidget.com/minecraft/mc-mods/{slug_or_id}")


def cf_project_api(slug_or_id) -> dict:
    """Repli quand cfwidget est incomplet ou ne connaît pas le mod : l'API publique
    CurseForge (miroir api.curse.tools, sans clé). Renvoie la forme de cfwidget,
    limitée aux fichiers NeoForge 1.21.1."""
    base = "https://api.curse.tools/v1"
    if isinstance(slug_or_id, int) or str(slug_or_id).isdigit():
        proj = http_json(f"{base}/mods/{slug_or_id}")["data"]
    else:
        hits = http_json(f"{base}/mods/search?gameId=432&classId=6&slug={urllib.parse.quote(str(slug_or_id))}")["data"]
        if not hits:
            raise RuntimeError(f"slug {slug_or_id} introuvable sur CurseForge")
        proj = hits[0]
    rel = {1: "release", 2: "beta", 3: "alpha"}
    files, index = [], 0
    while True:
        page = http_json(f"{base}/mods/{proj['id']}/files?gameVersion={MC_VERSION}&modLoaderType=6&pageSize=50&index={index}")
        for f in page["data"]:
            files.append({"id": f["id"], "name": f["fileName"], "filesize": f["fileLength"],
                          "type": rel.get(f["releaseType"], "alpha"), "uploaded_at": f["fileDate"],
                          "versions": f["gameVersions"]})
        index += 50
        if index >= page["pagination"]["totalCount"]:
            break
    return {"id": proj["id"], "title": proj["name"], "files": files}


BASELINE, BASE_PROJECTS = {}, {}
_bl = Path(__file__).with_name("baseline-sb4.json")
if _bl.exists():
    _b = json.load(open(_bl, encoding="utf-8"))
    BASELINE, BASE_PROJECTS = _b["files"], _b.get("projects", {})


def pick_file(proj: dict, mod: dict) -> dict:
    files = proj.get("files", [])
    if "file" not in mod and not mod.get("latest") and str(mod["cf"]) in BASELINE:
        for f in files:
            if f["id"] == BASELINE[str(mod["cf"])]:
                return f
    if "file" in mod:
        for f in files:
            if f["id"] == mod["file"]:
                return f
        raise RuntimeError(f"{mod['id']}: fichier {mod['file']} absent de cfwidget")
    ok = [f for f in files if MC_VERSION in f["versions"] and LOADER in f["versions"]]
    allowed = {"release"} if not mod.get("allow_beta") else {"release", "beta", "alpha"}
    stable = [f for f in ok if f["type"] in allowed]
    pool = stable or ([f for f in ok] if mod.get("allow_beta") else [])
    if not pool:
        raise RuntimeError(f"{mod['id']}: aucun fichier {LOADER} {MC_VERSION} ({len(ok)} hors release)")
    return max(pool, key=lambda f: f["uploaded_at"])


def resolve_modrinth(m: dict) -> dict:
    """Modrinth-only mods. Only allowed when the licence permits redistribution,
    because the CurseForge export has to ship the jar in overrides/mods."""
    if not m.get("redistribute"):
        raise RuntimeError(f"{m['id']}: source Modrinth sans redistribute = true (licence à vérifier)")
    q = urllib.parse.quote
    proj = http_json(f"https://api.modrinth.com/v2/project/{m['mr']}")
    vs = http_json(f"https://api.modrinth.com/v2/project/{m['mr']}/version?loaders={q(json.dumps(['neoforge']))}&game_versions={q(json.dumps([MC_VERSION]))}")
    vs = [v for v in vs if v["version_type"] == "release"] or (vs if m.get("allow_beta") else [])
    if not vs:
        raise RuntimeError(f"{m['id']}: aucune version Modrinth NeoForge {MC_VERSION}")
    v = vs[0]
    f = next((x for x in v["files"] if x["primary"]), v["files"][0])
    return {
        "id": m["id"], "mr": m["mr"], "cf": None, "title": proj["title"], "projectID": None,
        "fileID": v["id"], "filename": f["filename"], "size": f["size"], "url": f["url"],
        "sha512": f["hashes"]["sha512"], "license": proj["license"]["id"],
        "uploaded": v["date_published"][:10], "side": m["side"],
        "branch": m.get("branch", ""), "why": m.get("why", ""),
    }


def cmd_resolve(args) -> int:
    mods = load_mods()
    lock_path = PACK / "mods.lock.json"
    old = {}
    if lock_path.exists() and not args.update:
        old = {e["id"]: e for e in json.load(open(lock_path, encoding="utf-8"))["mods"]}
    out, errors = [], []
    lock = threading.Lock()

    def one(m):
        prev = old.get(m["id"])
        if "mr" in m:
            if prev and prev.get("mr") == m["mr"]:
                e = dict(prev)
                e.update(side=m["side"], branch=m.get("branch", ""), why=m.get("why", ""))
                return e
            return resolve_modrinth(m)
        if prev and prev.get("cf") == m["cf"] and (("file" not in m) or prev["fileID"] == m["file"]):
            e = dict(prev)
            e.update(side=m["side"], branch=m.get("branch", ""), why=m.get("why", ""))
            return e
        ref = m.get("pid") or BASE_PROJECTS.get(str(m["cf"])) or m["cf"]
        try:
            proj = cf_project(ref)
            f = pick_file(proj, m)
        except Exception:  # cfwidget incomplet (fichiers récents absents) ou slug inconnu
            proj = cf_project_api(ref)
            f = pick_file(proj, m)
        return {
            "id": m["id"], "cf": m["cf"], "title": proj["title"], "projectID": proj["id"],
            "fileID": f["id"], "filename": f["name"], "size": f["filesize"],
            "uploaded": f["uploaded_at"][:10], "side": m["side"],
            "branch": m.get("branch", ""), "why": m.get("why", ""),
        }

    with cf.ThreadPoolExecutor(6) as ex:
        futs = {ex.submit(one, m): m for m in mods}
        for fu in cf.as_completed(futs):
            m = futs[fu]
            try:
                e = fu.result()
                with lock:
                    out.append(e)
            except Exception as ex_:
                errors.append(f"{m['id']}: {ex_}")
    order = {m["id"]: i for i, m in enumerate(mods)}
    out.sort(key=lambda e: order[e["id"]])
    json.dump({"minecraft": MC_VERSION, "loader": LOADER, "mods": out},
              open(lock_path, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
    print(f"{len(out)} mods verrouillés, {len(errors)} erreurs")
    for e in errors:
        print("  ERREUR", e)
    return 1 if errors else 0


# ---------------------------------------------------------------- fetch

def load_lock() -> list[dict]:
    return json.load(open(PACK / "mods.lock.json", encoding="utf-8"))["mods"]


def jar_path(e: dict) -> Path:
    return CACHE / "mods" / f"{e['fileID']}-{e['filename']}"


def cdn_url(e: dict) -> str:
    if e.get("url"):
        return e["url"]
    fid = e["fileID"]
    return f"https://mediafilez.forgecdn.net/files/{fid // 1000}/{fid % 1000}/{urllib.parse.quote(e['filename'])}"


def cmd_fetch(args) -> int:
    (CACHE / "mods").mkdir(parents=True, exist_ok=True)
    todo = [e for e in load_lock() if not jar_path(e).exists()]
    errors = []

    def one(e):
        http_download(cdn_url(e), jar_path(e))
        if jar_path(e).stat().st_size != e["size"]:
            raise RuntimeError(f"taille inattendue {jar_path(e).stat().st_size} != {e['size']}")

    with cf.ThreadPoolExecutor(8) as ex:
        futs = {ex.submit(one, e): e for e in todo}
        for fu in cf.as_completed(futs):
            try:
                fu.result()
            except Exception as ex_:
                errors.append(f"{futs[fu]['id']}: {ex_}")
    print(f"{len(todo) - len(errors)} téléchargés, {len(errors)} erreurs")
    for e in errors:
        print("  ERREUR", e)
    return 1 if errors else 0


# ---------------------------------------------------------------- deps

MODS_TOML = ("META-INF/neoforge.mods.toml", "META-INF/mods.toml")
BUILTIN = {"minecraft", "neoforge", "forge", "java", "javafml", "mixinextras"}


def scan_jar(data: bytes, provided: dict, required: list, owner: str, depth=0):
    try:
        z = zipfile.ZipFile(io.BytesIO(data))
    except zipfile.BadZipFile:
        return
    names = set(z.namelist())
    for tn in MODS_TOML:
        if tn in names:
            try:
                t = tomllib.loads(z.read(tn).decode("utf-8", "replace"))
            except Exception:
                t = {}
            for m in t.get("mods", []):
                mid = m.get("modId")
                if mid:
                    provided.setdefault(mid, owner)
            raw = t.get("dependencies") or {}
            # Usual form: [[dependencies.<modId>]] (a table of lists). Some mods write a bare [[dependencies]] list.
            groups = raw.values() if isinstance(raw, dict) else [raw]
            for deps in groups:
                if not isinstance(deps, list):
                    continue
                for d in deps:
                    if not isinstance(d, dict):
                        continue
                    typ = str(d.get("type", "required" if d.get("mandatory", True) else "optional")).lower()
                    side = str(d.get("side", "BOTH")).upper()
                    if typ == "required" and depth == 0:
                        required.append((owner, d.get("modId"), side))
            break
    for n in names:
        if n.startswith("META-INF/jarjar/") and n.endswith(".jar"):
            scan_jar(z.read(n), provided, required, owner, depth + 1)


def collect(side_filter: str | None = None):
    provided, required = {}, []
    for e in load_lock():
        if side_filter == "server" and e["side"] == "client":
            continue
        p = jar_path(e)
        if not p.exists():
            sys.exit(f"jar manquant, lancer fetch : {e['id']}")
        scan_jar(p.read_bytes(), provided, required, e["id"])
    return provided, required


def cmd_deps(args) -> int:
    bad = 0
    for side in ("client", "server"):
        provided, required = collect("server" if side == "server" else None)
        missing = sorted({(o, d) for o, d, s in required
                          if d not in provided and d not in BUILTIN
                          and not (side == "server" and s == "CLIENT")})
        print(f"[{side}] {len(provided)} modIds fournis, {len(missing)} dépendances manquantes")
        for o, d in missing:
            print(f"  {o} exige {d}")
        bad += len(missing)
    return 1 if bad else 0


# ---------------------------------------------------------------- server

def copy_tree(src: Path, dst: Path):
    if src.exists():
        shutil.copytree(src, dst, dirs_exist_ok=True)


def cmd_server(args) -> int:
    pack = load_pack()
    nf = pack["versions"]["neoforge"]
    srv = RUN / "server"
    if args.clean and srv.exists():
        shutil.rmtree(srv)
    srv.mkdir(parents=True, exist_ok=True)
    marker = srv / f".neoforge-{nf}"
    if not marker.exists():
        inst = CACHE / f"neoforge-{nf}-installer.jar"
        if not inst.exists():
            CACHE.mkdir(parents=True, exist_ok=True)
            http_download(f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{nf}/neoforge-{nf}-installer.jar", inst)
        r = subprocess.run([java_bin(), "-jar", str(inst), "--install-server", str(srv)],
                           cwd=srv, capture_output=True, text=True)
        if r.returncode != 0:
            print(r.stdout[-3000:], r.stderr[-3000:])
            return 1
        marker.write_text("ok")
    mods_dir = srv / "mods"
    if mods_dir.exists():
        shutil.rmtree(mods_dir)
    mods_dir.mkdir()
    n = 0
    for e in load_lock():
        if e["side"] == "client":
            continue
        shutil.copy2(jar_path(e), mods_dir / e["filename"])
        n += 1
    for extra in sorted((ROOT / "companion-mod" / "build" / "libs").glob("gscore-*.jar")):
        if not extra.name.endswith(("-sources.jar", "-javadoc.jar")):
            shutil.copy2(extra, mods_dir / extra.name)
            n += 1
    for d in ("kubejs", "defaultconfigs", "config/ftbquests/quests"):
        if (srv / d).exists():
            shutil.rmtree(srv / d)
    for d in ("config", "kubejs", "defaultconfigs"):
        copy_tree(PACK / "overrides" / d, srv / d)
    copy_tree(PACK / "server-overrides", srv)
    (srv / "eula.txt").write_text("eula=true\n")
    print(f"serveur prêt dans {srv} ({n} mods)")
    return 0


def java_bin() -> str:
    cand = os.environ.get("GS_JAVA") or r"C:\Program Files\Java\jdk-21\bin\java.exe"
    return cand if Path(cand).exists() else "java"


ERR_PATTERNS = [
    re.compile(r"\[(?:main|Server thread|Worker-[^\]]*)/(?:ERROR|FATAL)\]"),
]
IGNORED = [
    re.compile(p) for p in (
        r"Failed to load properties for",  # bruit connu
        r"Attempted to load class net/minecraft/client/gui/screens/Screen for invalid dist DEDICATED_SERVER",  # mixin client de relics chargé sur serveur, sans effet
    )
]


def send_commands(p, commands, delay):
    """Send console commands in a thread so stdout keeps draining. 'wait N' sleeps."""
    for c in commands:
        if c.startswith("wait "):
            time.sleep(float(c.split()[1]))
            continue
        p.stdin.write(c + "\n")
        p.stdin.flush()
        time.sleep(delay)
    p.stdin.write("stop\n")
    p.stdin.flush()
    # Some mods leave non-daemon threads behind: kill if the JVM does not exit.
    threading.Timer(120, lambda: p.poll() is None and p.kill()).start()


def cmd_boot(args) -> int:
    pack = load_pack()
    nf = pack["versions"]["neoforge"]
    srv = RUN / "server"
    if args.fresh:
        for d in ("world", "logs", "local", "crash-reports"):
            shutil.rmtree(srv / d, ignore_errors=True)
    # Drapeau de développement : active les contrôles [GS-CHECK], [GS-JEI] et [GS-UNIF] (startup_scripts/machines_eres.js).
    # Posé seulement dans le dossier du serveur de test, jamais dans pack/overrides : `export` ne l'embarque donc pas.
    (srv / "kubejs" / "config" / "dev_checks").unlink(missing_ok=True)  # ancien drapeau (fichier), remplacé par un script de démarrage
    flag = srv / "kubejs" / "startup_scripts" / "zz_dev_checks.js"
    flag.parent.mkdir(parents=True, exist_ok=True)
    flag.write_text("// Posé par packtool boot (serveur de test seulement) : active les contrôles de développement.\nglobal.GS_DEV_CHECKS = true\n", encoding="utf-8")
    props = srv / "server.properties"
    if props.exists():
        lines = [l for l in props.read_text(encoding="utf-8").splitlines() if not l.startswith("server-port=")]
        props.write_text("\n".join(lines + [f"server-port={args.port}"]) + "\n", encoding="utf-8")
    argsfile = srv / "libraries" / "net" / "neoforged" / "neoforge" / nf / ("win_args.txt" if os.name == "nt" else "unix_args.txt")
    cmd = [java_bin(), f"-Xmx{args.mem}", f"-Xms{args.mem}", f"@{argsfile}", "nogui"]
    t0 = time.time()
    p = subprocess.Popen(cmd, cwd=srv, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                         stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
    done = None
    saved = False
    tail = []
    commands = [c.strip() for c in (args.cmd or []) if c.strip()]
    for line in p.stdout:
        tail.append(line)
        tail = tail[-400:]
        if args.verbose:
            sys.stdout.write(line)
        if done is None and re.search(r"Done \([0-9.]+s\)! For help", line):
            done = time.time() - t0
            threading.Thread(target=send_commands, args=(p, commands, args.cmd_delay), daemon=True).start()
        if "All dimensions are saved" in line:
            saved = True
        if time.time() - t0 > args.timeout:
            p.kill()
            break
    p.wait()
    log = (srv / "logs" / "latest.log")
    text = log.read_text(encoding="utf-8", errors="replace") if log.exists() else "".join(tail)
    errs = [l for l in text.splitlines() if any(r.search(l) for r in ERR_PATTERNS) and not any(i.search(l) for i in IGNORED)]
    kjs = {}
    for name in ("startup.log", "server.log"):
        f = srv / "logs" / "kubejs" / name
        if f.exists():
            kjs[name] = [l for l in f.read_text(encoding="utf-8", errors="replace").splitlines() if re.search(r"\bERROR\b|\] ERR ", l)]
    report = {
        "started": done is not None, "startup_seconds": round(done, 1) if done else None,
        "exit_code": p.returncode, "saved_on_stop": saved, "log_errors": len(errs),
        "kubejs_errors": {k: len(v) for k, v in kjs.items()},
        "invalid_items": sorted(set(re.findall(r"Tried to load invalid item: .*?minecraft:item\]: ([a-z0-9_.:/-]+)", text))),
        "gs_check": (re.findall(r"\[GS-CHECK\] (\d+ OK, \d+ FAIL)", text) or [None])[-1],
    }
    BUILD.mkdir(exist_ok=True)
    (BUILD / "boot-report.json").write_text(json.dumps({**report, "errors": errs[:200], "kubejs": kjs}, indent=1, ensure_ascii=False), encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False))
    for l in errs[: args.show]:
        print("  LOG", l[:300])
    for k, v in kjs.items():
        for l in v[: args.show]:
            print(f"  KJS {k}", l[:300])
    crash = sorted((srv / "crash-reports").glob("*.txt")) if (srv / "crash-reports").exists() else []
    if crash:
        print("  CRASH", crash[-1])
    ok = (done is not None and not any(kjs.values()) and not crash and not report["invalid_items"]
          and (report["gs_check"] is None or report["gs_check"].endswith(" 0 FAIL")))
    if args.strict:
        ok = ok and not errs
    return 0 if ok else 1


# ---------------------------------------------------------------- export

def cmd_export(args) -> int:
    pack = load_pack()
    name, ver = pack["name"], pack["version"]
    BUILD.mkdir(exist_ok=True)
    safe = re.sub(r"[^A-Za-z0-9._-]+", "-", name)
    manifest = {
        "minecraft": {"version": MC_VERSION, "modLoaders": [{"id": f"neoforge-{pack['versions']['neoforge']}", "primary": True}],
                      "recommendedRam": pack.get("recommended_ram", 8192)},
        "manifestType": "minecraftModpack", "manifestVersion": 1,
        "name": name, "version": ver, "author": pack.get("author", ""),
        "files": [{"projectID": e["projectID"], "fileID": e["fileID"], "required": True} for e in load_lock() if e.get("projectID")],
        "overrides": "overrides",
    }
    out = BUILD / f"{safe}-{ver}.zip"
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("manifest.json", json.dumps(manifest, indent=2, ensure_ascii=False))
        z.writestr("modlist.html", modlist_html())
        base = PACK / "overrides"
        for p in sorted(base.rglob("*")):
            if p.is_file() and p.name != "zz_dev_checks.js":  # drapeau des contrôles de développement : jamais embarqué
                z.write(p, "overrides/" + p.relative_to(base).as_posix())
        for e in load_lock():
            if not e.get("projectID"):
                z.write(jar_path(e), "overrides/mods/" + e["filename"])
        for extra in sorted((ROOT / "companion-mod" / "build" / "libs").glob("gscore-*.jar")):
            if not extra.name.endswith(("-sources.jar", "-javadoc.jar")):
                z.write(extra, "overrides/mods/" + extra.name)
    print("client :", out)
    srv = BUILD / f"{safe}-{ver}-server.zip"
    with zipfile.ZipFile(srv, "w", zipfile.ZIP_DEFLATED) as z:
        for e in load_lock():
            if e["side"] != "client":
                z.write(jar_path(e), "mods/" + e["filename"])
        for extra in sorted((ROOT / "companion-mod" / "build" / "libs").glob("gscore-*.jar")):
            if not extra.name.endswith(("-sources.jar", "-javadoc.jar")):
                z.write(extra, "mods/" + extra.name)
        for d in ("config", "kubejs", "defaultconfigs"):
            base = PACK / "overrides" / d
            for p in sorted(base.rglob("*")) if base.exists() else []:
                if p.is_file() and p.name != "zz_dev_checks.js":
                    z.write(p, d + "/" + p.relative_to(base).as_posix())
        base = PACK / "server-overrides"
        for p in sorted(base.rglob("*")):
            if p.is_file():
                z.write(p, p.relative_to(base).as_posix())
    print("serveur :", srv)
    return 0


def mod_url(e: dict) -> str:
    if e.get("mr"):
        return f"https://modrinth.com/mod/{e['mr']}"
    return f"https://www.curseforge.com/minecraft/mc-mods/{e['cf']}"


def modlist_html() -> str:
    rows = "".join(f'<li><a href="{mod_url(e)}">{e["title"]}</a></li>' for e in load_lock())
    return f"<ul>{rows}</ul>"


def cmd_list(args) -> int:
    lock = load_lock()
    by = {}
    for e in lock:
        by.setdefault(e.get("branch") or "autre", []).append(e)
    lines = ["# Liste des mods", "", f"Généré par `python tools/packtool.py list` depuis `pack/mods.lock.json`. {len(lock)} mods, Minecraft {MC_VERSION}, {LOADER}.", ""]
    for b in sorted(by):
        lines += [f"## {b}", "", "| Mod | Fichier | Côté | Rôle dans le pack |", "|---|---|---|---|"]
        for e in by[b]:
            lines.append(f"| [{e['title']}]({mod_url(e)}) | `{e['filename']}` | {e['side']} | {e['why']} |")
        lines.append("")
    (ROOT / "docs" / "liste-des-mods.md").write_text("\n".join(lines), encoding="utf-8")
    print("docs/liste-des-mods.md écrit")
    return 0


def cmd_prism(args) -> int:
    """Create or refresh a Prism Launcher instance from the pack, for client tests."""
    pack = load_pack()
    root = Path(args.prism or os.path.join(os.environ.get("APPDATA", ""), "PrismLauncher"))
    if not (root / "instances").exists():
        sys.exit(f"Prism Launcher introuvable : {root}")
    inst = root / "instances" / args.name
    # Recent Prism versions use "minecraft/" (older ones ".minecraft/"); migrate if needed.
    mc = inst / "minecraft"
    if (inst / ".minecraft").exists() and not mc.exists():
        (inst / ".minecraft").rename(mc)
    mc.mkdir(parents=True, exist_ok=True)
    (inst / "mmc-pack.json").write_text(json.dumps({"components": [
        {"uid": "net.minecraft", "version": MC_VERSION, "important": True},
        {"uid": "net.neoforged", "version": pack["versions"]["neoforge"]},
    ], "formatVersion": 1}, indent=4), encoding="utf-8")
    cfg = inst / "instance.cfg"
    if not cfg.exists():
        lines = ["[General]", "ConfigVersion=1.3", "InstanceType=OneSix", f"name={args.name}",
                 "OverrideMemory=true", "MinMemAlloc=2048", f"MaxMemAlloc={args.mem}"]
        cfg.write_text("\n".join(lines) + "\n", encoding="utf-8")
    mods = mc / "mods"
    if mods.exists():
        shutil.rmtree(mods)
    mods.mkdir()
    n = 0
    for e in load_lock():
        if e["side"] != "server":
            shutil.copy2(jar_path(e), mods / e["filename"])
            n += 1
    for extra in sorted((ROOT / "companion-mod" / "build" / "libs").glob("gscore-*.jar")):
        if not extra.name.endswith(("-sources.jar", "-javadoc.jar")):
            shutil.copy2(extra, mods / extra.name)
            n += 1
    # Le livre de quêtes est remplacé en entier : un chapitre retiré du pack resterait sinon affiché « Unnamed ».
    for d in ("kubejs", "defaultconfigs", "config/ftbquests/quests"):
        if (mc / d).exists():
            shutil.rmtree(mc / d)
    for d in ("config", "kubejs", "defaultconfigs"):
        copy_tree(PACK / "overrides" / d, mc / d)
    print(f"instance Prism prête : {inst} ({n} mods)")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sp = ap.add_subparsers(dest="cmd", required=True)
    s = sp.add_parser("resolve"); s.add_argument("--update", action="store_true", help="re-résoudre tout au lieu de garder le lock"); s.set_defaults(f=cmd_resolve)
    s = sp.add_parser("fetch"); s.set_defaults(f=cmd_fetch)
    s = sp.add_parser("deps"); s.set_defaults(f=cmd_deps)
    s = sp.add_parser("server"); s.add_argument("--clean", action="store_true"); s.set_defaults(f=cmd_server)
    s = sp.add_parser("boot")
    s.add_argument("--mem", default="4G")
    s.add_argument("--port", type=int, default=25565, help="port du serveur de test")
    s.add_argument("--cmd-delay", type=float, default=3.0, help="secondes entre deux commandes"); s.add_argument("--timeout", type=int, default=900)
    s.add_argument("--fresh", action="store_true", help="supprime le monde avant de démarrer")
    s.add_argument("--strict", action="store_true", help="échoue aussi sur les lignes ERROR du log")
    s.add_argument("--cmd", action="append", help="commande console à lancer une fois démarré ; 'wait N' attend N secondes")
    s.add_argument("--show", type=int, default=40); s.add_argument("-v", "--verbose", action="store_true")
    s.set_defaults(f=cmd_boot)
    s = sp.add_parser("export"); s.set_defaults(f=cmd_export)
    s = sp.add_parser("list"); s.set_defaults(f=cmd_list)
    s = sp.add_parser("prism", help="instance Prism Launcher pour tester le client")
    s.add_argument("--name", default="Ysora Genese (dev)"); s.add_argument("--prism")
    s.add_argument("--mem", type=int, default=8192); s.set_defaults(f=cmd_prism)
    a = ap.parse_args()
    return a.f(a)


if __name__ == "__main__":
    sys.exit(main())
