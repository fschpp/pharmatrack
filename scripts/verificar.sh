#!/usr/bin/env bash
# Compila el núcleo y corre sus pruebas, sin Gradle ni Android.
#   bash scripts/verificar.sh T01        pruebas de la tarea T01
#   bash scripts/verificar.sh            contrato + tareas marcadas como hechas en progreso/
#   bash scripts/verificar.sh --todas    todas las pruebas
set -euo pipefail
cd "$(dirname "$0")/.."
H=.herramientas
VERSION_KOTLIN=2.2.20
K="$H/node_modules/kotlin-compiler/lib"
mkdir -p "$H"
if [ ! -f "$K/kotlin-compiler.jar" ]; then
  echo "Descargando el compilador de Kotlin $VERSION_KOTLIN desde npm..."
  npm install --silent --no-audit --no-fund --prefix "$H" "kotlin-compiler@$VERSION_KOTLIN" >/dev/null
fi
if command -v java >/dev/null 2>&1; then
  JAVA=java
else
  if [ ! -x "$H/venv/bin/python" ]; then
    python3 -m venv "$H/venv"
    "$H/venv/bin/pip" install -q jdk4py
  fi
  JAVA="$("$H/venv/bin/python" -c 'from jdk4py import JAVA; print(JAVA)')"
fi
CP="$K/kotlin-stdlib.jar:$K/kotlin-test.jar"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS 2>/dev/null || true
UTF8=(-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8)
rm -rf "$H/out"
mkdir -p "$H/out"
echo "Compilando..."
"$JAVA" "${UTF8[@]}" -cp "$K/kotlin-compiler.jar" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib -no-reflect -nowarn -Xallow-kotlin-package -jvm-target 17 \
  -classpath "$CP" -d "$H/out" \
  core/src/main/kotlin core/src/test/kotlin scripts/shim

if [ "${1:-}" = "--todas" ]; then
  FILTROS=()
elif [ $# -gt 0 ]; then
  FILTROS=("$@")
else
  mapfile -t FILTROS < <(grep -l '^estado: *hecho' progreso/T*.md 2>/dev/null | sed -E 's#.*/(T[0-9]+)\.md#\1#')
  FILTROS+=(Contrato)
fi
"$JAVA" "${UTF8[@]}" -cp "$H/out:$CP" farmacia.runner.RunnerKt "$H/out" ${FILTROS[@]+"${FILTROS[@]}"}
