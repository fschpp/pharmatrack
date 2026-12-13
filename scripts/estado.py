#!/usr/bin/env python3
"""Estado del proyecto, a partir de tareas/dependencias.json, progreso/*.md y las ramas tarea/* de origin.

  python3 scripts/estado.py                 reescribe PROGRESS.md
  python3 scripts/estado.py --siguiente     muestra qué sigue (primero lo que quedó a medias, después lo que está listo)
  python3 scripts/estado.py --paquete [ID]  imprime la ficha de la tarea y los archivos que hay que leer

Una tarea terminada vive en main (progreso/<ID>.md con "estado: hecho"). Una tarea a medias o bloqueada
vive solo en su rama tarea/<ID>, que se lee de origin. Sin red, sin remoto o con FARMACIA_SIN_RED=1
se usa solo lo que hay en esta copia.
"""
import json
import os
import pathlib
import re
import subprocess
import sys

RAIZ = pathlib.Path(__file__).resolve().parent.parent
MAX_LINEAS_POR_ARCHIVO = 600


def parsear(texto):
    info = {"estado": "pendiente", "fecha": "", "rama": "", "notas": [], "en_rama": False}
    for linea in texto.splitlines():
        m = re.match(r"(estado|fecha|rama):\s*(.*)", linea)
        if m:
            info[m[1]] = m[2].strip()
        elif linea.startswith("- "):
            info["notas"].append(linea[2:].strip())
    return info


def progreso(tarea):
    archivo = RAIZ / "progreso" / f"{tarea}.md"
    return parsear(archivo.read_text(encoding="utf-8") if archivo.exists() else "")


def git(*args):
    return subprocess.run(["git", *args], cwd=RAIZ, capture_output=True, text=True,
                          encoding="utf-8", errors="replace", timeout=90)


def remotas(ids):
    """Estado de las tareas que tienen rama tarea/<ID> en origin (a medias, bloqueadas o sin integrar).
    Devuelve {} si no hay red, ni remoto, o si FARMACIA_SIN_RED está definida."""
    if os.environ.get("FARMACIA_SIN_RED") or not ids:
        return {}
    try:
        raiz = git("rev-parse", "--show-toplevel")
        if raiz.returncode != 0 or pathlib.Path(raiz.stdout.strip()).resolve() != RAIZ:
            return {}
        if git("fetch", "-q", "origin", "+refs/heads/tarea/*:refs/remotes/origin/tarea/*").returncode != 0:
            return {}
        encontradas = {}
        for tarea in ids:
            if git("rev-parse", "--verify", "-q", f"refs/remotes/origin/tarea/{tarea}").returncode != 0:
                continue
            leido = git("show", f"origin/tarea/{tarea}:progreso/{tarea}.md")
            info = parsear(leido.stdout if leido.returncode == 0 else "")
            if info["estado"] == "pendiente":
                info["estado"] = "en-curso"
            info["rama"] = info["rama"] or f"tarea/{tarea}"
            info["en_rama"] = True
            encontradas[tarea] = info
        return encontradas
    except (OSError, subprocess.SubprocessError):
        return {}


def lineas_de(nombre):
    archivo = RAIZ / "progreso" / nombre
    if not archivo.exists():
        return []
    return [l for l in archivo.read_text(encoding="utf-8").splitlines() if l.startswith("- ")]


def cargar():
    tareas = json.loads((RAIZ / "tareas" / "dependencias.json").read_text(encoding="utf-8"))["tareas"]
    info = {t["id"]: progreso(t["id"]) for t in tareas}
    hechas = {i for i, p in info.items() if p["estado"] == "hecho"}
    info.update(remotas([t["id"] for t in tareas if t["quien"] == "claude" and t["id"] not in hechas]))
    return tareas, info, hechas


def rutas_de_la_ficha(texto):
    """Rutas entre comillas invertidas al principio de cada ítem de la sección '## Leé ...'."""
    rutas, dentro = [], False
    for linea in texto.splitlines():
        if linea.startswith("## "):
            dentro = linea.lower().startswith("## leé")
            continue
        if dentro:
            m = re.match(r"\s*(?:[-*]|\d+\.)\s*`([^`]+)`", linea)
            if m:
                rutas.append(m[1])
    return rutas


