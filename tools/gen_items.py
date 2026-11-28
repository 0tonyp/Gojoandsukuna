#!/usr/bin/env python3
"""Gera texturas 16x16 dos itens (textures/item/<nome>.png) + items/<nome>.json + models/item/<nome>.json.
Uso: python3 tools/gen_items.py
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_icons import ASSETS, BK, RD, WH, Cv, finish  # noqa: E402

ITEMS = ["gojo_blindfold", "sukuna_finger", "purification_talisman", "gojo_spawn_egg", "sukuna_spawn_egg", "training_dummy"]


def t_gojo_blindfold(c):
    # faixa preta dobrada em Z com uma ponta solta
    c.poly([(1.5, 5.5), (11.5, 3), (14.5, 6), (4.5, 9)], (34, 34, 44))
    c.poly([(1.5, 5.5), (11.5, 3), (12, 4.2), (2.2, 6.8)], (78, 80, 100))
    c.poly([(4.5, 9), (14.5, 6), (13.5, 10.2), (3.5, 13)], (18, 18, 26))
    c.poly([(4.5, 9), (14.5, 6), (14.2, 7.2), (4.3, 10.2)], (46, 46, 60))
    c.poly([(9.5, 10.6), (13.5, 9.6), (12.6, 14.8), (10.6, 13.4), (9.2, 14.6)], (30, 30, 40))
    c.line([(10.3, 11.4), (12.6, 10.8)], 0.5, (80, 82, 104))
    c.line([(3.2, 7.6), (12.4, 5.2)], 0.4, (10, 10, 16))
    c.line([(5, 11.4), (12.8, 9.2)], 0.4, (60, 62, 80))


def t_sukuna_finger(c):
    c.glow(8, 8, 8, (120, 10, 30), 0.5)
    c.finger(4.0, 13.0, 11.6, 3.8, 4.4)
    c.line([(3.2, 11.2), (6.2, 13.6)], 0.5, (150, 30, 30))   # caligrafia no selo


def t_purification_talisman(c):
    c.poly([(5, 1), (12.2, 2), (11, 15), (3.8, 14)], (238, 226, 190))
    c.poly([(10.6, 1.8), (12.2, 2), (11, 15), (9.6, 14.8)], (204, 188, 146))
    c.poly([(5, 1), (12.2, 2), (12.05, 3.4), (4.9, 2.4)], (200, 40, 40))
    red = (196, 30, 30)
    c.line([(8.2, 4.2), (7.6, 12.6)], 1.0, red)
    c.line([(6, 5.6), (10.4, 6.2)], 0.9, red)
    c.line([(5.8, 8.2), (10, 8.8)], 0.8, red)
    c.line([(6.2, 10.4), (7.4, 9.6), (9.4, 11.4)], 0.8, red)
    c.ring(7.4, 13.2, 1.1, 1.1, 0.5, red)
    c.line([(5.4, 3.6), (5.0, 12.6)], 0.4, (255, 248, 226))


def t_training_dummy(c):
    straw, straw_d, straw_l = (222, 190, 104), (176, 140, 66), (244, 220, 140)
    wood, rope = (116, 82, 46), (112, 70, 36)
    c.rect(7.1, 11, 8.9, 15, wood)
    c.rect(4.2, 14.4, 11.8, 15.6, (92, 62, 34))
    c.line([(2.6, 7.6), (13.4, 7.6)], 2.2, straw)
    c.line([(2.6, 8.2), (13.4, 8.2)], 0.7, straw_d)
    c.rrect(5.3, 5.8, 10.7, 12.6, 1.3, straw)
    c.rect(8.6, 6, 10.7, 12.4, straw_d)
    c.ell(8, 3.4, 2.7, 2.7, straw)
    c.ell(7.2, 2.7, 1.2, 1.2, straw_l)
    for x in (6.2, 7.6, 9.2):
        c.line([(x, 6.6), (x - 0.3, 12)], 0.35, straw_d)
    c.rect(5.6, 5.5, 10.4, 6.4, rope)
    c.rect(5.3, 10.2, 10.7, 11, rope)
    c.rect(1.9, 6.6, 2.9, 8.6, rope); c.rect(13.1, 6.6, 14.1, 8.6, rope)
    for x in (6.9, 9.1):                      # olhos em X
        c.line([(x - 0.45, 2.9), (x + 0.45, 3.8)], 0.35, BK)
        c.line([(x + 0.45, 2.9), (x - 0.45, 3.8)], 0.35, BK)
    c.ring(8, 9, 1.5, 1.5, 0.45, RD)          # alvo no peito
    c.ell(8, 9, 0.5, 0.5, RD)


def _egg(c, base, dark, deco):
    cx, cy, ry = 8.0, 8.6, 6.6
    ny = (c.yy - cy) / ry
    rx = 5.1 + 0.9 * ny                         # mais estreito em cima
    nx = (c.xx - cx) / rx
    d2 = nx * nx + ny * ny
    mask = (d2 <= 1).astype(float)
    nz = np.sqrt(np.clip(1 - d2, 0, 1))
    lam = np.clip(-0.45 * nx - 0.55 * ny + 0.7 * nz, 0, 1)
    lam = np.round(lam * 5) / 5
    b, dk = np.array(base, float), np.array(dark, float)
    rgb = dk + (b - dk) * lam[..., None]
    c.over(rgb, mask)
    deco(c, mask, lam)
    c.over(WH, mask * (np.hypot(c.xx - 6.0, c.yy - 5.2) < 1.0) * 0.9)   # brilho


def t_gojo_spawn_egg(c):
    def deco(c, mask, lam):
        shade = (0.55 + 0.45 * lam)[..., None]
        blue = np.array((60, 170, 255), float) * shade
        spots = np.zeros_like(mask)
        for x, y, r in ((5.2, 11.4, 1.5), (10.6, 11.8, 1.3), (8.2, 13.4, 1.1), (10.8, 3.9, 1.0), (6.4, 3.4, 0.8)):
            spots = np.maximum(spots, (np.hypot(c.xx - x, c.yy - y) < r).astype(float))
        c.over(blue, mask * spots)
        band = ((c.yy > 6.6 + 0.08 * (c.xx - 8)) & (c.yy < 9.2 + 0.08 * (c.xx - 8))).astype(float)   # venda preta
        c.over(np.array((22, 22, 30), float) * (0.7 + 0.6 * lam)[..., None], mask * band)
        hi = ((c.yy > 6.6 + 0.08 * (c.xx - 8)) & (c.yy < 7.2 + 0.08 * (c.xx - 8))).astype(float)
        c.over((70, 72, 92), mask * hi)
    _egg(c, (244, 248, 255), (150, 170, 210), deco)


def t_sukuna_spawn_egg(c):
    def deco(c, mask, lam):
        blk = np.array((20, 14, 22), float) * (0.8 + 0.5 * lam)[..., None]
        marks = np.zeros_like(mask)
        for y0, y1, x0, x1 in ((4.4, 5.3, 5.8, 10.2), (6.0, 6.7, 6.8, 9.2), (11.0, 11.9, 3.5, 6.4), (11.0, 11.9, 9.6, 12.5),
                               (12.8, 13.5, 4.4, 6.8), (12.8, 13.5, 9.2, 11.6), (13.6, 14.4, 7.2, 8.8)):
            marks = np.maximum(marks, ((c.yy > y0) & (c.yy < y1) & (c.xx > x0) & (c.xx < x1)).astype(float))
        c.over(blk, mask * marks)
        eyes = np.zeros_like(mask)
        for x, y, rx, ry in ((5.9, 8.4, 1.3, 0.75), (10.1, 8.4, 1.3, 0.75), (6.2, 9.9, 0.9, 0.5), (9.8, 9.9, 0.9, 0.5)):
            eyes = np.maximum(eyes, ((((c.xx - x) / rx) ** 2 + ((c.yy - y) / ry) ** 2) < 1).astype(float))
        c.over((240, 30, 46), mask * eyes)
    _egg(c, (240, 136, 158), (150, 56, 92), deco)


def main():
    tex = os.path.join(ASSETS, "textures", "item")
    items = os.path.join(ASSETS, "items")
    models = os.path.join(ASSETS, "models", "item")
    for d in (tex, items, models):
        os.makedirs(d, exist_ok=True)
    for name in ITEMS:
        c = Cv(16, 8)
        globals()["t_" + name](c)
        finish(c).save(os.path.join(tex, name + ".png"))
        with open(os.path.join(items, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"model": {"type": "minecraft:model", "model": "jjk:item/" + name}}, f, indent=2)
            f.write("\n")
        with open(os.path.join(models, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "jjk:item/" + name}}, f, indent=2)
            f.write("\n")
    print("gen_items: %d itens (textura + items/*.json + models/item/*.json)" % len(ITEMS))


if __name__ == "__main__":
    main()
