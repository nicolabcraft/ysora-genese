/* Moteur de rendu des maquettes du vaisseau : rasteriseur logiciel avec tampon de profondeur, sans dependance.
   Lit un modele de tools/ship/models.py (volumes lathe, box, ext) et le dessine en perspective avec des textures
   de 16x16 pixels, comme le ferait un modele de boites dans le jeu. Rien n'est charge a distance. */
"use strict";
const ShipView = (() => {
  const D2R = Math.PI / 180;
  const TILE = 2.0; // blocs par motif de texture
  const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
  const add = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
  const mul = (a, k) => [a[0] * k, a[1] * k, a[2] * k];
  const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
  const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
  const norm = (a) => { const l = Math.hypot(a[0], a[1], a[2]) || 1; return [a[0] / l, a[1] / l, a[2] / l]; };
  const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
  const lerp = (a, b, t) => a + (b - a) * t;
  const rotX = (p, a) => { const c = Math.cos(a * D2R), s = Math.sin(a * D2R); return [p[0], p[1] * c - p[2] * s, p[1] * s + p[2] * c]; };
  const rotY = (p, a) => { const c = Math.cos(a * D2R), s = Math.sin(a * D2R); return [p[0] * c + p[2] * s, p[1], -p[0] * s + p[2] * c]; };
  const rotZ = (p, a) => { const c = Math.cos(a * D2R), s = Math.sin(a * D2R); return [p[0] * c - p[1] * s, p[0] * s + p[1] * c, p[2]]; };
  function hash2(x, y) {
    let h = (Math.imul(x, 374761393) + Math.imul(y, 668265263)) | 0;
    h = Math.imul(h ^ (h >>> 13), 1274126177);
    return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
  }

  // ------------------------------------------------------------------ textures
  function levelsOf(base) {
    const levels = [{ w: 16, d: base }];
    let w = 16, d = base;
    while (w > 1) {
      const nw = w / 2, nd = new Uint8ClampedArray(nw * nw * 3);
      for (let y = 0; y < nw; y++) for (let x = 0; x < nw; x++) for (let c = 0; c < 3; c++) {
        nd[(y * nw + x) * 3 + c] = (d[((2 * y) * w + 2 * x) * 3 + c] + d[((2 * y) * w + 2 * x + 1) * 3 + c]
          + d[((2 * y + 1) * w + 2 * x) * 3 + c] + d[((2 * y + 1) * w + 2 * x + 1) * 3 + c]) / 4;
      }
      levels.push({ w: nw, d: nd });
      w = nw; d = nd;
    }
    return levels;
  }
  function proc(seed, fn) {
    const d = new Uint8ClampedArray(16 * 16 * 3);
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
      const c = fn(x, y, hash2(x + seed * 31, y + seed * 17));
      d[(y * 16 + x) * 3] = c[0]; d[(y * 16 + x) * 3 + 1] = c[1]; d[(y * 16 + x) * 3 + 2] = c[2];
    }
    return d;
  }
  function makeTextures(raw) {
    const T = {};
    for (const k of ["white", "orange", "plate"]) T[k] = { levels: levelsOf(Uint8ClampedArray.from(raw[k])) };
    const n = (v, a, b, c, h, amp) => [v[0] + (h - 0.5) * amp, v[1] + (h - 0.5) * amp, v[2] + (h - 0.5) * amp];
    T.gray = { levels: levelsOf(proc(1, (x, y, h) => {
      const edge = x === 0 || y === 0 || x === 15 || y === 15 ? 0.84 : 1;
      const c = n([90, 94, 100], 0, 0, 0, h, 10); return [c[0] * edge, c[1] * edge, c[2] * edge];
    })) };
    T.dark = { levels: levelsOf(proc(2, (x, y, h) => n([34, 35, 40], 0, 0, 0, h, 6))) };
    T.metal = { levels: levelsOf(proc(3, (x, y, h) => n([158, 163, 170], 0, 0, 0, h, 16))) };
    T.glass = { levels: levelsOf(proc(4, (x, y, h) => {
      const c = n([52, 82, 112], 0, 0, 0, h, 6), s = (x + y) % 8 === 0 ? 38 : 0;
      return [c[0] + s, c[1] + s, c[2] + s];
    })), glass: true };
    T.glow = { levels: levelsOf(proc(5, (x, y) => {
      const r = Math.hypot(x - 7.5, y - 7.5) / 8, t = clamp(r, 0, 1);
      return [255, lerp(240, 150, t), lerp(180, 60, t)];
    })), emissive: true };
    return T;
  }

  // ------------------------------------------------------------------ geometry
  function latheFaces(s) {
    const n = s.n, out = [];
    const ring = (z, r) => {
      const pts = [];
      for (let k = 0; k < n; k++) {
        const a = 2 * Math.PI * k / n + Math.PI / n;
        pts.push([s.c[0] + s.sx * r * Math.cos(a), s.c[1] + s.sy * r * Math.sin(a), z]);
      }
      return pts;
    };
    const P = s.p;
    for (let i = 0; i < P.length - 1; i++) {
      const [z0, r0] = P[i], [z1, r1] = P[i + 1];
      if (Math.abs(z1 - z0) < 1e-6 && Math.abs(r1 - r0) < 1e-6) continue;
      const A = ring(z0, r0), B = ring(z1, r1);
      const w = 2 * ((r0 + r1) / 2) * Math.sin(Math.PI / n);
      for (let k = 0; k < n; k++) {
        const k1 = (k + 1) % n;
        out.push({ v: [A[k], A[k1], B[k1], B[k]], uv: [[k * w, z0], [(k + 1) * w, z0], [(k + 1) * w, z1], [k * w, z1]] });
      }
    }
    const cap = (z, r, nz) => {
      const R = ring(z, r), c = [s.c[0], s.c[1], z];
      for (let k = 0; k < n; k++) {
        const k1 = (k + 1) % n;
        out.push({ v: [c, R[k], R[k1]], uv: [[c[0], c[1]], [R[k][0], R[k][1]], [R[k1][0], R[k1][1]]], n: [0, 0, nz] });
      }
    };
    if (s.caps[0]) cap(P[0][0], P[0][1], -1);
    if (s.caps[1]) cap(P[P.length - 1][0], P[P.length - 1][1], 1);
    return out;
  }
  function boxFaces(s) {
    const h = [s.s[0] / 2, s.s[1] / 2, s.s[2] / 2], out = [];
    const rot = (p) => { let q = rotZ(p, s.rot[2]); q = rotY(q, s.rot[1]); q = rotX(q, s.rot[0]); return add(q, s.c); };
    const defs = [
      [[1, -1, -1], [1, 1, -1], [1, 1, 1], [1, -1, 1], (p) => [p[2], p[1]]],
      [[-1, -1, 1], [-1, 1, 1], [-1, 1, -1], [-1, -1, -1], (p) => [p[2], p[1]]],
      [[-1, 1, -1], [-1, 1, 1], [1, 1, 1], [1, 1, -1], (p) => [p[0], p[2]]],
      [[-1, -1, 1], [-1, -1, -1], [1, -1, -1], [1, -1, 1], (p) => [p[0], p[2]]],
      [[-1, -1, 1], [1, -1, 1], [1, 1, 1], [-1, 1, 1], (p) => [p[0], p[1]]],
      [[1, -1, -1], [-1, -1, -1], [-1, 1, -1], [1, 1, -1], (p) => [p[0], p[1]]],
    ];
    for (const d of defs) {
      const loc = [d[0], d[1], d[2], d[3]].map((q) => [q[0] * h[0], q[1] * h[1], q[2] * h[2]]);
      out.push({ v: loc.map(rot), uv: loc.map((p) => d[4](add(p, s.c))) });
    }
    return out;
  }
  function extFaces(s) {
    const pts = s.pts, m = pts.length, out = [];
    const vert = (p, a) => (s.plane === "xz" ? [p[0], a, p[1]] : [a, p[0], p[1]]);
    for (const a of [s.a0, s.a1]) {
      for (let i = 1; i < m - 1; i++) {
        const tri = [vert(pts[0], a), vert(pts[i], a), vert(pts[i + 1], a)];
        out.push({ v: tri, uv: [pts[0], pts[i], pts[i + 1]].map((p) => [p[0], p[1]]) });
      }
    }
    let run = 0;
    for (let i = 0; i < m; i++) {
      const p = pts[i], q = pts[(i + 1) % m], len = Math.hypot(q[0] - p[0], q[1] - p[1]);
      out.push({ v: [vert(p, s.a0), vert(q, s.a0), vert(q, s.a1), vert(p, s.a1)], uv: [[run, s.a0], [run + len, s.a0], [run + len, s.a1], [run, s.a1]] });
      run += len;
    }
    return out;
  }
  function solidFaces(s) {
    return s.t === "lathe" ? latheFaces(s) : s.t === "box" ? boxFaces(s) : extFaces(s);
  }

  /** Tous les polygones du modele, dans son repere, avec la rupture eventuelle appliquee. */
  function buildGeometry(model, broken) {
    const faces = [], lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9];
    const cutZ = model.cut || 0;
    const brk = (p, sec, dir) => {
      const b = broken && model.brk && model.brk[sec];
      if (!b) return p;
      let q = dir ? p : [p[0], p[1], p[2] - cutZ];
      q = rotZ(q, b.roll); q = rotX(q, b.pitch); q = rotY(q, b.yaw);
      return dir ? q : add(add(q, [0, 0, cutZ]), b.off);
    };
    for (const s of model.solids) {
      if (s.only === "broken" && !broken) continue;
      if (s.only === "whole" && broken) continue;
      const base = solidFaces(s);
      for (const ang of s.rep || [0]) for (const mr of s.mir ? [false, true] : [false]) {
        const tf = (p, dir) => {
          let q = [p[0], p[1], p[2]];
          if (mr) q[0] = -q[0];
          if (ang) q = rotZ(q, ang);
          return brk(q, s.sec, dir);
        };
        const inst = base.map((f) => ({ v: f.v.map((p) => tf(p, false)), uv: f.uv, m: s.m, n: f.n ? norm(tf(f.n, true)) : null }));
        let cen = [0, 0, 0], cnt = 0;
        for (const f of inst) for (const p of f.v) { cen = add(cen, p); cnt++; }
        cen = mul(cen, 1 / cnt);
        for (const f of inst) {
          if (!f.n) {
            let n = cross(sub(f.v[1], f.v[0]), sub(f.v[2], f.v[0]));
            if (Math.hypot(n[0], n[1], n[2]) < 1e-9 && f.v.length > 3) n = cross(sub(f.v[2], f.v[0]), sub(f.v[3], f.v[0]));
            if (Math.hypot(n[0], n[1], n[2]) < 1e-9) continue;
            n = norm(n);
            let fc = [0, 0, 0];
            for (const p of f.v) fc = add(fc, p);
            fc = mul(fc, 1 / f.v.length);
            if (dot(n, sub(fc, cen)) < 0) n = mul(n, -1);
            f.n = n;
          }
          for (const p of f.v) for (let i = 0; i < 3; i++) { lo[i] = Math.min(lo[i], p[i]); hi[i] = Math.max(hi[i], p[i]); }
          faces.push(f);
        }
      }
    }
    return { faces, lo, hi, center: [(lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2, (lo[2] + hi[2]) / 2], size: sub(hi, lo) };
  }

  // ------------------------------------------------------------------ raster
  class Raster {
    constructor(w, h) { this.W = w; this.H = h; this.z = new Float32Array(w * h); this.px = new Uint8ClampedArray(w * h * 4); }
    clear() { this.z.fill(0); this.px.fill(0); }
  }
  function makeCamera(eye, target, f, W, H) {
    const fwd = norm(sub(target, eye));
    let up = [0, 1, 0];
    if (Math.abs(fwd[1]) > 0.999) up = [0, 0, 1];
    const right = norm(cross(up, fwd));
    return { eye, fwd, right, up: cross(fwd, right), f, W, H };
  }
  function toCam(cam, p) {
    const d = sub(p, cam.eye);
    return [dot(d, cam.right), dot(d, cam.up), dot(d, cam.fwd)];
  }
  function project(cam, p) {
    const q = toCam(cam, p);
    return [cam.W / 2 + cam.f * q[0] / q[2], cam.H / 2 - cam.f * q[1] / q[2], q[2]];
  }

  /** xf : { pos, right, up, fwd } (modele vers monde) ; opts : light, amb, dif, heat, lit, mask */
  function drawGeometry(R, geo, xf, cam, tex, opts) {
    const o = Object.assign({ light: [0.3, 0.8, -0.5], amb: 0.45, dif: 0.6, heat: 0, lit: false, mask: false }, opts);
    const L = norm(o.light);
    const W2 = (p) => {
      const q = sub(p, geo.center);
      return [xf.pos[0] + q[0] * xf.right[0] + q[1] * xf.up[0] + q[2] * xf.fwd[0],
        xf.pos[1] + q[0] * xf.right[1] + q[1] * xf.up[1] + q[2] * xf.fwd[1],
        xf.pos[2] + q[0] * xf.right[2] + q[1] * xf.up[2] + q[2] * xf.fwd[2]];
    };
    const D2 = (n) => [n[0] * xf.right[0] + n[1] * xf.up[0] + n[2] * xf.fwd[0],
      n[0] * xf.right[1] + n[1] * xf.up[1] + n[2] * xf.fwd[1], n[0] * xf.right[2] + n[1] * xf.up[2] + n[2] * xf.fwd[2]];
    for (const f of geo.faces) {
      const nw = D2(f.n);
      const wv = f.v.map(W2);
      let fc = [0, 0, 0];
      for (const p of wv) fc = add(fc, p);
      fc = mul(fc, 1 / wv.length);
      if (dot(nw, sub(cam.eye, fc)) <= 0) continue;
      const cv = wv.map((p) => toCam(cam, p));
      if (cv.some((q) => q[2] < 0.4)) continue;
      const t = tex[f.m];
      const lam = Math.max(0, dot(nw, L));
      let shade = clamp(o.amb + o.dif * lam, 0, 1.08);
      const emissive = t.emissive || (t.glass && o.lit);
      if (emissive) shade = 1;
      const vs = cv.map((q, i) => ({ x: cam.W / 2 + cam.f * q[0] / q[2], y: cam.H / 2 - cam.f * q[1] / q[2], iz: 1 / q[2],
        uz: f.uv[i][0] / q[2], vz: f.uv[i][1] / q[2] }));
      const tris = vs.length === 4 ? [[0, 1, 2], [0, 2, 3]] : [[0, 1, 2]];
      for (const [a, b, c] of tris) rasterTri(R, vs[a], vs[b], vs[c], f.uv[a], f.uv[b], f.uv[c], t, shade, emissive, o, f.m);
    }
  }
  function rasterTri(R, A, B, C, ua, ub, uc, tex, shade, emissive, o, mat) {
    const area = (B.x - A.x) * (C.y - A.y) - (B.y - A.y) * (C.x - A.x);
    if (Math.abs(area) < 1e-3) return;
    const minX = Math.max(0, Math.floor(Math.min(A.x, B.x, C.x))), maxX = Math.min(R.W - 1, Math.ceil(Math.max(A.x, B.x, C.x)));
    const minY = Math.max(0, Math.floor(Math.min(A.y, B.y, C.y))), maxY = Math.min(R.H - 1, Math.ceil(Math.max(A.y, B.y, C.y)));
    if (minX > maxX || minY > maxY) return;
    const uvArea = Math.abs((ub[0] - ua[0]) * (uc[1] - ua[1]) - (ub[1] - ua[1]) * (uc[0] - ua[0])) * (16 / TILE) * (16 / TILE);
    const tpp = Math.sqrt(uvArea / Math.abs(area));
    const lod = clamp(Math.round(Math.log2(Math.max(tpp, 1e-3))), 0, 4);
    const lv = tex.levels[lod], sz = lv.w, mask = sz - 1, data = lv.d;
    const inv = 1 / area, heat = o.heat;
    const hr = 1 - 0.1 * heat, hg = 1 - 0.3 * heat, hb = 1 - 0.55 * heat;
    for (let y = minY; y <= maxY; y++) {
      const py = y + 0.5;
      for (let x = minX; x <= maxX; x++) {
        const px = x + 0.5;
        const w0 = ((B.x - px) * (C.y - py) - (B.y - py) * (C.x - px)) * inv;
        const w1 = ((C.x - px) * (A.y - py) - (C.y - py) * (A.x - px)) * inv;
        const w2 = 1 - w0 - w1;
        if (w0 < -1e-6 || w1 < -1e-6 || w2 < -1e-6) continue;
        const iz = w0 * A.iz + w1 * B.iz + w2 * C.iz, idx = y * R.W + x;
        if (iz <= R.z[idx]) continue;
        R.z[idx] = iz;
        const o4 = idx * 4;
        if (o.mask) { R.px[o4] = 255; R.px[o4 + 1] = 255; R.px[o4 + 2] = 255; R.px[o4 + 3] = 255; continue; }
        const u = (w0 * A.uz + w1 * B.uz + w2 * C.uz) / iz, v = (w0 * A.vz + w1 * B.vz + w2 * C.vz) / iz;
        const ix = Math.floor(u / TILE * sz) & mask, iy = Math.floor(v / TILE * sz) & mask;
        const ti = (iy * sz + ix) * 3;
        let r = data[ti], g = data[ti + 1], b = data[ti + 2];
        if (tex.glass && o.lit) { r = 238; g = 190; b = 112; }
        r *= shade; g *= shade; b *= shade;
        if (!emissive && heat > 0) { r *= hr; g *= hg; b *= hb; if (mat === "orange") { r += 40 * heat; g += 10 * heat; } }
        R.px[o4] = r; R.px[o4 + 1] = g; R.px[o4 + 2] = b; R.px[o4 + 3] = 255;
      }
    }
  }

  // ------------------------------------------------------------------ page
  function init(cfg) {
    const tex = makeTextures(cfg.tex);
    const geoWhole = buildGeometry(cfg.model, false);
    const geoBroken = buildGeometry(cfg.model, true);
    const geoOld = buildGeometry(cfg.old, false);
    const $ = (id) => document.getElementById(id);

    // ---- vue 3/4
    const c1 = $("c34"), W1 = c1.width, H1 = c1.height, x1 = c1.getContext("2d");
    const R1 = new Raster(W1, H1), off1 = document.createElement("canvas");
    off1.width = W1; off1.height = H1;
    const fov1 = 26, f1 = (H1 / 2) / Math.tan(fov1 * D2R / 2);
    const view = { yaw: 38, pitch: 20, dist: 200, target: [0, 0, 0], broken: false };
    const presets = { avant: [38, 20], arriere: [148, 22], profil: [90, 3], dessus: [90, 86] };
    const camFor = () => {
      const cp = Math.cos(view.pitch * D2R);
      const dir = [Math.sin(view.yaw * D2R) * cp, Math.sin(view.pitch * D2R), Math.cos(view.yaw * D2R) * cp];
      return makeCamera(add(view.target, mul(dir, view.dist)), view.target, f1, W1, H1);
    };
    const IDENT = { pos: [0, 0, 0], right: [1, 0, 0], up: [0, 1, 0], fwd: [0, 0, 1] };
    const geo1 = () => (view.broken ? geoBroken : geoWhole);
    function fit() {
      const g = geo1();
      view.target = g.center.slice();
      view.dist = 300;
      let cam = camFor();
      const ext = () => {
        let a = 1e9, b = -1e9, c = 1e9, d = -1e9;
        for (const f of g.faces) for (const p of f.v) {
          const s = project(cam, sub(p, g.center));
          a = Math.min(a, s[0]); b = Math.max(b, s[0]); c = Math.min(c, s[1]); d = Math.max(d, s[1]);
        }
        return [a, b, c, d];
      };
      // le modele est dessine centre sur l'origine : on cadre ses sommets recentres
      view.target = [0, 0, 0];
      cam = camFor();
      let e = ext();
      view.dist *= Math.max((e[1] - e[0]) / (W1 * 0.88), (e[3] - e[2]) / (H1 * 0.8));
      cam = camFor(); e = ext();
      const dx = (e[0] + e[1]) / 2 - W1 / 2, dy = (e[2] + e[3]) / 2 - H1 / 2;
      view.target = add(view.target, add(mul(cam.right, dx * view.dist / f1), mul(cam.up, -dy * view.dist / f1)));
    }
    function draw34() {
      const g = geo1(), cam = camFor();
      R1.clear();
      const light = add(add(mul(cam.right, -0.55), mul(cam.up, 0.75)), mul(cam.fwd, -0.55));
      drawGeometry(R1, g, IDENT, cam, tex, { light, amb: 0.5, dif: 0.55 });
      x1.fillStyle = "#14161a"; x1.fillRect(0, 0, W1, H1);
      const gr = x1.createLinearGradient(0, H1 * 0.55, 0, H1); gr.addColorStop(0, "#14161a"); gr.addColorStop(1, "#1d2025");
      x1.fillStyle = gr; x1.fillRect(0, H1 * 0.55, W1, H1 * 0.45);
      off1.getContext("2d").putImageData(new ImageData(R1.px, W1, H1), 0, 0);
      x1.drawImage(off1, 0, 0);
      // regle : 10 blocs et un joueur de 1,8 bloc a la meme echelle, au niveau du centre
      const pxb = f1 / view.dist, bx = 18, by = H1 - 18;
      x1.strokeStyle = "#c9ccd2"; x1.fillStyle = "#c9ccd2"; x1.lineWidth = 2; x1.font = "12px Segoe UI, sans-serif";
      x1.beginPath(); x1.moveTo(bx + 30, by); x1.lineTo(bx + 30 + pxb * 10, by); x1.moveTo(bx + 30, by - 4); x1.lineTo(bx + 30, by + 4);
      x1.moveTo(bx + 30 + pxb * 10, by - 4); x1.lineTo(bx + 30 + pxb * 10, by + 4); x1.stroke();
      x1.fillText("10 blocs", bx + 34, by - 8);
      x1.fillRect(bx, by - pxb * 1.8, Math.max(2, pxb * 0.6), pxb * 1.8);
      x1.fillText("joueur", bx - 4, by + 14);
    }
    let drag = null;
    c1.addEventListener("pointerdown", (e) => { drag = [e.clientX, e.clientY]; c1.setPointerCapture(e.pointerId); });
    c1.addEventListener("pointerup", () => { drag = null; });
    c1.addEventListener("pointermove", (e) => {
      if (!drag) return;
      view.yaw -= (e.clientX - drag[0]) * 0.5;
      view.pitch = clamp(view.pitch + (e.clientY - drag[1]) * 0.4, -88, 88);
      drag = [e.clientX, e.clientY];
      draw34();
    });
    function setPreset(name) {
      [view.yaw, view.pitch] = presets[name];
      fit(); draw34();
      document.querySelectorAll("[data-preset]").forEach((b) => b.setAttribute("aria-pressed", b.dataset.preset === name ? "true" : "false"));
    }
    document.querySelectorAll("[data-preset]").forEach((b) => b.addEventListener("click", () => setPreset(b.dataset.preset)));
    $("broken").addEventListener("change", (e) => { view.broken = e.target.checked; fit(); draw34(); });

    // ---- vue depuis le sol
    const c2 = $("cg"), W2 = c2.width, H2 = c2.height, x2 = c2.getContext("2d");
    const R2 = new Raster(W2, H2), Rold = new Raster(W2, H2);
    const offS = document.createElement("canvas"); offS.width = W2; offS.height = H2;
    const offO = document.createElement("canvas"); offO.width = W2; offO.height = H2;
    const bgImg = x2.createImageData(W2, H2);
    const f2 = (H2 / 2) / Math.tan(35 * D2R); // champ vertical de 70 degres, comme le jeu par defaut
    const EYE = [0, 1.6, 0], CRASH = [-20, 0, 108], HEAD = norm([-0.94, 0, 0.34]).filter((_, i) => i !== 1);
    const REACH = 190, SLOPE = 0.46, T0 = 20, T1 = 360;
    const flightS = (t) => Math.pow(clamp((t - T0) / (T1 - T0), 0, 1), 1.6);
    function shipPos(t) {
      const rem = 1 - flightS(t), back = REACH * rem, wob = Math.sin(t * 0.13) * 2.5 * rem;
      return [CRASH[0] - HEAD[0] * back - HEAD[1] * wob, CRASH[1] + 2 + SLOPE * back, CRASH[2] - HEAD[1] * back + HEAD[0] * wob];
    }
    const fwd3 = norm([HEAD[0], -SLOPE, HEAD[1]]);
    function shipFrame(t) {
      const rr = norm(cross([0, 1, 0], fwd3)), uu = cross(fwd3, rr);
      const r = (t * 1.8 + Math.sin(t * 0.21) * 12) * D2R, c = Math.cos(r), s = Math.sin(r);
      return { pos: shipPos(t), right: add(mul(rr, c), mul(uu, s)), up: add(mul(rr, -s), mul(uu, c)), fwd: fwd3 };
    }
    function paintSky(cam, hazeBoost) {
      const d = bgImg.data;
      for (let y = 0; y < H2; y++) for (let x = 0; x < W2; x++) {
        const dx = x + 0.5 - W2 / 2, dy = H2 / 2 - (y + 0.5);
        const vx = cam.fwd[0] * cam.f + cam.right[0] * dx + cam.up[0] * dy;
        const vy = cam.fwd[1] * cam.f + cam.right[1] * dx + cam.up[1] * dy;
        const vz = cam.fwd[2] * cam.f + cam.right[2] * dx + cam.up[2] * dy;
        const len = Math.hypot(vx, vy, vz), ey = vy / len, az = Math.atan2(vx, vz);
        const hill = Math.max(0.006, 0.026 + 0.02 * Math.sin(az * 3 + 1) + 0.012 * Math.sin(az * 7 + 2));
        let r, g, b;
        if (ey >= 0 && ey >= hill) {
          const t = clamp(ey / 1.0, 0, 1) + ((((x & 3) * 4 + (y & 3)) / 16) - 0.5) * 0.012;
          r = lerp(214, 56, Math.pow(t, 0.55)); g = lerp(172, 64, Math.pow(t, 0.5)); b = lerp(138, 94, Math.pow(t, 0.45));
          const sunA = Math.pow(Math.cos(az - 1.9) * 0.5 + 0.5, 3); // lueur du soleil bas
          r += 24 * sunA * (1 - t); g += 8 * sunA * (1 - t);
        } else if (ey >= 0) {
          r = 82; g = 62; b = 58;
        } else {
          const dist = EYE[1] / -ey * (len / Math.hypot(vx, vz));
          const gx = EYE[0] + vx / len * (EYE[1] / -ey), gz = EYE[2] + vz / len * (EYE[1] / -ey);
          const cell = hash2(Math.floor(gx / 5), Math.floor(gz / 5));
          const fade = clamp(dist / 900, 0, 1);
          const tone = 0.86 + cell * 0.22;
          r = lerp(112 * tone, 120, fade); g = lerp(82 * tone, 96, fade); b = lerp(66 * tone, 86, fade);
        }
        const i = (y * W2 + x) * 4;
        d[i] = r; d[i + 1] = g; d[i + 2] = b; d[i + 3] = 255;
      }
    }
    const state = { t: T0, playing: true, compare: false, last: 0 };
    const slider = $("t"), readout = $("readout"), toggle = $("play");
    function drawGround() {
      const t = state.t;
      const pos = shipPos(t), cam = makeCamera(EYE, pos, f2, W2, H2);
      paintSky(cam);
      x2.putImageData(bgImg, 0, 0);
      const frame = shipFrame(t), heat = flightS(t);
      const sizeLen = geoWhole.size[2];
      const wpx = (len, p) => len * f2 / Math.max(1, toCam(cam, p)[2]);
      // traine de fumee
      for (let k = 60; k >= 0; k--) {
        if (t - k * 2.5 < T0) continue;
        const tp = t - k * 2.5, pp = shipPos(tp), s = project(cam, pp);
        if (s[2] < 1) continue;
        const rad = wpx(geoWhole.size[1] * 0.2 * (1 + k * 0.03), pp);
        x2.fillStyle = `rgba(104,98,98,${0.28 * (1 - k / 62)})`;
        x2.beginPath(); x2.arc(s[0], s[1], Math.max(1, rad), 0, 7); x2.fill();
      }
      const tail = add(pos, mul(fwd3, -sizeLen / 2));
      const tailFirst = toCam(cam, tail)[2] < toCam(cam, pos)[2];
      const flames = () => {
        x2.globalCompositeOperation = "lighter";
        const seed = Math.floor(t * 1.5);
        for (const e of cfg.model.engines) {
          const base = add(pos, add(add(mul(frame.right, e[0] - geoWhole.center[0]), mul(frame.up, e[1] - geoWhole.center[1])), mul(frame.fwd, e[2] - geoWhole.center[2])));
          const flameLen = sizeLen * 0.42;
          for (let i = 0; i < 12; i++) {
            const s = (i + hash2(seed, i + Math.floor(e[0] * 7 + e[1] * 13))) / 12;
            const jit = (hash2(seed + 5, i * 3 + Math.floor(e[0] * 5)) - 0.5) * e[3] * 1.4 * s;
            const p = add(add(base, mul(frame.fwd, -s * flameLen)), mul(frame.right, jit));
            const sp = project(cam, p);
            if (sp[2] < 1) continue;
            const rad = Math.max(1.2, wpx(e[3] * (1.25 - 0.7 * s), p));
            const a = 0.5 * (1 - s) + 0.05;
            const gr = x2.createRadialGradient(sp[0], sp[1], 0, sp[0], sp[1], rad);
            gr.addColorStop(0, `rgba(255,${Math.round(235 - 120 * s)},${Math.round(170 - 150 * s)},${a})`);
            gr.addColorStop(1, "rgba(255,90,20,0)");
            x2.fillStyle = gr; x2.beginPath(); x2.arc(sp[0], sp[1], rad, 0, 7); x2.fill();
          }
        }
        // plasma de rentree autour du nez
        const nose = add(pos, mul(fwd3, sizeLen / 2)), ns = project(cam, nose);
        const nr = wpx(sizeLen * 0.45, nose);
        const g2 = x2.createRadialGradient(ns[0], ns[1], 0, ns[0], ns[1], nr);
        g2.addColorStop(0, `rgba(255,190,110,${0.5 * heat})`); g2.addColorStop(1, "rgba(255,100,30,0)");
        x2.fillStyle = g2; x2.beginPath(); x2.arc(ns[0], ns[1], nr, 0, 7); x2.fill();
        x2.globalCompositeOperation = "source-over";
      };
      if (tailFirst) flames();
      R2.clear();
      drawGeometry(R2, geoWhole, frame, cam, tex, { light: [0.6, 0.45, 0.35], amb: 0.74, dif: 0.36, heat, lit: true });
      offS.getContext("2d").putImageData(new ImageData(R2.px, W2, H2), 0, 0);
      x2.drawImage(offS, 0, 0);
      if (!tailFirst) flames();
      let oldNote = "";
      if (state.compare) {
        Rold.clear();
        const oframe = Object.assign({}, frame, { fwd: frame.fwd });
        drawGeometry(Rold, geoOld, oframe, cam, tex, { mask: true });
        const od = new ImageData(W2, H2), p = Rold.px;
        for (let y = 1; y < H2 - 1; y++) for (let x = 1; x < W2 - 1; x++) {
          const i = (y * W2 + x) * 4;
          if (p[i + 3] && (!p[i - 4 + 3] || !p[i + 4 + 3] || !p[i - W2 * 4 + 3] || !p[i + W2 * 4 + 3]) && ((x + y) & 3) < 2) {
            od.data[i] = 120; od.data[i + 1] = 220; od.data[i + 2] = 255; od.data[i + 3] = 255;
          }
        }
        offO.getContext("2d").putImageData(od, 0, 0);
        x2.drawImage(offO, 0, 0);
        const ang = 2 * Math.atan(geoOld.size[2] / 2 / Math.hypot(pos[0] - EYE[0], pos[1] - EYE[1], pos[2] - EYE[2])) / D2R;
        oldNote = ` Contour pointille : coque actuelle de ${Math.round(geoOld.size[2])} blocs, ${ang.toFixed(0)}°.`;
      }
      const dist = Math.hypot(pos[0] - EYE[0], pos[1] - EYE[1], pos[2] - EYE[2]);
      const ang = 2 * Math.atan(sizeLen / 2 / dist) / D2R;
      const sec = ((t - T0) / 20).toFixed(1);
      readout.textContent = `Seconde ${sec} de la chute, distance ${Math.round(dist)} blocs : le vaisseau de ${Math.round(sizeLen)} blocs occupe ${ang.toFixed(0)}° du ciel.${oldNote}`;
      slider.value = String(Math.round(t));
    }
    slider.min = String(T0); slider.max = String(T1);
    slider.addEventListener("input", () => { state.playing = false; toggle.textContent = "Lecture"; state.t = Number(slider.value); drawGround(); });
    toggle.addEventListener("click", () => {
      state.playing = !state.playing; toggle.textContent = state.playing ? "Pause" : "Lecture";
      if (state.playing && state.t >= T1 - 1) state.t = T0;
    });
    $("compare").addEventListener("change", (e) => { state.compare = e.target.checked; drawGround(); });
    function loop(now) {
      if (state.playing) {
        const dt = Math.min(0.05, (now - state.last) / 1000);
        state.t += dt * 20 * 2.2;
        if (state.t >= T1) state.t = T0;
        drawGround();
      }
      state.last = now;
      requestAnimationFrame(loop);
    }
    // cotes du modele
    const sz = geoWhole.size, szb = geoBroken.size;
    $("dims").textContent = `${Math.round(sz[2])} blocs de long, ${Math.round(sz[0])} de large, ${Math.round(sz[1])} de haut`;
    setPreset("avant");
    state.t = 170; drawGround();
    state.last = performance.now();
    window.__shipReady = true;
    state.t = 215; // la lecture demarre en pleine chute, puis boucle
    requestAnimationFrame(loop);
    return { draw34, drawGround, state, view };
  }
  return { init };
})();
