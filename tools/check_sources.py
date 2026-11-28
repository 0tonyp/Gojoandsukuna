#!/usr/bin/env python3
"""Checagem local dos fontes SEM Minecraft/Fabric no classpath (o build do Gradle não roda aqui).

Roda `javac --release 21 -proc:none -Xmaxerrs 5000 -XDrawDiagnostics` em todos os .java de src/main/java
e classifica os erros:

  (a) ERROS REAIS  — sintaxe/estrutura (qualquer arquivo) e erros semânticos em arquivos que NÃO dependem de
                     classes externas ausentes (ex.: jjk/logic). Fazem o script sair com código != 0.
  (b) INTERNOS     — símbolo não encontrado cujo `location:` é uma classe/pacote `jjk.*`
                     (um agente chamou algo que outro agente não escreveu, ou com outro nome).
  (c) DERIVADOS    — erros semânticos em arquivos que importam net.minecraft/net.fabricmc/com.mojang/
                     org.slf4j/org.spongepowered, e membros "não encontrados" em classes jjk que estendem
                     classes externas (podem ser herdados) — inconclusivos sem o classpath; só contagem, -v lista.
  (ext)            — símbolos/pacotes externos ausentes (esperado; só contagem).

O javac para na fase de parse se houver erro de sintaxe; nesse caso o script roda uma 2ª passada sem os
arquivos quebrados para ainda mostrar (b).

Uso: python3 tools/check_sources.py [-v] [--strict]     (--strict: (b) também falha)
"""
import argparse
import collections
import os
import re
import shutil
import subprocess
import sys
import tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "src", "main", "java")
EXTERNAL = ("net.minecraft", "net.fabricmc", "com.mojang", "org.slf4j", "org.spongepowered",
            "org.joml", "org.lwjgl", "org.jetbrains", "org.jspecify", "com.google", "it.unimi", "io.netty",
            "org.apache", "org.objectweb")

# Chaves do javac que são erro de verdade mesmo sem o classpath do Minecraft.
HARD_PREFIXES = (
    "compiler.err.expected", "compiler.err.illegal.start.of", "compiler.err.premature.eof",
    "compiler.err.not.stmt", "compiler.err.illegal.char", "compiler.err.illegal.esc.char",
    "compiler.err.illegal.unicode.esc", "compiler.err.unclosed", "compiler.err.orphaned",
    "compiler.err.else.without.if", "compiler.err.catch.without.try", "compiler.err.finally.without.try",
    "compiler.err.try.without.catch", "compiler.err.invalid", "compiler.err.malformed",
    "compiler.err.int.number.too.large", "compiler.err.variable.not.allowed",
    "compiler.err.feature.not.supported", "compiler.err.preview.feature", "compiler.err.restricted.type",
    "compiler.err.class.public.should.be.in.file", "compiler.err.duplicate.class",
    "compiler.err.already.defined", "compiler.err.missing.ret.stmt", "compiler.err.unreachable.stmt",
    "compiler.err.var.might", "compiler.err.cant.ref.non.effectively.final.var",
    "compiler.err.cant.assign.val.to", "compiler.err.break.outside.switch.loop",
    "compiler.err.cont.outside.loop", "compiler.err.ret.outside.meth", "compiler.err.undef.label",
    "compiler.err.repeated.modifier", "compiler.err.illegal.combination.of.modifiers",
    "compiler.err.mod.not.allowed.here", "compiler.err.missing.meth.body.or.decl.abstract",
    "compiler.err.empty.char.lit", "compiler.err.dot.class.expected", "compiler.err.array.dimension.missing",
    "compiler.err.underscore", "compiler.err.use.of.underscore", "compiler.err.initializer.must.be.able",
    "compiler.err.duplicate.case.label", "compiler.err.duplicate.default.label",
    "compiler.err.illegal.text.block", "compiler.err.text.block", "compiler.err.illegal.dot",
    "compiler.err.illegal.line.end", "compiler.err.this.as.identifier", "compiler.err.varargs",
    "compiler.err.wrong.number.type.args", "compiler.err.local.var.accessed.from.icls.needs.final",
    "compiler.err.record", "compiler.err.illegal.record", "compiler.err.enum",
    "compiler.err.default.label.not.allowed", "compiler.err.pattern", "compiler.err.flows.through",
)
SYMBOL_PREFIXES = ("compiler.err.cant.resolve", "compiler.err.doesnt.exist")

