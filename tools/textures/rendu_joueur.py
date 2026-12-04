#!/usr/bin/env python3
"""Rendu logiciel du joueur en combinaison Ad Astra (aperçus de textures d'armure, sans lancer le jeu).

Reproduit le modèle SpaceSuitModel d'Ad Astra 1.21.1 (cubes, décalages, déformations, découpage des textures)
et le rendu de Minecraft en deux passes, comme avec le mixin SpaceSuitVisorMixin du mod compagnon :
 1. « armorCutoutNoCull » pour tout sauf la visière : un texel est soit dessiné opaque (alpha >= 0,1), soit absent,
    les faces arrière sont dessinées aussi (pas de culling), donc un texel semi-transparent sort plein ;
 2. « entityTranslucentCull » pour la visière (cube marqué translucide) : seules les faces avant sont dessinées,
    mélangées au résultat de la passe 1 avec l'alpha du texel, testées en profondeur contre la passe 1.
Vue orthographique, éclairage par face simplifié : c'est un aperçu, pas une capture du jeu.

Usage en bibliothèque : from rendu_joueur import charger_joueur, rendre
"""
from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image

SEUIL_ALPHA = 26  # 0,1 * 255, seuil du shader armor_cutout_no_cull
# Éclairage fixe par face du modèle : x-, x+, y- (dessus), y+ (dessous), z- (face avant), z+ (dos)
LUMIERE = np.array([0.78, 0.70, 1.0, 0.55, 0.90, 0.74])


@dataclass
class Cube:
    tex: np.ndarray            # image RGBA (H, W, 4)
    u: int
    v: int
    x: float                   # coin minimal, espace modèle (y vers le bas)
    y: float
    z: float
    w: float
    h: float
    d: float
    deform: float = 0.0
    miroir: bool = False
    decal: tuple = (0.0, 0.0, 0.0)  # position absolue de la pièce
    translucide: bool = False       # dessiné dans la passe translucide (visière)

    def bornes(self):
        ox, oy, oz = self.decal
        e = self.deform
        return (self.x + ox - e, self.y + oy - e, self.z + oz - e,
                self.x + ox + self.w + e, self.y + oy + self.h + e, self.z + oz + self.d + e)


def _arr(chemin) -> np.ndarray:
    return np.array(Image.open(chemin).convert("RGBA"))


def cubes_combinaison(tex: np.ndarray, pieces=("tete", "torse", "jambes", "pieds")) -> list[Cube]:
    """Cubes de la combinaison (calque space_suit, 64x64), pièces choisies parmi tete, torse, jambes, pieds."""
    c = []

    def cube(u, v, x, y, z, w, h, d, df, off, mir=False, transl=False):
        c.append(Cube(tex, u, v, x, y, z, w, h, d, df, mir, off, transl))

    if "tete" in pieces:
        cube(32, 0, -4, -8, -4, 8, 8, 8, 1.0, (0, 0, 0), transl=True)  # visière
        cube(0, 0, -4, -8, -4, 8, 8, 8, 0.6, (0, 0, 0))      # coque du casque
    if "torse" in pieces:
        cube(24, 16, -4, 0, -2, 8, 12, 4, 0.6, (0, 0.5, 0))
        cube(32, 44, -6, -8, -2, 12, 16, 4, 0.6, (0, 5.5, 5))  # sac dorsal
        cube(16, 32, -2, -6, -2, 4, 12, 4, 0.6, (-6, 6, 0))    # bras droit
        cube(16, 32, -2, -6, -2, 4, 12, 4, 0.6, (6, 6, 0), True)
    if "jambes" in pieces:
        cube(0, 16, -4, 0, -2, 8, 12, 4, 0.5, (0, -0.5, 0))    # ceinture
        cube(0, 32, -2, 0, -2, 4, 12, 4, 0.7, (-1.9, 12, 0))
        cube(0, 32, -2, 0, -2, 4, 12, 4, 0.7, (1.9, 12, 0), True)
    if "pieds" in pieces:
        for sx, mir in ((-1.9, False), (1.9, True)):
            cube(0, 48, -2, 0, -2, 4, 12, 4, 0.6, (sx, 12, 0), mir)
            cube(16, 48, -2, 0, -2, 4, 12, 4, 1.0, (sx, 12, 0), mir)
    return c


