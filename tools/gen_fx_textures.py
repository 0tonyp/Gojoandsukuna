#!/usr/bin/env python3
"""Gera as texturas de efeitos/domínios (assets/jjk/textures/fx/*.png) e o layout do modelo
do Santuário Malevolente (src/main/java/jjk/client/fx/ShrineParts.java, texOffs coerentes com shrine.png).

Uso: python3 tools/gen_fx_textures.py      (Python 3 + Pillow; determinístico)
Dono: agente D2. Pixel art procedural com rampas de cor, ruído em mosaico e posterização.
"""
import math
import os
import random

from PIL import Image, ImageDraw

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "jjk", "textures", "fx")
JAVA_OUT = os.path.join(ROOT, "src", "main", "java", "jjk", "client", "fx", "ShrineParts.java")
TAU = math.pi * 2.0


# ----------------------------------------------------------------------------- utilidades
def clamp(v, a=0.0, b=1.0):
    return a if v < a else b if v > b else v


def _h(x, y, s):
    n = (x * 374761393 + y * 668265263 + s * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def vnoise(x, y, per, s):
    x0 = math.floor(x)
    y0 = math.floor(y)
    fx = x - x0
    fy = y - y0
    fx = fx * fx * (3 - 2 * fx)
    fy = fy * fy * (3 - 2 * fy)
    a = _h(x0 % per, y0 % per, s)
    b = _h((x0 + 1) % per, y0 % per, s)
    c = _h(x0 % per, (y0 + 1) % per, s)
    d = _h((x0 + 1) % per, (y0 + 1) % per, s)
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy


def fbm(x, y, per, s, octaves=4):
    """Ruído fractal em mosaico (período `per` nas unidades de x/y)."""
    t = 0.0
    amp = 0.5
    tot = 0.0
    f = 1
    for o in range(octaves):
        t += amp * vnoise(x * f, y * f, per * f, s + o * 17)
        tot += amp
        amp *= 0.5
        f *= 2
    return t / tot


def q(v, n=8):
    """Posteriza (cara de pixel art)."""
    return round(clamp(v) * n) / n


def ramp(t, stops):
    t = clamp(t)
    for i in range(len(stops) - 1):
        p0, c0 = stops[i]
        p1, c1 = stops[i + 1]
        if t <= p1:
            k = 0.0 if p1 == p0 else (t - p0) / (p1 - p0)
            return tuple(c0[j] + (c1[j] - c0[j]) * k for j in range(4))
    return stops[-1][1]


def px(c):
    return tuple(int(round(clamp(v) * 255)) for v in c)


def make(name, w, h, fn):
    img = Image.new("RGBA", (w, h))
    p = img.load()
    for y in range(h):
        for x in range(w):
            p[x, y] = px(fn(x, y, (x + 0.5) / w, (y + 0.5) / h))
    save(img, name)
    return img


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + ".png"))
    print("  fx/%s.png  %dx%d" % (name, img.width, img.height))


def polar(u, v):
    dx = u - 0.5
    dy = v - 0.5
    return math.hypot(dx, dy) * 2.0, math.atan2(dy, dx)


def angdiff(a, b):
    d = (a - b) % TAU
    return d - TAU if d > math.pi else d


# ----------------------------------------------------------------------------- esferas de energia (equirretangular, mosaico)
def orb(name, seed, stops):
    def fn(x, y, u, v):
        n = fbm(u * 8, v * 8, 8, seed, 4)
        band = 0.5 + 0.5 * math.sin(v * math.pi * 6 + n * 9 + u * TAU * 2)
        t = q(0.62 * n + 0.38 * band, 9)
        spark = 1.0 if _h(x, y, seed + 5) > 0.985 else 0.0
        c = ramp(clamp(t + spark * 0.4), stops)
        return c
    make(name, 64, 64, fn)


def gen_orbs():
    orb("blue_orb", 11, [(0.0, (0.02, 0.06, 0.35, 1)), (0.35, (0.05, 0.3, 0.85, 1)), (0.65, (0.2, 0.75, 1.0, 1)),
                         (0.88, (0.7, 0.97, 1.0, 1)), (1.0, (1, 1, 1, 1))])
    orb("red_orb", 23, [(0.0, (0.25, 0.0, 0.02, 1)), (0.35, (0.65, 0.02, 0.05, 1)), (0.65, (0.95, 0.12, 0.1, 1)),
                        (0.88, (1.0, 0.55, 0.3, 1)), (1.0, (1, 0.95, 0.85, 1))])
    orb("purple_orb", 37, [(0.0, (0.12, 0.0, 0.3, 1)), (0.35, (0.4, 0.08, 0.75, 1)), (0.65, (0.7, 0.3, 1.0, 1)),
                           (0.88, (0.93, 0.75, 1.0, 1)), (1.0, (1, 1, 1, 1))])


