"""Lecture d'une texture de mod (bloc ou objet) dans les jars du pack ou les assets KubeJS, pour les dessins du livre."""
from __future__ import annotations

import io
import zipfile
from functools import lru_cache
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
KUBEJS = ROOT / "pack" / "overrides" / "kubejs" / "assets"


@lru_cache(maxsize=1)
def _index() -> dict:
    import quests_ids
    idx = {}
    d = quests_ids.mods_dir(None)
    for j in sorted(Path(d).glob("*.jar")) if d and Path(d).exists() else []:
        try:
            z = zipfile.ZipFile(j)
        except zipfile.BadZipFile:
            continue
        for n in z.namelist():
            if n.startswith("assets/") and n.endswith(".png") and "/textures/" in n:
                idx.setdefault(n, j)
    return idx


def texture(ref: str) -> Image.Image | None:
    """ref = "mod:block/nom" ; première image si la texture est animée."""
    ns, _, p = ref.partition(":")
    name = f"assets/{ns}/textures/{p}.png"
    f = KUBEJS / ns / "textures" / f"{p}.png"
    if f.exists():
        im = Image.open(f)
    else:
        j = _index().get(name)
        if not j:
            return None
        im = Image.open(io.BytesIO(zipfile.ZipFile(j).read(name)))
    im = im.convert("RGBA")
    if im.height > im.width:
        im = im.crop((0, 0, im.width, im.width))
    return im
