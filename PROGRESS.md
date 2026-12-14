# PROGRESS
<!-- Generado por scripts/estado.py: editar progreso/<ID>.md, no este archivo. -->

## Current Focus
Esperando a una persona: H3 · Instalar en los dos celulares y cargar los datos.

## Todo List
### [ ] Todo
- [ ] H3 · Instalar en los dos celulares y cargar los datos (persona): lista

### [/] In Progress

### [x] Done
- [x] Planificación: contratos, especificaciones, pruebas de aceptación y fichas de tareas (2026-12-08)
- [x] Kit completo: CLAUDE.md, README.md, PLAN.md, estado de ramas en estado.py y ensayo de T05 con una sesión nueva (2026-12-10)
- [x] H1 · Crear el repositorio y cargar la clave de firma
- [x] T00 · Dejar el repo compilando en GitHub (2026-12-13, tarea/T00)
- [x] T01 · Consumo y stock (2026-12-13, tarea/T01)
- [x] T02 · Plan de compras y agrupación (2026-12-13, tarea/T02)
- [x] T03 · Pedidos de receta (2026-12-13, tarea/T03)
- [x] T04 · Avisos del día (2026-12-13, tarea/T04)
- [x] T05 · Formato de archivo y fusión (2026-12-13, tarea/T05)
- [x] T06 · Conversión de datos (2026-12-13, tarea/T06)
- [x] T07 · Repositorio y acciones (2026-12-13, tarea/T07)
- [x] T08 · Textos y contenido de la pantalla Hoy (2026-12-13, tarea/T08)
- [x] T09 · Sincronizador (2026-12-13, tarea/T09)
- [x] T10 · Prueba integral de tres meses (2026-12-13, tarea/T10)
- [x] T11 · App de diagnóstico de Drive (2026-12-13, tarea/T11)
- [x] H2 · Probar Drive en los dos celulares (2026-12-14, main)
- [x] T12 · Esqueleto de la app (2026-12-13, tarea/T12)
- [x] T13 · Pantalla Hoy y flujo receta-compra (2026-12-13, tarea/T13)
- [x] T14 · Pantalla de personas y médicos (2026-12-14, tarea/T14)
- [x] T15 · Pantalla de medicamentos, tomas y stock (2026-12-14, tarea/T15)
- [x] T16 · Avisos en el celular (2026-12-14, tarea/T16)
- [x] T17 · Datos compartidos por Drive (2026-12-14, tarea/T17)
- [x] T18 · Ajustes y permisos (2026-12-14, tarea/T18)
- [x] T19 · Prueba de punta a punta y versión final (2026-12-14, tarea/T19)

