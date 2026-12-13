#!/usr/bin/env bash
# Último paso de GitHub Actions. Si todo pasó y la tarea está marcada como hecha, la integra en main.
# Publica el resultado en la rama "ci-estado" (un archivo por rama) y el APK como release.
set -euo pipefail

principal() {
  : "${RAMA:?}" "${SHA:?}" "${RESULTADO:?}"
  git config user.name "ci"
  git config user.email "ci@users.noreply.github.com"
  local archivo tarea integrada informe firma
  archivo="$(printf '%s' "$RAMA" | tr '/' '-').txt"
  tarea="${RAMA#tarea/}"
  firma="$(cat logs/firma.txt 2>/dev/null || echo desconocida)"
  integrada=no

  if [ "$RESULTADO" = success ] && [ "$RAMA" != "$tarea" ] && grep -q '^estado: *hecho' "progreso/$tarea.md" 2>/dev/null; then
    for intento in 1 2 3; do
      git fetch -q origin main
      # Solo se integra lo que se probó: la rama tiene que contener todo main.
      if ! git merge-base --is-ancestor origin/main "$SHA"; then
        integrada="no (main avanzó)"
        break
      fi
      git checkout -q -f -B main origin/main
      git merge -q --no-ff -m "integra $RAMA" "$SHA"
      python3 scripts/estado.py >/dev/null
      git add PROGRESS.md
      git diff --cached --quiet || git commit -qm "progreso: $tarea"
      if git push -q origin main; then
        integrada=si
        break
      fi
      sleep $((intento * 5))
    done
  fi

  informe="$(mktemp)"
  {
    echo "commit: $SHA"
    echo "rama: $RAMA"
    echo "resultado: $RESULTADO"
    echo "integrada: $integrada"
    echo "firma: $firma"
    if [ "$RESULTADO" != success ]; then
      for log in logs/*.log; do
        [ -f "$log" ] || continue
        echo
        echo "===== $log: líneas con errores ====="
        grep -nE -A6 '^e: |error:|FALLA|FAILED|What went wrong|Could not|Exception:|AssertionError' "$log" | head -80 || true
        echo "===== $log: final ====="
        tail -n 40 "$log"
      done
    fi
  } >"$informe"

  publicar "$informe" "$archivo"

  if [ "$RESULTADO" = success ] && [ -f apk/app-debug.apk ] && { [ "$integrada" = si ] || [ "$RAMA" = main ]; }; then
    gh release create "apk-${NUMERO:-0}" apk/app-debug.apk --title "Farmacia ${NUMERO:-0}" \
      --notes "Desde $RAMA. Firma: $firma." || echo "No se pudo publicar el APK"
  fi
}

publicar() {
  local informe="$1" archivo="$2" dir
  dir="$(mktemp -d)/estado"
  for intento in 1 2 3 4 5; do
    if git fetch -q origin ci-estado 2>/dev/null; then
      git worktree add -q -f --detach "$dir" FETCH_HEAD
    else
      git worktree add -q -f --detach "$dir" HEAD
      git -C "$dir" checkout -q --orphan "ci-estado-$$-$intento"
      git -C "$dir" rm -rqf .
    fi
    cp "$informe" "$dir/$archivo"
    git -C "$dir" add "$archivo"
    git -C "$dir" commit -qm "ci: $RAMA $RESULTADO" --allow-empty
    if git -C "$dir" push -q origin HEAD:refs/heads/ci-estado; then
      git worktree remove --force "$dir"
      return 0
    fi
    git worktree remove --force "$dir"
    sleep $((intento * 3))
  done
  return 1
}

principal "$@"
exit
