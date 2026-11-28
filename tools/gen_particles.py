#!/usr/bin/env python3
"""Gera os sprites de partícula (textures/particle/<nome>_<n>.png) e particles/<nome>.json do mod jjk.
Cada partícula é um campo procedural (numpy) renderizado com supersampling e alpha quantizado (pixel art).
Uso: python3 tools/gen_particles.py
"""
import json
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "jjk")
TEX = os.path.join(ASSETS, "textures", "particle")
DEF = os.path.join(ASSETS, "particles")
SS = 6

PARTICLES = ["blue", "red", "purple", "void_star", "shrine_slash", "shrine_blood", "fuga_flame", "black_flash",
             "energy", "heal", "infinity", "slash", "simple_domain", "amplification", "veil", "sense", "impact", "awaken"]


def soft(d, edge, w=0.12):
    return np.clip((edge - d) / w, 0, 1)


class L:
    def __init__(self, n):
        self.n = n
        m = n * SS
        yy, xx = np.mgrid[0:m, 0:m]
        self.u = (xx + 0.5) / m * 2 - 1
        self.v = (yy + 0.5) / m * 2 - 1
        self.r = np.hypot(self.u, self.v)
        self.th = np.arctan2(self.v, self.u)
        self.rgb = np.zeros((m, m, 3))
        self.a = np.zeros((m, m))

    def add(self, col, alpha):
        alpha = np.clip(alpha, 0, 1)
        col = np.array(col, float) if not isinstance(col, np.ndarray) else col
        oa = alpha + self.a * (1 - alpha)
        num = col * alpha[..., None] + self.rgb * (self.a * (1 - alpha))[..., None]
        self.rgb = np.where(oa[..., None] > 1e-6, num / np.maximum(oa, 1e-6)[..., None], 0)
        self.a = oa
        return self

    def img(self, levels=5):
        n = self.n
        pa = self.a.reshape(n, SS, n, SS).mean((1, 3))
        prgb = (self.rgb * self.a[..., None]).reshape(n, SS, n, SS, 3).mean((1, 3))
        rgb = np.where(pa[..., None] > 1e-6, prgb / np.maximum(pa, 1e-6)[..., None], 0)
        qa = np.round(np.clip(pa * 1.25, 0, 1) * levels) / levels
        out = np.zeros((n, n, 4), np.uint8)
        out[..., :3] = np.clip(rgb, 0, 255)
        out[..., 3] = (qa * 255).astype(np.uint8)
        return Image.fromarray(out)

    # campos úteis
    def star4(self, size, rot=0.0):
        c, s = math.cos(rot), math.sin(rot)
        u = self.u * c + self.v * s
        v = -self.u * s + self.v * c
        return np.sqrt(np.abs(u)) + np.sqrt(np.abs(v)), math.sqrt(size)

    def seg(self, ang, length, width, taper=2.0, ox=0.0, oy=0.0):
        c, s = math.cos(ang), math.sin(ang)
        u, v = self.u - ox, self.v - oy
        along = u * c + v * s
        d = np.abs(-u * s + v * c)
        w = width * np.clip(1 - np.abs(along / length) ** taper, 0, 1)
        return soft(d, w, 0.08) * (np.abs(along) < length)


def p_blue(f, n):
    l = L(16)
    k = 1.0 - 0.18 * f
    arms = 0.5 + 0.5 * np.cos(3 * l.th + 9 * l.r - f * 1.6)
    l.add((30, 110, 235), soft(l.r, 0.95 * k, 0.5) * 0.55)
    l.add((70, 225, 255), soft(l.r, 0.9 * k, 0.2) * arms * (l.r > 0.25))
    l.add((90, 235, 255), soft(l.r, 0.5 * k, 0.2))
    l.add((255, 255, 255), soft(l.r, 0.26 * k, 0.14))
    return l


def p_red(f, n):
    l = L(16)
    k = (0.75, 1.0, 0.8, 0.5)[f]
    st, sz = l.star4(0.95 * k, 0.0)
    st2, sz2 = l.star4(0.6 * k, math.pi / 4)
    l.add((150, 8, 30), soft(l.r, 0.75 * k, 0.5) * 0.5)
    l.add((236, 42, 56), soft(st, sz, 0.14))
    l.add((255, 120, 70), soft(st2, sz2, 0.14))
    l.add((255, 232, 150), soft(l.r, 0.24 * k, 0.12))
    l.add((255, 255, 255), soft(l.r, 0.12 * k, 0.08))
    return l