def cubes_peau(peau: np.ndarray) -> list[Cube]:
    """Joueur nu (peau 64x64 « wide », sans calques de vêtements)."""
    c = []

    def cube(u, v, x, y, z, w, h, d, off):
        c.append(Cube(peau, u, v, x, y, z, w, h, d, 0.0, False, off))

    cube(0, 0, -4, -8, -4, 8, 8, 8, (0, 0, 0))
    cube(16, 16, -4, 0, -2, 8, 12, 4, (0, 0, 0))
    cube(40, 16, -3, -2, -2, 4, 12, 4, (-5, 2, 0))
    cube(32, 48, -1, -2, -2, 4, 12, 4, (5, 2, 0))
    cube(0, 16, -2, 0, -2, 4, 12, 4, (-1.9, 12, 0))
    cube(16, 48, -2, 0, -2, 4, 12, 4, (1.9, 12, 0))
    return c


def _texel(cube: Cube, face: np.ndarray, p: np.ndarray):
    """Texel (RGBA) pour chaque point d'impact p (N,3) sur la face donnée (0..5)."""
    x0, y0, z0, x1, y1, z1 = cube.bornes()
    fx = np.clip((p[:, 0] - x0) / (x1 - x0), 0, 1)
    fy = np.clip((p[:, 1] - y0) / (y1 - y0), 0, 1)
    fz = np.clip((p[:, 2] - z0) / (z1 - z0), 0, 1)
    face = face.copy()
    if cube.miroir:
        fx = 1 - fx
        face = np.where(face == 0, 1, np.where(face == 1, 0, face))
    u, v, w, h, d = cube.u, cube.v, cube.w, cube.h, cube.d
    tu = np.zeros(len(face))
    tv = np.zeros(len(face))
    m = face == 0   # x min : côté « droit » du modèle, la face avant est à droite de l'image
    tu[m] = u + (1 - fz[m]) * d
    tv[m] = v + d + fy[m] * h
    m = face == 1
    tu[m] = u + d + w + fz[m] * d
    tv[m] = v + d + fy[m] * h
    m = face == 4   # z min : face avant
    tu[m] = u + d + fx[m] * w
    tv[m] = v + d + fy[m] * h
    m = face == 5   # z max : dos
    tu[m] = u + 2 * d + w + (1 - fx[m]) * w
    tv[m] = v + d + fy[m] * h
    m = face == 2   # dessus
    tu[m] = u + d + fx[m] * w
    tv[m] = v + (1 - fz[m]) * d
    m = face == 3   # dessous
    tu[m] = u + d + w + fx[m] * w
    tv[m] = v + fz[m] * d
    H, W = cube.tex.shape[:2]
    iu = np.clip(np.floor(tu).astype(int), 0, W - 1)
    iv = np.clip(np.floor(tv).astype(int), 0, H - 1)
    return cube.tex[iv, iu], face


def _dalle(cube: Cube, O: np.ndarray, f: np.ndarray):
    """Entrée et sortie des rayons dans la boîte du cube : (tn, tf, t_in, t_out, ok)."""
    n = O.shape[0]
    lo = np.array(cube.bornes()[:3])
    hi = np.array(cube.bornes()[3:])
    tn = np.empty((n, 3))
    tf = np.empty((n, 3))
    for i in range(3):
        if abs(f[i]) < 1e-9:
            dentro = (O[:, i] >= lo[i]) & (O[:, i] <= hi[i])
            tn[:, i] = np.where(dentro, -np.inf, np.inf)
            tf[:, i] = np.where(dentro, np.inf, -np.inf)
        else:
            t1 = (lo[i] - O[:, i]) / f[i]
            t2 = (hi[i] - O[:, i]) / f[i]
            tn[:, i] = np.minimum(t1, t2)
            tf[:, i] = np.maximum(t1, t2)
    t_in = tn.max(axis=1)
    t_out = tf.min(axis=1)
    ok = (t_in <= t_out) & np.isfinite(t_in)
    return tn, tf, t_in, t_out, ok


