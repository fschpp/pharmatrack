# Farmacia

App Android para llevar el stock de medicamentos y recordar cuándo pedir la receta y cuándo comprar, en dos celulares que comparten los datos por Drive. Se construye con sesiones de Claude, una tarea por vez. Plan: `PLAN.md` · Estado: `PROGRESS.md` · Tareas: `tareas/`.

## Cómo avanzar
En una sesión nueva de Claude Code (web), mandá este mensaje:

> Ejecutá la siguiente tarea de mi repo pharmatrack (si no está en la sesión, agregalo con acceso push) y seguí CLAUDE.md

La sesión elige la tarea, la hace, espera a GitHub Actions y, si todo pasa, la integra en `main`. Al terminar te dice qué sigue. Repetí el mensaje hasta que diga **TE TOCA A VOS** (pasos H2 y H3).

- **Una tarea concreta:** «Ejecutá la tarea T05 de mi repo pharmatrack (si no está en la sesión, agregalo con acceso push) y seguí CLAUDE.md».
- **Varias sesiones a la vez:** solo con tareas distintas y nombradas por ID (la respuesta de cada sesión lista las «TAMBIÉN LISTAS»). No mandes el mensaje general dos veces al mismo tiempo: las dos elegirían la misma tarea.
- **Sesión cortada por el límite del plan:** mandá de nuevo el mensaje general; la nueva sesión retoma la rama donde quedó.
- **Tarea bloqueada:** la sesión te cuenta la causa. Si tenés una pista, mandá «Retomá la tarea TXX de mi repo pharmatrack (…) y seguí CLAUDE.md» y agregala.

## Pasos que hacés vos
No hay que probar pantallas a mano salvo en H2 y H3. El orden de todo está en `PLAN.md`.

### H1 · Crear el repositorio (una vez, unos 10 minutos)
1. En GitHub, creá un repositorio **público** llamado `pharmatrack`, vacío (sin README, sin licencia, sin `.gitignore`).
2. *Settings → Secrets and variables → Actions → New repository secret*: nombre `FIRMA_BASE64`, valor: **todo** el texto de `clave_firma_NO_SUBIR.txt`. Esa clave firma la app; sin ella cada APK nuevo se firma distinto y no se puede instalar encima del anterior. No la subas al repositorio ni la compartas.
3. En el repositorio: *Add file → Create new file*, nombre `.github/workflows/ci.yml` (al escribir las barras se crean las carpetas), pegá el contenido del archivo `ci.yml` y *Commit changes* directo a `main`. (GitHub no deja que una sesión de Claude cree ese archivo; por eso lo hacés vos.) Esa primera corrida de CI sale en rojo: es normal, todavía no hay nada más.
4. Abrí una sesión nueva con `farmacia-kit.zip` adjunto y mandá: «Ejecutá la tarea T00 de mi repo pharmatrack. Te adjunto el kit (farmacia-kit.zip): agregá el repo con acceso push, descomprimilo en su raíz y seguí CLAUDE.md y tareas/T00.md.»
5. Después seguí con el mensaje de «Cómo avanzar».

### H2 · Probar Drive en los dos celulares (unos 15 minutos)
Lo pide la sesión cuando T11 está integrada. Es lo único que no se puede probar sin celulares reales y de lo que depende la sincronización.
1. En los dos celulares abrí `https://github.com/<tu usuario>/pharmatrack/releases/latest`, bajá `app-debug.apk` e instalalo (Android te pide permitir instalar desde el navegador).
2. En Drive creá una carpeta (por ejemplo `farmacia`) y compartila con la cuenta de Google del otro celular, como *Editor*. En el otro celular, desde *Compartidos conmigo*, usá *Agregar acceso directo a Drive* para que la carpeta aparezca en *Mi unidad*.
3. En cada celular, en la app: escribí un nombre distinto («celular-1», «celular-2»), tocá **Crear mi archivo** y guardalo dentro de la carpeta compartida. Después tocá **Elegir el archivo del otro** y elegí el del otro celular (puede tardar un rato en aparecer).
4. Tocá **Probar** en el celular 1 (puede decir PENDIENTE), después en el 2 y otra vez en el 1. Los dos tienen que decir **PASA**. Si dice PENDIENTE, esperá un minuto y repetí: Drive tarda en copiar el archivo.
5. Contale a una sesión: «H2: pasa en los dos celulares» o «H2: falla» con el texto que muestra la pantalla. (Mensaje sugerido: «En mi repo pharmatrack (agregalo con acceso push), H2: <resultado>. Seguí CLAUDE.md.»)

### H3 · Instalar la versión final y cargar los datos (unos 30 minutos)
Lo pide la sesión cuando T19 está integrada.
1. En los dos celulares, instalá `app-debug.apk` del último release (`releases/latest`). Si el release dice «Firma: temporal», avisale a una sesión antes de seguir: falta el secreto del paso H1.
2. En cada celular, pestaña **Ajustes**, bloque **Permisos**: Notificaciones, Batería sin restricciones y Alarmas exactas tienen que decir «Listo» (si dice «Falta», el botón **Arreglar** abre la pantalla del sistema). Después tocá **Probar aviso**: tiene que aparecer una notificación.
3. Pestaña **Drive**: escribí el nombre del celular, **Crear mi archivo** (dentro de la carpeta compartida), **Elegir el archivo del otro** y **Sincronizar ahora**. Tiene que decir «Última sincronización: hace menos de 1 min · OK».
4. En un celular, pestaña **Personas**: cargá las personas (**Guardar**) y los médicos (nombre, cómo se pide la receta, cuántos días tarda y el máximo de días antes de la compra que acepta). Después, pestaña **Remedios**: **Agregar medicamento** con persona, médico, comprimidos por caja y por receta, **Agregar toma** (cantidad, mañana o tarde, frecuencia) y el recuento de lo que había esta mañana antes de las tomas de hoy; **Guardar**. Los datos reales se cargan solo en la app: nunca van al repositorio.
5. En el otro celular, pestaña **Drive**, **Sincronizar ahora**: tienen que aparecer los mismos datos. Desde ahí cada cambio se sincroniza solo unos segundos después; si algo no aparece, tocá **Sincronizar ahora** en los dos.
6. Pestaña **Hoy**: las recetas para pedir (**Ya pedí las recetas**), las visitas a la farmacia (**Llegó la receta**, **Compré**) y cómo está cada remedio.
7. Para actualizar la app: instalá el APK nuevo encima (los datos se conservan).

## Si algo falla
- **CI dice «Resource not accessible by integration»:** *Settings → Actions → General → Workflow permissions → Read and write permissions*.
- **No llegan los avisos:** pestaña **Ajustes → Permisos**, revisá los tres permisos y tocá **Probar aviso**; en algunos celulares también hay que dejar la app como «sin restricciones» de batería.
- **Los datos no aparecen en el otro celular:** pestaña **Drive**, **Sincronizar ahora** en los dos y mirá el texto de «Última sincronización»: si dice Error, el mensaje cuenta qué falló.
- **Cualquier otra cosa:** abrí una sesión, contale qué pasó y pedile que mire `PROGRESS.md` y el informe de CI (rama `ci-estado`).
