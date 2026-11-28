#!/usr/bin/env python3
"""Gera a tabela de TODAS as técnicas (Markdown) a partir de tools/techniques.json.

Uso: python3 tools/gen_readme_table.py            → imprime a tabela
     python3 tools/gen_readme_table.py --write    → substitui o trecho entre os marcadores em README_PT.md
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BEGIN = "<!-- TABELA_TECNICAS:INICIO (gerado por tools/gen_readme_table.py — não editar à mão) -->"
END = "<!-- TABELA_TECNICAS:FIM -->"
KEYS = ["R", "F", "G", "V"]
HOW = {"CHARGED": "segurar {k}", "SHIFT": "Shift + {k}", "AIR": "{k} no ar", "SPRINT": "{k} correndo", "TAP": "toque rápido em {k}"}
OWNERS = [("GENERAL", "Gerais (qualquer personagem)"), ("GOJO", "Gojo Satoru"), ("SUKUNA", "Ryomen Sukuna")]
SPECIAL = {
    "unlimited_void": "**X** (medidor de domínio 100%)",
    "void_02": "**Shift + X** (medidor de domínio ≥ 50%)",
    "malevolent_shrine": "**X** (medidor de domínio 100%)",
    "shrine_fuga": "**Shift + X** (medidor de domínio 100%)",
    "reverse_technique": "segurar **C**",
    "superior_reverse": "segurar **C** (substitui a Técnica Reversa)",
    "infinity": "**B** (liga/desliga)",
    "reinforcement": "Gojo: **Shift + B** · Sukuna: **B** (liga/desliga)",
    "true_form": "**Shift + B** (liga/desliga)",
    "purple_200": "energia ≥ 99%",
    "awakening": "energia ≥ 90% e vida ≤ 35%",
}


def num(v):
    return str(int(v)) if float(v) == int(v) else ("%.1f" % v).replace(".", ",")


def build():
    data = json.load(open(os.path.join(ROOT, "tools", "techniques.json"), encoding="utf-8"))
    techs = data["techniques"]
    by_id = {t["id"]: t for t in techs}
    name = lambda i: by_id[i]["pt"]

    # onde cada técnica está no loadout padrão
    slots = {}
    for who, ids in data["loadouts"].items():
        for i, tid in enumerate(ids):
            slots.setdefault(tid, []).append((who, i // 4 + 1, KEYS[i % 4]))
    # de qual base cada variante sai
    variant_of = {}
    for base, vs in data["variants"].items():
        for var, target in vs.items():
            variant_of.setdefault(target, []).append((base, var))

    def base_key(base, owner):
        """Tecla da base no loadout padrão do dono (ou a tecla especial)."""
        if base in ("unlimited_void", "malevolent_shrine"):
            return "X"
        if base == "infinity":
            return None
        for who, _lo, key in slots.get(base, []):
            if owner in (who, "GENERAL"):
                return key
        return None

    def how(t):
        tid, parts = t["id"], []
        if t["kind"] == "PASSIVE":
            return "Passiva (automática)"
        if tid in SPECIAL and tid not in ("purple_200", "awakening"):
            parts.append(SPECIAL[tid])
        seen = set()
        for who, lo, key in slots.get(tid, []):
            label = "Loadout %d · **%s**" % (lo, key)
            if t["owner"] == "GENERAL":
                label += " (%s)" % who.capitalize()
            if label not in seen:
                seen.add(label)
                parts.append(label)
        for base, var in variant_of.get(tid, []):
            if base in ("unlimited_void", "malevolent_shrine"):
                continue    # já coberto pela tecla X
            key = base_key(base, t["owner"])
            if key:
                parts.append("%s (%s)" % (HOW[var].format(k="**" + key + "**"), name(base)))
            else:
                parts.append("%s (com %s num slot)" % (HOW[var].format(k="a tecla"), name(base)))
        if not parts:
            parts.append("Roda de técnicas (**H**) ou atribuir a um slot")
        elif not slots.get(tid) and tid not in SPECIAL:
            parts.append("ou roda (**H**)")
        if t["kind"] == "CHARGE":
            parts.append("*segurar e soltar*")
        elif t["kind"] == "CHANNEL" and tid not in SPECIAL:
            parts.append("*contínua enquanto segura*")
        elif t["kind"] == "TOGGLE" and tid not in SPECIAL:
            parts.append("*liga/desliga*")
        if tid in ("purple_200", "awakening"):
            parts.append("exige " + SPECIAL[tid])
        return "; ".join(parts)

    def cost(t):
        if not t["cost"]:
            return "—"
        if t["kind"] in ("TOGGLE", "CHANNEL"):
            return num(t["cost"]) + "/s"
        if t["kind"] == "PASSIVE":
            return num(t["cost"]) + " por disparo"
        return num(t["cost"])

    def cooldown(t):
        return "—" if not t["cooldown"] else num(t["cooldown"] / 20.0) + " s"

    def variants(t):
        vs = data["variants"].get(t["id"])
        if not vs:
            return ""
        order = ["TAP", "CHARGED", "SHIFT", "AIR", "SPRINT"]
        label = {"TAP": "toque", "CHARGED": "segurar", "SHIFT": "Shift", "AIR": "no ar", "SPRINT": "correndo"}
        return " <br>↳ " + " · ".join("%s → %s" % (label[v], name(vs[v])) for v in order if v in vs)

    lines = []
    for owner, title in OWNERS:
        rows = [t for t in techs if t["owner"] == owner]
        lines.append("### %s — %d técnicas" % (title, len(rows)))
        lines.append("")
        lines.append("| # | Técnica | id | Tecla / como usar | Custo | Cooldown | Dedos |")
        lines.append("|--:|---|---|---|--:|--:|--:|")
        for t in rows:
            n = techs.index(t) + 1
            fingers = str(t["fingers"]) if owner == "SUKUNA" else "—"
            lines.append("| %d | **%s**%s | `%s` | %s | %s | %s | %s |"
                         % (n, t["pt"], variants(t), t["id"], how(t), cost(t), cooldown(t), fingers))
        lines.append("")
    lines.append("Total: **%d técnicas** (%s). Custo de técnicas *liga/desliga* e *contínuas* é por segundo; "
                 "cooldown já em segundos (20 ticks = 1 s)."
                 % (len(techs), ", ".join("%d %s" % (sum(1 for t in techs if t["owner"] == o), l)
                                          for o, l in (("GENERAL", "gerais"), ("GOJO", "do Gojo"), ("SUKUNA", "do Sukuna")))))
    return "\n".join(lines)


def main():
    table = build()
    if "--write" in sys.argv:
        path = os.path.join(ROOT, "README_PT.md")
        text = open(path, encoding="utf-8").read()
        if BEGIN not in text or END not in text:
            print("marcadores não encontrados em README_PT.md", file=sys.stderr)
            return 1
        head, rest = text.split(BEGIN, 1)
        _old, tail = rest.split(END, 1)
        open(path, "w", encoding="utf-8").write(head + BEGIN + "\n" + table + "\n" + END + tail)
        print("README_PT.md atualizado (%d linhas de tabela)" % len(table.splitlines()))
    else:
        print(table)
    return 0


if __name__ == "__main__":
    sys.exit(main())