def contenido(ruta):
    archivo = RAIZ / ruta
    if not archivo.exists():
        return "(no existe todavía: lo creás vos en esta tarea)"
    lineas = archivo.read_text(encoding="utf-8").splitlines()
    if len(lineas) > MAX_LINEAS_POR_ARCHIVO:
        return "\n".join(lineas[:MAX_LINEAS_POR_ARCHIVO]) + f"\n... (recortado: {len(lineas) - MAX_LINEAS_POR_ARCHIVO} líneas más)"
    return "\n".join(lineas)


def listas(tareas, info, hechas):
    """Tareas de Claude con las dependencias cumplidas: (a retomar, nuevas), en el orden en que conviene hacerlas."""
    abiertas = [(n, t) for n, t in enumerate(tareas)
                if t["quien"] == "claude" and t["id"] not in hechas and all(d in hechas for d in t["depende"])]
    retomar = [t for _, t in abiertas if info[t["id"]]["estado"] in ("en-curso", "hecho")]
    nuevas = [t for _, t in sorted(abiertas, key=lambda x: (x[1].get("prioridad", 5), x[0]))
              if info[t["id"]]["estado"] not in ("en-curso", "hecho", "bloqueada")]
    return retomar, nuevas


def bloqueadas(tareas, info, hechas):
    return [t for t in tareas if t["id"] not in hechas and info[t["id"]]["estado"] == "bloqueada"]


def paquete(pedida):
    tareas, info, hechas = cargar()
    if pedida:
        t = next((x for x in tareas if x["id"] == pedida.upper()), None)
        if t is None:
            print(f"No existe la tarea {pedida}. Ver tareas/dependencias.json.")
            return 1
        if t["quien"] != "claude":
            print(f"{t['id']} es una tarea de una persona: ver README.md.")
            return 1
    else:
        retomar, nuevas = listas(tareas, info, hechas)
        if not retomar and not nuevas:
            print("No hay tareas listas para Claude. Ejecutá: python3 scripts/estado.py --siguiente")
            return 1
        t = (retomar + nuevas)[0]
    faltan = [d for d in t["depende"] if d not in hechas]
    if t["id"] in hechas:
        print(f"{t['id']} ya está hecha (progreso/{t['id']}.md). Elegí otra con --siguiente.")
        return 1
    if faltan:
        print(f"FALTAN DEPENDENCIAS de {t['id']}: {', '.join(faltan)} no figuran como hechas en progreso/.")
        print("Si recién se integraron, hacé: git fetch origin && git merge --ff-only origin/main. Si no, avisale al usuario y terminá.")
        return 2
    ficha = RAIZ / "tareas" / f"{t['id']}.md"
    texto = ficha.read_text(encoding="utf-8")
    p = info[t["id"]]
    print(f"##### PAQUETE DE {t['id']} · {t['nombre']}")
    print(f"Dependencias cumplidas: {', '.join(t['depende']) or 'ninguna'}")
    print(f"Alcance (CI rechaza cualquier otro archivo): {', '.join(t['toca'])}, progreso/{t['id']}.md")
    if p["en_rama"]:
        print(f"YA EXISTE la rama tarea/{t['id']} en origin (estado: {p['estado']}). Retomala, no empieces de cero:")
        print(f"  git checkout -b tarea/{t['id']} origin/tarea/{t['id']}")
        if p["notas"]:
            print(f"Lo que dejó anotado la sesión anterior en progreso/{t['id']}.md:")
            for nota in p["notas"]:
                print(f"  - {nota}")
        if p["estado"] == "hecho":
            print("Está hecha en su rama pero no llegó a main: empujá, esperá CI (bash scripts/esperar_ci.sh) y, si pide integrar main, hacelo.")
    else:
        print(f"Rama de trabajo nueva: git checkout -b tarea/{t['id']} origin/main")
    print("\n##### FICHA (tareas/%s.md)\n" % t["id"])
    print(texto)
    for ruta in rutas_de_la_ficha(texto):
        print(f"\n##### ARCHIVO {ruta}\n")
        print(contenido(ruta))
    print("\n##### FIN DEL PAQUETE: no hace falta leer nada más.")
    return 0