def gen_glow():
    def fn(x, y, u, v):
        r, _ = polar(u, v)
        a = clamp(1.0 - r)
        a = a * a * (0.6 + 0.4 * a)
        core = clamp(1.0 - r * 3.0)
        return (1, 1, 1, q(a + core * 0.4, 16))
    make("glow", 64, 64, fn)


def gen_vignette():
    def fn(x, y, u, v):
        d = math.hypot((u - 0.5) * 2, (v - 0.5) * 2) / 1.41421356
        a = clamp((d - 0.38) / 0.62) ** 1.7
        return (1, 1, 1, q(a, 24))
    make("vignette", 256, 256, fn)


# ----------------------------------------------------------------------------- cortes
def gen_slash():
    def fn(x, y, u, v):
        c = abs(v - 0.5) * 2
        taper = max(0.0, math.sin(math.pi * u)) ** 0.6
        jag = (vnoise(u * 16, v * 4, 16, 3) - 0.5) * 0.18
        c2 = c + jag
        if c2 < 0.22 * taper:
            return (1, 1, 1, 1)
        if c2 < 0.42 * taper:
            return (1.0, 0.16, 0.12, 1)
        if c2 < 0.62 * taper:
            return (0.35, 0.0, 0.02, 0.95)
        if c2 < 0.86 * taper:
            return (0.02, 0.0, 0.0, 0.9)
        return (0, 0, 0, 0)
    make("slash", 64, 16, fn)


def gen_world_slash():
    def fn(x, y, u, v):
        c = abs(v - 0.5) * 2
        taper = max(0.0, math.sin(math.pi * clamp(u * 1.02))) ** 0.35
        n = fbm(u * 16, v * 4, 16, 9, 3)
        c2 = c + (n - 0.5) * 0.22
        if c2 < 0.26 * taper:
            return (1, 1, 1, 1)
        if c2 < 0.36 * taper:
            return (0.8, 0.9, 1.0, 1)
        if c2 < 0.66 * taper:
            return (0.0, 0.0, 0.0, 0.97)
        if c2 < 0.82 * taper:
            return (0.5, 0.02, 0.05, 0.8)
        wisp = clamp((1.0 - c) * 1.5) * clamp(n * 1.6 - 0.55) * taper
        return (0.9, 0.95, 1.0, q(wisp * 0.7, 6))
    make("world_slash", 128, 32, fn)


def gen_fuga_arrow():
    def fn(x, y, u, v):
        c = abs(v - 0.5) * 2
        n = fbm(u * 8, v * 2, 8, 41, 3)
        if u > 0.7:  # cabeça em chama
            k = (1.0 - u) / 0.3
            wdt = k * 0.95 + (n - 0.5) * 0.2
            if c < wdt * 0.35:
                return (1, 1, 0.85, 1)
            if c < wdt * 0.7:
                return (1, 0.75, 0.15, 1)
            if c < wdt:
                return (0.95, 0.3, 0.05, 0.95)
            return (0, 0, 0, 0)
        flick = 0.16 + 0.3 * (1.0 - u / 0.7) * n
        if c < 0.1:
            return (1, 1, 0.9, 1)
        if c < 0.2:
            return (1, 0.8, 0.25, 1)
        if c < flick + 0.12:
            return (0.95, 0.35, 0.05, q(0.35 + u, 6))
        return (0, 0, 0, 0)
    make("fuga_arrow", 64, 16, fn)


def gen_fire():
    stops = [(0.0, (0.3, 0.0, 0.0, 0.0)), (0.3, (0.55, 0.05, 0.0, 0.35)), (0.5, (0.95, 0.3, 0.05, 0.8)),
             (0.7, (1.0, 0.65, 0.1, 0.95)), (0.88, (1.0, 0.92, 0.45, 1)), (1.0, (1, 1, 0.9, 1))]

    def fn(x, y, u, v):
        n = fbm(u * 8, v * 8, 8, 53, 4)
        tongues = 0.5 + 0.5 * math.sin(u * TAU * 3 + math.sin(v * TAU * 2) * 1.5)
        return ramp(q(n * 0.75 + tongues * 0.3, 8), stops)
    make("fire", 32, 64, fn)


