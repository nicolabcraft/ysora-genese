#!/usr/bin/env python3
"""Maquettes de textures gscore du 2026-12-04 : PNG prêts à copier, pages d'options, planche. Rien n'est appliqué au pack.

  python tools/textures/gscore_maquettes.py                 écrit tout dans le dossier de maquettes par défaut
  python tools/textures/gscore_maquettes.py --sortie DOSSIER

Sorties (dans DOSSIER) :
  png/spores/a|b|c/spirulina_spores.png   les trois propositions, à copier sur pack/.../textures/item/spirulina_spores.png
  png/item/<nom>.png, png/block/<nom>.png  une proposition par texture faible (chemin de destination : tableau du rapport)
  option-a.html, option-b.html, option-c.html, options.json   les trois spores en main, en inventaire, dans JEI (simulés)
  planche.html, planche.png                 avant / après des autres textures (une proposition chacune)

Avec --vue : construit aussi vue.html (skill trois-maquettes) ; ensuite boite view DOSSIER/vue.html.
Les dessins sont dans gscore_propositions.py. Dépendance : Pillow.
"""
from __future__ import annotations

import argparse
import base64
import io
import json
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gscore_propositions as gp  # noqa: E402

RACINE = Path(__file__).resolve().parents[2]
PACK = RACINE / "pack" / "overrides" / "kubejs" / "assets" / "gscore" / "textures"
COMPAGNON = RACINE / "companion-mod" / "src" / "main" / "resources" / "assets" / "gscore" / "textures"
SORTIE_PAR_DEFAUT = Path("F:/Dev/Galactic science rework/.maquettes/2026-12-04-textures")

# Fichier actuel de chaque texture (pour les avant / après).
ACTUEL = {
    "spirulina_spores": PACK / "item" / "spirulina_spores.png",
    "spirulina_mat": PACK / "item" / "spirulina_mat.png",
    "spirulina": PACK / "item" / "spirulina.png",
    "nutrient_bar": PACK / "item" / "nutrient_bar.png",
    "survival_ration": PACK / "item" / "survival_ration.png",
    "regolith_ice": PACK / "item" / "regolith_ice.png",
    "meridian_scrap": PACK / "item" / "meridian_scrap.png",
    "regolith_glass": PACK / "block" / "regolith_glass.png",
    "hull_plating": PACK / "block" / "hull_plating.png",
    "regolith": COMPAGNON / "block" / "regolith.png",
    "regolith_stone": COMPAGNON / "block" / "regolith_stone.png",
    "stellar_lantern_glass_on": COMPAGNON / "block" / "stellar_lantern_glass_on.png",
    "stellar_lantern_glass_off": COMPAGNON / "block" / "stellar_lantern_glass_off.png",
}

NOMS = {
    "spirulina_spores": "Spores de spiruline", "spirulina_mat": "Tapis de spiruline", "spirulina": "Spiruline",
    "nutrient_bar": "Barre nutritive", "survival_ration": "Ration de survie", "regolith_ice": "Glace de régolithe",
    "meridian_scrap": "Ferraille de la Méridienne", "regolith_glass": "Verre de régolithe",
    "hull_plating": "Blindage de la Méridienne", "regolith": "Régolithe", "regolith_stone": "Pierre de régolithe",
    "stellar_lantern_glass_on": "Verre de lanterne stellaire (allumé)", "stellar_lantern_glass_off": "Verre de lanterne stellaire (éteint)",
}