def rendre(cubes: list[Cube], lacet: float, echelle: float, centre: tuple, taille: tuple,
           fond=(128, 133, 143, 255), plafond: float | None = None) -> Image.Image:
    """Rend les cubes vus avec un lacet (degrés : 0 face, 90 profil droit, 180 dos, -35 trois quarts).

    centre = (x, y, z) du modèle placé au centre de l'image, taille = (largeur, hauteur) en pixels,
    echelle = pixels d'image par pixel de texture Minecraft.
    """
    W, H = taille
    a = np.radians(lacet)
    f = np.array([np.sin(a), 0.0, np.cos(a)])
    r = np.array([np.cos(a), 0.0, -np.sin(a)])
    dn = np.array([0.0, 1.0, 0.0])
    xs = (np.arange(W) + 0.5 - W / 2) / echelle
    ys = (np.arange(H) + 0.5 - H / 2) / echelle
    A, B = np.meshgrid(xs, ys)
    O = (np.array(centre)[None, None, :] + A[..., None] * r + B[..., None] * dn - 200.0 * f).reshape(-1, 3)
    n = O.shape[0]
    best = np.full(n, np.inf)
    out = np.zeros((n, 3))
    hit = np.zeros(n, bool)
    translucides = []
    for cube in cubes:
        if cube.translucide:
            translucides.append(cube)
            continue
        tn, tf, t_in, t_out, ok = _dalle(cube, O, f)
        if not ok.any():
            continue
        for t, axes_src, entrant in ((t_in, tn, True), (t_out, tf, False)):
            idx = np.where(ok & (t < best))[0]
            if len(idx) == 0:
                continue
            ax = (axes_src[idx].argmax(axis=1) if entrant else axes_src[idx].argmin(axis=1))
            # face touchée : côté min si le rayon avance dans le sens des axes positifs à l'entrée, l'inverse à la sortie
            signe = np.sign(f[ax])
            cote_min = (signe > 0) if entrant else (signe < 0)
            face = ax * 2 + np.where(cote_min, 0, 1)
            p = O[idx] + f[None, :] * t[idx, None]
            tex, face_m = _texel(cube, face, p)
            vis = tex[:, 3] >= SEUIL_ALPHA
            if not vis.any():
                continue
            sel = idx[vis]
            lum = LUMIERE[face_m[vis]] * (1.0 if entrant else 0.62)
            out[sel] = tex[vis, :3] * lum[:, None]
            best[sel] = t[idx][vis]
            hit[sel] = True
    # passe translucide : face avant seule (culling), mélange alpha, test de profondeur contre la passe opaque
    couleur = np.zeros((n, 3))
    couleur[:] = fond[:3]
    couleur[hit] = out[hit]
    for cube in translucides:
        tn, tf, t_in, t_out, ok = _dalle(cube, O, f)
        idx = np.where(ok & (t_in < best))[0]
        if len(idx) == 0:
            continue
        ax = tn[idx].argmax(axis=1)
        cote_min = np.sign(f[ax]) > 0
        face = ax * 2 + np.where(cote_min, 0, 1)
        p = O[idx] + f[None, :] * t_in[idx, None]
        tex, face_m = _texel(cube, face, p)
        alpha = tex[:, 3] / 255.0
        vis = alpha > 0
        sel = idx[vis]
        al = alpha[vis][:, None]
        src = tex[vis, :3] * LUMIERE[face_m[vis]][:, None]
        couleur[sel] = src * al + couleur[sel] * (1 - al)
        hit[sel] = True
    out = couleur
    img = np.zeros((n, 4), np.uint8)
    img[:] = fond
    img[hit, :3] = np.clip(out[hit], 0, 255).astype(np.uint8)
    img[hit, 3] = 255
    return Image.fromarray(img.reshape(H, W, 4), "RGBA")


def charger_joueur(peau_png, tex_combinaison_png, pieces=("tete", "torse", "jambes", "pieds")) -> list[Cube]:
    return cubes_peau(_arr(peau_png)) + cubes_combinaison(_arr(tex_combinaison_png), pieces)