# ----------------------------------------------------------------------------- chão
def gen_web_crack():
    rnd = random.Random(7)
    rays = [k * TAU / 8 + rnd.uniform(-0.12, 0.12) for k in range(8)]
    rings = [0.26, 0.5, 0.74, 0.93]

    def fn(x, y, u, v):
        r, a = polar(u, v)
        if r > 1.0:
            return (0, 0, 0, 0)
        best = 9.0
        for k, ra in enumerate(rays):
            wob = 0.1 * math.sin(r * 14 + k * 1.7) + 0.05 * math.sin(r * 37 + k)
            d = abs(angdiff(a, ra + wob)) * r
            best = min(best, d / (0.03 * (1.15 - r) + 0.006))
        for i, rr in enumerate(rings):
            sector = int(((a + math.pi) / TAU) * 8) % 8
            if _h(sector, i, 91) < 0.25:
                continue
            poly = rr * (1.0 + 0.06 * math.cos(((a - rays[0]) % (TAU / 8)) * 8 - math.pi))
            best = min(best, abs(r - poly) / 0.012)
        if r < 0.07:
            best = min(best, 0.4)
        if best < 0.6:
            return (0.0, 0.0, 0.0, 1.0)
        if best < 1.2:
            return (0.12, 0.1, 0.1, 0.95)
        if best < 2.0:
            return (0.75, 0.72, 0.7, 0.55 * (1.0 - r * 0.5))
        return (0, 0, 0, 0)
    make("web_crack", 128, 128, fn)


def gen_simple_domain():
    def fn(x, y, u, v):
        r, a = polar(u, v)
        if r > 1.0:
            return (0, 0, 0, 0)
        if 0.9 < r < 0.98:
            k = 1.0 - abs(r - 0.94) / 0.04
            return (0.6 + 0.4 * k, 0.95, 1.0, q(0.55 + 0.45 * k, 6))
        if 0.8 < r < 0.83:
            return (0.5, 0.85, 1.0, 0.85)
        seg = (a + math.pi) / TAU * 24
        if 0.83 <= r <= 0.9 and abs(seg - round(seg)) < 0.08:
            return (0.85, 1, 1, 0.9)
        seg2 = (a + math.pi) / TAU * 12
        if 0.62 < r < 0.74 and abs(seg2 - math.floor(seg2) - 0.5) < 0.2:
            gx = int((seg2 - math.floor(seg2)) * 20)
            gy = int((r - 0.62) / 0.12 * 5)
            if _h(gx + int(seg2) * 31, gy, 77) > 0.45:
                return (0.7, 0.95, 1.0, 0.8)
        if 0.3 < r < 0.32:
            return (0.5, 0.85, 1.0, 0.6)
        return (0.35, 0.75, 1.0, q(0.06 + 0.1 * r, 8))
    make("simple_domain", 128, 128, fn)


def gen_shockwave():
    def fn(x, y, u, v):
        r, a = polar(u, v)
        if r > 1.0:
            return (0, 0, 0, 0)
        n = fbm((a + math.pi) / TAU * 16, r * 4, 16, 61, 3)
        ring = clamp(1.0 - abs(r - 0.86) / 0.1)
        trail = clamp((r - 0.4) / 0.46) * (1.0 if r < 0.86 else 0.0) * 0.45 * n
        al = clamp(ring * (0.7 + 0.5 * n) + trail)
        return (1, 1, 1, q(al, 8))
    make("shockwave", 128, 128, fn)


def gen_return_mark():
    def fn(x, y, u, v):
        r, a = polar(u, v)
        if r > 1.0:
            return (0, 0, 0, 0)
        on = False
        if abs(r - 0.9) < 0.04 or abs(r - 0.55) < 0.025:
            on = True
        star = abs(math.cos(a * 2)) ** 14
        if r < 0.86 and star > 0.5 and r > 0.12:
            on = True
        diag = abs(math.cos(a * 2 + math.pi / 2)) ** 30
        if 0.55 < r < 0.86 and diag > 0.5:
            on = True
        if r < 0.1:
            return (1, 1, 1, 1)
        if on:
            return (0.65, 0.9, 1.0, 0.95)
        return (0.3, 0.6, 1.0, q(0.12 * (1 - r), 6))
    make("return_mark", 64, 64, fn)


def gen_shrine_pool():
    def fn(x, y, u, v):
        r, a = polar(u, v)
        if r > 1.0:
            return (0, 0, 0, 0)
        n = fbm(u * 8, v * 8, 8, 71, 4)
        rip = 0.5 + 0.5 * math.sin(r * 46 + n * 7)
        t = q(0.55 * n + 0.45 * rip, 7)
        c = ramp(t, [(0.0, (0.02, 0.0, 0.0, 1)), (0.5, (0.16, 0.0, 0.01, 1)), (0.8, (0.42, 0.02, 0.03, 1)),
                     (0.95, (0.75, 0.1, 0.08, 1)), (1.0, (1.0, 0.55, 0.45, 1))])
        edge = clamp((1.0 - r) / 0.1)
        return (c[0], c[1], c[2], q(0.94 * edge, 8))
    make("shrine_pool", 128, 128, fn)