PITCH = {
    "a": ("Sachet cousu",
          "Le sac de toile actuel, mais avec du volume : cordon noué, pièce cousue, poudre verte qui s'échappe d'une déchirure.",
          ["Le plus proche de l'actuel : on reconnaît tout de suite des graines à semer",
           "Silhouette de sac, facile à distinguer de la spiruline et du tapis"],
          ["Un peu terne à côté des objets métalliques et dorés déjà validés"]),
    "b": ("Fiole de laboratoire",
          "Tube de verre bouché de liège, collerette de laiton, poudre verte qui scintille : l'aspect des composants de la base.",
          ["Silhouette verticale unique dans l'inventaire",
           "Verre et laiton : même langage que les circuits et les composants de la base"],
          ["Plus « laboratoire » que « survie » : ces spores viennent de la poussière tamisée"]),
    "c": ("Vesse-de-loup",
          "Champignon rond et pâle dont l'orifice libère un nuage de spores vertes : on comprend ce que c'est sans lire le nom.",
          ["Idée la plus parlante : un champignon qui crache des spores",
           "Seul dessin organique : se repère à la couleur et à la forme dans une barre rapide"],
          ["Peut passer pour un caillou à 1x s'il est seul",
           "Plus éloigné du sac de l'ère 0 (le tamis donne des spores, pas des champignons)"]),
}


def png_octets(img: Image.Image) -> bytes:
    tampon = io.BytesIO()
    img.save(tampon, format="PNG", optimize=True)
    return tampon.getvalue()


def uri(img: Image.Image) -> str:
    return "data:image/png;base64," + base64.b64encode(png_octets(img)).decode()


def charger(nom: str) -> Image.Image:
    return Image.open(ACTUEL[nom]).convert("RGBA")


# ---------------------------------------------------------------------------
# Page d'une proposition de spores : en main, inventaire, JEI (simulés)
# ---------------------------------------------------------------------------

