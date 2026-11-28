#!/usr/bin/env python3
"""Sons procedurais do mod (numpy -> WAV -> ffmpeg libvorbis -> assets/jjk/sounds/<nome>.ogg) + sounds.json.
Cada nome de JJKIds.SOUNDS tem um desenho sonoro próprio. Uso: python3 tools/gen_sounds.py
"""
import json, os, re, subprocess, tempfile, wave
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/jjk/sounds")
SR = 44100
rng = np.random.default_rng(1234)


def t(d): return np.arange(int(SR * d)) / SR
def env(n, a=0.01, r=0.3):
    e = np.ones(n); na = max(1, int(SR * a)); nr = max(1, int(SR * r))
    e[:na] = np.linspace(0, 1, na); e[-nr:] *= np.linspace(1, 0, nr) ** 2; return e
def sweep(f0, f1, d, shape=np.sin):
    tt = t(d); f = np.geomspace(max(f0, 1), max(f1, 1), len(tt)); return shape(2 * np.pi * np.cumsum(f) / SR)
def noise(d): return rng.standard_normal(int(SR * d))
def lp(x, a):  # passa-baixa de 1 polo (a: 0..1, menor = mais escuro)
    y = np.empty_like(x); acc = 0.0
    for i, v in enumerate(x): acc += a * (v - acc); y[i] = acc
    return y
def hp(x, a): return x - lp(x, a)
def mix(*xs):
    n = max(len(x) for x in xs); o = np.zeros(n)
    for x in xs: o[:len(x)] += np.asarray(x)
    return o
def at(x, sec, total):
    o = np.zeros(int(SR * total)); s = int(SR * sec); seg = o[s:s + len(x)]; seg += x[:len(seg)]; return o
def boom(d=1.2, f=55): return sweep(f * 2, f * 0.5, d) * env(int(SR * d), 0.005, d * 0.9) + lp(noise(d), 0.05) * env(int(SR * d), 0.002, d * 0.8) * 0.8
def shing(d=0.5, f=3200): return (sweep(f, f * 1.4, d) * 0.5 + hp(noise(d), 0.5) * 0.3) * env(int(SR * d), 0.002, d * 0.9)
def whoosh(d=0.35): return lp(noise(d), 0.25) * np.sin(np.linspace(0, np.pi, int(SR * d))) ** 2
def reverb(x, n=6, gap=0.045, decay=0.55):
    o = np.concatenate([x, np.zeros(int(SR * gap * n))])
    for i in range(1, n + 1): s = int(SR * gap * i * (1 + 0.13 * i)); seg = o[s:s + len(x)]; seg += x[:len(seg)] * decay ** i
    return o


def vowel(f0, d, formants):
    tt = t(d); src = np.sign(np.sin(2 * np.pi * f0 * tt)) * 0.5 + noise(d) * 0.05
    return sum(np.sin(2 * np.pi * f * tt) * src * w for f, w in formants) * env(len(tt), 0.02, d * 0.5)


