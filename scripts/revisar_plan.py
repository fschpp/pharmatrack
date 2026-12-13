#!/usr/bin/env python3
"""Revisa el plan (tareas/dependencias.json) y que la rama actual no salga del alcance de su tarea.

  python3 scripts/revisar_plan.py           grafo + alcance (si la rama es tarea/TXX)
  python3 scripts/revisar_plan.py --grafo   solo el grafo

Sale con 1 si algo está mal. Las líneas que empiezan con "FALLA" son las que CI copia al informe.
"""
import json
import os
import pathlib
import re
import subprocess
import sys

RAIZ = pathlib.Path(__file__).resolve().parent.parent


def cargar():
    return json.loads((RAIZ / "tareas" / "dependencias.json").read_text(encoding="utf-8"))["tareas"]


def regex_de(patron):
    """Glob con ** (cualquier ruta) y * (un nivel) convertido a expresión regular."""
    salida, i = "", 0
    while i < len(patron):
        if patron.startswith("**", i):
            salida += ".*"
            i += 2
        elif patron[i] == "*":
            salida += "[^/]*"
            i += 1
        else:
            salida += re.escape(patron[i])
            i += 1
    return re.compile("^" + salida + "$")


def se_superponen(a, b):
    if "*" not in a and "*" not in b:
        return a == b
    if "*" not in a:
        return bool(regex_de(b).match(a))
    if "*" not in b:
        return bool(regex_de(a).match(b))
    pa, pb = a.split("*")[0], b.split("*")[0]
    return pa.startswith(pb) or pb.startswith(pa)


def revisar_grafo(tareas):
    errores = []
    ids = [t["id"] for t in tareas]
    if len(set(ids)) != len(ids):
        errores.append("hay ids repetidos")
    por_id = {t["id"]: t for t in tareas}
    for t in tareas:
        for d in t["depende"]:
            if d not in por_id:
                errores.append(f"{t['id']} depende de {d}, que no existe")
        if t["quien"] == "claude" and not (RAIZ / "tareas" / f"{t['id']}.md").exists():
            errores.append(f"falta la ficha tareas/{t['id']}.md")
        if t["quien"] == "persona" and t["toca"]:
            errores.append(f"{t['id']} es de una persona y no debería tener 'toca'")
    if errores:
        return errores

    ancestros = {}

    def ancestros_de(i, visitando=()):
        if i in visitando:
            errores.append("hay un ciclo de dependencias que pasa por " + i)
            return set()
        if i not in ancestros:
            acumulado = set()
            for d in por_id[i]["depende"]:
                acumulado |= {d} | ancestros_de(d, visitando + (i,))
            ancestros[i] = acumulado
        return ancestros[i]

    for i in ids:
        ancestros_de(i)
    if errores:
        return errores

    for n, a in enumerate(tareas):
        for b in tareas[n + 1:]:
            if a["id"] in ancestros[b["id"]] or b["id"] in ancestros[a["id"]]:
                continue
            for pa in a["toca"]:
                for pb in b["toca"]:
                    if se_superponen(pa, pb):
                        errores.append(f"{a['id']} y {b['id']} no dependen una de otra pero ambas tocan {pa} / {pb}")
    return errores


def rama_actual():
    if os.environ.get("GITHUB_REF_NAME"):
        return os.environ["GITHUB_REF_NAME"]
    r = subprocess.run(["git", "rev-parse", "--abbrev-ref", "HEAD"], capture_output=True, text=True, cwd=RAIZ)
    return r.stdout.strip()


def revisar_alcance(tareas):
    rama = rama_actual()
    if not rama.startswith("tarea/"):
        return []
    tarea = rama[len("tarea/"):]
    t = next((x for x in tareas if x["id"] == tarea), None)
    if t is None:
        return [f"la rama {rama} no corresponde a ninguna tarea del plan"]
    r = subprocess.run(["git", "diff", "--name-only", "origin/main...HEAD"], capture_output=True, text=True, cwd=RAIZ)
    if r.returncode != 0:
        print("AVISO: no se pudo comparar con origin/main; se omite la revisión de alcance.")
        return []
    permitidos = [regex_de(p) for p in t["toca"]] + [regex_de(f"progreso/{tarea}.md")]
    fuera = [f for f in r.stdout.splitlines() if f and not any(p.match(f) for p in permitidos)]
    if not fuera:
        return []
    return [f"{tarea} modificó archivos fuera de su alcance: {', '.join(fuera)}. "
            "No edites pruebas, contratos ni archivos de otras tareas; si de verdad hace falta, "
            f"dejá {tarea} como bloqueada y explicalo en progreso/{tarea}.md"]


def main():
    tareas = cargar()
    errores = revisar_grafo(tareas)
    if not errores and "--grafo" not in sys.argv:
        errores = revisar_alcance(tareas)
    for e in errores:
        print("FALLA plan: " + e)
    if errores:
        sys.exit(1)
    print("Plan OK")


if __name__ == "__main__":
    main()