PAGE_SPORES = r"""<!doctype html>
<html lang="fr"><head><meta charset="utf-8">
<style>
  :root { --u: 22px; }
  * { box-sizing: border-box; }
  html, body { margin: 0; }
  body { font: 400 var(--u)/1.35 "Segoe UI", system-ui, sans-serif; color: #e8e6e2; background: #1c1d21; padding: 28px; }
  img, canvas { image-rendering: pixelated; }
  h2 { margin: 0 0 12px; font: 600 24px/1.2 "Segoe UI", system-ui, sans-serif; color: #f2efe9; }
  .grille { display: grid; grid-template-columns: repeat(auto-fit, minmax(620px, 1fr)); gap: 28px; align-items: start; }
  .col { display: flex; flex-direction: column; gap: 24px; min-width: 0; }
  .panneau { min-width: 0; }
  .legende { color: #a39f98; font-size: 18px; margin-top: 8px; }
  canvas#scene { width: 100%; height: auto; display: block; border: 3px solid #0d0d10; background: #403836; }
  /* interface du jeu */
  .gui { background: #c6c6c6; border: 4px solid; border-color: #fff #555 #555 #fff; padding: 12px; color: #3a3a3a; position: relative; }
  .gui .titre { font: 600 19px/1 "Segoe UI", sans-serif; margin: 0 0 10px 2px; color: #404040; }
  .rang { display: grid; grid-template-columns: repeat(9, 52px); gap: 0; justify-content: center; }
  .rang + .rang { margin-top: 6px; }
  .slot { width: 52px; height: 52px; background: #8b8b8b; border: 2px solid; border-color: #373737 #fff #fff #373737; position: relative; }
  .slot img { width: 48px; height: 48px; display: block; }
  .slot b { position: absolute; right: 1px; bottom: -2px; font: 700 22px/1 "Segoe UI", sans-serif; color: #fff; text-shadow: 3px 3px 0 #3e3e3e; }
  .slot:hover, .slot.actif { background: #a8a8a8; outline: 2px solid #fff; outline-offset: -2px; z-index: 1; }
  .barre { margin-top: 12px; }
  .infobulle { position: absolute; z-index: 5; background: #100010; border: 3px solid #2a0a63; border-color: #5a1ec8 #2a0a63 #2a0a63 #5a1ec8; padding: 8px 12px; min-width: 320px; pointer-events: none; font-size: 22px; line-height: 1.3; color: #fff; }
  .infobulle .n { color: #fff; }
  .infobulle .t { color: #a8a8a8; }
  .infobulle .m { color: #5555ff; font-style: italic; margin-top: 4px; }
  /* JEI */
  .jei { display: grid; grid-template-columns: 1fr 200px; gap: 10px; background: #c6c6c6; border: 4px solid; border-color: #fff #555 #555 #fff; padding: 10px; color: #3a3a3a; }
  .jei-titre { font: 600 19px/1.2 "Segoe UI", sans-serif; text-align: center; margin: 2px 0 12px; }
  .jei-fiche { background: #b4b4b4; border: 2px solid; border-color: #6b6b6b #f0f0f0 #f0f0f0 #6b6b6b; padding: 14px 8px; display: flex; flex-wrap: wrap; justify-content: center; align-items: center; gap: 8px 10px; }
  .plus, .fleche { font: 700 26px/1 "Segoe UI", sans-serif; color: #555; }
  .eau { width: 48px; height: 48px; background: #2d5bd6; position: relative; }
  .eau::after { content: ""; position: absolute; inset: 9px 12px; background: #5f8cff; }
  .jei-note { font-size: 17px; text-align: center; margin-top: 10px; color: #444; }
  .jei-nav { display: flex; justify-content: space-between; margin-top: 12px; font-size: 18px; color: #444; }
  .liste { display: grid; grid-template-columns: repeat(4, 46px); gap: 0; align-content: start; }
  .liste .slot { width: 46px; height: 46px; border-width: 2px; background: #8b8b8b; }
  .liste .slot img { width: 42px; height: 42px; }
  .recherche { grid-column: 1 / -1; background: #000; color: #fff; border: 2px solid; border-color: #373737 #fff #fff #373737; padding: 6px 10px; font-size: 19px; }
  .recherche i { font-style: normal; color: #ffff55; }
  /* texture */
  .texture { display: flex; flex-wrap: wrap; gap: 20px; align-items: flex-end; }
  .damier { background-color: #8b8b8b; background-image: linear-gradient(45deg, #7d7d7d 25%, transparent 25%, transparent 75%, #7d7d7d 75%), linear-gradient(45deg, #7d7d7d 25%, transparent 25%, transparent 75%, #7d7d7d 75%); background-size: 32px 32px; background-position: 0 0, 16px 16px; padding: 12px; border: 3px solid #0d0d10; }
  .tailles { display: flex; gap: 16px; align-items: flex-end; }
  .tailles figure { margin: 0; text-align: center; color: #a39f98; font-size: 16px; }
  .tailles .fond { background: #8b8b8b; padding: 6px; border: 2px solid; border-color: #373737 #fff #fff #373737; display: block; margin-bottom: 4px; }
  .famille { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
  .famille .etape { text-align: center; font-size: 18px; color: #a39f98; width: 116px; }
  .famille .etape .fond { background: #8b8b8b; border: 2px solid; border-color: #373737 #fff #fff #373737; padding: 4px; display: block; margin-bottom: 4px; }
  .famille .etape.neuf .fond { outline: 3px solid #e8a33d; outline-offset: 2px; }
  .famille .fl { font: 700 26px/1 "Segoe UI", sans-serif; color: #77736c; }
  @media (max-width: 700px) { :root { --u: 15px; } body { padding: 10px; } .grille { grid-template-columns: 1fr; gap: 14px; } .col { gap: 14px; } .legende { display: none; } h2 { font-size: 17px; margin-bottom: 6px; } .rang { grid-template-columns: repeat(9, 36px); } .slot { width: 36px; height: 36px; } .slot img { width: 32px; height: 32px; } .slot b { font-size: 14px; } .infobulle { min-width: 220px; font-size: 15px; padding: 5px 8px; } .liste { grid-template-columns: repeat(4, 34px); } .liste .slot { width: 34px; height: 34px; } .liste .slot img { width: 30px; height: 30px; } .jei { grid-template-columns: 1fr 140px; } .eau { width: 32px; height: 32px; } .eau::after { inset: 6px 8px; } .damier img { width: 112px; height: 112px; } .famille .etape { width: 70px; font-size: 13px; } .famille .etape img { width: 56px; height: 56px; } .famille .fl { font-size: 18px; } .gui { padding: 8px; } canvas#scene { width: 64%; margin: 0 auto; } .plus, .fleche { font-size: 16px; } .jei-fiche { gap: 4px 6px; padding: 8px 4px; } .jei-nav { display: none; } .jei-titre { margin-bottom: 6px; } .jei-note { margin-top: 4px; font-size: 13px; } .texture { gap: 10px; } .damier { padding: 6px; } .damier img { width: 80px !important; height: 80px !important; } #r2 { display: none; } .gui .titre { margin-bottom: 4px; } .famille { gap: 4px; } .famille .etape { width: 62px; } .famille .etape img { width: 48px !important; height: 48px !important; } }
</style></head><body>
<div class="grille">
 <div class="col">
  <section class="panneau">
    <h2>En main</h2>
    <canvas id="scene" width="480" height="270" aria-label="Spores de spiruline tenues en main, vue à la première personne"></canvas>
    <div class="legende">Première personne, objet extrudé comme dans le jeu (simulation).</div>
  </section>
  <section class="panneau">
    <h2>JEI</h2>
    <div class="jei">
      <div>
        <div class="jei-titre">Mélange en tonneau</div>
        <div class="jei-fiche">
          <div class="slot"><img id="j1" alt=""><b>1</b></div><span class="plus">+</span>
          <div class="slot"><div class="eau"></div></div><span class="fleche">&rarr;</span>
          <div class="slot"><img id="j3" alt=""></div>
        </div>
        <div class="jei-note">Eau : 1 000 mB</div>
        <div class="jei-nav"><span>&lsaquo;</span><span>1 / 1</span><span>&rsaquo;</span></div>
      </div>
      <div class="liste" id="liste"></div>
      <div class="recherche">spores<i>_</i></div>
    </div>
  </section>
 </div>
 <div class="col">
  <section class="panneau">
    <h2>Inventaire</h2>
    <div class="gui" id="inv">
      <div class="titre">Inventaire</div>
      <div class="rang" id="r1"></div><div class="rang" id="r2"></div>
      <div class="rang barre" id="r3"></div>
      <div class="infobulle" id="tip" hidden></div>
    </div>
    <div class="legende">Passer la souris sur un objet pour lire son infobulle.</div>
  </section>
  <section class="panneau">
    <h2>La texture</h2>
    <div class="texture">
      <div class="damier"><img id="grand" width="160" height="160" alt="Spores de spiruline x10"></div>
      <div class="tailles" id="tailles"></div>
    </div>
  </section>
  <section class="panneau">
    <h2>Dans la chaîne de la spiruline</h2>
    <div class="famille" id="famille"></div>
    <div class="legende">Les trois autres objets sont les textures actuelles.</div>
  </section>
 </div>
</div>
<script>
const D = __DONNEES__;
const img = s => { const i = new Image(); i.src = s; return i; };
const $ = id => document.getElementById(id);
const OBJ = {
  spores: { nom: "Spores de spiruline", tip: "À jeter dans un tonneau d'eau.", src: D.spores },
  mat: { nom: "Tapis de spiruline", src: D.mat }, spir: { nom: "Spiruline", src: D.spir },
  barre: { nom: "Barre nutritive", src: D.barre }, ration: { nom: "Ration de survie", tip: "Trouvée dans les coffres de l'épave.", src: D.ration },
  glace: { nom: "Glace de régolithe", tip: "Fond sans chaleur dans un creuset en bois : de l'eau.", src: D.glace },
  ferraille: { nom: "Ferraille de la Méridienne", src: D.ferraille },
};
const slot = (id, n) => { const o = OBJ[id]; const d = document.createElement("div"); d.className = "slot"; d.dataset.id = id;
  d.innerHTML = o ? `<img src="${o.src}" alt="${o.nom}">` + (n > 1 ? `<b>${n}</b>` : "") : ""; return d; };
const garnir = (cible, liste) => liste.forEach(([id, n]) => cible.appendChild(slot(id, n)));
garnir($("r1"), [["spores",12],["mat",4],["spir",16],["barre",8],["ration",2],["glace",24],["ferraille",9],[null],[null]]);
garnir($("r2"), [[null],[null],[null],[null],[null],[null],[null],[null],[null]]);
garnir($("r3"), [[null],["spores",3],[null],[null],[null],[null],[null],[null],[null]]);
const tip = $("tip");
function montrer(s) {
  const o = OBJ[s.dataset.id]; if (!o) { tip.hidden = true; return; }
  tip.innerHTML = `<div class="n">${o.nom}</div>` + (o.tip ? `<div class="t">${o.tip}</div>` : "") + `<div class="m">Galactic Science</div>`;
  tip.hidden = false;
  const g = $("inv").getBoundingClientRect(), r = s.getBoundingClientRect();
  tip.style.left = Math.min(r.left - g.left + 20, g.width - 350) + "px"; tip.style.top = (r.top - g.top + 56) + "px";
}
document.querySelectorAll("#inv .slot").forEach(s => s.addEventListener("mouseenter", () => { document.querySelectorAll("#inv .slot").forEach(x => x.classList.remove("actif")); s.classList.add("actif"); montrer(s); }));
const premier = $("r1").firstChild; premier.classList.add("actif"); montrer(premier);
$("j1").src = D.spores; $("j3").src = D.mat;
garnir($("liste"), [["spores",1],["mat",1],["spir",1],["barre",1],["ration",1],["glace",1],["ferraille",1],[null],[null],[null],[null],[null]]);
$("liste").firstChild.classList.add("actif");
$("grand").src = D.spores;
[[1,"x1"],[2,"x2"],[4,"x4"]].forEach(([k, l]) => { const f = document.createElement("figure");
  f.innerHTML = `<span class="fond"><img src="${D.spores}" width="${16*k}" height="${16*k}" alt=""></span>${l}`; $("tailles").appendChild(f); });
const chaine = [["spores","Spores",true],["mat","Tapis"],["spir","Spiruline"],["barre","Barre"]];
chaine.forEach(([id, l, neuf], i) => { if (i) { const a = document.createElement("span"); a.className = "fl"; a.innerHTML = "&rarr;"; $("famille").appendChild(a); }
  const e = document.createElement("div"); e.className = "etape" + (neuf ? " neuf" : "");
  e.innerHTML = `<span class="fond"><img src="${OBJ[id].src}" width="96" height="96" alt=""></span>${l}`; $("famille").appendChild(e); });

// --- scène en main
const cv = $("scene"), c = cv.getContext("2d"); c.imageSmoothingEnabled = false;
const sp = img(D.spores), sol = img(D.sol);
Promise.all([sp, sol].map(i => new Promise(r => i.complete ? r() : (i.onload = r)))).then(dessiner);
function dessiner() {
  c.fillStyle = "#6a4f44"; c.fillRect(0, 0, 480, 130);                 // ciel d'Ysora au crépuscule
  c.fillStyle = "#7d5a4a"; c.fillRect(0, 100, 480, 30);
  c.fillStyle = "#3a302f"; [[30,86,70],[150,78,50],[300,90,90],[420,82,60]].forEach(([x,y,w]) => c.fillRect(x, y, w, 130 - y));
  const p = c.createPattern(sol, "repeat"); c.save(); c.translate(0, 130); c.scale(6, 6); c.fillStyle = p; c.fillRect(0, 0, 80, 24); c.restore();
  c.fillStyle = "rgba(20,14,16,.28)"; c.fillRect(0, 130, 480, 140);
  // manche de combinaison et gant
  c.save(); c.translate(440, 330); c.rotate(-0.62);
  c.fillStyle = "#d6d3c8"; c.fillRect(-52, -250, 104, 200); c.fillStyle = "#e07a2c"; c.fillRect(-52, -170, 104, 20);
  c.fillStyle = "#b8b4a8"; c.fillRect(30, -250, 22, 200); c.fillStyle = "#1c1c20"; c.fillRect(-52, -252, 104, 5);
  c.fillStyle = "#6e6e76"; c.fillRect(-54, -330, 108, 82); c.fillStyle = "#54545c"; c.fillRect(30, -330, 24, 82);
  c.restore();
  // objet extrudé : quinze coupes empilées, plus sombres vers l'arrière
  const S = 10, ox = 150, oy = 28;
  const tmp = document.createElement("canvas"); tmp.width = tmp.height = 16;
  const t = tmp.getContext("2d"); t.drawImage(sp, 0, 0);
  const sombre = document.createElement("canvas"); sombre.width = sombre.height = 16; const s2 = sombre.getContext("2d");
  s2.drawImage(sp, 0, 0); s2.globalCompositeOperation = "source-atop"; s2.fillStyle = "rgba(20,16,14,.55)"; s2.fillRect(0, 0, 16, 16);
  c.save(); c.translate(ox + 8 * S, oy + 8 * S); c.rotate(0.22); c.translate(-8 * S, -8 * S);
  for (let k = 7; k >= 1; k--) c.drawImage(sombre, -k * 1.5, k * 1.6, 16 * S, 16 * S);
  c.drawImage(tmp, 0, 0, 16 * S, 16 * S); c.restore();
}
</script></body></html>
"""


