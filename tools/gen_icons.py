#!/usr/bin/env python3
"""Gera a arte de GUI do mod jjk por código (pixel art com supersampling + contorno de 1px):
  textures/gui/technique/<id>.png (32x32, um por técnica de tools/techniques.json)
  textures/gui/status/<nome>.png (16x16), lock.png, finger.png, wheel_bg.png (256), portraits (32x32), icon.png (128).
Uso: python3 tools/gen_icons.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "jjk")
GUI = os.path.join(ASSETS, "textures", "gui")

STATUS_ICONS = ["infinity", "zone", "domain", "reinforce", "amplification", "simple_domain", "levitation",
                "awakened", "true_form", "exhausted", "surge", "paralyzed"]

# ---------------------------------------------------------------- paleta
CY = (70, 225, 255); CYD = (22, 110, 228); CYK = (10, 40, 150)
RD = (236, 42, 56); RDD = (122, 12, 30); RDK = (90, 0, 20)
VI = (176, 92, 255); VID = (86, 32, 172); VIK = (50, 10, 120)
WH = (255, 255, 255); GR = (122, 255, 162); GRD = (30, 150, 92); LB = (162, 226, 255)
BK = (18, 14, 24); OR = (255, 150, 32); YE = (255, 232, 122)
SK = (240, 200, 170); SKD = (192, 142, 116); BN = (150, 108, 62)
GY = (152, 160, 172); GYD = (82, 88, 100); PK = (238, 126, 150); PKD = (176, 70, 100)
OUTLINE = (10, 8, 14, 255)

FRAMES = {  # (topo, base, acento)
    "GOJO": ((26, 40, 92), (10, 14, 40), (90, 190, 255)),
    "SUKUNA": ((92, 18, 34), (36, 6, 16), (255, 90, 90)),
    "GENERAL": ((64, 72, 86), (28, 32, 42), (200, 208, 220)),
}

FONT = {
    "0": ["111", "101", "101", "101", "111"], "2": ["111", "001", "111", "100", "111"],
    ".": ["0", "0", "0", "0", "1"], "J": ["011", "001", "001", "101", "111"],
    "K": ["101", "101", "110", "101", "101"],
}


def c4(col):
    return tuple(col) if len(col) == 4 else tuple(col) + (255,)


def mul(col, f):
    return tuple(max(0, min(255, int(v * f))) for v in col[:3])


class Cv:
    """Tela com supersampling: coordenadas em unidades de pixel final (n x n), desenhadas a k vezes."""

    def __init__(self, n=32, k=4):
        self.n, self.k = n, k
        self.im = Image.new("RGBA", (n * k, n * k), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)
        yy, xx = np.mgrid[0:n * k, 0:n * k]
        self.xx = (xx + 0.5) / k
        self.yy = (yy + 0.5) / k

    # ---- numpy
    def over(self, rgb, a):
        m = self.n * self.k
        arr = np.zeros((m, m, 4), np.uint8)
        if isinstance(rgb, tuple):
            arr[..., :3] = rgb[:3]
        else:
            arr[..., :3] = np.clip(rgb, 0, 255)
        arr[..., 3] = np.clip(a * 255.0, 0, 255)
        self.im.alpha_composite(Image.fromarray(arr))
        self.d = ImageDraw.Draw(self.im)

    def glow(self, cx, cy, r, col, a=0.7, p=2.0):
        d = np.hypot(self.xx - cx, self.yy - cy) / r
        self.over(tuple(col), a * np.clip(1 - d, 0, 1) ** p)

    def orb(self, cx, cy, r, col, dark=None, core=0.0, bands=5, ry=None):
        ry = ry or r
        dx = (self.xx - cx) / r
        dy = (self.yy - cy) / ry
        d2 = dx * dx + dy * dy
        nz = np.sqrt(np.clip(1 - d2, 0, 1))
        lam = np.clip(-0.45 * dx - 0.55 * dy + 0.7 * nz, 0, 1)
        lam = np.round(lam * bands) / bands
        colv = np.array(col[:3], float)
        darkv = np.array(dark if dark else mul(col, 0.25), float)
        rgb = darkv + (colv - darkv) * lam[..., None]
        spec = np.clip(lam - 0.8, 0, 1) * 5
        rgb = rgb + (255 - rgb) * (spec[..., None] * 0.8)
        if core > 0:
            cw = np.clip(np.exp(-d2 * 5) * core, 0, 1)
            rgb = rgb + (255 - rgb) * cw[..., None]
        self.over(rgb, (d2 <= 1).astype(float))

    # ---- PIL
    def q(self, pts):
        return [(x * self.k, y * self.k) for x, y in pts]

    def line(self, pts, w, col):
        p = self.q(pts)
        wd = max(1, int(round(w * self.k)))
        self.d.line(p, fill=c4(col), width=wd, joint="curve")
        r = wd / 2.0
        for x, y in (p[0], p[-1]):
            self.d.ellipse([x - r, y - r, x + r, y + r], fill=c4(col))

    def poly(self, pts, col):
        self.d.polygon(self.q(pts), fill=c4(col))

    def rect(self, x0, y0, x1, y1, col):
        k = self.k
        self.d.rectangle([x0 * k, y0 * k, x1 * k - 1, y1 * k - 1], fill=c4(col))

    def rrect(self, x0, y0, x1, y1, r, col):
        k = self.k
        self.d.rounded_rectangle([x0 * k, y0 * k, x1 * k - 1, y1 * k - 1], radius=r * k, fill=c4(col))

    def ell(self, cx, cy, rx, ry, col):
        k = self.k
        self.d.ellipse([(cx - rx) * k, (cy - ry) * k, (cx + rx) * k, (cy + ry) * k], fill=c4(col))

    def ring(self, cx, cy, rx, ry, w, col):
        k = self.k
        self.d.ellipse([(cx - rx) * k, (cy - ry) * k, (cx + rx) * k, (cy + ry) * k], outline=c4(col),
                       width=max(1, int(round(w * k))))

    def arc(self, cx, cy, r, a0, a1, w, col, ry=None):
        k = self.k
        ry = ry or r
        self.d.arc([(cx - r) * k, (cy - ry) * k, (cx + r) * k, (cy + ry) * k], a0, a1, fill=c4(col),
                   width=max(1, int(round(w * k))))

    def pie(self, cx, cy, r, a0, a1, col, ry=None):
        k = self.k
        ry = ry or r
        self.d.pieslice([(cx - r) * k, (cy - ry) * k, (cx + r) * k, (cy + ry) * k], a0, a1, fill=c4(col))

    def tr(self, fn, alpha):
        """desenha fn(tela temporária) com transparência"""
        t = Cv(self.n, self.k)
        fn(t)
        arr = np.array(t.im)
        arr[..., 3] = (arr[..., 3] * alpha).astype(np.uint8)
        self.im.alpha_composite(Image.fromarray(arr))
        self.d = ImageDraw.Draw(self.im)

    # ---- formas compostas
    def slash(self, x0, y0, x1, y1, w, core=WH, edge=RD):
        """corte: lente afilada com borda colorida e miolo claro"""
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy) or 1.0
        nx, ny = -dy / ln, dx / ln
        for width, col in ((w, edge), (w * 0.5, core)):
            up, dn = [], []
            for i in range(17):
                t = i / 16.0
                hw = width / 2.0 * math.sin(math.pi * t) ** 0.7
                px, py = x0 + dx * t, y0 + dy * t
                up.append((px + nx * hw, py + ny * hw))
                dn.append((px - nx * hw, py - ny * hw))
            self.poly(up + dn[::-1], col)

    def spiral(self, cx, cy, r0, turns, r1, w, col, ph=0.0):
        pts = []
        for i in range(41):
            t = i / 40.0
            r = r0 + (r1 - r0) * t
            a = ph + turns * 2 * math.pi * t
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
        self.line(pts, w, col)

    def rays(self, cx, cy, r0, r1, n, w, col, ph=0.0):
        for i in range(n):
            a = ph + i * 2 * math.pi / n
            rr = r1 if i % 2 == 0 else r0 + (r1 - r0) * 0.6
            self.line([(cx + r0 * math.cos(a), cy + r0 * math.sin(a)), (cx + rr * math.cos(a), cy + rr * math.sin(a))], w, col)

    def spark(self, cx, cy, r, col, thin=0.22):
        pts = []
        for i in range(8):
            a = i * math.pi / 4 - math.pi / 2
            rr = r if i % 2 == 0 else r * thin
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
        self.poly(pts, col)

    def cross(self, cx, cy, r, w, col):
        self.rect(cx - w / 2, cy - r, cx + w / 2, cy + r, col)
        self.rect(cx - r, cy - w / 2, cx + r, cy + w / 2, col)

    def lemn(self, cx, cy, a, w, col, sy=1.5):
        pts = []
        for i in range(61):
            t = i / 60.0 * 2 * math.pi
            dn = 1 + math.sin(t) ** 2
            pts.append((cx + a * math.cos(t) / dn, cy + a * math.sin(t) * math.cos(t) / dn * sy))
        self.line(pts, w, col)

    def hexring(self, cx, cy, r, w, col, ph=30.0):
        pts = [(cx + r * math.cos(math.radians(ph + 60 * i)), cy + r * math.sin(math.radians(ph + 60 * i))) for i in range(7)]
        self.line(pts, w, col)

    def text(self, x, y, s, col, sh=BK, sc=1.0):
        for ox, oy, cc in ((sc, sc, sh), (0, 0, col)):
            px = x
            for ch in s:
                g = FONT[ch]
                for r, row in enumerate(g):
                    for q_, b in enumerate(row):
                        if b == "1":
                            self.rect(px + q_ * sc + ox, y + r * sc + oy, px + (q_ + 1) * sc + ox, y + (r + 1) * sc + oy, cc)
                px += (len(g[0]) + 1) * sc

    def figure(self, cx, top, h, col, pose="stand", dark=None):
        hr = h * 0.14
        sh = top + 2 * hr + h * 0.02
        hip = top + h * 0.58
        ft = top + h
        dk = dark or mul(col, 0.62)
        aw = max(h * 0.085, 0.9)
        self.line([(cx - h * 0.07, hip), (cx - h * 0.13, ft)], h * 0.11, col)
        self.line([(cx + h * 0.07, hip), (cx + h * 0.13, ft)], h * 0.11, dk)
        if pose == "arms4":
            self.line([(cx - h * 0.17, sh + h * 0.03), (cx - h * 0.36, sh - h * 0.04), (cx - h * 0.40, top + h * 0.0)], aw, col)
            self.line([(cx + h * 0.17, sh + h * 0.03), (cx + h * 0.36, sh - h * 0.04), (cx + h * 0.40, top + h * 0.0)], aw, dk)
            self.line([(cx - h * 0.17, sh + h * 0.09), (cx - h * 0.36, sh + h * 0.18), (cx - h * 0.42, sh + h * 0.36)], aw, col)
            self.line([(cx + h * 0.17, sh + h * 0.09), (cx + h * 0.36, sh + h * 0.18), (cx + h * 0.42, sh + h * 0.36)], aw, dk)
        elif pose == "up":
            self.line([(cx - h * 0.17, sh + h * 0.03), (cx - h * 0.33, top - h * 0.02)], aw, col)
            self.line([(cx + h * 0.17, sh + h * 0.03), (cx + h * 0.33, top - h * 0.02)], aw, dk)
        else:
            self.line([(cx - h * 0.17, sh + h * 0.03), (cx - h * 0.25, hip + h * 0.02)], aw, col)
            self.line([(cx + h * 0.17, sh + h * 0.03), (cx + h * 0.25, hip + h * 0.02)], aw, dk)
        self.poly([(cx - h * 0.19, sh), (cx + h * 0.19, sh), (cx + h * 0.13, hip + h * 0.03), (cx - h * 0.13, hip + h * 0.03)], col)
        self.poly([(cx + h * 0.04, sh), (cx + h * 0.19, sh), (cx + h * 0.13, hip + h * 0.03), (cx + h * 0.05, hip + h * 0.03)], dk)
        self.ell(cx, top + hr, hr, hr, col)

    def flame(self, cx, by, w, h, cols=(RD, OR, YE), sway=0.0):
        for sc, col in zip((1.0, 0.66, 0.36), cols):
            l, r = [], []
            for i in range(13):
                t = i / 12.0
                hw = w / 2.0 * sc * math.sin(math.pi * t ** 1.6) ** 0.9
                y = by - h * sc * (1 - t)
                x = cx + sway * (1 - t) ** 2
                l.append((x - hw, y))
                r.append((x + hw, y))
            self.poly(l + r[::-1], col)

    def fist(self, cx, cy, s=1.0, col=SK, dark=SKD):
        self.rrect(cx - 3.2 * s, cy + 3 * s, cx + 3.2 * s, cy + 9 * s, 1.0 * s, dark)        # pulso
        self.rrect(cx - 5.5 * s, cy - 4 * s, cx + 5.5 * s, cy + 4.5 * s, 2.0 * s, col)       # mão
        for i in range(4):                                                                 # nós dos dedos
            x = cx - 4.1 * s + i * 2.75 * s
            self.ell(x, cy - 3.6 * s, 1.5 * s, 1.7 * s, col)
            if i:
                self.line([(x - 1.37 * s, cy - 3.6 * s), (x - 1.37 * s, cy + 0.2 * s)], 0.5 * s, dark)
        self.rect(cx - 5.2 * s, cy + 0.6 * s, cx + 5.2 * s, cy + 1.3 * s, dark)
        self.rrect(cx - 5.9 * s, cy + 0.9 * s, cx + 1.4 * s, cy + 3.6 * s, 1.3 * s, col)     # polegar
        self.line([(cx - 4.8 * s, cy + 3.5 * s), (cx + 1.0 * s, cy + 3.5 * s)], 0.5 * s, dark)

    def finger(self, x0, y0, x1, y1, w):
        """dedo do Sukuna (mumificado, unha preta, selos)"""
        base, hi, dk = (98, 34, 48), (150, 62, 76), (58, 16, 28)
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy)
        ux, uy = dx / ln, dy / ln
        nx, ny = -uy, ux
        self.line([(x0, y0), (x1, y1)], w, base)
        self.line([(x0 + nx * w * 0.22, y0 + ny * w * 0.22), (x1 + nx * w * 0.22, y1 + ny * w * 0.22)], w * 0.4, dk)
        self.line([(x0 - nx * w * 0.2, y0 - ny * w * 0.2), (x1 - ux * w * 0.6 - nx * w * 0.2, y1 - uy * w * 0.6 - ny * w * 0.2)], w * 0.22, hi)
        for t in (0.34, 0.62):  # juntas
            px, py = x0 + dx * t, y0 + dy * t
            self.line([(px - nx * w * 0.5, py - ny * w * 0.5), (px + nx * w * 0.5, py + ny * w * 0.5)], max(w * 0.14, 0.4), dk)
        tx, ty = x1 + ux * w * 0.15, y1 + uy * w * 0.15  # unha
        self.poly([(tx + ux * w * 0.55, ty + uy * w * 0.55), (tx + nx * w * 0.38, ty + ny * w * 0.38),
                   (tx - ux * w * 0.5, ty - uy * w * 0.5), (tx - nx * w * 0.38, ty - ny * w * 0.38)], (14, 10, 16))
        px, py = x0 + dx * 0.14, y0 + dy * 0.14  # selo de papel
        self.line([(px - nx * w * 0.52, py - ny * w * 0.52), (px + nx * w * 0.52, py + ny * w * 0.52)], max(w * 0.3, 0.7), (226, 208, 164))

    def fire_arrow(self, x0, y0, x1, y1, w=2.4):
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy)
        ux, uy = dx / ln, dy / ln
        nx, ny = -uy, ux
        hx, hy = x1 - ux * w * 2.4, y1 - uy * w * 2.4
        for wd, col in ((w, RD), (w * 0.6, OR), (w * 0.25, YE)):
            self.line([(x0, y0), (hx, hy)], wd, col)
        self.poly([(x1, y1), (hx + nx * w * 1.5, hy + ny * w * 1.5), (hx - nx * w * 1.5, hy - ny * w * 1.5)], OR)
        self.poly([(x1 - ux * w * 0.5, y1 - uy * w * 0.5), (hx + nx * w * 0.7, hy + ny * w * 0.7), (hx - nx * w * 0.7, hy - ny * w * 0.7)], YE)

    def heart(self, cx, cy, s, col):
        self.ell(cx - s * 0.45, cy - s * 0.3, s * 0.52, s * 0.52, col)
        self.ell(cx + s * 0.45, cy - s * 0.3, s * 0.52, s * 0.52, col)
        self.poly([(cx - s * 0.93, cy - s * 0.05), (cx + s * 0.93, cy - s * 0.05), (cx, cy + s * 0.98)], col)

    def eye(self, cx, cy, rx, ry, iris, dark=None):
        up = [(cx - rx * math.cos(t), cy - ry * math.sin(t)) for t in np.linspace(0, math.pi, 15)]
        dn = [(cx + rx * math.cos(t), cy + ry * 0.85 * math.sin(t)) for t in np.linspace(0, math.pi, 15)]
        self.poly(up + dn, (232, 242, 255))
        self.orb(cx, cy, ry * 0.9, iris, dark or mul(iris, 0.3))
        self.rays(cx, cy, ry * 0.38, ry * 0.82, 12, 0.45, WH)
        self.ell(cx, cy, ry * 0.36, ry * 0.36, (8, 10, 30))
        self.ell(cx - ry * 0.32, cy - ry * 0.38, ry * 0.2, ry * 0.2, WH)
        self.line([(cx - rx, cy)] + up[1:-1] + [(cx + rx, cy)], 0.9, (16, 16, 30))

    # ---- acabamento
    def small(self, shade=True):
        im = self.im.resize((self.n, self.n), Image.BOX)
        if shade:
            a = np.array(im).astype(float)
            yy, xx = np.mgrid[0:self.n, 0:self.n]
            f = 1.10 - 0.26 * ((xx + yy) / (2.0 * self.n))
            a[..., :3] = np.clip(a[..., :3] * f[..., None], 0, 255)
            im = Image.fromarray(a.astype(np.uint8))
        return im


def outline(im, col=OUTLINE, thr=140):
    a = np.array(im)
    solid = a[..., 3] >= thr
    dil = solid.copy()
    dil[1:, :] |= solid[:-1, :]
    dil[:-1, :] |= solid[1:, :]
    dil[:, 1:] |= solid[:, :-1]
    dil[:, :-1] |= solid[:, 1:]
    edge = dil & ~solid
    a[edge] = col
    return Image.fromarray(a)


def frame(owner, n=32):
    top, bot, acc = FRAMES[owner]
    a = np.zeros((n, n, 4), float)
    yy, xx = np.mgrid[0:n, 0:n]
    t = yy / (n - 1.0)
    for i in range(3):
        a[..., i] = top[i] + (bot[i] - top[i]) * t
    d = np.hypot(xx - (n - 1) / 2.0, yy - (n - 1) / 2.0) / (n * 0.7)
    a[..., :3] *= (1.18 - 0.5 * d)[..., None]                       # centro mais claro
    a[..., :3] *= (1.0 + 0.05 * ((xx + yy) % 2))[..., None]          # dither
    a[..., 3] = 255
    b = np.clip(a, 0, 255).astype(np.uint8)
    edge = (xx == 0) | (yy == 0) | (xx == n - 1) | (yy == n - 1)
    b[edge] = (8, 8, 12, 255)
    hi = ((xx == 1) | (yy == 1)) & ~edge
    lo = ((xx == n - 2) | (yy == n - 2)) & ~edge
    b[hi] = mul(top, 1.7) + (255,)
    b[lo] = mul(bot, 0.6) + (255,)
    for cx, cy in ((0, 0), (n - 1, 0), (0, n - 1), (n - 1, n - 1)):  # cantos chanfrados
        b[cy, cx] = (0, 0, 0, 0)
    for cx, cy in ((1, 1), (n - 2, 1), (1, n - 2), (n - 2, n - 2)):
        b[cy, cx] = (8, 8, 12, 255)
    for cx, cy in ((2, 2), (n - 3, 2), (2, n - 3), (n - 3, n - 3)):  # rebites de acento
        b[cy, cx] = acc + (255,)
    return Image.fromarray(b)


def finish(c, owner=None):
    g = outline(c.small())
    if owner is None:
        return g
    bg = frame(owner, c.n)
    inner = np.array(g)
    n = c.n
    inner[0, :, 3] = 0; inner[n - 1, :, 3] = 0; inner[:, 0, 3] = 0; inner[:, n - 1, 3] = 0  # não cobre a borda externa
    bg.alpha_composite(Image.fromarray(inner))
    return bg


# ================================================================ 60 ícones de técnica
def i_reinforcement(c):
    c.glow(16, 16, 15, CYD, 0.9)
    for x, h, s in ((8, 15, -1), (13, 22, 1), (19, 24, -1), (24, 16, 1)):
        c.flame(x, 29, 7, h, (CYD, CY, LB), s)
    c.fist(16, 17, 1.0)


def i_black_flash(c):
    c.glow(16, 16, 16, RD, 0.95)
    bolt = [(21, 3), (10, 15), (15.5, 15.5), (9, 29), (23, 14), (17, 13.5), (25, 4)]
    c.line(bolt + [bolt[0]], 2.6, RD)
    c.poly(bolt, BK)
    c.line([(18, 7), (14, 13)], 0.6, (110, 20, 40))
    c.spark(6.5, 8, 3.2, RD); c.spark(6.5, 8, 1.6, BK)
    c.spark(26, 24, 3.6, RD); c.spark(26, 24, 1.8, BK)
    c.line([(4, 22), (7, 20), (6, 25)], 0.8, BK)
    c.line([(27, 9), (25, 12), (28, 13)], 0.8, BK)


def i_reverse_technique(c):
    c.glow(16, 16, 15, GR, 0.9)
    c.cross(16, 16, 10.5, 5, GRD)
    c.cross(16, 16, 9.5, 3.4, GR)
    c.cross(16, 16, 8.5, 1.4, WH)
    c.spark(7, 7, 2.8, WH); c.spark(26, 8, 2.2, WH); c.spark(25.5, 25.5, 2.8, WH); c.spark(6, 25, 1.8, GR)


def i_auto_reverse(c):
    c.glow(16, 16, 15, GRD, 0.85)
    c.arc(16, 16, 12, 30, 300, 2.3, GR)
    c.poly([(19.5, 2.5), (27, 6.5), (20.5, 10.5)], GR)
    c.cross(16, 16, 6.2, 3.4, GRD)
    c.cross(16, 16, 5.4, 2.0, WH)


def i_simple_domain(c):
    c.glow(16, 24, 14, LB, 0.7)
    c.ring(16, 24.5, 13, 4.6, 1.5, LB)
    c.ring(16, 24.5, 8.5, 2.8, 0.9, WH)
    for x in (4.5, 27.5):
        c.line([(x, 24), (x, 15)], 0.8, LB)
    c.figure(16, 5, 19.5, (214, 232, 255))


def i_domain_amplification(c):
    c.glow(16, 16, 15, CYD, 0.8)
    c.ell(16, 17, 10, 12.5, (26, 84, 210))
    c.ell(15.3, 16.2, 8.4, 10.8, (58, 146, 245))
    c.ell(10, 27, 2.4, 2.8, (26, 84, 210)); c.ell(22.5, 28, 1.8, 2.2, (26, 84, 210))
    c.figure(16, 6.5, 19.5, (228, 242, 255))
    c.arc(15.5, 16, 8.6, 190, 262, 1.0, WH)
    c.ring(6, 7, 2.2, 2.2, 0.8, LB); c.ring(26, 10, 1.7, 1.7, 0.7, LB); c.ell(26.5, 22, 1.2, 1.2, LB)


def i_veil(c):
    c.glow(16, 14, 15, (70, 50, 130), 0.8)
    c.rect(3, 27, 29, 28.5, GYD)
    c.rect(13, 20, 19, 27, (70, 76, 90)); c.poly([(12, 20), (16, 16), (20, 20)], (96, 60, 60))
    c.pie(16, 16, 13, 180, 360, (20, 14, 30))
    c.arc(16, 16, 13, 185, 300, 1.0, (120, 96, 190))
    for x, l in ((4.5, 7), (8, 10), (11.5, 5), (20.5, 6), (24, 10), (27.5, 6)):
        c.line([(x, 15.5), (x, 15.5 + l)], 1.9, (20, 14, 30))
        c.ell(x, 15.5 + l + 0.6, 1.25, 1.5, (20, 14, 30))


def i_dash(c):
    c.glow(18, 16, 14, CYD, 0.7)
    for x, col in ((4, (46, 88, 200)), (9.5, (92, 152, 255))):
        c.line([(x, 8.5), (x + 6.5, 16), (x, 23.5)], 2.4, col)
    c.poly([(15, 6.5), (28.5, 16), (15, 25.5), (19.5, 16)], LB)
    c.poly([(17, 10), (26, 16), (17, 22), (20.5, 16)], WH)
    for y, l in ((5, 8), (27, 7)):
        c.line([(3, y), (3 + l, y)], 0.9, LB)


def i_cursed_leap(c):
    c.glow(16, 24, 14, CYD, 0.7)
    c.ring(16, 26.5, 12, 3.2, 1.3, GY)
    for a, b in (((16, 26.5), (7, 29.5)), ((16, 26.5), (25, 29.5)), ((12, 26), (5, 24)), ((20, 26), (27, 24))):
        c.line([a, b], 0.8, (30, 30, 40))
    c.poly([(16, 2.5), (25, 13), (19.5, 13), (19.5, 24), (12.5, 24), (12.5, 13), (7, 13)], CYD)
    c.poly([(16, 5.5), (21, 11.6), (17.8, 11.6), (17.8, 22.5), (14.2, 22.5), (14.2, 11.6), (11, 11.6)], LB)
    c.line([(15.2, 9), (15.2, 21)], 0.7, WH)
    c.rect(4, 18, 6.2, 20.2, GYD); c.rect(26, 17, 28, 19, GYD)


def i_sense_energy(c):
    c.glow(16, 16, 15, (130, 130, 220), 0.7)
    c.pie(16, 16, 13, 285, 330, (90, 120, 200))
    for r, col in ((13, LB), (9, (204, 236, 255)), (5, WH)):
        c.ring(16, 16, r, r, 1.1, col)
    c.line([(16, 16), (24.5, 5.8)], 0.9, WH)
    c.ell(16, 16, 2.3, 2.3, WH)
    c.ell(23.5, 21.5, 1.7, 1.7, RD); c.ell(8, 11, 1.5, 1.5, VI)


def i_infinity(c):
    c.glow(16, 16, 15, CYD, 0.8)
    c.hexring(16, 16, 13.2, 1.2, LB)
    c.hexring(16, 16, 10.8, 0.6, CYD)
    c.lemn(16, 16, 9.3, 3.0, CYD)
    c.lemn(16, 16, 9.3, 1.9, CY)
    c.lemn(16, 16, 9.3, 0.7, WH)


def i_six_eyes(c):
    c.glow(16, 16, 16, CY, 0.8)
    for x0, x1 in ((6, 4.5), (10, 9), (16, 16), (22, 23), (26, 27.5)):
        c.line([(x0, 9.5), (x1, 5)], 0.9, WH)
    c.eye(16, 17, 13, 8, CY, (16, 60, 190))
    c.spark(25.5, 25.5, 3, WH)


def i_auto_infinity(c):
    c.glow(16, 16, 15, CYD, 0.8)
    c.poly([(16, 2.5), (27.5, 6.5), (27.5, 16), (16, 29.5), (4.5, 16), (4.5, 6.5)], (24, 60, 160))
    c.poly([(16, 5), (25, 8.3), (25, 15.5), (16, 26.3), (7, 15.5), (7, 8.3)], (46, 108, 222))
    c.poly([(16, 5), (16, 26.3), (7, 15.5), (7, 8.3)], (66, 138, 240))
    c.lemn(16, 14.5, 7.2, 2.4, BK)
    c.lemn(16, 14.5, 7.2, 1.4, WH)


def i_blue(c):
    c.glow(16, 16, 16, CY, 0.95)
    c.orb(16, 16, 8.8, CY, CYK, core=0.5)
    for i, ph in enumerate((0.0, 2.09, 4.19)):
        c.spiral(16, 16, 14, 1.15, 1.0, 1.2, WH if i == 0 else LB, ph)
    for a in (0.6, 2.4, 4.0, 5.4):
        c.ell(16 + 12.5 * math.cos(a), 16 + 12.5 * math.sin(a), 0.9, 0.9, WH)


def i_blue_charged(c):
    c.glow(16, 16, 17, CY, 1.0)
    c.arc(16, 16, 14.2, 200, 340, 1.4, LB); c.arc(16, 16, 14.2, 20, 160, 1.4, LB)
    c.orb(16, 16, 11, CY, CYK, core=0.8)
    for ph in (0.0, 1.57, 3.14, 4.71):
        c.spiral(16, 16, 12.5, 1.0, 1.5, 1.1, WH, ph)
    c.spark(16, 16, 5, WH)


def i_blue_self(c):
    c.glow(23, 11, 11, CY, 0.95)
    c.figure(9, 11, 18, (222, 236, 255))
    for a, b in (((13, 15), (18.5, 12.5)), ((13.5, 20), (19, 15.5)), ((12, 11), (17.5, 9.5))):
        c.line([a, b], 0.9, LB)
    c.orb(23.5, 10.5, 5.8, CY, CYK, core=0.6)
    c.spiral(23.5, 10.5, 7.5, 1.0, 1.0, 0.8, WH)


def i_blue_chain(c):
    c.glow(16, 16, 15, CYD, 0.8)
    c.line([(7, 24), (11, 18), (13, 21.5), (16.5, 15), (20, 13.5), (21, 9), (25, 7)], 1.3, LB)
    c.line([(7, 24), (25, 7)], 0.6, WH)
    for (x, y), r in zip(((7.5, 23.5), (16.5, 15), (25, 7)), (5.2, 4.4, 3.7)):
        c.orb(x, y, r, CY, CYK, core=0.55)


def i_blue_fist(c):
    c.glow(16, 12, 15, CY, 0.95)
    for x in (5, 27):
        c.line([(x, 14), (x, 25)], 0.9, LB)
    c.fist(16, 20, 0.95)
    c.orb(16, 9.5, 5.6, CY, CYK, core=0.7)
    c.spiral(16, 9.5, 8, 1.0, 1.0, 0.9, WH)


def i_blue_orbital(c):
    c.glow(16, 16, 15, CYD, 0.8)
    c.arc(16, 17, 13.5, 180, 360, 1.0, CYD, ry=6.5)
    c.figure(16, 7, 17, (222, 236, 255))
    c.arc(16, 17, 13.5, 0, 180, 1.0, LB, ry=6.5)
    for x, y, r in ((3.8, 15, 3.3), (28.2, 19, 3.3), (15, 24, 3.7)):
        c.orb(x, y, r, CY, CYK, core=0.6)


def i_red(c):
    c.glow(16, 16, 16, RD, 0.95)
    c.rays(16, 16, 9, 15, 12, 1.3, (255, 122, 92))
    c.orb(16, 16, 8.2, RD, RDK, core=0.45)
    c.rays(16, 16, 9.2, 12.5, 6, 0.7, WH, 0.26)


def i_red_charged(c):
    c.glow(16, 16, 17, RD, 1.0)
    c.rays(16, 16, 10, 16, 16, 1.5, (255, 112, 72))
    c.ring(16, 16, 13.5, 13.5, 1.0, (255, 176, 126))
    c.orb(16, 16, 10.4, RD, RDK, core=0.8)
    c.spark(16, 16, 5.5, WH)


def i_red_point_blank(c):
    c.glow(20, 16, 14, RD, 0.95)
    c.arc(19, 16, 11.5, -62, 62, 1.5, (255, 150, 112))
    c.arc(19, 16, 14.5, -44, 44, 1.0, WH)
    c.orb(19.5, 16, 6.2, RD, RDK, core=0.65)
    c.rrect(3, 11.5, 9.5, 22.5, 1.6, SK)                      # palma aberta
    for i, y in enumerate((11.2, 14.1, 17.0, 19.9)):
        c.rrect(8, y, 13 if i in (1, 2) else 12, y + 2.3, 1.0, SK)
    c.rrect(4.5, 7.5, 7.2, 13, 1.1, SKD)
    c.rect(3, 21.5, 9.5, 22.5, SKD)


def i_red_long_range(c):
    c.glow(24, 8, 10, RD, 0.95)
    c.poly([(3, 27.5), (5.5, 30), (25, 10.5), (21.5, 6.5)], RDD)
    c.poly([(4.5, 27.5), (6, 29), (24, 10.5), (22, 8)], (255, 122, 92))
    c.line([(6, 27), (22, 10)], 0.7, WH)
    for t in (0.3, 0.55):
        x, y = 5 + 18 * t, 28 - 19 * t
        c.line([(x - 2.6, y - 2.6), (x + 2.6, y + 2.6)], 1.0, (255, 176, 126))
    c.orb(24, 8, 5.2, RD, RDK, core=0.6)


def i_purple(c):
    c.glow(16, 15, 16, VI, 1.0)
    c.line([(8.5, 22), (13, 18)], 1.0, CY); c.line([(23.5, 22), (19, 18)], 1.0, RD)
    c.orb(6.5, 23.5, 3.8, CY, CYK, core=0.4); c.orb(25.5, 23.5, 3.8, RD, RDK, core=0.4)
    c.ring(16, 13.5, 12, 12, 0.9, (222, 184, 255))
    c.orb(16, 13.5, 9.4, VI, VIK, core=0.95)


def i_purple_200(c):
    c.glow(16, 16, 18, VI, 1.0)
    c.rays(16, 16, 12, 16, 12, 1.2, (232, 204, 255))
    c.orb(16, 16, 13.6, VI, VIK, core=0.55)
    c.rect(8.5, 12, 23.5, 20, (40, 10, 90))
    c.text(10.5, 13.5, "200", WH, (20, 4, 50))


def i_purple_instant(c):
    c.glow(20, 16, 14, VI, 0.95)
    for y, x0 in ((10.5, 4), (16, 2.5), (21.5, 5)):
        c.line([(x0, y), (12.5, y)], 1.1, (222, 184, 255))
    c.orb(20.5, 16, 7.4, VI, VIK, core=0.95)
    c.poly([(9, 3), (14, 9.5), (11.5, 10), (15.5, 15), (8.5, 9.5), (11, 9)], YE)
    c.spark(27, 6.5, 3.2, WH)


def i_purple_rain(c):
    c.glow(16, 16, 16, VID, 0.9)
    for x, y, r in ((9, 22.5, 4.2), (19, 13, 3.5), (25.5, 24.5, 3.0), (25, 6.5, 2.4)):
        c.poly([(x - r * 0.75, y - r * 0.5), (x + r * 0.5, y - r * 0.75), (x + r * 1.3 + 2, y - r * 2.4 - 3)], (122, 62, 222))
        c.line([(x + 0.2, y - 0.6), (x + r * 1.0 + 1.2, y - r * 1.9 - 2)], 0.6, (226, 196, 255))
        c.orb(x, y, r, VI, VIK, core=0.85)


def i_blink(c):
    c.glow(21, 16, 13, LB, 0.7)
    c.tr(lambda t: t.figure(7.5, 7, 20, (80, 150, 255)), 0.4)
    c.tr(lambda t: t.figure(13, 6.5, 20.5, (130, 200, 255)), 0.65)
    for y in (9.5, 16, 22.5):
        c.line([(1.5, y), (5, y)], 0.8, LB)
    c.figure(21.5, 5.5, 21.5, WH)


def i_return_mark(c):
    c.glow(16, 18, 14, CY, 0.8)
    c.ring(16, 25.5, 11, 3.4, 1.3, CY)
    c.arc(16, 14, 12.5, 160, 335, 1.3, WH)
    c.poly([(26, 4.5), (29.5, 11.5), (22.8, 11)], WH)
    c.poly([(16, 5), (21.5, 13.5), (16, 24), (10.5, 13.5)], CYD)
    c.poly([(16, 7.2), (19.6, 13.5), (16, 21), (12.4, 13.5)], CY)
    c.poly([(16, 7.2), (16, 21), (12.4, 13.5)], LB)
    c.line([(16, 10.5), (16, 16.5)], 0.9, WH)


def i_levitation(c):
    c.glow(16, 12, 14, LB, 0.7)
    c.ell(16, 28.3, 7.5, 1.5, (8, 12, 30))
    for x in (5.5, 26.5):
        c.line([(x - 2.8, 15.5), (x, 12.3), (x + 2.8, 15.5)], 1.3, CY)
        c.line([(x - 2.8, 21), (x, 17.8), (x + 2.8, 21)], 1.3, CYD)
    c.figure(16, 4, 18, (228, 242, 255))


def i_sky_fall(c):
    c.glow(18.5, 21, 13, CY, 0.9)
    c.poly([(5, 2), (11.5, 2), (22.5, 19.5), (14.5, 22)], CYD)
    c.poly([(7, 2.5), (10, 2.5), (20.5, 19), (16, 20.5)], CY)
    c.line([(8.5, 3), (18, 19)], 0.7, WH)
    c.ring(18.5, 27, 11.5, 2.7, 1.3, WH)
    c.orb(18.5, 21, 5.3, WH, (60, 150, 255))
    c.rect(5, 23, 7, 25, GY); c.rect(28, 22.5, 29.8, 24.3, GY)


def i_infinity_counter(c):
    c.glow(21, 16, 14, CYD, 0.8)
    c.arc(31.5, 16, 17, 128, 232, 2.4, LB)
    c.arc(31.5, 16, 14.2, 140, 220, 1.0, WH)
    c.line([(3, 26), (13.5, 16.5)], 1.5, RD)
    c.line([(13.5, 16), (5.5, 7)], 1.7, WH)
    c.poly([(2.5, 3.5), (9.5, 6), (4.5, 10.5)], WH)
    c.spark(14.5, 16, 4, YE); c.spark(14.5, 16, 2, WH)


def i_unlimited_void(c):
    c.glow(16, 16, 17, (130, 90, 255), 0.95)
    c.arc(16, 16, 14, 180, 360, 1.7, (150, 170, 255), ry=5.6)
    c.ell(16, 15.5, 8.6, 8.6, (190, 150, 255))
    c.ell(16, 15.5, 7.6, 7.6, (5, 3, 14))
    c.arc(16, 16, 14, 0, 180, 1.9, (214, 228, 255), ry=5.6)
    c.arc(16, 16, 11, 20, 160, 0.7, WH, ry=3.6)
    c.spark(5, 5.5, 2.5, WH); c.spark(27, 7, 2, WH); c.spark(25.5, 27, 2.6, WH); c.spark(7, 26.5, 1.8, LB)
    c.ell(13, 3.5, 0.7, 0.7, WH); c.ell(28.5, 17, 0.6, 0.6, WH); c.ell(3.5, 15, 0.6, 0.6, WH)


def i_void_02(c):
    c.glow(16, 12, 14, (130, 90, 255), 0.9)
    c.arc(16, 11.5, 12, 180, 360, 1.2, (150, 170, 255), ry=4.2)
    c.ell(16, 11, 7, 7, (190, 150, 255)); c.ell(16, 11, 6.1, 6.1, (5, 3, 14))
    c.arc(16, 11.5, 12, 0, 180, 1.4, (214, 228, 255), ry=4.2)
    c.rect(9.5, 21, 22.5, 28.5, (14, 12, 40))
    c.text(11.5, 22.5, "0.2", WH, (60, 40, 140))
    c.spark(26.5, 4.5, 2.2, WH); c.spark(5, 6, 1.6, WH)


def i_teaching_time(c):
    c.glow(17, 13, 15, (255, 232, 150), 0.7)
    c.rect(10.5, 26, 22.5, 29.5, (24, 28, 60))
    c.rrect(10.5, 15.5, 22.5, 27, 2.2, SK)
    c.rrect(13.2, 4.5, 17.2, 18, 1.9, SK)
    c.line([(17.9, 16.5), (17.9, 21.5)], 0.6, SKD); c.line([(20.2, 17), (20.2, 21.5)], 0.6, SKD)
    c.rect(10.5, 22, 22.5, 22.7, SKD)
    c.rrect(9.2, 18.5, 14.5, 22.2, 1.6, SKD)
    c.line([(14.2, 6), (14.2, 14)], 0.6, WH)
    c.spark(24, 7, 4.4, YE); c.spark(24, 7, 2, WH); c.spark(6.5, 9, 2.2, WH)


def i_awakening(c):
    c.glow(16, 16, 18, (170, 222, 255), 1.0)
    c.poly([(13, 1.5), (19, 1.5), (22, 30), (10, 30)], (120, 196, 255))
    c.poly([(14.5, 1.5), (17.5, 1.5), (19.5, 30), (12.5, 30)], (214, 240, 255))
    c.rays(16, 14, 8, 15.5, 14, 1.0, WH)
    c.figure(16, 7, 20.5, WH, "up", (150, 200, 255))
    c.spark(16, 4.5, 3.6, WH)


def i_king_aura(c):
    c.glow(16, 17, 16, RD, 0.9)
    for x, h, s in ((6.5, 15, -1.5), (12, 22, 1), (20, 23, -1), (25.5, 16, 1.5)):
        c.flame(x, 30, 8, h, (RDD, (196, 24, 44), (50, 0, 10)), s)
    c.poly([(7, 23), (5.5, 11), (11, 16.5), (16, 7.5), (21, 16.5), (26.5, 11), (25, 23)], (236, 186, 64))
    c.poly([(16, 7.5), (21, 16.5), (26.5, 11), (25, 23), (16, 23)], (196, 140, 40))
    c.rect(7, 20, 25, 23.5, (160, 104, 28))
    c.ell(16, 21.7, 1.5, 1.5, RD); c.ell(10.5, 21.7, 1, 1, (60, 0, 10)); c.ell(21.5, 21.7, 1, 1, (60, 0, 10))
    c.line([(8, 14), (10.5, 17.5)], 0.6, WH)


def i_superior_regen(c):
    c.glow(16, 15, 15, (220, 50, 70), 0.8)
    c.heart(16, 14, 11, RDD)
    c.heart(16, 13.6, 9.6, RD)
    c.ell(11.3, 10, 2.2, 1.6, (255, 150, 160))
    c.line([(2.5, 26.5), (9, 26.5), (12, 21), (15.5, 30), (18.5, 23.5), (21, 26.5), (29.5, 26.5)], 1.2, GR)
    c.cross(16, 13.5, 4.6, 2.3, GRD); c.cross(16, 13.5, 4.0, 1.2, WH)


def i_finger_hunger(c):
    c.glow(16, 16, 16, RDD, 0.95)
    c.ell(16, 16, 13, 12, (40, 0, 8))
    c.rect(3, 2, 29, 5, (120, 12, 30)); c.rect(3, 27, 29, 30, (120, 12, 30))
    for x in (6, 11, 16, 21, 26):
        c.poly([(x - 2.6, 4.5), (x + 2.6, 4.5), (x, 11)], WH)
        c.poly([(x - 2.6, 27.5), (x + 2.6, 27.5), (x, 21.5)], (226, 226, 236))
    c.finger(7, 17.5, 23.5, 14.5, 4.6)


def i_dismantle(c):
    c.glow(16, 16, 15, RD, 0.6)
    c.slash(3.5, 28, 28.5, 4, 4.0)
    c.spark(27.5, 5, 3, WH)
    c.line([(6, 20), (9, 17)], 0.7, (255, 150, 150)); c.line([(22, 15), (25, 12)], 0.7, (255, 150, 150))


def i_dismantle_fan(c):
    c.glow(9, 26, 20, RD, 0.7)
    for a in (-84, -65, -46, -27, -8):
        r = math.radians(a)
        c.slash(5, 28.5, 5 + 24.5 * math.cos(r), 28.5 + 24.5 * math.sin(r), 2.6)
    c.ell(5, 28.5, 1.6, 1.6, WH)


def i_dismantle_barrage(c):
    c.glow(16, 16, 16, RD, 0.7)
    for x, y, l, w in ((3, 12, 11, 1.9), (9, 8, 9, 1.6), (17, 9, 12, 2.2), (4, 21, 13, 2.2), (12, 17, 10, 1.7),
                       (19, 19, 11, 2.0), (8, 28, 12, 2.0), (17, 27.5, 12, 2.2), (22, 13.5, 7, 1.4), (3, 28, 5, 1.3)):
        c.slash(x, y, x + l * 0.84, y - l * 0.5, w)


def i_dismantle_grid(c):
    c.glow(16, 16, 16, RD, 0.7)
    for o in (8.5, 16, 23.5):
        c.slash(2.5, o + 2.2, 29.5, o - 2.2, 2.3)
    for o in (8.5, 16, 23.5):
        c.slash(o - 2.2, 2.5, o + 2.2, 29.5, 2.3)


def i_terrain_cut(c):
    c.glow(16, 12, 14, RD, 0.5)
    c.poly([(3, 13), (15.5, 13), (11, 29.5), (3, 29.5)], (118, 84, 58))
    c.poly([(3, 20), (13.5, 20), (11, 29.5), (3, 29.5)], (108, 110, 120))
    c.poly([(3, 10.5), (16.2, 10.5), (15.5, 13.5), (3, 13.5)], (96, 178, 74))
    c.poly([(19, 16), (29, 16), (29, 29.5), (15, 29.5)], (100, 70, 50))
    c.poly([(17.3, 23), (29, 23), (29, 29.5), (15, 29.5)], (92, 94, 104))
    c.poly([(19.8, 13.5), (29, 13.5), (29, 16.5), (19, 16.5)], (80, 156, 62))
    c.rect(5, 23, 7.5, 25, (84, 86, 96)); c.rect(22, 25.5, 25, 27.5, (70, 72, 82))
    c.slash(23, 1.5, 10, 30.5, 3.2)


def i_cleave(c):
    c.glow(16, 16, 15, RD, 0.7)
    c.figure(16, 3.5, 25, (70, 58, 82), dark=(44, 36, 56))
    c.slash(4, 6, 28, 26, 2.9)
    c.slash(28, 6, 4, 26, 2.9)
    c.spark(16, 16, 3, WH)


def i_cleave_charged(c):
    c.glow(16, 16, 17, RD, 1.0)
    c.ring(16, 16, 14.3, 14.3, 0.9, (255, 126, 96))
    c.figure(16, 3.5, 25, (70, 58, 82), dark=(44, 36, 56))
    for a, b, d, e in ((3.5, 8, 28.5, 23), (28.5, 8, 3.5, 23), (3, 16.5, 29, 14.5), (11, 2.5, 19.5, 29.5), (21.5, 2.5, 12.5, 29.5)):
        c.slash(a, b, d, e, 2.1)


def i_spider_web(c):
    c.glow(16, 16, 16, (220, 70, 70), 0.6)
    rs = (5.0, 9.5, 14.0)
    ang = [i * math.pi / 4 + 0.22 for i in range(8)]
    jit = (1.0, 0.9, 1.08, 0.95, 1.05, 0.88, 1.0, 1.1)
    for i, a in enumerate(ang):
        pts = [(16, 16)]
        for j, r in enumerate(rs):
            aa = a + (0.09 if (i + j) % 2 else -0.09)
            pts.append((16 + r * jit[(i + j) % 8] * math.cos(aa), 16 + r * jit[(i + j) % 8] * math.sin(aa)))
        c.line(pts, 1.3, (236, 232, 240))
    for j, r in enumerate(rs):
        pts = []
        for i, a in enumerate(ang + [ang[0]]):
            aa = a + (0.09 if (i % 8 + j) % 2 else -0.09)
            pts.append((16 + r * jit[(i % 8 + j) % 8] * math.cos(aa), 16 + r * jit[(i % 8 + j) % 8] * math.sin(aa)))
        c.line(pts, 0.8, (190, 186, 200))
    c.ell(16, 16, 2.6, 2.6, RD); c.ell(16, 16, 1.2, 1.2, WH)


def i_fuga(c):
    c.glow(18, 13, 16, OR, 0.95)
    c.flame(9.5, 27, 5, 9, sway=-2); c.flame(14.5, 22, 5, 9, sway=-2); c.flame(19.5, 17, 4.5, 8, sway=-2)
    c.fire_arrow(4.5, 27.5, 27.5, 4.5, 3.0)
    c.line([(4, 24.5), (7.5, 28)], 1.2, YE)
    c.spark(27.5, 4.5, 2.2, WH)


def i_fuga_scatter(c):
    c.glow(16, 14, 17, OR, 0.95)
    for x1, y1 in ((4.5, 9), (27.5, 9)):
        c.fire_arrow(16, 28.5, x1, y1, 2.2)
    c.fire_arrow(16, 28.5, 16, 2.5, 2.6)
    c.flame(16, 30, 9, 9)


def i_fire_blade(c):
    c.glow(16, 16, 16, OR, 0.95)
    c.flame(9, 20.5, 5, 9, sway=1.5); c.flame(16.5, 14.5, 5, 10, sway=1.5); c.flame(23.5, 9, 4.5, 8, sway=1.5)
    c.slash(3, 28.5, 29, 3.5, 6.4, core=OR, edge=RD)
    c.slash(5, 26.5, 27.5, 5, 2.4, core=WH, edge=YE)


def i_superior_reverse(c):
    c.glow(16, 16, 16, (220, 50, 70), 0.8)
    c.glow(16, 16, 11, GR, 0.9)
    c.ring(16, 16, 13.6, 13.6, 1.3, RD)
    for a in (45, 135, 225, 315):
        r = math.radians(a)
        c.poly([(16 + 13.5 * math.cos(r), 16 + 13.5 * math.sin(r)), (16 + 9 * math.cos(r + 0.25), 16 + 9 * math.sin(r + 0.25)),
                (16 + 9 * math.cos(r - 0.25), 16 + 9 * math.sin(r - 0.25))], BK)
    c.cross(16, 16, 9.8, 4.6, GRD)
    c.cross(16, 16, 9.0, 3.2, GR)
    c.cross(16, 16, 8.0, 1.2, WH)


def i_total_regen(c):
    c.glow(16, 16, 17, GR, 1.0)
    c.ring(16, 16, 14.2, 14.2, 1.0, GR)
    c.figure(16, 3.5, 25, (206, 255, 220), dark=(120, 220, 160))
    for x, y, s in ((5.5, 8, 2.6), (26.5, 11, 2.2), (6.5, 24, 2.0), (26, 25, 2.7)):
        c.cross(x, y, s, s * 0.75, WH)


def _shrine(c, y0=0.0, small=False):
    dkr, mid = (44, 26, 32), (74, 40, 46)
    c.poly([(8, 7.5 + y0), (11, 3 + y0), (21, 3 + y0), (24, 7.5 + y0)], mid)
    c.rect(14.5, 1.5 + y0, 17.5, 3.5 + y0, (236, 186, 64))
    c.poly([(1.5, 9 + y0), (6, 8 + y0), (26, 8 + y0), (30.5, 9 + y0), (27, 13.5 + y0), (5, 13.5 + y0)], dkr)
    c.poly([(1.5, 9 + y0), (0.8, 6.2 + y0), (6, 8.6 + y0)], dkr); c.poly([(30.5, 9 + y0), (31.2, 6.2 + y0), (26, 8.6 + y0)], dkr)
    c.line([(6, 8.6 + y0), (26, 8.6 + y0)], 0.6, (140, 60, 60))
    c.rect(5.5, 13.5 + y0, 9, 28, (112, 22, 30)); c.rect(23, 13.5 + y0, 26.5, 28, (84, 14, 22))
    c.rect(6, 13.5 + y0, 7, 28, (160, 40, 46))
    c.rect(3, 27.5, 29, 30, (52, 32, 38))
    c.rrect(9.5, 14 + y0, 22.5, 28, 3, (26, 0, 6))                      # boca
    c.ell(16, 23.5 + y0 / 2, 4.6, 3.6, (150, 14, 30))
    for x in (11.5, 14.5, 17.5, 20.5):
        c.poly([(x - 1.5, 14 + y0), (x + 1.5, 14 + y0), (x, 18.5 + y0)], WH)
        c.poly([(x - 1.5, 28), (x + 1.5, 28), (x, 24)], (226, 226, 236))


def i_malevolent_shrine(c):
    c.glow(16, 18, 17, RD, 0.9)
    _shrine(c)


def i_shrine_fuga(c):
    c.glow(16, 16, 18, OR, 1.0)
    for x, h, s in ((4.5, 20, -1.5), (11, 27, 1), (21, 28, -1), (27.5, 21, 1.5)):
        c.flame(x, 30, 9, h, sway=s)
    _shrine(c, 4.0)
    c.fire_arrow(16, 13, 16, 1, 2.2)


def i_true_form(c):
    c.glow(16, 16, 16, RD, 0.9)
    c.figure(16, 4, 24.5, (244, 214, 198), "arms4", (196, 150, 136))
    c.line([(12.5, 13.5), (19.5, 13.5)], 0.8, BK); c.line([(13, 16), (19, 16)], 0.8, BK)
    c.line([(14.3, 5.2), (17.7, 5.2)], 0.7, BK)
    c.ell(14.6, 7, 0.75, 0.6, RD); c.ell(17.4, 7, 0.75, 0.6, RD)
    c.ell(14.8, 8.6, 0.55, 0.45, RD); c.ell(17.2, 8.6, 0.55, 0.45, RD)
    for x, y in ((5.8, 4), (26.2, 4), (5.3, 21), (26.7, 21)):
        c.ell(x, y, 1.5, 1.5, (244, 214, 198))


def i_four_arm_combo(c):
    c.glow(16, 16, 17, RD, 0.9)
    for x, y in ((8, 8.5), (24, 8.5), (8, 23.5), (24, 23.5)):
        c.line([(x + (x - 16) * 0.6, y + (y - 16) * 0.6), (x, y)], 3.2, SKD)
        c.fist(x, y, 0.55)
    c.spark(16, 16, 7.5, RD); c.spark(16, 16, 5.5, YE); c.spark(16, 16, 2.8, WH)


def i_world_slash(c):
    s = Cv(c.n, c.k)
    s.glow(16, 16, 17, (90, 120, 255), 0.7)
    s.orb(16, 16, 12, (52, 120, 232), (12, 28, 90))
    for x, y, rx, ry in ((11, 11, 4.5, 3.2), (19, 13, 3.4, 4.4), (13, 20, 3.8, 2.6), (21.5, 21, 2.6, 2.2), (8.5, 16, 1.8, 2.6)):
        s.ell(x, y, rx, ry, (70, 178, 96))
    s.arc(16, 16, 12, 200, 290, 1.0, (190, 226, 255))
    arr = np.array(s.im)
    up = (s.xx + s.yy) < 32
    a1 = arr.copy(); a1[~up] = 0
    a2 = arr.copy(); a2[up] = 0
    sh = int(round(1.3 * c.k))
    c.im.alpha_composite(Image.fromarray(np.roll(a1, (-sh, -sh), (0, 1))))
    c.im.alpha_composite(Image.fromarray(np.roll(a2, (sh, sh), (0, 1))))
    c.d = ImageDraw.Draw(c.im)
    c.slash(0.5, 31.5, 31.5, 0.5, 3.6)
    c.spark(29.5, 2.5, 2.4, WH)


def i_king_leap(c):
    c.glow(22, 24, 14, RD, 0.8)
    c.arc(15.5, 27, 11, 185, 350, 1.3, (255, 126, 96), ry=20)
    c.ring(5, 27.5, 4, 1.4, 0.9, GY)
    c.ring(26, 27.5, 5.5, 1.9, 1.2, WH)
    for a, b in (((26, 27.5), (30.5, 30)), ((26, 27.5), (21, 30.3)), ((26, 27), (30, 24.5))):
        c.line([a, b], 0.8, BK)
    c.figure(17, 5.5, 14.5, (244, 214, 198), "up", (196, 150, 136))
    c.poly([(14.5, 5), (14.2, 2), (16, 3.6), (17, 1.5), (18, 3.6), (19.8, 2), (19.5, 5)], (236, 186, 64))


def i_grab_throw(c):
    c.glow(12, 20, 13, RD, 0.7)
    c.arc(17, 19, 12, 250, 345, 1.1, (255, 150, 120))
    c.rrect(5, 24, 12, 30, 1.5, SKD)
    c.ell(9.5, 21.5, 5.4, 5, SK)
    for (x0, y0), (x1, y1), (x2, y2) in (((6.5, 19), (4, 14.5), (6, 11.5)), ((9, 17.5), (9, 12), (11.5, 9.5)),
                                         ((12, 18.5), (14, 13.5), (16.5, 12)), ((14, 21.5), (17.5, 19), (19, 20.5))):
        c.line([(x0, y0), (x1, y1), (x2, y2)], 2.0, SK)
        c.ell(x2, y2, 0.8, 0.8, (30, 14, 20))
    c.line([(6, 22.5), (12.5, 23.5)], 0.6, SKD)
    c.figure(24.5, 3.5, 12.5, (224, 228, 240), "up")
    c.line([(20, 13), (21.5, 10.5)], 0.7, WH); c.line([(23.5, 18.5), (26, 17)], 0.7, WH)


def i_roar(c):
    c.glow(13, 16, 15, RD, 0.9)
    c.arc(12, 16, 12.5, -52, 52, 1.8, WH)
    c.arc(12, 16, 16, -44, 44, 1.5, (255, 150, 120))
    c.arc(12, 16, 19, -36, 36, 1.2, RD)
    c.ell(10.5, 16, 8.4, 11.5, (238, 190, 170))
    c.ell(10.5, 16, 7, 10, (40, 0, 8))
    c.ell(10.5, 19, 4.6, 5.4, (156, 16, 32))
    for x in (6.6, 10.5, 14.4):
        c.poly([(x - 1.7, 7.2), (x + 1.7, 7.2), (x, 12.5)], WH)
        c.poly([(x - 1.7, 24.8), (x + 1.7, 24.8), (x, 20)], (226, 226, 236))
    c.line([(3.5, 6), (7, 4)], 0.9, BK); c.line([(17.5, 6), (14, 4)], 0.9, BK)


ICONS = {n[2:]: f for n, f in list(globals().items()) if n.startswith("i_") and callable(f)}


# ================================================================ ícones de status 16x16
def s_infinity(c):
    c.glow(8, 8, 8, CYD, 0.8); c.lemn(8, 8, 6.2, 2.0, CYD, 1.6); c.lemn(8, 8, 6.2, 1.0, LB, 1.6)


def s_zone(c):
    c.glow(8, 8, 8, RD, 0.9)
    b = [(10.5, 1), (4.5, 8), (7.5, 8.2), (5, 15), (12, 7), (8.8, 6.8), (12.5, 1.5)]
    c.line(b + [b[0]], 1.5, RD); c.poly(b, BK)


def s_domain(c):
    c.glow(8, 8, 8, VI, 0.8)
    c.orb(8, 8, 5.4, (70, 40, 150), (8, 4, 24))
    c.arc(8, 8, 7, 0, 180, 1.0, LB, ry=2.6)
    c.spark(5.5, 5.5, 1.6, WH); c.ell(10, 7, 0.5, 0.5, WH)


def s_reinforce(c):
    c.glow(8, 9, 8, CYD, 0.8); c.flame(8, 15, 9, 14, (CYD, CY, WH), 1.0)


def s_amplification(c):
    c.glow(8, 9, 8, CYD, 0.7)
    c.poly([(8, 1), (12.5, 9), (3.5, 9)], (40, 120, 235)); c.orb(8, 10, 4.9, (60, 150, 245), (16, 50, 160))
    c.ell(6.3, 8.6, 1.1, 1.5, WH)


def s_simple_domain(c):
    c.glow(8, 10, 8, LB, 0.7); c.ring(8, 11, 6.8, 3, 1.2, LB); c.line([(8, 11), (8, 3)], 1.3, WH); c.ell(8, 3, 1.5, 1.5, WH)


def s_levitation(c):
    c.glow(8, 8, 8, LB, 0.6)
    for y, col in ((4.5, WH), (8.5, CY), (12.5, CYD)):
        c.line([(3.5, y + 2.5), (8, y - 1.5), (12.5, y + 2.5)], 1.6, col)


def s_awakened(c):
    c.glow(8, 8, 9, (170, 222, 255), 1.0); c.rays(8, 8, 2, 7.5, 8, 0.9, LB); c.spark(8, 8, 6.5, WH, 0.3)


def s_true_form(c):
    c.glow(8, 8, 8, RD, 0.8)
    c.rrect(2.5, 2, 13.5, 14.5, 3, (244, 214, 198))
    c.rect(2.5, 2, 13.5, 4, PK)
    c.line([(6, 4.6), (10, 4.6)], 0.7, BK); c.line([(3, 9.5), (5.2, 9.5)], 0.7, BK); c.line([(10.8, 9.5), (13, 9.5)], 0.7, BK)
    for x in (5.6, 10.4):
        c.ell(x, 6.8, 1.4, 0.9, RD); c.ell(x, 9, 1.0, 0.6, RD)
    c.line([(5.5, 12), (10.5, 12)], 0.9, (90, 20, 30))


def s_exhausted(c):
    c.rrect(1.5, 4.5, 13, 11.5, 1.2, GY); c.rect(13, 6.5, 14.5, 9.5, GY)
    c.rect(2.8, 5.8, 11.7, 10.2, (30, 32, 40)); c.rect(3.2, 6.2, 5.2, 9.8, RD)
    c.line([(7, 13.5), (9.5, 13.5)], 0.8, LB)


def s_surge(c):
    c.glow(8, 8, 8, RD, 0.9)
    c.poly([(8, 1), (14, 8), (10.3, 8), (10.3, 15), (5.7, 15), (5.7, 8), (2, 8)], RD)
    c.poly([(8, 3.2), (11.2, 7), (9, 7), (9, 13.8), (7, 13.8), (7, 7), (4.8, 7)], YE)


def s_paralyzed(c):
    c.glow(8, 8, 8, VI, 0.8); c.spiral(8, 8, 6.6, 2.2, 0.6, 1.3, VI); c.spiral(8, 8, 6.6, 2.2, 0.6, 0.5, WH)


STATUS = {n[2:]: f for n, f in list(globals().items()) if n.startswith("s_") and callable(f)}


def lock_icon():
    c = Cv(16, 8)
    c.arc(8, 6.5, 3.8, 180, 360, 1.5, GY); c.rect(4.2, 6.2, 5.7, 8.5, GY); c.rect(10.3, 6.2, 11.8, 8.5, GY)
    c.rrect(2.5, 7.8, 13.5, 15, 1.4, (214, 168, 60)); c.rect(2.5, 12.5, 13.5, 15, (164, 116, 36))
    c.rect(3.2, 8.4, 12.8, 9.2, (255, 226, 130))
    c.ell(8, 10.8, 1.3, 1.3, BK); c.rect(7.4, 11, 8.6, 13.4, BK)
    return finish(c)


def finger_icon():
    c = Cv(16, 8)
    c.glow(8, 8, 8, RDD, 0.7)
    c.finger(4.2, 12.6, 11.4, 4.2, 3.9)
    return finish(c)


def portrait_gojo_cv(n=32, k=4):
    c = Cv(n, k)
    c.rect(4, 26, 28, 32, (20, 24, 52))                              # gola alta do uniforme
    c.rrect(11.5, 22, 20.5, 28.5, 1.5, SKD)
    c.poly([(4, 32), (5.5, 26.5), (13, 24.5), (16, 28), (19, 24.5), (26.5, 26.5), (28, 32)], (26, 30, 66))
    c.line([(16, 28), (16, 32)], 0.6, (60, 70, 130))
    c.rrect(8.5, 7.5, 23.5, 25.5, 5, SK)                             # rosto
    c.poly([(19, 9), (23.5, 9), (23.5, 22), (20, 25.2)], (226, 182, 152))
    spikes = [(5.5, 15.5), (5, 9), (3, 6.5), (7, 5.5), (6.5, 2), (10.5, 3.5), (12.5, 0.5), (15, 3), (18.5, 0.3), (20, 3.4),
              (24.5, 1.2), (24.5, 5), (28.5, 5.5), (26.5, 9), (27.5, 15.5), (24, 12), (21, 9.5), (17.5, 11), (14, 9.2), (11, 11.2), (8, 10)]
    c.poly(spikes, (236, 242, 252))
    c.poly([(5.5, 15.5), (5, 9), (8, 10), (7.5, 13.5)], (188, 202, 226))
    c.poly([(27.5, 15.5), (26.5, 9), (24, 12)], (188, 202, 226))
    for a, b in (((10.5, 3.8), (12, 8.5)), ((15, 3.2), (15.5, 8.8)), ((20, 3.6), (19.5, 8.8)), ((24.2, 5.2), (22.5, 9.5))):
        c.line([a, b], 0.6, (190, 204, 228))
    c.rect(7.5, 12.5, 24.5, 17.6, (14, 14, 20))                      # venda
    c.rect(7.5, 12.5, 24.5, 13.3, (52, 54, 70))
    c.line([(9, 15.6), (23, 15.2)], 0.5, (40, 42, 56))
    c.line([(15.4, 18.6), (16, 20), (16.8, 20)], 0.6, SKD)           # nariz
    c.arc(16, 20.6, 4, 25, 155, 1.0, (120, 44, 50))                  # sorriso
    c.line([(12.3, 21.9), (11.6, 21.2)], 0.7, (120, 44, 50)); c.line([(19.7, 21.9), (20.4, 21.2)], 0.7, (120, 44, 50))
    return c


def portrait_sukuna_cv(n=32, k=4):
    c = Cv(n, k)
    c.rrect(11.5, 22, 20.5, 28.5, 1.5, SKD)
    c.poly([(3.5, 32), (5.5, 26.5), (13, 24.5), (16, 30), (19, 24.5), (26.5, 26.5), (28.5, 32)], (232, 232, 238))
    c.poly([(13, 24.5), (16, 30), (15, 32), (10.5, 32)], (190, 192, 204))
    c.line([(12, 25), (15.5, 31.5)], 0.7, (20, 16, 24)); c.line([(20, 25), (16.5, 31.5)], 0.7, (20, 16, 24))
    c.rrect(8.5, 7, 23.5, 25.5, 5, SK)
    c.poly([(19, 9), (23.5, 9), (23.5, 22), (20, 25.2)], (226, 182, 152))
    hair = [(7, 13.5), (6.5, 8), (3.5, 4.5), (8, 4.8), (8.5, 1), (12, 3.6), (14.5, 0.3), (16.5, 3.4), (20, 0.5), (21, 3.8),
            (25.5, 2), (24.5, 6), (28.5, 6.5), (25.5, 9), (25.5, 13.5), (23, 9.8), (19.5, 8.2), (16, 9.4), (12.5, 8.2), (9, 9.8)]
    c.poly(hair, PK)
    c.poly([(7, 13.5), (6.5, 8), (9, 9.8)], PKD); c.poly([(25.5, 13.5), (25.5, 9), (23, 9.8)], PKD)
    for a, b in (((12, 3.8), (12.6, 7.8)), ((16.5, 3.6), (16.2, 8.8)), ((21, 4), (19.8, 7.8))):
        c.line([a, b], 0.6, PKD)
    c.line([(12.5, 10.2), (19.5, 10.2)], 0.9, BK); c.line([(14, 11.8), (18, 11.8)], 0.8, BK)        # marcas da testa
    c.line([(16, 15.5), (16, 18.2)], 0.8, BK)                                                      # nariz
    c.line([(8.8, 17.5), (12, 18.6)], 0.9, BK); c.line([(23.2, 17.5), (20, 18.6)], 0.9, BK)          # bochechas
    c.line([(8.8, 19.6), (11.5, 20.4)], 0.8, BK); c.line([(23.2, 19.6), (20.5, 20.4)], 0.8, BK)
    c.line([(14.5, 24.6), (17.5, 24.6)], 0.8, BK)                                                  # queixo
    for x, s in ((12.2, 1), (19.8, -1)):                                                           # 4 olhos vermelhos
        c.poly([(x - 2.2, 13.6 + s * 0.5), (x, 12.8), (x + 2.2, 13.6 - s * 0.5), (x, 14.8)], (250, 240, 240))
        c.ell(x, 13.8, 1.0, 1.0, RD); c.ell(x, 13.8, 0.4, 0.8, BK)
        c.line([(x - 2.4, 13.2 + s * 0.6), (x + 2.4, 13.2 - s * 0.6)], 0.6, BK)
        c.poly([(x - 1.7, 16.2 + s * 0.3), (x, 15.7), (x + 1.7, 16.2 - s * 0.3), (x, 16.9)], RD)
        c.ell(x, 16.3, 0.35, 0.5, BK)
    c.rrect(12.2, 20.4, 19.8, 23.2, 1.0, (60, 10, 18))                                             # sorriso com dentes
    c.rect(12.8, 20.9, 19.2, 22.3, WH)
    for x in (14.4, 16, 17.6):
        c.line([(x, 20.9), (x, 22.3)], 0.4, (120, 120, 130))
    c.line([(11.6, 20.2), (12.4, 21)], 0.7, BK); c.line([(20.4, 20.2), (19.6, 21)], 0.7, BK)
    return c


def wheel_bg(n=256):
    yy, xx = np.mgrid[0:n, 0:n]
    dx, dy = xx - (n - 1) / 2.0, yy - (n - 1) / 2.0
    r = np.hypot(dx, dy)
    th = np.arctan2(dy, dx)
    a = np.zeros((n, n, 4), float)
    r0, r1 = 52.0, 124.0
    band = (r >= r0) & (r <= r1)
    t = np.clip((r - r0) / (r1 - r0), 0, 1)
    base = np.stack([14 + 22 * t, 16 + 26 * t, 30 + 44 * t], -1)
    a[..., :3] = base
    alpha = np.where(band, 150 + 40 * np.sin(t * math.pi), 0.0)
    seg = (th + math.pi / 12) % (math.pi / 6)                       # 12 fatias (slots do loadout)
    dist = np.minimum(seg, math.pi / 6 - seg) * r                    # distância ao raio divisor (px)
    notch = band & (dist < 1.2)
    alpha = np.where(notch, 40, alpha)
    a[notch, :3] = (4, 4, 10)
    lite = band & (dist >= 1.2) & (dist < 2.4)
    a[lite, :3] = a[lite, :3] * 1.6 + 14
    for rr, wd, col, al in ((r0, 2.0, (120, 200, 255), 230), (r1, 2.0, (170, 120, 255), 230), (r0 + 6, 0.8, (90, 110, 170), 150), (r1 - 6, 0.8, (90, 110, 170), 150)):
        m = np.abs(r - rr) < wd
        a[m, :3] = col
        alpha = np.where(m, al, alpha)
    tick = (np.abs(r - (r1 + 0)) < 5) & (((th + math.pi / 12 + math.pi / 12) % (math.pi / 6)) * r < 2.2) & (r > r1 - 5)
    a[tick, :3] = (255, 255, 255)
    alpha = np.where(tick, 240, alpha)
    entalhe = (r > r1) & (r < r1 + 4) & (dist < 3.0)                 # entalhes externos
    a[entalhe, :3] = (200, 170, 255)
    alpha = np.where(entalhe, 220, alpha)
    hub = r < r0 - 8                                                  # miolo translúcido
    a[hub, :3] = (8, 8, 18)
    alpha = np.where(hub, 110 * (1 - (r / (r0 - 8)) ** 3 * 0.5), alpha)
    hubring = np.abs(r - (r0 - 8)) < 1.0
    a[hubring, :3] = (70, 90, 150)
    alpha = np.where(hubring, 180, alpha)
    a[..., 3] = alpha
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))


def mod_icon(n=128):
    yy, xx = np.mgrid[0:n, 0:n]
    a = np.zeros((n, n, 4), float)
    left = xx < (n / 2.0 + (yy - n / 2.0) * -0.12)
    d = np.hypot(xx - n / 2.0, yy - n / 2.0) / (n * 0.72)
    blue = np.stack([18 + 40 * (1 - d), 44 + 90 * (1 - d), 120 + 135 * (1 - d)], -1)
    red = np.stack([120 + 135 * (1 - d), 12 + 40 * (1 - d), 26 + 40 * (1 - d)], -1)
    a[..., :3] = np.where(left[..., None], blue, red)
    a[..., :3] *= (1.0 + 0.06 * (((xx // 4) + (yy // 4)) % 2))[..., None]
    a[..., 3] = 255
    bg = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    g = finish(portrait_gojo_cv()).resize((96, 96), Image.NEAREST)
    s = finish(portrait_sukuna_cv()).resize((96, 96), Image.NEAREST)
    ga = np.array(g); sa = np.array(s)
    cut = 48
    ga[:, cut:, 3] = 0
    sa[:, :cut, 3] = 0
    bg.alpha_composite(Image.fromarray(ga), (16, 12))
    bg.alpha_composite(Image.fromarray(sa), (16, 12))
    c = Cv(n, 1)
    c.im = bg
    c.d = ImageDraw.Draw(bg)
    zig = [(66, 0), (61, 20), (67, 38), (60, 58), (66, 78), (61, 98), (65, 128)]
    c.line(zig, 5, (90, 30, 170)); c.line(zig, 2.6, VI); c.line(zig, 1.0, WH)
    c.rect(0, 108, n, n, (10, 8, 16))
    c.rect(0, 108, n, 110, (176, 92, 255))
    c.text(38, 112, "JJK", WH, (90, 30, 170), 3.0)
    c.spark(104, 119, 6, RD); c.spark(24, 119, 6, CY)
    im = c.im.resize((n, n), Image.BOX)
    b = np.array(im)
    edge = (xx < 3) | (yy < 3) | (xx >= n - 3) | (yy >= n - 3)
    b[edge] = (10, 8, 16, 255)
    for cx, cy in ((0, 0), (n - 1, 0), (0, n - 1), (n - 1, n - 1)):
        m = np.hypot(xx - cx, yy - cy) < 5
        b[m] = (0, 0, 0, 0)
    return Image.fromarray(b)


def main():
    with open(os.path.join(ROOT, "tools", "techniques.json"), encoding="utf-8") as f:
        techs = json.load(f)["techniques"]
    os.makedirs(os.path.join(GUI, "technique"), exist_ok=True)
    os.makedirs(os.path.join(GUI, "status"), exist_ok=True)
    missing = [t["id"] for t in techs if t["id"] not in ICONS]
    if missing:
        raise SystemExit("ícones sem desenho: %s" % missing)
    for t in techs:
        c = Cv(32, 4)
        ICONS[t["id"]](c)
        finish(c, t["owner"]).save(os.path.join(GUI, "technique", t["id"] + ".png"))
    for name in STATUS_ICONS:
        c = Cv(16, 8)
        STATUS[name](c)
        finish(c).save(os.path.join(GUI, "status", name + ".png"))
    lock_icon().save(os.path.join(GUI, "lock.png"))
    finger_icon().save(os.path.join(GUI, "finger.png"))
    wheel_bg().save(os.path.join(GUI, "wheel_bg.png"))
    finish(portrait_gojo_cv(), "GOJO").save(os.path.join(GUI, "portrait_gojo.png"))
    finish(portrait_sukuna_cv(), "SUKUNA").save(os.path.join(GUI, "portrait_sukuna.png"))
    mod_icon().save(os.path.join(ASSETS, "icon.png"))
    print("gen_icons: %d ícones de técnica, %d de status, lock, finger, wheel_bg, 2 retratos, icon.png" % (len(techs), len(STATUS_ICONS)))


if __name__ == "__main__":
    main()