S = {}
S["blue"] = lambda: mix(sweep(420, 60, 1.2) * env(int(SR * 1.2), 0.05, 0.5), lp(noise(1.2), 0.08) * np.linspace(0.2, 1, int(SR * 1.2)) * 0.6)
S["blue_charge"] = lambda: (sweep(80, 30, 2.2) * 0.7 + np.sin(2 * np.pi * 52 * t(2.2)) * np.sin(2 * np.pi * 3 * t(2.2)) * 0.4 + lp(noise(2.2), 0.03)) * env(int(SR * 2.2), 0.6, 0.6)
S["red"] = lambda: mix(boom(0.9, 70), sweep(200, 1800, 0.4) * env(int(SR * 0.4), 0.005, 0.3) * 0.5, hp(noise(0.15), 0.3) * env(int(SR * 0.15), 0.001, 0.12))
S["red_charge"] = lambda: (sweep(60, 400, 2.0) * 0.6 + lp(noise(2.0), 0.1) * np.linspace(0, 1, int(SR * 2.0))) * env(int(SR * 2.0), 0.3, 0.2)
S["purple_charge"] = lambda: (np.sin(2 * np.pi * np.linspace(220, 330, int(SR * 2.6)).cumsum() / SR) * 0.4 + np.sin(2 * np.pi * np.linspace(440, 332, int(SR * 2.6)).cumsum() / SR) * 0.4 + lp(noise(2.6), 0.05) * np.linspace(0, 0.8, int(SR * 2.6))) * env(int(SR * 2.6), 0.4, 0.1)
S["purple_fire"] = lambda: reverb(mix(boom(1.6, 40), hp(noise(1.2), 0.2) * env(int(SR * 1.2), 0.01, 1.0) * 0.6, sweep(1200, 80, 1.0) * env(int(SR * 1.0), 0.002, 0.8) * 0.4))
S["purple_impact"] = lambda: reverb(boom(2.0, 35))
S["slash"] = lambda: mix(whoosh(0.25) * 0.8, at(shing(0.4), 0.08, 0.5))
S["slash_heavy"] = lambda: mix(whoosh(0.4), at(shing(0.6, 2400), 0.1, 0.8), at(boom(0.4, 90) * 0.5, 0.12, 0.8))
S["cleave"] = lambda: mix(lp(noise(0.3), 0.2) * env(int(SR * 0.3), 0.001, 0.25) * 1.2, at(shing(0.35, 4000), 0.03, 0.5), boom(0.35, 80) * 0.6)
S["world_slash"] = lambda: mix(at(shing(1.6, 2600) * 1.2, 0.35, 3.0), at(reverb(boom(1.6, 30)), 0.9, 3.0))
S["fuga_charge"] = lambda: (lp(noise(2.4), 0.12) * np.linspace(0.1, 1, int(SR * 2.4)) + sweep(50, 120, 2.4) * 0.4) * env(int(SR * 2.4), 0.3, 0.2)
S["fuga_fire"] = lambda: mix(whoosh(0.6) * 1.2, lp(noise(0.8), 0.18) * env(int(SR * 0.8), 0.01, 0.7) * 0.7)
S["fuga_explode"] = lambda: reverb(mix(boom(2.2, 45), lp(noise(2.4), 0.15) * env(int(SR * 2.4), 0.005, 2.2) * 0.9))
S["domain_void"] = lambda: reverb((sum(np.sin(2 * np.pi * f * t(3.0)) * w for f, w in ((110, .4), (165, .3), (220, .25), (331, .15))) * env(int(SR * 3.0), 1.2, 1.5)
                                  + np.sin(2 * np.pi * 880 * t(3.0)) * np.exp(-((t(3.0) - 3.0) ** 2) * 2) * 0.3), 8, 0.08, 0.5)
S["domain_shrine"] = lambda: reverb(mix(sweep(70, 60, 3.0) * env(int(SR * 3.0), 0.01, 2.5) * 0.9,
                                        vowel(98, 3.0, ((300, .4), (700, .2))) * 0.25, vowel(104, 3.0, ((320, .4), (650, .2))) * 0.25), 8, 0.07, 0.5)
S["domain_clash"] = lambda: (np.sin(2 * np.pi * 900 * t(2.0)) * np.sin(2 * np.pi * 907 * t(2.0)) + hp(noise(2.0), 0.6) * 0.2) * np.linspace(0.2, 1, int(SR * 2.0)) * env(int(SR * 2.0), 0.1, 0.1)
S["domain_shatter"] = lambda: reverb(mix(*[at(np.sin(2 * np.pi * rng.uniform(2000, 6000) * t(0.3)) * env(int(SR * 0.3), 0.001, 0.28) * 0.3, rng.uniform(0, 0.6), 1.4) for _ in range(28)],
                                         hp(noise(0.8), 0.4) * env(int(SR * 0.8), 0.001, 0.7) * 0.5))
