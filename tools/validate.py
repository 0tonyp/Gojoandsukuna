#!/usr/bin/env python3
"""Validador de consistência do mod jjk (recursos x código x tabela de técnicas). Não precisa de Minecraft.

Confere:
  1. toda técnica de tools/techniques.json: ícone, som (.ogg + sounds.json), partícula (json + texturas),
     tradução `technique.jjk.<id>` e `.desc` em pt_br e en_us, implementação registrada em jjk/technique/**;
  2. todo som/partícula de JJKIds.SOUNDS/PARTICLES tem os arquivos;
  3. toda textura referenciada no código (entityTex/fxTex/status/icon/TEX_*/id("textures/...")) existe;
  4. todo item de JJKIds.ITEMS: items/<n>.json, models/item/<n>.json, textura e tradução;
  5. toda chave quote./msg./title./gui./key.jjk.* usada em .java existe nos dois lang;
  6. pt_br e en_us têm exatamente as mesmas chaves.

Uso: python3 tools/validate.py [--quiet] [--max N]      (código de saída 1 se houver erro)
"""
import argparse
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "src", "main", "java")
RES_ROOTS = [os.path.join(ROOT, "src", "main", "resources"), os.path.join(ROOT, "src", "main", "generated")]
IDS = os.path.join(JAVA, "jjk", "JJKIds.java")
SPECS = os.path.join(JAVA, "jjk", "logic", "Specs.java")
TECH = os.path.join(ROOT, "tools", "techniques.json")
LANGS = ("pt_br", "en_us")


class Report:
    def __init__(self, quiet, limit):
        self.quiet, self.limit = quiet, limit
        self.errors, self.warnings, self.sections = 0, 0, []

    def section(self, title, errors, warnings=(), checked=0):
        errors, warnings = sorted(set(errors)), sorted(set(warnings))
        self.errors += len(errors)
        self.warnings += len(warnings)
        mark = "FALHOU" if errors else "ok"
        print("[%s] %s — %d verificados, %d erros, %d avisos" % (mark, title, checked, len(errors), len(warnings)))
        for e in errors[:self.limit]:
            print("    ERRO  " + e)
        if len(errors) > self.limit:
            print("    ... (+%d erros)" % (len(errors) - self.limit))
        if not self.quiet:
            for w in warnings[:self.limit]:
                print("    aviso " + w)
            if len(warnings) > self.limit:
                print("    ... (+%d avisos)" % (len(warnings) - self.limit))


def asset(*parts):
    """Caminho do primeiro resource root que tem o arquivo (ou o caminho em src/main/resources)."""
    for r in RES_ROOTS:
        p = os.path.join(r, "assets", "jjk", *parts)
        if os.path.isfile(p):
            return p
    return os.path.join(RES_ROOTS[0], "assets", "jjk", *parts)


def has(*parts):
    return os.path.isfile(asset(*parts))


def rel(path):
    return os.path.relpath(path, ROOT)


def read(path):
    try:
        with open(path, encoding="utf-8", errors="replace") as fh:
            return fh.read()
    except OSError:
        return ""


def load_json(path):
    try:
        with open(path, encoding="utf-8") as fh:
            return json.load(fh), None
    except OSError:
        return None, "arquivo ausente"
    except ValueError as e:
        return None, "JSON inválido: %s" % e


def string_array(text, name):
    m = re.search(r"String\[\]\s+%s\s*=\s*\{(.*?)\}\s*;" % re.escape(name), text, re.S)
    return re.findall(r'"([^"]+)"', m.group(1)) if m else []


def java_sources():
    out = []
    for base, _d, files in os.walk(JAVA):
        for f in sorted(files):
            if f.endswith(".java"):
                p = os.path.join(base, f)
                out.append((p, read(p)))
    return out


def strip_comments(text):
    text = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group(0).count("\n"), text, flags=re.S)
    return re.sub(r"(?m)^\s*//.*$", "", text)