def page_spores(cle: str) -> str:
    donnees = {
        "spores": uri(gp.SPORES[cle]()),
        "mat": uri(charger("spirulina_mat")), "spir": uri(charger("spirulina")), "barre": uri(charger("nutrient_bar")),
        "ration": uri(charger("survival_ration")), "glace": uri(charger("regolith_ice")),
        "ferraille": uri(charger("meridian_scrap")), "sol": uri(charger("regolith")),
    }
    return PAGE_SPORES.replace("__DONNEES__", json.dumps(donnees))


# ---------------------------------------------------------------------------
# Planche des autres textures
# ---------------------------------------------------------------------------

PAGE_PLANCHE = r"""<!doctype html>
<html lang="fr"><head><meta charset="utf-8">
<style>
  img, canvas { image-rendering: pixelated; }
  .fiche { border: 1px solid var(--color-border); border-radius: var(--radius-md); padding: 12px; }
  .fiche h3 { margin: 0; font-size: 14px; font-weight: 600; }
  .paire { display: flex; flex-direction: column; gap: 10px; margin-top: 8px; }
  .case { text-align: center; }
  .fond { display: inline-block; background-color: #8b8b8b; padding: 6px; line-height: 0; }
  .case .l { font-size: 12px; margin-top: 4px; color: var(--color-text-muted, #888); }
  .grille { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 12px; }
  .nouveau .fond { outline: 2px solid var(--color-accent, #e8a33d); }
</style></head><body>
<div class="stack" style="gap:12px">
  <div class="muted">Une proposition par texture faible, dessins originaux. Cadre coloré = proposition. Les blocs sont montrés en 3 x 3 et en cube.</div>
  <div class="grille" id="g"></div>
</div>
<script>
const D = __DONNEES__;
const g = document.getElementById("g");
function cube(src, k) {
  const c = document.createElement("canvas"); c.width = 16 * k * 2.1; c.height = 16 * k * 2.1; const x = c.getContext("2d"); x.imageSmoothingEnabled = false;
  const i = new Image(); i.src = src; i.onload = () => {
    const w = 16 * k, ox = w * 1.05, oy = w * 0.3;
    // face du dessus puis deux faces latérales, assombries
    x.save(); x.setTransform(1, 0.5, -1, 0.5, ox, oy); x.drawImage(i, 0, 0, w * 0.95, w * 0.95); x.restore();
    x.save(); x.setTransform(1, 0.5, 0, 1, ox - w * 0.95 + 0.4, oy + w * 0.475); x.drawImage(i, 0, 0, w * 0.95, w * 0.95); x.fillStyle = "rgba(0,0,0,.32)"; x.fillRect(0, 0, w * 0.95, w * 0.95); x.restore();
    x.save(); x.setTransform(1, -0.5, 0, 1, ox, oy + w * 0.95); x.drawImage(i, 0, 0, w * 0.95, w * 0.95); x.fillStyle = "rgba(0,0,0,.52)"; x.fillRect(0, 0, w * 0.95, w * 0.95); x.restore();
  };
  return c;
}
function tuiles(src, k) {
  const c = document.createElement("canvas"); c.width = c.height = 16 * 3 * k; const x = c.getContext("2d"); x.imageSmoothingEnabled = false;
  const i = new Image(); i.src = src; i.onload = () => { for (let a = 0; a < 3; a++) for (let b = 0; b < 3; b++) x.drawImage(i, a * 16 * k, b * 16 * k, 16 * k, 16 * k); };
  return c;
}
function case_(titre, src, bloc, nouveau) {
  const d = document.createElement("div"); d.className = "case" + (nouveau ? " nouveau" : "");
  const ligne = document.createElement("div"); ligne.style.cssText = "display:flex;gap:8px;align-items:flex-end;justify-content:flex-start;flex-wrap:wrap";
  const f = document.createElement("span"); f.className = "fond";
  const im = new Image(); im.src = src; im.width = im.height = bloc ? 80 : 96; f.appendChild(im); ligne.appendChild(f);
  if (bloc) {
    const f2 = document.createElement("span"); f2.className = "fond"; f2.appendChild(tuiles(src, 1.5)); ligne.appendChild(f2);
    const f3 = document.createElement("span"); f3.className = "fond"; f3.appendChild(cube(src, 2.2)); ligne.appendChild(f3);
  }
  d.appendChild(ligne);
  const l = document.createElement("div"); l.className = "l"; l.style.textAlign = "left"; l.textContent = titre; d.appendChild(l); return d;
}
D.forEach(e => {
  const f = document.createElement("div"); f.className = "fiche stack"; f.style.gap = "4px";
  f.innerHTML = `<h3>${e.nom}</h3><div class="muted" style="font-size:12px">${e.note}</div>`;
  const p = document.createElement("div"); p.className = "paire"; if (!e.bloc) p.style.flexDirection = "row";
  p.appendChild(case_("actuel", e.avant, e.bloc, false)); p.appendChild(case_("proposition", e.apres, e.bloc, true));
  f.appendChild(p); g.appendChild(f);
});
</script></body></html>
"""