def p_purple(f, n):
    l = L(16)
    k = (0.85, 1.0, 0.92, 0.78)[f]
    l.add((86, 32, 172), soft(l.r, 1.0 * k, 0.55) * 0.6)
    l.add((176, 92, 255), soft(l.r, 0.72 * k, 0.22))
    swirl = 0.5 + 0.5 * np.cos(2 * l.th - 7 * l.r + f * 1.5)
    l.add((226, 190, 255), soft(l.r, 0.62 * k, 0.15) * swirl * 0.8)
    l.add((255, 255, 255), soft(l.r, 0.38 * k, 0.16))
    return l


def p_void_star(f, n):
    l = L(16)
    k = (0.35, 0.7, 1.0, 0.65, 0.3)[f]
    st, sz = l.star4(1.0 * k)
    l.add((120, 90, 255), soft(l.r, 0.6 * k, 0.5) * 0.5)
    l.add((190, 215, 255), soft(st, sz, 0.12))
    l.add((255, 255, 255), soft(st, sz * 0.72, 0.1))
    return l


def p_shrine_slash(f, n):
    l = L(16)
    ln, wd = ((0.45, 0.16), (1.25, 0.2), (1.25, 0.08))[f]
    a = -math.pi / 4
    l.add((236, 42, 56), l.seg(a, ln, wd * 1.9) * (0.9 if f < 2 else 0.6))
    l.add((255, 255, 255), l.seg(a, ln * 0.95, wd) * (1.0 if f < 2 else 0.7))
    return l


def p_shrine_blood(f, n):
    l = L(8)
    if f < 2:
        cy = 0.25
        bulb = np.hypot(l.u, l.v - cy)
        tail = np.abs(l.u) < 0.5 * np.clip((l.v + 0.9 - 0.2 * f) / (cy + 0.9), 0, 1)
        m = np.maximum(soft(bulb, 0.52, 0.1), (tail & (l.v < cy) & (l.v > -0.9 + 0.2 * f)).astype(float))
        l.add((96, 6, 18), m)
        l.add((150, 14, 30), soft(np.hypot(l.u + 0.12, l.v - cy + 0.1), 0.26, 0.1))
        l.add((230, 90, 100), soft(np.hypot(l.u + 0.2, l.v - cy + 0.18), 0.1, 0.06))
    else:
        l.add((96, 6, 18), soft(np.hypot(l.u, (l.v - 0.55) * 2.6), 0.9, 0.12))
        l.add((150, 14, 30), soft(np.hypot(l.u + 0.1, (l.v - 0.5) * 3.2), 0.5, 0.12))
    return l


def p_fuga_flame(f, n):
    l = L(16)
    t = f / 5.0
    wob = 0.12 * np.sin(l.v * 5 + f * 1.7)
    u = l.u + wob * (1 - (l.v + 1) / 2)
    # gota de chama: larga embaixo, ponta em cima
    w = 0.72 * np.clip((l.v + 1.0) / 1.5, 0, 1) ** 0.75 * (1 - 0.25 * t)
    body = soft(np.abs(u), w, 0.14) * soft(l.v, 0.82, 0.14) * soft(np.hypot(u, l.v - 0.3), 0.85, 0.2)
    if f <= 3:
        outer = ((255, 140, 28), (250, 100, 24), (232, 52, 30), (176, 28, 30))[f]
        mid = ((255, 208, 80), (255, 160, 44), (255, 110, 36), (226, 70, 40))[f]
        l.add(outer, body)
        l.add(mid, soft(np.abs(u), w * 0.6, 0.12) * soft(np.hypot(u, l.v - 0.4), 0.5, 0.15))
        if f < 3:
            l.add((255, 250, 200), soft(np.hypot(u, l.v - 0.45), 0.26 - 0.06 * f, 0.1))
    else:
        g = (70, 60, 62) if f == 4 else (46, 42, 46)
        puff = np.maximum(soft(np.hypot(l.u - 0.2, l.v + 0.1), 0.55, 0.25), soft(np.hypot(l.u + 0.25, l.v - 0.25), 0.5, 0.25))
        l.add(g, puff * (0.8 if f == 4 else 0.5))
        if f == 4:
            l.add((150, 40, 30), soft(np.hypot(l.u, l.v - 0.3), 0.22, 0.2) * 0.7)
    return l