DIAG = re.compile(r"^(?P<file>.+?\.java):(?P<line>\d+):(?P<col>\d+): (?P<key>compiler\.err\.[\w.]+)(?:: (?P<args>.*))?$")
LOC = re.compile(r"\(compiler\.misc\.location(?P<v>\.1)?: (?P<kind>kindname\.[\w.]+), (?P<a>[^,()]*)(?:, (?P<b>[^()]*))?\)")
IMPORT = re.compile(r"^\s*import\s+(static\s+)?([\w.]+?)(\.\*)?\s*;", re.M)
TYPE_DECL = re.compile(r"\b(class|interface|record|enum)\s+(\w+)\s*(?:<[^{;]*?>)?\s*(?:\([^{;]*?\))?\s*"
                       r"(?:extends\s+([\w.<>,?&\s\[\]]+?))?\s*(?:implements\s+([\w.<>,?&\s\[\]]+?))?\s*"
                       r"(?:permits\s+[\w.,\s]+?)?\s*\{")
JAVA_LANG = {"Object", "Runnable", "Comparable", "Record", "Enum", "Iterable", "AutoCloseable", "Cloneable",
             "Exception", "RuntimeException", "Error", "Throwable", "Thread", "CharSequence"}


def is_external(name):
    return any(name == p or name.startswith(p + ".") for p in EXTERNAL)


def java_files():
    out = []
    for base, _dirs, files in os.walk(SRC):
        for f in sorted(files):
            if f.endswith(".java"):
                out.append(os.path.join(base, f))
    return sorted(out)


def run_javac(files, raw=True):
    tmp = tempfile.mkdtemp(prefix="jjk-check-")
    argfile = os.path.join(tmp, "sources.txt")
    with open(argfile, "w", encoding="utf-8") as fh:
        for f in files:
            fh.write('"' + f.replace("\\", "/") + '"\n')
    cmd = ["javac", "-J-Duser.language=en", "--release", "21", "-proc:none", "-encoding", "UTF-8",
           "-Xmaxerrs", "5000", "-Xmaxwarns", "0"]
    if raw:
        cmd.append("-XDrawDiagnostics")
    cmd += ["-d", os.path.join(tmp, "out"), "@" + argfile]
    try:
        p = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8",
                           errors="replace")
        return p.returncode, p.stdout
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


def resolve_paths(files, raw_output):
    """O javac em modo raw imprime só `Arquivo.java`; devolve o caminho absoluto de cada diagnóstico, na ordem.
    Nome único → direto. Nome repetido em pacotes diferentes → 2ª execução em modo normal (mesma ordem, caminho completo)."""
    by_base = collections.defaultdict(list)
    for f in files:
        by_base[os.path.basename(f)].append(os.path.abspath(f))
    heads = []
    for raw in raw_output.splitlines():
        m = DIAG.match(raw.strip())
        if m:
            heads.append((os.path.basename(m.group("file")), int(m.group("line"))))
    if all(len(by_base.get(b, [])) == 1 for b, _ in heads):
        return [by_base[b][0] for b, _ in heads]
    _code, normal = run_javac(files, raw=False)
    full = re.findall(r"^(.+?\.java):(\d+): error: ", normal, re.M)
    if len(full) == len(heads) and all(os.path.basename(p) == b and int(l) == line for (p, l), (b, line) in zip(full, heads)):
        return [os.path.abspath(p) for p, _ in full]
    return [(by_base.get(b) or [b])[0] for b, _ in heads]   # melhor esforço


class FileInfo:
    """Imports de um arquivo: nome simples → pacote de origem; e se depende de coisa externa."""

    def __init__(self, path):
        self.path = path
        try:
            text = open(path, encoding="utf-8", errors="replace").read()
        except OSError:
            text = ""
        self.simple = {}        # nome simples → nome qualificado importado
        self.ext_wildcard = False
        self.ext_static_wildcard = False
        self.external = False
        self.types = {}         # nome simples do tipo declarado no arquivo → lista de supertipos (nomes simples)
        clean = re.sub(r"/\*.*?\*/|//[^\n]*", " ", text, flags=re.S)
        for m in TYPE_DECL.finditer(clean):
            supers = []
            for group in (m.group(3), m.group(4)):
                if group:
                    for part in re.sub(r"<[^<>]*(?:<[^<>]*>[^<>]*)*>", "", group).split(","):
                        part = part.strip().split(" ")[0]
                        if part:
                            supers.append(part)
            self.types.setdefault(m.group(2), supers)
        for m in IMPORT.finditer(text):
            static, name, star = m.group(1), m.group(2), m.group(3)
            ext = is_external(name)
            self.external = self.external or ext
            if star:
                self.ext_wildcard = self.ext_wildcard or ext
                self.ext_static_wildcard = self.ext_static_wildcard or (ext and bool(static))
            else:
                self.simple[name.rsplit(".", 1)[-1]] = name
                if static:      # import static a.b.C.member → também registra C
                    owner = name.rsplit(".", 1)[0]
                    self.simple.setdefault(owner.rsplit(".", 1)[-1], owner)
        # nomes qualificados usados direto no código (sem import)
        if not self.external and re.search(r"\b(?:%s)\." % "|".join(re.escape(p) for p in EXTERNAL), text):
            self.external = True
        m = re.search(r"^\s*package\s+([\w.]+)\s*;", text, re.M)
        self.package = m.group(1) if m else ""