## Latest Blockers/Discoveries
- (H1) El repositorio existe (si este archivo está en él, el kit ya fue subido). La clave de firma va en el secreto FIRMA_BASE64: si CI informa "firma: temporal", falta cargarlo (README, paso H1).
- (T00) arranque: primera corrida de CI en main salió en rojo; reviso el log
- (T00) CI en main falló con HTTP 429 de repo.maven.apache.org (limitación a los runners de GitHub); el resto (plan, núcleo, firma) pasó
- (T00) agregué el espejo de Maven Central de Google en settings.gradle.kts antes de mavenCentral()
- (T00) versiones que compilaron en CI: AGP 8.13.0, Gradle 8.14.3, Kotlin 2.2.20, BOM de Compose 2025.12.00, Java 17
- (T00) firma del informe: temporal (falta cargar el secreto FIRMA_BASE64)
- (T00) Robolectric bajaba android-all de repo1.maven.org (429 en CI): app/build.gradle.kts apunta robolectric.dependency.repo.url al espejo de Google
- (T01) implementado en CalculoStock.kt; scripts/verificar.sh T01: RESULTADO OK
- (T02) implementado en PlanCompras.kt; scripts/verificar.sh T02: RESULTADO OK
- (T03) implementado en PlanRecetas.kt; scripts/verificar.sh T03: RESULTADO OK
- (T04) implementado en Avisos.kt; scripts/verificar.sh T04: RESULTADO OK
- (T05) implementado en FormatoRegistros.kt; scripts/verificar.sh T05: RESULTADO OK
- (T06) implementado en Mapeo.kt; scripts/verificar.sh T06: RESULTADO OK
- (T07) implementado en Repositorio.kt; scripts/verificar.sh T07: RESULTADO OK
- (T08) implementado en Presentacion.kt; scripts/verificar.sh T08: RESULTADO OK
- (T09) implementado en Sincronizador.kt; scripts/verificar.sh T09: RESULTADO OK
- (T10) la prueba integral pasó sin cambios: 20 compras en 6 idas en 90 días; verificar.sh --todas: 79 pasaron, 0 fallaron
- (T11) ArchivoDrive, ArchivosSync, Diagnostico, SelectorArchivos, DiagnosticoPantalla y MainActivity con pruebas; CI en verde
- (T11) Robolectric necesitó el espejo de Maven Central (se arregló en app/build.gradle.kts desde la rama de T00)
- (T11) H2 puede empezar: el APK está en el último release (apk-N)
- (H2) el usuario contó que la prueba de Drive pasa (PASA) en los dos celulares y que las notificaciones funcionan; la sincronización de medicamentos todavía no existe (es T17)
- (T12) Repos, AppEstado, ganchos, Navegacion, MainActivity y pantallas minimas con EsqueletoTest; CI en verde a la primera
- (T13) HoyPantalla + DialogoCompra + HoyPantallaTest; CI verde en la segunda ronda (la primera falló por imports inexistentes en la prueba)
- (T14) PersonasPantalla + SeccionPersonas + SeccionMedicos + DialogoBorrar + PersonasPantallaTest; CI verde en la segunda ronda (la primera: el boton del dialogo no esta en un scroll)
- (T15) MedicamentosPantalla + Editor + Formulario + MedicamentosPantallaTest; CI verde a la primera
- (T16) Programador, Revision, AlarmaReceiver, ArranqueReceiver, RespaldoWorker, GanchoAvisos, manifiesto, scripts/prueba_emulador.sh y AvisosTest
- (T16) el emulador fallaba tras el reinicio porque Android guarda con retraso que la app ya se abrio (stopped=true notLaunched=true) y el script reiniciaba 5 s despues de abrirla; ahora espera stopped=false + 15 s + sync, y la alarma hasta 90 s despues del reinicio. Artefacto del script, no de la app.
- (T16) la app no pide el permiso POST_NOTIFICATIONS en tiempo de ejecucion: lo hace T18 (Ajustes); el script del emulador lo concede con adb
- (T17) H2 hecho: el usuario confirmo que la prueba de Drive pasa en los dos celulares
- (T17) GanchoSync (hilo unico, alIniciar/alCambiarDatos con 3 s de espera/sincronizarAhora/estado) + SyncPantalla (sin el diagnostico) + GanchoSyncTest; CI verde a la primera
- (T17) limite conocido: tras una sincronizacion en segundo plano disparada por un cambio local, la pantalla abierta no se recarga sola; se actualiza al abrir la app o con Sincronizar ahora
- (T18) AjustesPantalla + BloqueAvisos + BloquePermisos + AjustesPantallaTest; permiso REQUEST_IGNORE_BATTERY_OPTIMIZATIONS en el manifiesto; CI verde a la primera
- (T18) la prueba de Ajustes hace Repos.reemplazar(estado.repo) porque Programador lee la configuracion de Repos
- (T19) PrimerUsoTest (prueba A, interfaz real: carga de personas, medico, remedio, avisos, pedido de receta, compra) y DosCelularesTest (prueba B: dos archivos de Drive); ambas pasaron sin encontrar defectos en el codigo
- (T19) README: repo pharmatrack, H3 con los nombres reales de pantallas y botones, como actualizar, que hacer si no llegan avisos o no se sincroniza
- (T19) verificar.sh --todas: 79 pasaron, 0 fallaron
- (T19) rondas de CI: 1 (import inexistente), 2 (pestañas sin scroll en la prueba), 3 verde
- (T19) firma: ver el release (temporal hasta que se cargue el secreto FIRMA_BASE64)
- Desde una sesión de Claude no se llega a Maven ni a Google: la parte Android se compila solo en GitHub Actions.
- El núcleo se compila y prueba en la sesión con `kotlin-compiler` de npm (`bash scripts/verificar.sh T01`).
- Las versiones de Gradle y de las bibliotecas Android todavía no se compilaron nunca: eso lo confirma T00.
- Si una receta dura lo mismo que el intervalo entre compras, un atraso no se recupera: colchón por defecto 14 días.
- GitHub no deja que una sesión ni CI cambien .github/workflows/: ci.yml lo crea la persona en H1 y no se modifica desde ramas.
- Ensayo de T05 con una sesión nueva: terminó con RESULTADO OK usando solo CLAUDE.md y el paquete de estado.py.
