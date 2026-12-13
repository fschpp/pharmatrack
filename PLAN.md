# Plan · Farmacia

App Android que lleva el stock de medicamentos de dos celulares que comparten los datos. Este archivo es el plan resumido; el detalle de cada tarea está en `tareas/`, el orden en `tareas/dependencias.json` y el estado en `PROGRESS.md`.

## Objetivo
1. Calcular cuándo se acaba cada medicamento.
2. Avisar con tiempo cuándo **pedir la receta** y cuándo **comprar**.
3. Agrupar las compras para ir pocas veces a la farmacia.
4. Compartir los datos entre los dos celulares.

**Regla de oro: nunca quedarse sin medicamento.** Si ahorrar un viaje pone en riesgo el stock, se hace el viaje.

## Reglas del cálculo (módulo `core/`, Kotlin puro)
- Las cantidades son **cuartos de comprimido** (`Int`): 1 comprimido = 4. Nunca decimales.
- **Stock** de un día = recuento inicial + compras posteriores − tomas, sin bajar nunca de 0. Las tomas salen de las *pautas*: diaria, ciertos días de la semana o cada N días, en uno o más momentos del día.
- **Agotamiento** A = primer día sin stock. **Fecha límite de compra** L = A − colchón.
- **Intervalo mínimo** entre compras (por medicamento): la farmacia no vende antes. Si la receta dura lo mismo que el intervalo, un atraso no se puede recuperar (ver «Colchón»).
- **Ventana de compra** = desde el mayor entre (última compra + intervalo) y (L − adelanto máximo) hasta L. Si L ya pasó o no se puede comprar a tiempo, la ventana es un solo día: hoy, o el primer día permitido. Urgencia: `NORMAL`, `BAJO_COLCHON` o `FALTANTE`.
- **Visitas a la farmacia**: el menor número de fechas tal que cada ventana contenga una (voraz por fecha límite). Cada visita planificada suma una compra hipotética y se recalcula hasta cubrir el horizonte.
- **Recetas**: cada médico tiene un canal (WhatsApp, presencial, videollamada) y una anticipación en días. Cada compra necesita una receta; el pedido se hace entre (compra − anticipación − holgura) y (compra − anticipación). Algunos médicos no aceptan pedidos con demasiada anticipación: `noAntesDeDias` acota la ventana. Los pedidos de un mismo médico se agrupan.
- **Avisos del día**: `STOCK_CRITICO` (quedan menos días que el colchón), `COMPRAR` (la próxima visita es hoy o mañana) y `PEDIR_RECETA` (hoy o mañana). Se repiten todos los días hasta que la acción se marca como hecha.

Valores por defecto (se cambian en Ajustes): colchón 14 días · adelanto máximo de compra 10 días · holgura de receta 5 días · hora del aviso 9:00 · intervalo mínimo entre compras 30 días.

## Colchón
El colchón es cuántos días de stock no deberían bajar nunca. Se eligió **14** con simulaciones (datos inventados, 480 medicamentos, 150 días):

- Si la persona actúa el mismo día que se avisa, no se agota nada, con cualquier colchón razonable.
- Si actúa solo la mitad de los días y la receta dura exactamente el intervalo mínimo (30 comprimidos, uno por día, intervalo de 30 días), un atraso **nunca se recupera**: con colchón 7 se quedaron sin stock 172 de 480 medicamentos; con colchón 14, 27. Costo: de 1,6 a 1,7 visitas por hogar y mes.
- Comprar apenas se abre la ventana reduce los faltantes a 13 de 480, pero sube a 2,5 visitas por mes: descartado.
- Mejoran más que cualquier colchón: pedir recetas de 60 comprimidos (8 de 480) o poder comprar un poco antes de los 30 días (intervalo 25: 22 de 480).

Por eso la pantalla de medicamentos advierte cuando una caja dura lo mismo o menos que el intervalo mínimo (`sinMargenParaAtrasos`) y sugiere recetas más largas, comprar antes o tener una caja de reserva.

## Arquitectura
- **`:core`** — Kotlin puro (modelo, cálculo, avisos, formato de archivo, fusión de datos). Se prueba en cualquier máquina con `bash scripts/verificar.sh`, sin Android.
- **`:app`** — Android (Compose, minSdk 26). Capa fina sobre `:core`. Se compila y prueba solo en GitHub Actions (Robolectric y un emulador).
- **Datos**: un archivo de texto de formato `farmacia-v1`, un registro por línea, con escritura atómica y copia `.bak`. No hay SQLite.
- **Avisos**: una alarma exacta diaria calcula los avisos de hoy; un receptor de arranque la reprograma tras reiniciar y un `WorkManager` cada 6 h la respalda. Se publica primero con los datos locales, después se sincroniza (máximo 8 s) y se vuelve a publicar o cancelar.
- **Firma**: la clave está en el secreto `FIRMA_BASE64` de GitHub (nunca en el repositorio). El `versionCode` es el número de corrida de CI, así cada APK se instala encima del anterior.
- **CI** (`.github/workflows/ci.yml`): revisa el plan y el alcance de la tarea, prueba el núcleo, compila y prueba la app, corre el emulador, integra en `main` la tarea terminada y publica el APK como release.

