#!/usr/bin/env python3
"""Junta os fragmentos de tradução do mod jjk.

    lang_src/pt_br/*.json -> src/main/resources/assets/jjk/lang/pt_br.json
    lang_src/en_us/*.json -> src/main/resources/assets/jjk/lang/en_us.json

- saída ordenada por chave (estável);
- avisa chaves duplicadas com valores DIFERENTES (vence o último arquivo em ordem alfabética);
- avisa chaves que existem só em uma língua e preenche a que falta com o texto da outra;
- nunca falha por causa de aviso (código de saída 0); JSON inválido = erro (código 1), o resto continua.

Uso: python3 tools/merge_lang.py [--strict]   (--strict: sai com 2 se houver qualquer aviso)
"""
import glob
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "lang_src")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "jjk", "lang")
LOCALES = ("pt_br", "en_us")


def load(locale, warnings, errors):
    merged, origin = {}, {}
    files = sorted(glob.glob(os.path.join(SRC, locale, "*.json")))
    for path in files:
        name = os.path.relpath(path, ROOT)
        try:
            with open(path, encoding="utf-8") as f:
                data = json.load(f)
        except (OSError, ValueError) as e:
            errors.append(f"ERRO   {name}: JSON inválido ({e})")
            continue
        if not isinstance(data, dict):
            errors.append(f"ERRO   {name}: a raiz precisa ser um objeto plano chave -> texto")
            continue
        for key, value in data.items():
            if not isinstance(value, str):
                errors.append(f"ERRO   {name}: valor de '{key}' não é texto (ignorado)")
                continue
            if key in merged and merged[key] != value:
                warnings.append(f"AVISO  [{locale}] chave duplicada '{key}': "
                                f"{origin[key]} = {merged[key]!r}  x  {name} = {value!r} (ficou o último)")
            merged[key] = value
            origin[key] = name
    return merged, len(files)


def main():
    strict = "--strict" in sys.argv[1:]
    warnings, errors = [], []
    langs, counts = {}, {}
    for loc in LOCALES:
        langs[loc], counts[loc] = load(loc, warnings, errors)

    pt, en = langs["pt_br"], langs["en_us"]
    only_pt = sorted(set(pt) - set(en))
    only_en = sorted(set(en) - set(pt))
    for key in only_pt:
        warnings.append(f"AVISO  '{key}' só existe em pt_br — en_us recebeu o texto pt_br")
        en[key] = pt[key]
    for key in only_en:
        warnings.append(f"AVISO  '{key}' só existe em en_us — pt_br recebeu o texto en_us")
        pt[key] = en[key]

    os.makedirs(OUT, exist_ok=True)
    for loc in LOCALES:
        path = os.path.join(OUT, loc + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(dict(sorted(langs[loc].items())), f, ensure_ascii=False, indent=2)
            f.write("\n")
        print(f"{os.path.relpath(path, ROOT)}: {len(langs[loc])} chaves ({counts[loc]} fragmentos)")

    for line in errors + warnings:
        print(line, file=sys.stderr)
    print(f"merge_lang: {len(errors)} erro(s), {len(warnings)} aviso(s) "
          f"({len(only_pt)} só pt_br, {len(only_en)} só en_us)")
    if errors:
        return 1
    if strict and warnings:
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