def external_ancestry(fqcn, infos, seen=None):
    """True se a classe jjk (ou algum supertipo jjk dela) estende/implementa um tipo de fora do projeto
    (Minecraft/Fabric...). Nesse caso, 'membro não encontrado' nela é inconclusivo: pode ser herdado."""
    seen = seen or set()
    if fqcn in seen:
        return False
    seen.add(fqcn)
    parts = fqcn.split(".")
    # acha o arquivo: jjk.a.Outer.Inner → jjk/a/Outer.java
    for cut in range(len(parts), 0, -1):
        path = os.path.abspath(os.path.join(SRC, *parts[:cut]) + ".java")
        if os.path.isfile(path):
            break
    else:
        return True          # classe jjk que nem existe: não dá para afirmar nada sobre os membros
    info = infos.get(path) or infos.setdefault(path, FileInfo(path))
    supers = info.types.get(parts[-1])
    if supers is None:
        return info.external
    for sup in supers:
        simple = sup.split(".")[-1]
        if "." in sup and is_external(sup):
            return True
        if simple in JAVA_LANG or sup.startswith("java."):
            continue
        imported = info.simple.get(sup.split(".")[0])
        if imported:
            if is_external(imported):
                return True
            if imported.startswith("jjk"):
                if external_ancestry(imported if "." not in sup else imported + sup[sup.index("."):], infos, seen):
                    return True
            continue
        if simple in info.types:                       # tipo aninhado/irmão no mesmo arquivo
            owner = ".".join(parts[:cut]) + ("" if simple == parts[cut - 1] else "." + simple)
            if external_ancestry(owner, infos, seen):
                return True
            continue
        same_pkg = os.path.join(os.path.dirname(path), simple + ".java")
        if os.path.isfile(same_pkg):
            if external_ancestry(info.package + "." + simple, infos, seen):
                return True
            continue
        if info.ext_wildcard or not imported:
            return True      # supertipo que não é do projeto nem java.lang → trata como externo
    return False


def classify(output, infos, files):
    """Devolve dict bucket → lista de (arquivo, linha, chave, descrição)."""
    buckets = {"a": [], "b": [], "c": [], "ext": []}
    paths = resolve_paths(files, output)
    index = -1
    for raw in output.splitlines():
        m = DIAG.match(raw.strip())
        if not m:
            continue
        index += 1
        path = paths[index]
        rel = os.path.relpath(path, ROOT)
        key = m.group("key")
        args = m.group("args") or ""
        info = infos.get(path) or infos.setdefault(path, FileInfo(path))
        entry = (rel, int(m.group("line")), key, args)

        if key.startswith(HARD_PREFIXES):
            buckets["a"].append(entry)
            continue

        if key.startswith("compiler.err.doesnt.exist"):
            pkg = args.strip()
            buckets["ext" if is_external(pkg) or not pkg.startswith("jjk") else "b"].append(entry)
            continue

        if key.startswith("compiler.err.cant.resolve"):
            parts = [p.strip() for p in args.split(",")]
            kind = parts[0] if parts else ""
            symbol = parts[1] if len(parts) > 1 else "?"
            loc = LOC.search(args)
            loc_kind = loc.group("kind") if loc else ""
            # tipo/pacote onde o símbolo foi procurado
            where = ""
            if loc:
                where = (loc.group("b") if loc.group("v") else loc.group("a")) or ""
                where = where.replace(", null", "").strip()
            imported = info.simple.get(symbol)
            if kind == "kindname.class" or kind == "kindname.interface":
                if loc_kind == "kindname.package":
                    buckets["ext" if is_external(where) else "b" if where.startswith("jjk") else "ext"].append(entry)
                elif imported:
                    buckets["ext" if is_external(imported) else "b" if imported.startswith("jjk") else "ext"].append(entry)
                elif info.ext_wildcard:
                    buckets["ext"].append(entry)      # pode vir de um import externo com *
                else:
                    buckets["b" if where.startswith("jjk") or not where else "ext"].append(entry)
                continue
            # método / variável / etc.
            if imported and is_external(imported):
                buckets["ext"].append(entry)              # import static de classe externa
            elif not where:
                buckets["ext" if info.external else "b"].append(entry)
            elif where.startswith("jjk"):
                own = where.split("<")[0].strip()
                own_file = os.path.abspath(os.path.join(SRC, *own.split(".")) + ".java")
                same_file = own_file == path or own.startswith(info.package + "." + os.path.basename(path)[:-5])
                if same_file and info.ext_static_wildcard:
                    buckets["c"].append(entry)            # pode vir de um import static externo com *
                elif external_ancestry(own, infos):
                    buckets["c"].append(entry)            # pode ser herdado de superclasse externa
                else:
                    buckets["b"].append(entry)
            else:
                buckets["ext" if is_external(where) or info.external else "b"].append(entry)
            continue

        # qualquer outro erro semântico
        buckets["c" if info.external else "a"].append(entry)
    return buckets