NOTES = {
    "spirulina_mat": "Faux bruit actuel remplacé par des filaments en diagonale, une tranche sombre et des éclats humides.",
    "spirulina": "Deux tiges rigides remplacées par une tresse torsadée en S, effilochée aux bouts.",
    "nutrient_bar": "Aplat dans un cadre remplacé par une barre en diagonale, emballage d'alu déchiré, graines visibles.",
    "survival_ration": "Boîte plate remplacée par une boîte cylindrique debout, couvercle à anneau, étiquette crème.",
    "regolith_glass": "Cadre biseauté en alliage, rivets de coin, reflets nets. Alpha 0 ou 255 seulement (cutout).",
    "hull_plating": "Biseau, bande orange à rayures obliques, rivets, brûlures et éclats de peinture.",
    "regolith": "Bruit aléatoire remplacé par des plaques de poussière en quatre tons et des cailloux ombrés. Tuilable.",
    "regolith_stone": "Strates horizontales de tons froids, joints sombres, fissures. Tuilable.",
    "stellar_lantern_glass_on": "Dégradé flou remplacé par des anneaux losanges en aplats et une croix de scintillement.",
    "stellar_lantern_glass_off": "Version éteinte, mêmes anneaux, tons profonds. À poser avec la version allumée.",
}


