import base64, random, pathlib
ROOT = pathlib.Path(r"F:/Dev/Galactic science rework")
OUT = ROOT / ".maquettes/2026-12-02-banniere"
logo = base64.b64encode((ROOT/"docs/identite/logo.svg").read_bytes()).decode()
edi = base64.b64encode((ROOT/"docs/identite/edition.svg").read_bytes()).decode()
W, H = 1300, 340
FONT = "Consolas, 'Lucida Console', monospace"
P = 4  # taille du pixel

def lerp(a, b, t):
    a = [int(a[i:i+2], 16) for i in (1, 3, 5)]; b = [int(b[i:i+2], 16) for i in (1, 3, 5)]
    return "#" + "".join(f"{round(x + (y - x) * t):02x}" for x, y in zip(a, b))

parts = []
# ciel en bandes avec tramage entre les bandes (pas de dégradé lisse)
stops = [(0, "#05070d"), (0.45, "#0b1020"), (0.72, "#2a1e2e"), (0.86, "#5a2f2a"), (1.0, "#8a4a2c")]
def sky(t):
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        if t <= t1: return lerp(c0, c1, (t - t0) / (t1 - t0))
    return stops[-1][1]
band = 12
r = random.Random(3)
for y in range(0, 260, band):
    c, n = sky(y / 260), sky(min(1, (y + band) / 260))
    parts.append(f'<rect x="0" y="{y}" width="{W}" height="{band}" fill="{c}"/>')
    for x in range(0, W, P * 2):  # tramage vers la bande suivante
        if r.random() < 0.35:
            parts.append(f'<rect x="{x + (y//band % 2) * P}" y="{y + band - P}" width="{P}" height="{P}" fill="{n}"/>')
# étoiles, plus denses en haut
for _ in range(220):
    x = r.randrange(0, W // P) * P; y = int((r.random() ** 2) * 170) // P * P
    s = P if r.random() < 0.2 else 2
    parts.append(f'<rect x="{x}" y="{y}" width="{s}" height="{s}" fill="{r.choice(["#e8eeff", "#9fb0d8", "#6c7aa0"])}"/>')
# grande planète voisine, découpée en pixels, avec un croissant éclairé
cx, cy, R = 1090, 150, 120
for y in range(cy - R, cy + R, P):
    for x in range(cx - R, cx + R, P):
        dx, dy = x - cx + P / 2, y - cy + P / 2
        if dx * dx + dy * dy <= R * R:
            lit = (dx + 40) ** 2 + (dy + 30) ** 2 > (R + 10) ** 2 * 0.62
            band_c = ["#3b2a3a", "#45303f", "#3b2a3a", "#33232f"][(y // 16) % 4]
            parts.append(f'<rect x="{x}" y="{y}" width="{P}" height="{P}" fill="{"#c7743a" if lit and dx > 0 else band_c}"/>')
# petite lune
for y in range(60, 84, P):
    for x in range(180, 204, P):
        if (x - 190) ** 2 + (y - 70) ** 2 <= 144:
            parts.append(f'<rect x="{x}" y="{y}" width="{P}" height="{P}" fill="#b9c1d0"/>')

def ridge(seed, base, amp, color, step=8, rough=(-4, 0, 0, 4)):
    rr = random.Random(seed); y = base; pts = [f"0,{H}"]
    for x in range(0, W + step, step):
        y = max(base - amp, min(base + amp, y + rr.choice(rough)))
        pts += [f"{x},{y}", f"{x+step},{y}"]
    pts.append(f"{W},{H}")
    return f'<polygon points="{" ".join(pts)}" fill="{color}"/>'
# montagnes lointaines (silhouettes violettes), plaine, premier plan
parts.append(ridge(21, 222, 26, "#2b2033", step=12, rough=(-8, -4, 0, 4, 8)))
parts.append(ridge(22, 248, 14, "#3a2a2a", step=8))
parts.append(ridge(23, 276, 8, "#4b3628", step=8))
parts.append(ridge(24, 304, 6, "#5e4330", step=8))
# cristaux cyan rares au premier plan (rappel des points cyan du logo)
for x, y in [(140, 300), (420, 310), (880, 306), (1180, 302)]:
    parts.append(f'<rect x="{x}" y="{y}" width="{P}" height="{P*2}" fill="#4fd6c8"/><rect x="{x+P}" y="{y+P}" width="{P}" height="{P}" fill="#2a8f86"/>')

# logo centré
w = 520; full = w * 1024 / 608; x0 = (W - w) / 2; y0 = 28
pf = w * 0.42 * 512 / 224
parts.append(f'<image x="{x0 - full*196/1024:.0f}" y="{y0}" width="{full:.0f}" height="{full/4:.0f}" href="data:image/svg+xml;base64,{logo}"/>')
parts.append(f'<image x="{W/2 - pf/2:.0f}" y="{y0 + full/4*0.56:.0f}" width="{pf:.0f}" height="{pf/8:.0f}" href="data:image/svg+xml;base64,{edi}"/>')
parts.append(f'<text x="{W//2}" y="236" font-family="{FONT}" font-size="24" font-weight="bold" fill="#f1ede6" text-anchor="middle">Wake up. Breathe. Rebuild a world.</text>')
svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" shape-rendering="crispEdges">{"".join(parts)}</svg>'
(OUT / "banniere-a2.svg").write_text(svg, encoding="utf-8")
print("ok")