def siguiente():
    tareas, info, hechas = cargar()
    abiertas = [t for t in tareas if t["id"] not in hechas]
    retomar, nuevas = listas(tareas, info, hechas)
    de_persona = [t for t in abiertas if t["quien"] == "persona" and info[t["id"]]["estado"] != "bloqueada"
                  and all(d in hechas for d in t["depende"])]
    for t in retomar:
        p = info[t["id"]]
        que = "hecha en su rama, falta integrarla" if p["estado"] == "hecho" else "quedó a medias"
        print(f"RETOMAR: {t['id']} · {t['nombre']} ({que}; rama {p['rama']}) → python3 scripts/estado.py --paquete {t['id']}")
    if nuevas:
        print(f"SIGUIENTE: {nuevas[0]['id']} · {nuevas[0]['nombre']} (python3 scripts/estado.py --paquete {nuevas[0]['id']})")
        if len(nuevas) > 1:
            print("TAMBIÉN LISTAS (independientes): " + " ".join(x["id"] for x in nuevas[1:]))
    for t in bloqueadas(tareas, info, hechas):
        notas = info[t["id"]]["notas"]
        motivo = notas[0] if notas else "sin motivo anotado"
        if t["quien"] == "claude":
            print(f"BLOQUEADA: {t['id']} · {t['nombre']} — {motivo} (la retoma el usuario con «Retomá la tarea {t['id']}»)")
        else:
            print(f"BLOQUEADA: {t['id']} · {t['nombre']} — {motivo} (hay que replanificar con el usuario)")
    for t in de_persona:
        print(f"TE TOCA A VOS: {t['id']} · {t['nombre']} (ver README.md)")
    if not abiertas:
        print("NO QUEDAN TAREAS")
    elif not retomar and not nuevas and not de_persona:
        print("NADA LISTO: revisar tareas bloqueadas o dependencias en PROGRESS.md")


def escribir_progress():
    tareas, info, hechas = cargar()

    def espera(t):
        return [d for d in t["depende"] if d not in hechas]

    abiertas = [t for t in tareas if t["id"] not in hechas]
    retomar, nuevas = listas(tareas, info, hechas)
    de_persona = [t for t in abiertas if t["quien"] == "persona" and not espera(t)
                  and info[t["id"]]["estado"] != "bloqueada"]

    salida = ["# PROGRESS", "<!-- Generado por scripts/estado.py: editar progreso/<ID>.md, no este archivo. -->", ""]
    salida.append("## Current Focus")
    if retomar:
        salida.append(f"Retomar: {retomar[0]['id']} · {retomar[0]['nombre']}.")
    elif nuevas:
        salida.append(f"Siguiente: {nuevas[0]['id']} · {nuevas[0]['nombre']}.")
    elif de_persona:
        salida.append(f"Esperando a una persona: {de_persona[0]['id']} · {de_persona[0]['nombre']}.")
    else:
        salida.append("Sin tareas pendientes." if not abiertas else "Hay tareas bloqueadas.")
    salida += ["", "## Todo List", "### [ ] Todo"]
    for t in abiertas:
        estado = info[t["id"]]["estado"]
        if estado in ("en-curso", "hecho"):
            continue
        quien = " (persona)" if t["quien"] == "persona" else ""
        if estado == "bloqueada":
            detalle = "BLOQUEADA"
        else:
            detalle = "espera " + ", ".join(espera(t)) if espera(t) else "lista"
        salida.append(f"- [ ] {t['id']} · {t['nombre']}{quien}: {detalle}")
    salida += ["", "### [/] In Progress"]
    for t in abiertas:
        p = info[t["id"]]
        rama = p["rama"] or f"tarea/{t['id']}"
        if p["estado"] == "en-curso":
            salida.append(f"- [/] {t['id']} · {t['nombre']} ({rama})")
        elif p["estado"] == "hecho":
            salida.append(f"- [/] {t['id']} · {t['nombre']} ({rama}: hecha, falta integrarla en main)")
    salida += ["", "### [x] Done"]
    salida += [l.replace("- ", "- [x] ", 1) for l in lineas_de("_historial.md")]
    for t in tareas:
        if t["id"] in hechas:
            extra = ", ".join(x for x in (info[t["id"]]["fecha"], info[t["id"]]["rama"]) if x)
            salida.append(f"- [x] {t['id']} · {t['nombre']}" + (f" ({extra})" if extra else ""))
    salida += ["", "## Latest Blockers/Discoveries"]
    for t in tareas:
        salida += [f"- ({t['id']}) {n}" for n in info[t["id"]]["notas"]]
    salida += lineas_de("_descubrimientos.md")
    (RAIZ / "PROGRESS.md").write_text("\n".join(salida) + "\n", encoding="utf-8")
    print("PROGRESS.md actualizado")


def main():
    args = sys.argv[1:]
    if "--paquete" in args:
        resto = [a for a in args if a != "--paquete"]
        sys.exit(paquete(resto[0] if resto else None))
    if "--siguiente" in args:
        siguiente()
    else:
        escribir_progress()


if __name__ == "__main__":
    main()