def describe(entry):
    rel, line, key, args = entry
    short = key.replace("compiler.err.", "")
    args = re.sub(r"\(compiler\.misc\.location(?:\.1)?: kindname\.(\w+), ([^()]*)\)", r"[em \1 \2]", args)
    args = args.replace("kindname.", "").replace(", null", "")
    return "%s:%d — %s: %s" % (rel, line, short, args)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("-v", "--verbose", action="store_true", help="lista também (c) e (ext)")
    ap.add_argument("--strict", action="store_true", help="(b) também faz o script falhar")
    ap.add_argument("--max", type=int, default=200, help="máximo de linhas por seção (padrão 200)")
    opts = ap.parse_args()

    if shutil.which("javac") is None:
        print("javac não encontrado no PATH", file=sys.stderr)
        return 2
    files = java_files()
    if not files:
        print("nenhum .java em " + SRC, file=sys.stderr)
        return 2
    infos = {os.path.abspath(f): FileInfo(f) for f in files}

    _code, out = run_javac(files)
    buckets = classify(out, infos, files)
    syntax_files = sorted({e[0] for e in buckets["a"] if e[2].startswith(HARD_PREFIXES)})
    second_pass = False
    only_parse = buckets["a"] and not (buckets["b"] or buckets["c"] or buckets["ext"])
    if only_parse and len(syntax_files) < len(files):
        # javac parou no parse: roda de novo sem os arquivos quebrados para ver os símbolos
        broken = {os.path.abspath(os.path.join(ROOT, f)) for f in syntax_files}
        rest = [f for f in files if os.path.abspath(f) not in broken]
        _code2, out2 = run_javac(rest)
        b2 = classify(out2, infos, rest)
        broken_names = {os.path.basename(f)[:-5] for f in broken}

        def from_broken(e):
            sym = [p.strip() for p in e[3].split(",")]
            return (len(sym) > 1 and sym[1] in broken_names) or any(n in e[3] for n in broken_names)

        buckets["b"] = [e for e in b2["b"] if not from_broken(e)]
        buckets["c"] = b2["c"]
        buckets["ext"] = b2["ext"]
        buckets["a"] += b2["a"]
        second_pass = True

    def section(title, items, always=True):
        print("\n== %s: %d" % (title, len(items)))
        if not always and not opts.verbose:
            by_key = collections.Counter(e[2].replace("compiler.err.", "") for e in items)
            for k, n in by_key.most_common(12):
                print("   %5d  %s" % (n, k))
            return
        for e in sorted(set(items))[:opts.max]:
            print("  " + describe(e))
        if len(set(items)) > opts.max:
            print("  ... (+%d)" % (len(set(items)) - opts.max))

    print("check_sources: %d arquivos .java em src/main/java (javac --release 21, sem classpath de Minecraft)" % len(files))
    if second_pass:
        print("ATENÇÃO: há erro de sintaxe; (b)/(c)/(ext) vêm de uma 2ª passada sem: " + ", ".join(syntax_files))
    section("(a) ERROS REAIS (sintaxe/estrutura ou arquivo sem dependência externa)", buckets["a"])
    section("(b) SÍMBOLOS jjk.* NÃO ENCONTRADOS (inconsistência entre agentes)", buckets["b"])
    section("(c) derivados de classes externas ausentes (inconclusivos)", buckets["c"], always=False)
    section("(ext) símbolos/pacotes externos ausentes (esperado)", buckets["ext"], always=False)

    # resumo de (b) por classe procurada
    if buckets["b"]:
        per = collections.Counter()
        for e in buckets["b"]:
            m = LOC.search(e[3])
            where = ((m.group("b") if m.group("v") else m.group("a")) if m else e[3]) or "?"
            per[where.replace(", null", "").strip()] += 1
        print("\n(b) por local:")
        for k, n in per.most_common(25):
            print("   %5d  %s" % (n, k))

    print("\nRESUMO: (a)=%d  (b)=%d  (c)=%d  (ext)=%d" % tuple(len(buckets[k]) for k in ("a", "b", "c", "ext")))
    if buckets["a"]:
        print("FALHOU: há erros reais (a).")
        return 1
    if opts.strict and buckets["b"]:
        print("FALHOU (--strict): há símbolos internos não encontrados (b).")
        return 1
    print("OK: nenhum erro de sintaxe." + (" Revise (b)." if buckets["b"] else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main())