# ----------------------------------------------------------------------------- véu / barreiras
def gen_veil():
    def fn(x, y, u, v):
        n = fbm(u * 8, v * 2, 8, 83, 4)
        streak = clamp(vnoise(u * 16, v * 2, 16, 85) * 1.6 - 0.8)
        t = q(n * 0.6 + streak * 0.6, 7)
        c = ramp(t, [(0.0, (0.01, 0.0, 0.03, 0.9)), (0.6, (0.06, 0.02, 0.14, 0.82)), (1.0, (0.3, 0.16, 0.5, 0.7))])
        return c
    make("veil", 64, 64, fn)


def gen_barrier():
    def fn(x, y, u, v):
        r, _ = polar(u, v)
        s = 9.0
        gx = x / s
        gy = y / (s * 0.866)
        row = math.floor(gy)
        if row % 2:
            gx += 0.5
        fx = gx - math.floor(gx) - 0.5
        fy = gy - row - 0.5
        d = max(abs(fx), abs(fx) * 0.5 + abs(fy) * 0.866)
        fall = clamp(1.0 - r) ** 0.8
        if d > 0.42:
            return (0.85, 0.97, 1.0, q(fall, 8))
        return (0.3, 0.7, 1.0, q(0.16 * fall, 8))
    make("barrier", 64, 64, fn)


# ----------------------------------------------------------------------------- Vazio Infinito
def gen_void_sky():
    n = 256
    img = Image.new("RGBA", (n, n))
    p = img.load()
    for y in range(n):
        for x in range(n):
            f = fbm(x * 8 / n, y * 8 / n, 8, 101, 4)
            g = q(f, 10)
            p[x, y] = px((0.0 + 0.03 * g, 0.005 + 0.03 * g, 0.03 + 0.1 * g, 1.0))
    rnd = random.Random(1234)
    cols = [(1, 1, 1), (0.75, 0.88, 1.0), (1.0, 0.95, 0.75), (0.6, 0.75, 1.0), (0.85, 0.7, 1.0)]
    for i in range(520):
        x = rnd.randrange(n)
        y = rnd.randrange(n)
        c = rnd.choice(cols)
        b = rnd.uniform(0.35, 1.0)
        kind = rnd.random()
        p[x, y] = px((c[0] * b, c[1] * b, c[2] * b, 1))
        if kind > 0.9:  # estrela em cruz
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p[(x + dx) % n, (y + dy) % n] = px((c[0] * 0.6, c[1] * 0.6, c[2] * 0.6, 1))
            if kind > 0.97:
                for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                    p[(x + dx) % n, (y + dy) % n] = px((c[0] * 0.3, c[1] * 0.3, c[2] * 0.35, 1))
                p[x, y] = (255, 255, 255, 255)
    save(img, "void_sky")


def gen_void_nebula():
    def fn(x, y, u, v):
        a = fbm(u * 4, v * 4, 4, 111, 5)
        b = fbm(u * 4 + 1.7, v * 4 + 3.1, 4, 119, 4)
        al = clamp((a - 0.42) * 2.6)
        c = ramp(q(b, 8), [(0.0, (0.1, 0.05, 0.4, 1)), (0.4, (0.25, 0.15, 0.8, 1)), (0.6, (0.1, 0.5, 0.9, 1)),
                           (0.8, (0.6, 0.3, 0.9, 1)), (1.0, (0.9, 0.9, 1.0, 1))])
        return (c[0], c[1], c[2], q(al * al * 0.85, 10))
    make("void_nebula", 256, 256, fn)


def gen_void_eye():
    def fn(x, y, u, v):
        r, a = polar(u, v)
        if r > 1.0:
            return (0, 0, 0, 0)
        if r < 0.2:
            return (0, 0, 0, 1)
        if r < 0.25:
            return (1, 1, 1, 1)
        if r < 0.3:
            return (0.75, 0.9, 1.0, 1)
        k = (r - 0.3) / 0.7
        spiral = 0.5 + 0.5 * math.sin(a * 3 - r * 26)
        streak = fbm((a + math.pi) / TAU * 32, r * 6, 32, 131, 3)
        b = clamp((1.0 - k) ** 1.3 * (0.45 + 0.4 * spiral + 0.5 * streak))
        c = ramp(q(b, 9), [(0.0, (0.05, 0.1, 0.5, 1)), (0.4, (0.2, 0.45, 0.95, 1)), (0.75, (0.65, 0.88, 1.0, 1)),
                           (1.0, (1, 1, 1, 1))])
        return (c[0], c[1], c[2], q(b * 1.25, 10))
    make("void_eye", 128, 128, fn)


