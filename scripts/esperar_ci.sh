#!/usr/bin/env bash
# Después de "git push": espera el resultado de CI del último commit de la rama actual.
# Sale con 0 si pasó, 1 si falló, 2 si todavía no terminó (volver a ejecutarlo)
# y 3 si pasó pero la tarea no se integró en main.
# Puede tardar hasta 9 minutos: ejecutarlo con un timeout de 600000 ms.
set -uo pipefail
cd "$(git rev-parse --show-toplevel)" || exit 2
rama="$(git rev-parse --abbrev-ref HEAD)"
sha="$(git rev-parse HEAD)"
archivo="$(printf '%s' "$rama" | tr '/' '-').txt"
for _ in $(seq 1 "${INTENTOS:-36}"); do
  if git fetch -q origin ci-estado 2>/dev/null; then
    informe="$(git show "FETCH_HEAD:$archivo" 2>/dev/null || true)"
    if printf '%s\n' "$informe" | grep -q "^commit: $sha"; then
      printf '%s\n' "$informe"
      printf '%s\n' "$informe" | grep -q '^resultado: success' || exit 1
      tarea="${rama#tarea/}"
      if [ "$rama" != "$tarea" ] && grep -q '^estado: *hecho' "progreso/$tarea.md" 2>/dev/null \
        && ! printf '%s\n' "$informe" | grep -q '^integrada: si'; then
        echo "CI pasó pero la tarea NO está en main. Ejecutá:"
        echo "  git fetch origin && git merge --no-edit origin/main && git push && bash scripts/esperar_ci.sh"
        exit 3
      fi
      exit 0
    fi
  fi
  sleep "${PAUSA:-15}"
done
echo "CI todavía no terminó. Volvé a ejecutar: bash scripts/esperar_ci.sh"
exit 2