def p_black_flash(f, n):
    l = L(16)
    rng = np.random.RandomState(40 + f)
    pts = [(-0.85, rng.uniform(-0.5, 0.5))]
    for i in range(1, 5):
        pts.append((-0.85 + i * 0.425, rng.uniform(-0.7, 0.7)))
    red = np.zeros_like(l.r)
    blk = np.zeros_like(l.r)
    for (x0, y0), (x1, y1) in zip(pts[:-1], pts[1:]):
        dx, dy = x1 - x0, y1 - y0
        ln2 = dx * dx + dy * dy
        t = np.clip(((l.u - x0) * dx + (l.v - y0) * dy) / ln2, 0, 1)
        d = np.hypot(l.u - (x0 + dx * t), l.v - (y0 + dy * t))
        red = np.maximum(red, soft(d, 0.26, 0.08))
        blk = np.maximum(blk, soft(d, 0.12, 0.06))
    if f % 2 == 1:  # ramificação
        d = np.abs(l.u * 0.7 + l.v * 0.7) + (np.abs(l.u * 0.7 - l.v * 0.7) > 0.6) * 9
        red = np.maximum(red, soft(d, 0.2, 0.08)); blk = np.maximum(blk, soft(d, 0.08, 0.05))
    l.add((120, 8, 24), soft(l.r, 0.9, 0.6) * 0.35)
    l.add((240, 36, 50), red)
    l.add((10, 6, 12), blk)
    return l


def p_energy(f, n):
    l = L(16)
    wob = 0.18 * np.sin(l.v * 4.2 + f * 1.57)
    u = l.u + wob
    w = 0.55 * np.clip((l.v + 1.0) / 1.6, 0, 1) ** 0.9
    body = soft(np.abs(u), w, 0.16) * soft(l.v, 0.85, 0.2)
    l.add((40, 30, 120), body * 0.9)
    l.add((90, 70, 220), soft(np.abs(u), w * 0.55, 0.12) * soft(l.v, 0.7, 0.2))
    l.add((170, 150, 255), soft(np.hypot(u, l.v - 0.35), 0.2, 0.12))
    return l


def p_heal(f, n):
    l = L(8)
    k = (0.6, 1.0, 0.8, 0.45)[f]
    plus = np.maximum(soft(np.abs(l.u), 0.2, 0.1) * soft(np.abs(l.v), 0.85 * k, 0.12), soft(np.abs(l.v), 0.2, 0.1) * soft(np.abs(l.u), 0.85 * k, 0.12))
    l.add((60, 200, 120), soft(l.r, 0.8 * k, 0.5) * 0.45)
    l.add((150, 255, 180), plus)
    l.add((255, 255, 255), soft(l.r, 0.28 * k, 0.12))
    return l


def p_infinity(f, n):
    l = L(16)
    k = (0.7, 0.85, 1.0, 0.85)[f]
    hexd = np.maximum(np.abs(l.u) * 0.866 + np.abs(l.v) * 0.5, np.abs(l.v))
    l.add((120, 200, 255), soft(np.abs(hexd - 0.72 * k), 0.2, 0.12) * 0.55)
    l.add((180, 232, 255), soft(np.abs(hexd - 0.72 * k), 0.1, 0.06))
    l.add((255, 255, 255), soft(np.abs(hexd - 0.72 * k), 0.035, 0.04) * (np.cos(6 * l.th) > 0.2))
    l.add((150, 215, 255), soft(l.r, 0.12, 0.1) * (0.4 + 0.2 * f))
    return l


def p_slash(f, n):
    l = L(16)
    ln, wd = ((0.6, 0.2), (1.2, 0.17), (1.2, 0.07))[f]
    l.add((170, 190, 220), l.seg(0.0, ln, wd * 1.8) * 0.7)
    l.add((255, 255, 255), l.seg(0.0, ln * 0.96, wd))
    return l


def p_simple_domain(f, n):
    l = L(8)
    k = (0.7, 1.0, 0.8)[f]
    l.add((110, 190, 255), soft(l.r, 0.85 * k, 0.5) * 0.6)
    l.add((180, 232, 255), soft(l.r, 0.45 * k, 0.15))
    l.add((255, 255, 255), soft(l.r, 0.2 * k, 0.1))
    return l