# ----------------------------------------------------------------------------- Santuário: céu
def gen_shrine_sky():
    def fn(x, y, u, v):
        n = fbm(u * 8, v * 8, 8, 141, 4)
        cloud = clamp(n * 1.7 - 0.6)
        base = ramp(v, [(0.0, (0.05, 0.0, 0.0, 0.85)), (0.45, (0.35, 0.01, 0.02, 0.7)), (0.8, (0.7, 0.06, 0.05, 0.55)),
                        (1.0, (0.2, 0.0, 0.0, 0.35))])
        k = q(cloud, 6)
        return (base[0] * (1 - 0.7 * k), base[1] * (1 - 0.7 * k), base[2] * (1 - 0.7 * k), clamp(base[3] + 0.25 * k))
    make("shrine_sky", 64, 64, fn)


# ----------------------------------------------------------------------------- black flash / estilhaços / glifos
def gen_black_flash():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    rnd = random.Random(99)
    bolts = []
    for i in range(7):
        a = i * TAU / 7 + rnd.uniform(-0.3, 0.3)
        pts = [(32.0, 32.0)]
        r = 0.0
        while r < 30:
            r += rnd.uniform(4, 8)
            a2 = a + rnd.uniform(-0.55, 0.55)
            pts.append((32 + math.cos(a2) * r, 32 + math.sin(a2) * r))
        bolts.append(pts)
    for pts in bolts:
        d.line(pts, fill=(255, 30, 20, 255), width=3)
    for pts in bolts:
        d.line(pts, fill=(0, 0, 0, 255), width=1)
    d.ellipse((27, 27, 37, 37), fill=(255, 40, 30, 255))
    d.ellipse((29, 29, 35, 35), fill=(0, 0, 0, 255))
    for i in range(26):
        x = rnd.randrange(64)
        y = rnd.randrange(64)
        img.putpixel((x, y), (255, 60, 40, 255) if rnd.random() < 0.5 else (10, 0, 0, 255))
    save(img, "black_flash")