def tex_path(ref, default_dir):
    """'jjk:blue_0' / 'jjk:item/x' / 'blue_0' → partes do caminho dentro de assets/jjk/textures (None se não é do mod)."""
    ns, _, path = ref.partition(":") if ":" in ref else ("jjk", "", ref)
    if ns != "jjk":
        return None
    if "/" not in path and default_dir:
        path = default_dir + "/" + path
    return ("textures",) + tuple((path + ".png").split("/"))


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--quiet", action="store_true", help="não lista avisos")
    ap.add_argument("--max", type=int, default=60, help="máximo de linhas por seção")
    opts = ap.parse_args()
    rep = Report(opts.quiet, opts.max)

    ids_text = read(IDS)
    specs_text = read(SPECS)
    data, err = load_json(TECH)
    if data is None or not ids_text:
        print("ERRO fatal: tools/techniques.json (%s) ou JJKIds.java ilegível" % err)
        return 2
    techs = data["techniques"]
    tech_ids = [t["id"] for t in techs]
    sounds = string_array(ids_text, "SOUNDS")
    particles = string_array(ids_text, "PARTICLES")
    items = string_array(ids_text, "ITEMS")
    status_icons = string_array(ids_text, "STATUS_ICONS")
    sources = java_sources()

    # ------------------------------------------------------------------ lang
    lang = {}
    lang_err = []
    for code in LANGS:
        d, e = load_json(asset("lang", code + ".json"))
        if d is None:
            lang_err.append("assets/jjk/lang/%s.json: %s" % (code, e))
            d = {}
        lang[code] = d

    def missing_langs(key):
        return [c for c in LANGS if key not in lang[c] or not str(lang[c][key]).strip()]

    # ------------------------------------------------------------------ 0. tabela x Specs.java
    errs = []
    spec_ids = re.findall(r'new TechniqueSpec\("([a-z0-9_]+)"', specs_text)
    if spec_ids != tech_ids:
        only_json = sorted(set(tech_ids) - set(spec_ids))
        only_java = sorted(set(spec_ids) - set(tech_ids))
        errs.append("techniques.json e Specs.java divergem (só no json: %s; só no java: %s) — rode tools/gen_specs.py"
                    % (only_json, only_java))
    if len(set(tech_ids)) != len(tech_ids):
        errs.append("ids duplicados em techniques.json")
    for base, vs in data.get("variants", {}).items():
        if base not in tech_ids:
            errs.append("variants: base desconhecida '%s'" % base)
        for var, target in vs.items():
            if target not in tech_ids:
                errs.append("variants: %s/%s aponta para id inexistente '%s'" % (base, var, target))
    for who, slots in data.get("loadouts", {}).items():
        if len(slots) != 12:
            errs.append("loadout %s tem %d slots (esperado 12)" % (who, len(slots)))
        for s in slots:
            if s not in tech_ids:
                errs.append("loadout %s: id inexistente '%s'" % (who, s))
    rep.section("0. tabela de técnicas (json x Specs.java, variantes, loadouts)", errs, checked=len(tech_ids))

    # ------------------------------------------------------------------ 1. técnicas
    errs, warns = list(lang_err), []
    const_to_id = dict(re.findall(r'public static final String (\w+) = "([a-z0-9_]+)";', specs_text))
    registered = {}
    call = re.compile(r'\b(instant|channel|toggle|passive)\s*\(\s*(?:"([a-z0-9_]+)"|(?:Specs\.)?([A-Z][A-Z0-9_]*))')
    tech_dir = os.path.join(JAVA, "jjk", "technique") + os.sep
    for path, text in sources:
        if not path.startswith(tech_dir):
            continue
        for m in call.finditer(strip_comments(text)):
            tid = m.group(2) or const_to_id.get(m.group(3))
            if tid:
                registered.setdefault(tid, []).append((m.group(1), rel(path)))
    expected_call = {"INSTANT": "instant", "CHARGE": "instant", "CHANNEL": "channel", "TOGGLE": "toggle", "PASSIVE": "passive"}
    for t in techs:
        tid = t["id"]
        if not has("textures", "gui", "technique", tid + ".png"):
            errs.append("%s: sem ícone assets/jjk/textures/gui/technique/%s.png" % (tid, tid))
        if t["sound"] not in sounds:
            errs.append("%s: som '%s' não está em JJKIds.SOUNDS" % (tid, t["sound"]))
        if t["particle"] not in particles:
            errs.append("%s: partícula '%s' não está em JJKIds.PARTICLES" % (tid, t["particle"]))
        for key in ("technique.jjk." + tid, "technique.jjk." + tid + ".desc"):
            miss = missing_langs(key)
            if miss:
                errs.append("%s: tradução '%s' ausente em %s" % (tid, key, ", ".join(miss)))
        regs = registered.get(tid)
        if not regs:
            errs.append("%s: sem implementação registrada (TechniqueRegistry.%s) em jjk/technique/**"
                        % (tid, expected_call.get(t["kind"], "?")))
        else:
            kinds = {k for k, _ in regs}
            want = expected_call.get(t["kind"])
            if want and want not in kinds:
                warns.append("%s: tipo %s mas registrada com %s (%s)" % (tid, t["kind"], "/".join(sorted(kinds)), regs[0][1]))
            if len(regs) > 1:
                warns.append("%s: registrada %d vezes (%s)" % (tid, len(regs), ", ".join(sorted({f for _, f in regs}))))
    for tid in sorted(set(registered) - set(tech_ids)):
        errs.append("registro de técnica desconhecida '%s' em %s" % (tid, registered[tid][0][1]))
    rep.section("1. técnicas (ícone, som, partícula, tradução, implementação)", errs, warns, checked=len(techs))

    # ------------------------------------------------------------------ 2. sons e partículas
    errs, warns = [], []
    sj, e = load_json(asset("sounds.json"))
    if sj is None:
        errs.append("assets/jjk/sounds.json: %s" % e)
        sj = {}
    for s in sounds:
        if not has("sounds", s + ".ogg"):
            errs.append("som '%s': falta assets/jjk/sounds/%s.ogg" % (s, s))
        entry = sj.get(s)
        if entry is None:
            errs.append("som '%s': sem entrada em sounds.json" % s)
        else:
            for snd in entry.get("sounds", []):
                name = snd if isinstance(snd, str) else snd.get("name", "")
                ns, _, p = name.partition(":") if ":" in name else ("minecraft", "", name)
                if ns == "jjk" and not has("sounds", *(p + ".ogg").split("/")):
                    errs.append("som '%s': sounds.json aponta para arquivo ausente sounds/%s.ogg" % (s, p))
            sub = entry.get("subtitle")
            if sub and missing_langs(sub):
                warns.append("som '%s': legenda '%s' ausente em %s" % (s, sub, ", ".join(missing_langs(sub))))
    for s in sorted(set(sj) - set(sounds)):
        warns.append("sounds.json tem '%s' que não está em JJKIds.SOUNDS" % s)
    for p in particles:
        pj, e = load_json(asset("particles", p + ".json"))
        if pj is None:
            errs.append("partícula '%s': assets/jjk/particles/%s.json — %s" % (p, p, e))
            continue
        texs = pj.get("textures", [])
        if not texs:
            errs.append("partícula '%s': particles/%s.json sem 'textures'" % (p, p))
        for ref in texs:
            parts = tex_path(ref, "particle")
            if parts and not has(*parts):
                errs.append("partícula '%s': textura ausente assets/jjk/%s" % (p, "/".join(parts)))
    used_s = {t["sound"] for t in techs}
    used_p = {t["particle"] for t in techs}
    rep.section("2. sons e partículas de JJKIds (%d sons, %d partículas; %d/%d usados por técnicas)"
                % (len(sounds), len(particles), len(used_s & set(sounds)), len(used_p & set(particles))),
                errs, warns, checked=len(sounds) + len(particles))

    # ------------------------------------------------------------------ 3. texturas referenciadas no código
    errs, warns = [], []
    refs = {}   # caminho relativo a assets/jjk → onde foi referenciado

    def ref(parts, where):
        refs.setdefault(tuple(parts), where)

    patterns = [
        (re.compile(r'\bentityTex\(\s*"([^"]+)"\s*\)'), lambda n: ("textures", "entity", n + ".png")),
        (re.compile(r'\bfxTex\(\s*"([^"]+)"\s*\)'), lambda n: ("textures", "fx", n + ".png")),
        (re.compile(r'\bstatus\(\s*"([^"]+)"\s*\)'), lambda n: ("textures", "gui", "status", n + ".png")),
        (re.compile(r'\bicon\(\s*"([^"]+)"\s*\)'), lambda n: ("textures", "gui", "technique", n + ".png")),
        (re.compile(r'\bid\(\s*"(textures/[^"]+\.png)"\s*\)'), lambda n: tuple(n.split("/"))),
        (re.compile(r'fromNamespaceAndPath\(\s*(?:"jjk"|JJKIds\.MOD_ID|MOD_ID)\s*,\s*"(textures/[^"]+\.png)"\s*\)'),
         lambda n: tuple(n.split("/"))),
    ]
    dynamic = 0
    for path, text in sources:
        code = strip_comments(text)
        for rx, fn in patterns:
            for m in rx.finditer(code):
                ref(fn(m.group(1)), rel(path))
        dynamic += len(re.findall(r'\b(?:entityTex|fxTex)\(\s*(?!")[^)]', code)) if not path.endswith("JJKIds.java") else 0
    for n in status_icons:
        ref(("textures", "gui", "status", n + ".png"), "JJKIds.STATUS_ICONS")
    tex_consts = dict(re.findall(r'Identifier\s+(TEX_\w+)\s*=\s*id\(\s*"(textures/[^"]+)"\s*\)', ids_text))
    for const, p in tex_consts.items():
        ref(tuple(p.split("/")), "JJKIds." + const)
        if not any(re.search(r"\b%s\b" % const, t) for pth, t in sources if not pth.endswith("JJKIds.java")):
            warns.append("JJKIds.%s não é usado em nenhum .java" % const)
    for parts, where in sorted(refs.items()):
        if not has(*parts):
            errs.append("textura ausente assets/jjk/%s (referenciada em %s)" % ("/".join(parts), where))
    if dynamic:
        warns.append("%d chamada(s) entityTex/fxTex com nome dinâmico (não verificáveis estaticamente)" % dynamic)
    if not has("icon.png"):
        errs.append("assets/jjk/icon.png ausente (ícone do mod em fabric.mod.json)")
    rep.section("3. texturas referenciadas no código", errs, warns, checked=len(refs) + 1)

    # ------------------------------------------------------------------ 4. itens
    errs, warns = [], []
    for it in items:
        dj, e = load_json(asset("items", it + ".json"))
        if dj is None:
            errs.append("item '%s': assets/jjk/items/%s.json — %s" % (it, it, e))
        mj, e = load_json(asset("models", "item", it + ".json"))
        if mj is None:
            errs.append("item '%s': assets/jjk/models/item/%s.json — %s" % (it, it, e))
        else:
            tex = [v for v in (mj.get("textures") or {}).values() if isinstance(v, str) and not v.startswith("#")]
            own = [tex_path(v, "item") for v in tex]
            own = [p for p in own if p]
            if own:
                for parts in own:
                    if not has(*parts):
                        errs.append("item '%s': textura ausente assets/jjk/%s" % (it, "/".join(parts)))
            elif not tex and str(mj.get("parent", "")).startswith("minecraft:"):
                warns.append("item '%s': modelo usa só o parent vanilla %s (sem textura própria)" % (it, mj.get("parent")))
            elif not tex and not has("textures", "item", it + ".png"):
                errs.append("item '%s': modelo sem texturas e assets/jjk/textures/item/%s.png ausente" % (it, it))
        miss = missing_langs("item.jjk." + it)
        if miss:
            errs.append("item '%s': tradução 'item.jjk.%s' ausente em %s" % (it, it, ", ".join(miss)))
    rep.section("4. itens de JJKIds.ITEMS (definição, modelo, textura, tradução)", errs, warns, checked=len(items))

    # ------------------------------------------------------------------ 5. chaves de tradução usadas no código
    errs, warns = [], []
    key_rx = re.compile(r'"((?:quote|msg|title|gui|key)\.jjk\.[A-Za-z0-9_.]*|key\.category\.jjk\.[A-Za-z0-9_.]+)"')
    used = {}
    for path, text in sources:
        for m in key_rx.finditer(strip_comments(text)):
            used.setdefault(m.group(1), rel(path))
    exact = 0
    for key, where in sorted(used.items()):
        if key.endswith("."):
            for c in LANGS:
                if not any(k.startswith(key) for k in lang[c]):
                    errs.append("prefixo '%s*' (montado em %s) sem nenhuma chave em %s" % (key, where, c))
            warns.append("chave montada por concatenação: '%s' + ... em %s (só o prefixo foi verificado)" % (key, where))
            continue
        exact += 1
        miss = missing_langs(key)
        if miss:
            errs.append("'%s' (usada em %s) ausente em %s" % (key, where, ", ".join(miss)))
    rep.section("5. chaves quote/msg/title/gui/key usadas em .java", errs, warns, checked=len(used))

    # ------------------------------------------------------------------ 6. pt_br x en_us
    errs, warns = [], []
    a, b = set(lang["pt_br"]), set(lang["en_us"])
    for k in sorted(a - b):
        errs.append("só em pt_br: " + k)
    for k in sorted(b - a):
        errs.append("só em en_us: " + k)
    for s in sounds:
        if "subtitles.jjk." + s not in a:
            warns.append("sem legenda 'subtitles.jjk.%s'" % s)
    for ent in re.findall(r'ENT_\w+\s*=\s*id\("([a-z0-9_]+)"\)', ids_text):
        if "entity.jjk." + ent not in a:
            warns.append("sem tradução 'entity.jjk.%s'" % ent)
    rep.section("6. pt_br e en_us com as mesmas chaves (%d / %d)" % (len(a), len(b)), errs, warns, checked=len(a | b))

    print("\nRESUMO: %d erros, %d avisos — %s" % (rep.errors, rep.warnings, "FALHOU" if rep.errors else "TUDO OK"))
    return 1 if rep.errors else 0


if __name__ == "__main__":
    sys.exit(main())