def p_amplification(f, n):
    l = L(16)
    if f < 3:
        k = (0.7, 0.85, 0.95)[f]
        sq = 1.0 + (0.12, -0.1, 0.06)[f]
        r = np.hypot(l.u * sq, l.v / sq)
        l.add((40, 110, 230), soft(r, k, 0.1) * 0.55)
        l.add((90, 170, 255), soft(np.abs(r - k * 0.88), 0.11, 0.06))
        l.add((225, 245, 255), soft(np.hypot(l.u + 0.3 * k, l.v + 0.34 * k), 0.17, 0.08))
        l.add((170, 220, 255), soft(np.hypot(l.u - 0.28 * k, l.v - 0.3 * k), 0.09, 0.06) * 0.8)
    else:
        for i in range(7):  # estouro: gotas em anel
            a = i * 2 * math.pi / 7 + 0.3
            l.add((90, 170, 255), soft(np.hypot(l.u - 0.78 * math.cos(a), l.v - 0.78 * math.sin(a)), 0.13, 0.08))
        l.add((200, 235, 255), soft(np.abs(l.r - 0.45), 0.05, 0.06) * 0.5)
    return l


def p_veil(f, n):
    l = L(8)
    cy = 0.35
    stretch = (1.0, 1.25, 1.5)[f]
    bulb = np.hypot(l.u, l.v - cy)
    top = cy - 0.9 * stretch
    tail = (np.abs(l.u) < 0.45 * np.clip((l.v - top) / (cy - top), 0, 1)) & (l.v < cy) & (l.v > top)
    l.add((12, 8, 20), np.maximum(soft(bulb, 0.5, 0.1), tail.astype(float)))
    l.add((60, 44, 110), soft(np.hypot(l.u + 0.16, l.v - cy + 0.12), 0.16, 0.08))
    return l


def p_sense(f, n):
    l = L(8)
    k = (0.4, 0.7, 1.0, 0.7)[f]
    l.add((200, 215, 255), soft(np.abs(l.r - 0.8 * k), 0.13, 0.1) * (0.9 - 0.15 * f))
    l.add((255, 255, 255), soft(l.r, 0.36, 0.14))
    return l


def p_impact(f, n):
    l = L(8)
    rng = np.random.RandomState(7 + f * 13)
    cols = (((132, 124, 116), (88, 82, 78)), ((122, 96, 66), (84, 62, 42)), ((150, 150, 158), (96, 98, 108)), ((110, 104, 98), (70, 64, 62)))[f]
    ang = rng.uniform(0, math.pi)
    c, s = math.cos(ang), math.sin(ang)
    u = l.u * c + l.v * s
    v = -l.u * s + l.v * c
    sx, sy = rng.uniform(0.5, 0.8), rng.uniform(0.35, 0.6)
    shard = np.abs(u) / sx + np.abs(v) / sy + 0.25 * np.sign(u) * v
    l.add(cols[1], soft(shard, 1.0, 0.12))
    l.add(cols[0], soft(shard + 0.5 * (u + v), 0.75, 0.12))
    l.add((220, 216, 210), soft(np.hypot(u + 0.25, v + 0.15), 0.12, 0.08) * 0.8)
    return l


def p_awaken(f, n):
    l = L(8)
    k = (0.55, 1.0, 0.75, 0.45)[f]
    st, sz = l.star4(1.0 * k, (0.0, 0.0, math.pi / 4, 0.0)[f])
    l.add((110, 190, 255), soft(l.r, 0.75 * k, 0.5) * 0.55)
    l.add((200, 235, 255), soft(st, sz, 0.14))
    l.add((255, 255, 255), soft(st, sz * 0.7, 0.1))
    return l


FRAMES = {"blue": 4, "red": 4, "purple": 4, "void_star": 5, "shrine_slash": 3, "shrine_blood": 3, "fuga_flame": 6,
          "black_flash": 4, "energy": 4, "heal": 4, "infinity": 4, "slash": 3, "simple_domain": 3, "amplification": 4,
          "veil": 3, "sense": 4, "impact": 4, "awaken": 4}


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(DEF, exist_ok=True)
    total = 0
    for name in PARTICLES:
        fn = globals()["p_" + name]
        n = FRAMES[name]
        for f in range(n):
            fn(f, n).img().save(os.path.join(TEX, "%s_%d.png" % (name, f)))
            total += 1
        with open(os.path.join(DEF, name + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"textures": ["jjk:%s_%d" % (name, f) for f in range(n)]}, fh, indent=2)
            fh.write("\n")
    print("gen_particles: %d partículas, %d sprites" % (len(PARTICLES), total))


if __name__ == "__main__":
    main()