def gen_shatter():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    rnd = random.Random(5)
    for cy in range(2):
        for cx in range(2):
            ox, oy = cx * 32, cy * 32
            n = rnd.choice((3, 4, 4, 5))
            base = rnd.uniform(0, TAU)
            pts = []
            for k in range(n):
                a = base + k * TAU / n + rnd.uniform(-0.4, 0.4)
                rr = rnd.uniform(8, 15)
                pts.append((ox + 16 + math.cos(a) * rr, oy + 16 + math.sin(a) * rr))
            tint = rnd.choice(((150, 200, 255), (200, 225, 255), (120, 170, 240), (220, 160, 255)))
            d.polygon(pts, fill=tint + (150,), outline=(255, 255, 255, 255))
            a, b = pts[0], pts[len(pts) // 2]
            d.line((a, ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)), fill=(255, 255, 255, 220), width=1)
    p = img.load()
    for y in range(64):
        for x in range(64):
            r, g, b, a = p[x, y]
            if a and a < 255:
                k = 0.75 + 0.5 * _h(x // 2, y // 2, 3)
                p[x, y] = (min(255, int(r * k)), min(255, int(g * k)), min(255, int(b * k)), a)
    save(img, "shatter")


def gen_overload():
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    rnd = random.Random(2024)
    for cy in range(8):
        for cx in range(8):
            ox, oy = cx * 16 + 2, cy * 16 + 1
            style = rnd.randrange(4)
            if style == 0:  # runa de traços em grade 3x4
                nodes = [(ox + gx * 5 + 1, oy + gy * 4 + 1) for gy in range(4) for gx in range(3)]
                for k in range(rnd.randrange(4, 8)):
                    a = rnd.choice(nodes)
                    b = rnd.choice(nodes)
                    if a[0] == b[0] or a[1] == b[1] or abs(a[0] - b[0]) == 5:
                        d.line((a, b), fill=(255, 255, 255, 255), width=1)
            elif style == 1:  # binário/pontos
                for gy in range(7):
                    for gx in range(6):
                        if rnd.random() < 0.42:
                            d.rectangle((ox + gx * 2, oy + gy * 2, ox + gx * 2, oy + gy * 2), fill=(255, 255, 255, 255))
            elif style == 2:  # círculo + raios (olho)
                d.ellipse((ox + 1, oy + 2, ox + 11, oy + 12), outline=(255, 255, 255, 255))
                d.rectangle((ox + 5, oy + 6, ox + 7, oy + 8), fill=(255, 255, 255, 255))
                if rnd.random() < 0.5:
                    d.line((ox, oy + 7, ox + 12, oy + 7), fill=(255, 255, 255, 255))
            else:  # barras tipo código
                for gy in range(0, 13, 3):
                    wlen = rnd.randrange(3, 12)
                    d.line((ox, oy + gy, ox + wlen, oy + gy), fill=(255, 255, 255, 255))
                    if rnd.random() < 0.5:
                        d.line((ox + wlen, oy + gy, ox + wlen, oy + gy + 2), fill=(255, 255, 255, 255))
    save(img, "overload")


# ----------------------------------------------------------------------------- Santuário Malevolente: modelo + textura
# Unidades do modelo (1 un = 1/16 bloco antes da escala do renderer; o renderer escala para ~10 blocos).
# Coordenadas aqui são Y PARA CIMA, chão em y=0, frente = -Z. Convertidas para o espaço ModelPart (Y para baixo).
SHRINE_TEX = 256
PARTS = []  # dict(name, parent, pivot, rot, cubes=[(mat, x, y, z, dx, dy, dz)])


def part(name, cubes, pivot=(0, 0, 0), rot=(0, 0, 0), parent="root"):
    PARTS.append(dict(name=name, parent=parent, pivot=pivot, rot=rot, cubes=cubes))


def centered(mat, size, y, h):
    return (mat, -size / 2.0, y, -size / 2.0, size, h, size)


def build_shrine():
    H = math.pi / 2
    part("base", [centered("stone", 36, 0, 2), centered("stone", 30, 2, 2),
                  ("stone", -5, 0, -21, 10, 1, 3)])
    part("core", [centered("flesh", 16, 4, 12)])
    part("pillars", [("wood", sx * 9.5 - 1.5, 4, sz * 9.5 - 1.5, 3, 12, 3) for sx in (-1, 1) for sz in (-1, 1)])
    part("roof1", [centered("roof", 34, 16, 1), centered("roof", 28, 17, 2), centered("roof", 20, 19, 2)])
    part("tier2", [centered("wood", 12, 21, 6)])
    part("roof2", [centered("roof", 26, 27, 1), centered("roof", 20, 28, 2), centered("roof", 14, 30, 2)])
    part("tier3", [centered("wood", 8, 32, 5)])
    part("roof3", [centered("roof", 18, 37, 1), centered("roof", 12, 38, 2), centered("roof", 6, 40, 2)])
    part("spire", [("bone", -1, 42, -1, 2, 5, 2)])
    names = ("north", "east", "south", "west")
    for k in range(4):
        ry = k * H
        # pontas curvas dos 3 telhados (um canto por grupo, replicado em 4 rotações)
        part("roof_tips_" + names[k], [
            ("roof", 16, 17, 16, 3, 1, 3), ("trim", 18, 18, 18, 2, 2, 2), ("trim", 19, 20, 19, 1, 2, 1),
            ("roof", 12, 28, 12, 3, 1, 3), ("trim", 14, 29, 14, 2, 2, 2), ("trim", 15, 31, 15, 1, 2, 1),
            ("roof", 8, 38, 8, 2, 1, 2), ("trim", 9, 39, 9, 2, 2, 2), ("trim", 10, 41, 10, 1, 2, 1),
        ], rot=(0, ry, 0))
        # boca com dentes em cada face do núcleo
        teeth = [("bone", -4.5 + 2 * i, 10, -9.6, 1, 2, 1) for i in range(5)]
        teeth += [("bone", -3.5 + 2 * i, 7, -9.6, 1, 2, 1) for i in range(4)]
        part("mouth_" + names[k], [
            ("lip", -6, 12, -9.2, 12, 1, 2), ("lip", -6, 6, -9.2, 12, 1, 2),
            ("lip", -6, 7, -9.2, 1, 5, 2), ("lip", 5, 7, -9.2, 1, 5, 2),
            ("maw", -5, 7, -8.6, 10, 5, 1),
        ] + teeth, rot=(0, ry, 0))
        # pilha de crânios no canto
        sk = "skulls_" + names[k]
        part(sk, [("bone", 11, 5, 11, 4, 4, 4), ("bone", 11.5, 4, 11.5, 3, 1, 3),
                  ("bone", 11.5, 9, 11.5, 3, 3, 3)], rot=(0, ry, 0))
        part(sk + "_horn_l", [("bone", -0.5, 0, -0.5, 1, 3, 1)], pivot=(12, 12, 13), rot=(0, 0, -0.5), parent=sk)
        part(sk + "_horn_r", [("bone", -0.5, 0, -0.5, 1, 3, 1)], pivot=(14, 12, 13), rot=(0, 0, 0.5), parent=sk)
    # costelas ao longo das laterais (gaiola torácica em volta do santuário)
    for side, sname in ((-1, "left"), (1, "right")):
        for i in range(7):
            z = -12 + i * 4
            nm = "rib_%s_%d" % (sname, i)
            part(nm, [("bone", -0.5, 0, -0.5, 1, 10, 1)], pivot=(side * 16.5, 2, z), rot=(0, 0, -side * 0.3))
            part(nm + "_tip", [("bone", -0.5, 0, -0.5, 1, 5, 1)], pivot=(0, 10, 0), rot=(0, 0, -side * 0.55), parent=nm)
    # chifres do topo
    for side, sname in ((-1, "left"), (1, "right")):
        nm = "top_horn_" + sname
        part(nm, [("bone", -1, 0, -1, 2, 7, 2)], pivot=(side * 2.5, 41, 0), rot=(0, 0, side * 0.6))
        part(nm + "_tip", [("bone", -0.5, 0, -0.5, 1, 5, 1)], pivot=(0, 7, 0), rot=(0, 0, -side * 0.5), parent=nm)


MATS = {
    "stone": [(0.10, 0.09, 0.12), (0.22, 0.20, 0.25), (0.36, 0.33, 0.38)],
    "wood": [(0.16, 0.02, 0.03), (0.36, 0.06, 0.06), (0.55, 0.13, 0.10)],
    "flesh": [(0.12, 0.0, 0.02), (0.33, 0.03, 0.05), (0.58, 0.10, 0.10)],
    "roof": [(0.03, 0.02, 0.04), (0.11, 0.08, 0.12), (0.22, 0.17, 0.22)],
    "trim": [(0.35, 0.03, 0.03), (0.68, 0.10, 0.06), (0.92, 0.35, 0.15)],
    "bone": [(0.45, 0.40, 0.32), (0.78, 0.73, 0.62), (0.96, 0.93, 0.84)],
    "lip": [(0.20, 0.02, 0.04), (0.42, 0.06, 0.08), (0.62, 0.16, 0.14)],
    "maw": [(0.0, 0.0, 0.0), (0.10, 0.0, 0.01), (0.45, 0.04, 0.06)],
}


def shade(mat, t):
    lo, mid, hi = MATS[mat]
    t = clamp(t)
    if t < 0.5:
        k = t / 0.5
        return tuple(lo[i] + (mid[i] - lo[i]) * k for i in range(3))
    k = (t - 0.5) / 0.5
    return tuple(mid[i] + (hi[i] - mid[i]) * k for i in range(3))


def paint_face(p, mat, x0, y0, w, h, kind, seed):
    """kind: 'top' | 'bottom' | 'side'. Sombreado: gradiente vertical + padrão do material + contorno."""
    for j in range(h):
        for i in range(w):
            n = _h(i + x0, j + y0, seed)
            if kind == "top":
                t = 0.72 + 0.2 * n
            elif kind == "bottom":
                t = 0.18 + 0.12 * n
            else:
                t = 0.62 - 0.34 * (j / max(1, h - 1)) + 0.14 * n
            if mat == "stone" and kind == "side":
                if j % 4 == 3 or (i + (j // 4) * 3) % 7 == 0:
                    t -= 0.22
            elif mat == "stone":
                if i % 6 == 0 or j % 6 == 0:
                    t -= 0.18
            elif mat == "wood":
                if i % 3 == 2:
                    t -= 0.2
                if kind == "side" and (j == 1 or j == h - 2) and h > 4:
                    t += 0.3
            elif mat == "flesh":
                t += 0.22 * math.sin(i * 0.9 + 3 * _h(i // 2, 0, seed + 1)) * (1 if (j // 2) % 2 else -1) * 0.5
                if _h(i // 2, j // 3, seed + 2) > 0.86:
                    t += 0.3
            elif mat == "roof":
                if kind == "side":
                    t += 0.15 if j == 0 else 0.0
                    if i % 2 == 0:
                        t -= 0.12
                else:
                    ring = min(i, j, w - 1 - i, h - 1 - j)
                    if ring % 3 == 2:
                        t -= 0.25
                    if ring == 0:
                        t += 0.25
            elif mat == "bone":
                if _h(i, j, seed + 3) > 0.9:
                    t -= 0.3
                if kind == "side" and w >= 3 and h >= 3:  # órbitas / nariz dos crânios
                    if j == 1 and i in (0, w - 1):
                        t = 0.02
                    if w >= 4 and j == h - 2 and i == w // 2:
                        t = 0.08
            elif mat == "maw":
                cxn = abs(i - (w - 1) / 2.0) / max(1.0, w / 2.0)
                t = 0.05 + (0.75 * (1 - cxn) if j >= h - 2 else 0.12 * n)
            if i == 0 or j == 0 or i == w - 1 or j == h - 1:
                if w > 2 and h > 2:
                    t -= 0.1
            c = shade(mat, q(t, 9))
            if mat == "roof" and kind == "side" and j == h - 1 and h <= 2:
                c = shade("trim", 0.6 + 0.2 * n)
            p[x0 + i, y0 + j] = px((c[0], c[1], c[2], 1.0))


def gen_shrine():
    build_shrine()
    # ilhas de UV: uma por (material, dx, dy, dz); cubos iguais compartilham a ilha
    islands = {}
    for prt in PARTS:
        for (mat, x, y, z, dx, dy, dz) in prt["cubes"]:
            islands.setdefault((mat, int(dx), int(dy), int(dz)), None)
    order = sorted(islands.keys(), key=lambda k: (-(k[3] + k[2]), -(2 * (k[1] + k[3]))))
    cx = cy = 0
    rowh = 0
    for key in order:
        mat, dx, dy, dz = key
        w = 2 * (dx + dz)
        h = dz + dy
        if cx + w > SHRINE_TEX:
            cx = 0
            cy += rowh + 1
            rowh = 0
        if cy + h > SHRINE_TEX:
            raise SystemExit("shrine.png: atlas cheio")
        islands[key] = (cx, cy)
        cx += w + 1
        rowh = max(rowh, h)
    img = Image.new("RGBA", (SHRINE_TEX, SHRINE_TEX), (0, 0, 0, 0))
    p = img.load()
    for si, key in enumerate(order):
        mat, dx, dy, dz = key
        u, v = islands[key]
        paint_face(p, mat, u + dz, v, dx, dz, "top", 300 + si)
        paint_face(p, mat, u + dz + dx, v, dx, dz, "bottom", 400 + si)
        paint_face(p, mat, u, v + dz, dz, dy, "side", 500 + si)
        paint_face(p, mat, u + dz, v + dz, dx, dy, "side", 600 + si)
        paint_face(p, mat, u + dz + dx, v + dz, dz, dy, "side", 700 + si)
        paint_face(p, mat, u + dz + dx + dz, v + dz, dx, dy, "side", 800 + si)
    save(img, "shrine")
    write_shrine_java(islands)


def f(v):
    s = ("%.4f" % v).rstrip("0").rstrip(".")
    if s in ("-0", ""):
        s = "0"
    return s + "F"


def write_shrine_java(islands):
    top = 0.0
    lines = []
    for prt in PARTS:
        var = "p_" + prt["name"]
        parent = "root" if prt["parent"] == "root" else "p_" + prt["parent"]
        b = ["CubeListBuilder.create()"]
        for (mat, x, y, z, dx, dy, dz) in prt["cubes"]:
            u, v = islands[(mat, int(dx), int(dy), int(dz))]
            b.append("\n                        .texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s)"
                     % (u, v, f(x), f(-(y + dy)), f(z), f(dx), f(dy), f(dz)))
            top = max(top, y + dy + prt["pivot"][1])
        px_, py_, pz_ = prt["pivot"]
        rx, ry, rz = prt["rot"]
        if (px_, py_, pz_, rx, ry, rz) == (0, 0, 0, 0, 0, 0):
            pose = "PartPose.ZERO"
        else:
            pose = "PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s)" % (f(px_), f(-py_), f(pz_), f(rx), f(ry), f(rz))
        lines.append('        PartDefinition %s = %s.addOrReplaceChild("%s",\n                %s,\n                %s);'
                     % (var, parent, prt["name"], "".join(b), pose))
    src = """package jjk.client.fx;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GERADO por tools/gen_fx_textures.py — NÃO edite à mão (edite a tabela build_shrine() e rode o script).
 * Partes do Santuário Malevolente no formato de exportação "Modded Entity" do Blockbench
 * (texOffs coerentes com assets/jjk/textures/fx/shrine.png, %dx%d). Frente = -Z, chão em y = 0 (Y do modelo para baixo).
 */
public final class ShrineParts {
    private ShrineParts() {}

    public static final int TEX_SIZE = %d;
    /** Altura total do modelo em unidades (1/16 de bloco antes da escala do renderer). */
    public static final float HEIGHT_UNITS = %s;

    @SuppressWarnings("unused")
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
%s
        return LayerDefinition.create(mesh, TEX_SIZE, TEX_SIZE);
    }
}
""" % (SHRINE_TEX, SHRINE_TEX, SHRINE_TEX, f(top), "\n".join(lines))
    with open(JAVA_OUT, "w", encoding="utf-8") as fh:
        fh.write(src)
    print("  java: %s (%d partes, %d ilhas de UV)" % (os.path.relpath(JAVA_OUT, ROOT), len(PARTS), len(islands)))


def main():
    print("Gerando texturas de efeitos em " + os.path.relpath(OUT, ROOT))
    gen_orbs()
    gen_glow()
    gen_slash()
    gen_world_slash()
    gen_fuga_arrow()
    gen_fire()
    gen_web_crack()
    gen_simple_domain()
    gen_veil()
    gen_void_sky()
    gen_void_nebula()
    gen_void_eye()
    gen_shrine()
    gen_shrine_pool()
    gen_shrine_sky()
    gen_shockwave()
    gen_black_flash()
    gen_shatter()
    gen_barrier()
    gen_return_mark()
    gen_overload()
    gen_vignette()
    print("ok")


if __name__ == "__main__":
    main()