def planche_png(paires: list[tuple[str, Image.Image, Image.Image]], chemin: Path) -> None:
    echelle, cellule_l, cellule_h, marge, colonnes = 8, 2 * 128 + 70, 128 + 40, 14, 2
    police = ImageFont.load_default(size=13)
    lignes = (len(paires) + colonnes - 1) // colonnes
    toile = Image.new("RGBA", (colonnes * cellule_l + 2 * marge, lignes * cellule_h + 2 * marge), (118, 118, 124, 255))
    d = ImageDraw.Draw(toile)
    for i, (nom, avant, apres) in enumerate(paires):
        x0 = marge + (i % colonnes) * cellule_l
        y0 = marge + (i // colonnes) * cellule_h
        toile.alpha_composite(avant.resize((16 * echelle,) * 2, Image.NEAREST), (x0, y0))
        toile.alpha_composite(apres.resize((16 * echelle,) * 2, Image.NEAREST), (x0 + 128 + 24, y0))
        d.rectangle((x0 + 128 + 22, y0 - 2, x0 + 2 * 128 + 24, y0 + 128 + 1), outline=(232, 163, 61, 255), width=2)
        d.text((x0, y0 + 134), f"{nom} (actuel, puis proposition)", fill=(255, 255, 255, 255), font=police)
    chemin.parent.mkdir(parents=True, exist_ok=True)
    toile.save(chemin)


def construire_vue(dossier: Path) -> None:
    """vue.html via le script du skill trois-maquettes."""
    modele = Path("F:/Brains/skills/trois-maquettes/scripts/maquettes.py")
    subprocess.run([sys.executable, "-I", str(modele), str(dossier)], check=True)


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Maquettes de textures gscore (rien n'est appliqué au pack).")
    ap.add_argument("--sortie", type=Path, default=SORTIE_PAR_DEFAUT)
    ap.add_argument("--vue", action="store_true", help="Construit aussi vue.html (skill trois-maquettes).")
    args = ap.parse_args(argv)
    out: Path = args.sortie

    # PNG des spores
    for cle, fn in gp.SPORES.items():
        chemin = out / "png" / "spores" / cle / "spirulina_spores.png"
        chemin.parent.mkdir(parents=True, exist_ok=True)
        fn().save(chemin, optimize=True)
        print("ecrit", chemin)

    # PNG des autres + planche
    paires, donnees = [], []
    for nom, (genre, fn, _cible) in gp.AUTRES.items():
        img = fn()
        chemin = out / "png" / genre / f"{nom}.png"
        chemin.parent.mkdir(parents=True, exist_ok=True)
        img.save(chemin, optimize=True)
        avant = charger(nom)
        paires.append((nom, avant, img))
        donnees.append({"nom": NOMS[nom], "note": NOTES[nom], "bloc": genre == "block", "avant": uri(avant), "apres": uri(img)})
        print("ecrit", chemin)
    planche_png(paires, out / "planche.png")
    (out / "planche.html").write_text(PAGE_PLANCHE.replace("__DONNEES__", json.dumps(donnees)), encoding="utf-8")

    # pages des options
    options = []
    for cle, (nom, pitch, plus, moins) in PITCH.items():
        fichier = f"option-{cle}.html"
        (out / fichier).write_text(page_spores(cle), encoding="utf-8")
        options.append({"id": cle.upper(), "fichier": fichier, "nom": nom, "pitch": pitch, "plus": plus, "moins": moins})
    (out / "options.json").write_text(
        json.dumps({"titre": "Spores de spiruline : trois propositions", "options": options}, ensure_ascii=False, indent=2),
        encoding="utf-8")
    print(f"maquettes dans {out}")
    if args.vue:
        construire_vue(out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