## Sincronización
Cada celular escribe **solo su propio archivo** en una carpeta compartida de Drive y lee el del otro (selector de archivos del sistema). Los registros se fusionan por registro: gana el de `actualizadoEn` más reciente, y los borrados quedan como marcas. Como nadie escribe el archivo del otro, no hay conflictos de escritura. La tarea T11 y el paso H2 comprueban con celulares reales que esto funciona antes de construir nada encima.

**Plan B si H2 falla**: reemplazar Drive por Firebase (Firestore con autenticación anónima) detrás de la misma interfaz `ArchivoRemoto`/`Sincronizador`; se replanifica T17 con el usuario.

## Cómo se ejecutan las tareas
- Cada tarea tiene una ficha (`tareas/TXX.md`) con todo lo necesario: objetivo, archivos a leer, entregable, verificación y trampas. `python3 scripts/estado.py --paquete` imprime la ficha y esos archivos de una vez.
- Las tareas son independientes salvo lo que declara `tareas/dependencias.json` (`depende`). Cada una declara los archivos que puede tocar (`toca`) y CI rechaza cualquier otro, para que nadie «arregle» pruebas o contratos.
- Una sesión de Claude hace una tarea por turno: rama `tarea/TXX`, `progreso/TXX.md` con el estado, verificación, y espera de CI. Si CI está en verde, integra en `main` y regenera `PROGRESS.md`. El protocolo completo está en `CLAUDE.md`.
- Las tareas del núcleo (T01–T09) son **especificaciones ejecutables**: el comentario de cada función dice qué hace y las pruebas ya escritas lo comprueban.
- Las tareas `H` las hace una persona (README).

## Tareas, dependencias y orden
| ID | Tarea | Quién | Depende de | Entrega | Se verifica en |
|---|---|---|---|---|---|
| H1 | Crear el repositorio y cargar la clave de firma | persona | — | — | persona |
| T00 | Dejar el repo compilando en GitHub | Claude | H1 | Gradle, CI, manifiesto, prueba de arranque | GitHub Actions |
| T01 | Consumo y stock | Claude | T00 | CalculoStock.kt | sesión (pruebas del núcleo) + CI |
| T02 | Plan de compras y agrupación | Claude | T01 | PlanCompras.kt | sesión (pruebas del núcleo) + CI |
| T03 | Pedidos de receta | Claude | T00 | PlanRecetas.kt | sesión (pruebas del núcleo) + CI |
| T04 | Avisos del día | Claude | T00 | Avisos.kt | sesión (pruebas del núcleo) + CI |
| T05 | Formato de archivo y fusión | Claude | T00 | FormatoRegistros.kt | sesión (pruebas del núcleo) + CI |
| T06 | Conversión de datos | Claude | T00 | Mapeo.kt | sesión (pruebas del núcleo) + CI |
| T07 | Repositorio y acciones | Claude | T01, T05, T06 | Repositorio.kt | sesión (pruebas del núcleo) + CI |
| T08 | Textos y contenido de la pantalla Hoy | Claude | T00 | Presentacion.kt | sesión (pruebas del núcleo) + CI |
| T09 | Sincronizador | Claude | T05 | Sincronizador.kt | sesión (pruebas del núcleo) + CI |
| T10 | Prueba integral de tres meses | Claude | T02, T03, T04, T07 | ninguna (o correcciones en T01–T07) | sesión (prueba de 3 meses) + CI |
| T11 | App de diagnóstico de Drive | Claude | T00, T05 | sync/, MainActivity.kt | Robolectric (GitHub Actions) |
| H2 | Probar Drive en los dos celulares | persona | T11 | — | persona |
| T12 | Esqueleto de la app | Claude | T07, T11 | *.kt, pantallas/, ganchos/, esqueleto/ | Robolectric (GitHub Actions) |
| T13 | Pantalla Hoy y flujo receta-compra | Claude | T02, T03, T08, T12 | HoyPantalla.kt, hoy/ | Robolectric (GitHub Actions) |
| T14 | Pantalla de personas y médicos | Claude | T12 | PersonasPantalla.kt, personas/ | Robolectric (GitHub Actions) |
| T15 | Pantalla de medicamentos, tomas y stock | Claude | T08, T12 | MedicamentosPantalla.kt, medicamentos/ | Robolectric (GitHub Actions) |
| T16 | Avisos en el celular | Claude | T02, T03, T04, T12 | avisos/, GanchoAvisos.kt, AndroidManifest.xml, prueba_emulador.sh | Robolectric + emulador (GitHub Actions) |
| T17 | Datos compartidos por Drive | Claude | T09, T12, H2 | GanchoSync.kt, SyncPantalla.kt, sync/ | Robolectric (GitHub Actions) |
| T18 | Ajustes y permisos | Claude | T16 | AjustesPantalla.kt, ajustes/, avisos/, AndroidManifest.xml | Robolectric (GitHub Actions) |
| T19 | Prueba de punta a punta y versión final | Claude | T10, T13, T14, T15, T16, T17, T18 | pruebas e2e, correcciones, README | Robolectric (GitHub Actions) |
| H3 | Instalar en los dos celulares y cargar los datos | persona | T19 | — | persona |

