#!/usr/bin/env python3
"""Integração do orquestrador: junta os fragmentos dos subagentes e roda as checagens locais.
  - verificar/*.md  -> VERIFICAR.md
  - decisoes/*.md   -> bloco automático no fim de DECISOES.md
  - lang_src/**     -> assets/jjk/lang/{pt_br,en_us}.json (tools/merge_lang.py, com fallback embutido)
  - roda tools/validate.py e tools/check_sources.py se existirem
Uso: python3 tools/integrar.py [--sem-checagens]
"""
import glob, json, os, subprocess, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
MARK = "<!-- AUTO: decisões dos subagentes (gerado por tools/integrar.py) -->"


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


def merge_verificar():
    parts = ["# VERIFICAR — APIs e formatos NÃO confirmados nesta sessão\n",
             "O build do Gradle não pôde rodar na nuvem (Maven do Fabric e hosts da Mojang bloqueados, só Java 21).\n"
             "Tudo abaixo foi escrito com o melhor conhecimento dos nomes oficiais Mojang 26.x / Fabric API e precisa ser\n"
             "conferido no primeiro `./gradlew build` real. Formato: `arquivo:linha — o que conferir`.\n"
             "Ordem sugerida: G (build) → A1 (núcleo) → E/F1/F2 (registros) → A2 (GUI) → D1/D2 (render, a parte mais arriscada).\n"]
    total = 0
    for p in sorted(glob.glob("verificar/*.md")):
        body = read(p).strip()
        n = sum(1 for l in body.splitlines() if l.lstrip().startswith("- "))
        total += n
        parts.append(f"\n## Agente {os.path.splitext(os.path.basename(p))[0]} ({n} itens)\n\n{body}\n")
    parts.insert(2, f"\n**Total: {total} itens.**\n")
    with open("VERIFICAR.md", "w", encoding="utf-8") as f:
        f.write("".join(parts))
    return total


def merge_decisoes():
    base = read("DECISOES.md") if os.path.exists("DECISOES.md") else "# DECISÕES\n"
    base = base.split(MARK)[0].rstrip() + "\n"
    out = [base, "\n", MARK, "\n"]
    for p in sorted(glob.glob("decisoes/*.md")):
        out.append(f"\n## Agente {os.path.splitext(os.path.basename(p))[0]}\n\n{read(p).strip()}\n")
    with open("DECISOES.md", "w", encoding="utf-8") as f:
        f.write("".join(out))


def merge_lang_fallback():
    data = {}
    for lang in ("pt_br", "en_us"):
        merged = {}
        for p in sorted(glob.glob(f"lang_src/{lang}/*.json")):
            try:
                merged.update(json.loads(read(p)))
            except Exception as e:  # fragmento quebrado não derruba o merge
                print(f"[integrar] AVISO: {p} inválido: {e}")
        data[lang] = merged
    for a, b in (("pt_br", "en_us"), ("en_us", "pt_br")):
        for k, v in data[b].items():
            data[a].setdefault(k, v)
    os.makedirs("src/main/resources/assets/jjk/lang", exist_ok=True)
    for lang, merged in data.items():
        with open(f"src/main/resources/assets/jjk/lang/{lang}.json", "w", encoding="utf-8") as f:
            json.dump(dict(sorted(merged.items())), f, ensure_ascii=False, indent=2)
    return len(data["pt_br"])


def run(cmd):
    print("\n$", " ".join(cmd))
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=600)
        out = (r.stdout + r.stderr).strip().splitlines()
        print("\n".join(out[-40:]))
        return r.returncode
    except Exception as e:
        print("[integrar] falhou:", e)
        return 99


def main():
    print("[integrar] VERIFICAR.md:", merge_verificar(), "itens")
    merge_decisoes()
    if os.path.exists("tools/merge_lang.py") and run([sys.executable, "tools/merge_lang.py"]) == 0:
        pass
    else:
        print("[integrar] lang (fallback):", merge_lang_fallback(), "chaves")
    if "--sem-checagens" in sys.argv:
        return
    for script in ("tools/check_sources.py", "tools/validate.py"):
        if os.path.exists(script):
            run([sys.executable, script])


if __name__ == "__main__":
    main()
