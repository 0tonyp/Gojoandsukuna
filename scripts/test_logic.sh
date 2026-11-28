#!/usr/bin/env bash
# Testes da lógica pura (jjk.logic) SEM Gradle e SEM Minecraft:
#   baixa o JUnit Console Standalone do Maven Central para .cache/, compila com javac --release 21 e roda.
# Uso: scripts/test_logic.sh            (saída resumida também em scripts/ultimo_teste_logica.txt)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JUNIT_VERSION="${JUNIT_VERSION:-1.11.4}"
CACHE="$ROOT/.cache"
JAR="$CACHE/junit-platform-console-standalone-$JUNIT_VERSION.jar"
URL="https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/$JUNIT_VERSION/junit-platform-console-standalone-$JUNIT_VERSION.jar"
OUT="$CACHE/logic-classes"
REPORT="$ROOT/scripts/ultimo_teste_logica.txt"
LOG="$CACHE/logic-test.log"

mkdir -p "$CACHE"
if [ ! -s "$JAR" ]; then
  echo "[test_logic] baixando JUnit $JUNIT_VERSION ..."
  curl -fsSL --retry 3 -o "$JAR.tmp" "$URL"
  mv "$JAR.tmp" "$JAR"
fi

rm -rf "$OUT"
mkdir -p "$OUT/main" "$OUT/test"

echo "[test_logic] compilando src/main/java/jjk/logic ..."
javac --release 21 -Xlint:all -Werror -proc:none -encoding UTF-8 -d "$OUT/main" "$ROOT"/src/main/java/jjk/logic/*.java

echo "[test_logic] compilando src/test/java/jjk/logic ..."
javac --release 21 -proc:none -encoding UTF-8 -cp "$OUT/main:$JAR" -d "$OUT/test" "$ROOT"/src/test/java/jjk/logic/*.java

echo "[test_logic] rodando testes ..."
set +e
java -jar "$JAR" execute --class-path "$OUT/main:$OUT/test" --scan-class-path "$OUT/test" \
     --disable-banner --disable-ansi-colors --details=tree --details-theme=ascii > "$LOG" 2>&1
STATUS=$?
set -e

SUMMARY="$(grep -E '^\[ +[0-9]+ (containers|tests) ' "$LOG" || true)"
{
  echo "Testes de lógica pura (jjk.logic) — $(date -u '+%Y-%m-%d %H:%M:%S UTC')"
  echo "javac/java: $(javac -version 2>&1 | tail -n 1) | JUnit Console $JUNIT_VERSION | código de saída: $STATUS"
  echo
  echo "$SUMMARY"
  echo
  echo "Por classe:"
  for f in "$ROOT"/src/test/java/jjk/logic/*Test.java; do
    c="$(basename "$f" .java)"
    n="$(grep -cE '^\s*@Test' "$f" || true)"
    echo "  $c: $n testes"
  done
  if [ "$STATUS" -ne 0 ]; then
    echo
    echo "FALHAS:"
    grep -nE '\[X\]|=> |MethodSource' "$LOG" | head -n 80 || true
  fi
} > "$REPORT"

cat "$REPORT"
if [ "$STATUS" -ne 0 ]; then
  echo "[test_logic] FALHOU — log completo em $LOG" >&2
  tail -n 60 "$LOG" >&2
fi
exit "$STATUS"