S["black_flash"] = lambda: reverb(mix(boom(0.6, 60) * 1.3, hp(noise(0.25), 0.7) * env(int(SR * 0.25), 0.001, 0.2), at(np.sign(np.sin(2 * np.pi * 60 * t(0.4))) * hp(noise(0.4), 0.5) * env(int(SR * 0.4), 0.001, 0.35) * 0.4, 0.05, 0.6)))
S["heal"] = lambda: mix(*[at(np.sin(2 * np.pi * f * t(0.6)) * env(int(SR * 0.6), 0.02, 0.5) * 0.35, i * 0.12, 1.2) for i, f in enumerate((523, 659, 784, 1046))])
S["dash"] = lambda: whoosh(0.3) * 1.3
S["leap"] = lambda: mix(whoosh(0.5), boom(0.3, 90) * 0.5)
S["impact"] = lambda: mix(boom(0.8, 50), lp(noise(0.5), 0.3) * env(int(SR * 0.5), 0.001, 0.45) * 0.6)
S["teleport"] = lambda: mix(sweep(1800, 300, 0.25) * env(int(SR * 0.25), 0.002, 0.2) * 0.5, hp(noise(0.12), 0.5) * env(int(SR * 0.12), 0.001, 0.1) * 0.4)
S["infinity_on"] = lambda: reverb(sweep(300, 900, 0.6) * env(int(SR * 0.6), 0.05, 0.4) * 0.5)
S["infinity_off"] = lambda: reverb(sweep(900, 300, 0.5) * env(int(SR * 0.5), 0.02, 0.4) * 0.5)
S["infinity_block"] = lambda: reverb(np.sin(2 * np.pi * 1400 * t(0.4)) * np.exp(-t(0.4) * 12) * 0.6 + np.sin(2 * np.pi * 2100 * t(0.4)) * np.exp(-t(0.4) * 18) * 0.3)
S["reinforce"] = lambda: (lp(noise(0.8), 0.1) + sweep(90, 160, 0.8) * 0.5) * env(int(SR * 0.8), 0.2, 0.4)
S["simple_domain"] = lambda: reverb(np.sin(2 * np.pi * 660 * t(0.8)) * np.exp(-t(0.8) * 4) * 0.5)
S["amplification"] = lambda: (lp(noise(0.9), 0.06) * np.sin(2 * np.pi * 4 * t(0.9)) + np.sin(2 * np.pi * 140 * t(0.9)) * 0.3) * env(int(SR * 0.9), 0.15, 0.4)
S["veil"] = lambda: reverb(sweep(400, 80, 1.8) * env(int(SR * 1.8), 0.3, 1.0) * 0.5 + lp(noise(1.8), 0.04) * 0.5)
S["sense"] = lambda: reverb(np.sin(2 * np.pi * 1200 * t(0.5)) * np.exp(-t(0.5) * 8) * 0.4)
S["roar"] = lambda: (lp(noise(1.6), 0.09) * (1 + 0.5 * np.sin(2 * np.pi * 23 * t(1.6))) + vowel(70, 1.6, ((400, .5), (900, .2)))) * env(int(SR * 1.6), 0.1, 0.7)
S["laugh"] = lambda: mix(*[at(vowel(105 - i * 4, 0.18, ((750, .6), (1200, .3))), i * 0.24, 1.4) for i in range(5)])
S["finger_eat"] = lambda: mix(*[at(lp(noise(0.08), 0.3) * env(int(SR * 0.08), 0.001, 0.07), i * 0.15, 0.9) for i in range(4)], at(boom(0.5, 45) * 0.6, 0.6, 1.2))
S["punch"] = lambda: mix(boom(0.25, 110), lp(noise(0.12), 0.4) * env(int(SR * 0.12), 0.001, 0.1) * 0.8)
S["awaken"] = lambda: reverb(mix(*[np.sin(2 * np.pi * f * t(2.2)) * env(int(SR * 2.2), 0.5, 1.2) * 0.2 for f in (262, 392, 523, 784)], hp(noise(2.2), 0.3) * env(int(SR * 2.2), 1.0, 1.0) * 0.15), 8, 0.08, 0.5)
S["ui_select"] = lambda: np.sin(2 * np.pi * 1320 * t(0.08)) * env(int(SR * 0.08), 0.002, 0.06) * 0.5
S["ui_wheel"] = lambda: sweep(500, 900, 0.15) * env(int(SR * 0.15), 0.005, 0.1) * 0.4
S["exhausted"] = lambda: sweep(300, 90, 0.8) * env(int(SR * 0.8), 0.02, 0.6) * 0.5 + lp(noise(0.8), 0.05) * 0.3


def names():
    src = open(os.path.join(ROOT, "src/main/java/jjk/JJKIds.java"), encoding="utf-8").read()
    block = re.search(r"String\[\]\s+SOUNDS\s*=\s*\{(.*?)\};", src, re.S).group(1)
    return re.findall(r'"([a-z0-9_]+)"', block)


def write_ogg(name, x):
    x = np.asarray(x, dtype=np.float64)
    fade = min(len(x), int(SR * 0.01)); x[-fade:] *= np.linspace(1, 0, fade)
    peak = np.max(np.abs(x)) or 1.0; x = (x / peak * 0.89 * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp: wav = tmp.name
    with wave.open(wav, "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(x.tobytes())
    out = os.path.join(OUT, name + ".ogg")
    for codec in (["-c:a", "libvorbis", "-q:a", "4"], ["-c:a", "vorbis", "-strict", "-2"]):
        if subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, *codec, out]).returncode == 0: break
    os.unlink(wav)


def main():
    os.makedirs(OUT, exist_ok=True)
    js = {}
    for n in names():
        if n not in S: print("[gen_sounds] SEM DESENHO:", n); continue
        write_ogg(n, S[n]()); js[n] = {"subtitle": f"subtitles.jjk.{n}", "sounds": [f"jjk:{n}"]}
    with open(os.path.join(ROOT, "src/main/resources/assets/jjk/sounds.json"), "w", encoding="utf-8") as f:
        json.dump(js, f, indent=1)
    print("[gen_sounds]", len(js), "sons")


if __name__ == "__main__":
    main()