```mermaid
graph LR
  H1(["H1 Crear el repositorio y cargar la clave de firma"])
  T00["T00 Dejar el repo compilando en GitHub"]
  T01["T01 Consumo y stock"]
  T02["T02 Plan de compras y agrupación"]
  T03["T03 Pedidos de receta"]
  T04["T04 Avisos del día"]
  T05["T05 Formato de archivo y fusión"]
  T06["T06 Conversión de datos"]
  T07["T07 Repositorio y acciones"]
  T08["T08 Textos y contenido de la pantalla Hoy"]
  T09["T09 Sincronizador"]
  T10["T10 Prueba integral de tres meses"]
  T11["T11 App de diagnóstico de Drive"]
  H2(["H2 Probar Drive en los dos celulares"])
  T12["T12 Esqueleto de la app"]
  T13["T13 Pantalla Hoy y flujo receta-compra"]
  T14["T14 Pantalla de personas y médicos"]
  T15["T15 Pantalla de medicamentos, tomas y stock"]
  T16["T16 Avisos en el celular"]
  T17["T17 Datos compartidos por Drive"]
  T18["T18 Ajustes y permisos"]
  T19["T19 Prueba de punta a punta y versión final"]
  H3(["H3 Instalar en los dos celulares y cargar los datos"])
  H1 --> T00
  T00 --> T01
  T01 --> T02
  T00 --> T03
  T00 --> T04
  T00 --> T05
  T00 --> T06
  T01 --> T07
  T05 --> T07
  T06 --> T07
  T00 --> T08
  T05 --> T09
  T02 --> T10
  T03 --> T10
  T04 --> T10
  T07 --> T10
  T00 --> T11
  T05 --> T11
  T11 --> H2
  T07 --> T12
  T11 --> T12
  T02 --> T13
  T03 --> T13
  T08 --> T13
  T12 --> T13
  T12 --> T14
  T08 --> T15
  T12 --> T15
  T02 --> T16
  T03 --> T16
  T04 --> T16
  T12 --> T16
  T09 --> T17
  T12 --> T17
  H2 --> T17
  T16 --> T18
  T10 --> T19
  T13 --> T19
  T14 --> T19
  T15 --> T19
  T16 --> T19
  T17 --> T19
  T18 --> T19
  T19 --> H3
```

Orden en olas (las tareas de una misma ola son independientes entre sí y pueden hacerse en sesiones paralelas):

1. H1
2. T00
3. T01 · T03 · T04 · T05 · T06 · T08
4. T02 · T07 · T09 · T11
5. T10 · H2 · T12
6. T13 · T14 · T15 · T16 · T17
7. T18
8. T19
9. H3

T05 y T11 van primero dentro de su ola: así cualquier problema con Drive aparece lo antes posible.

## Supuestos
- «La página» del pedido original se interpreta como una app Android: una página web no puede garantizar avisos puntuales con el celular reiniciado o sin conexión.
- `noAntesDeDias` = máximo de días antes de la compra en que el médico acepta el pedido de receta (siempre mayor o igual que la anticipación).

## Riesgos
- Las versiones de Gradle y de las bibliotecas Android se escribieron sin poder compilarlas: T00 las confirma o corrige.
- Drive puede no comportarse como se espera con archivos compartidos: H2 lo comprueba antes de T17.
- Algunos fabricantes de celulares limitan las alarmas en segundo plano: Ajustes guía los permisos y «Probar aviso» lo comprueba.
- Los límites del plan gratuito de Claude pueden cortar una sesión: cada avance se empuja a la rama y la siguiente sesión retoma.

