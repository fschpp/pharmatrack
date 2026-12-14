// T08 — Textos y contenido de la pantalla "Hoy". Implementar los TODO sin cambiar las firmas.
// No depende de otras tareas: recibe el Resumen ya calculado.
package farmacia

import java.time.LocalDate

object Formato {
    /** 0 → "0", 1 → "¼", 2 → "½", 3 → "¾", 4 → "1", 6 → "1½", 120 → "30". */
    fun cantidad(c: Cuartos): String {
        val entero = c / 4
        val fraccion = listOf("", "¼", "½", "¾")[c % 4]
        return if (entero == 0) fraccion.ifEmpty { "0" } else "$entero$fraccion"
    }

    /**
     * Lee lo que escribe el usuario, con espacios de sobra: "1", "0,5", "0.5", ",5", "1/2", "½",
     * "1½", "1 ½", "1 1/2". Solo múltiplos de un cuarto. null si no se entiende o es negativo.
     */
    fun leerCantidad(texto: String): Cuartos? {
        val t = texto.trim().replace(',', '.')
        val unicode = mapOf("¼" to 1, "½" to 2, "¾" to 3)
        val ascii = mapOf("1/4" to 1, "1/2" to 2, "3/4" to 3)
        Regex("(\\d{1,4})?\\s*([¼½¾])").matchEntire(t)?.let { m ->
            return (m.groupValues[1].toIntOrNull() ?: 0) * 4 + unicode.getValue(m.groupValues[2])
        }
        Regex("(?:(\\d{1,4})\\s+)?(1/4|1/2|3/4)").matchEntire(t)?.let { m ->
            return (m.groupValues[1].toIntOrNull() ?: 0) * 4 + ascii.getValue(m.groupValues[2])
        }
        if (!Regex("\\d{1,4}(\\.\\d{1,2})?|\\.\\d{1,2}").matches(t)) return null
        val cuartos = t.toBigDecimal().multiply(java.math.BigDecimal(4))
        return runCatching { cuartos.intValueExact() }.getOrNull()
    }

    /**
     * "hoy", "mañana", "ayer", o día y fecha: "jue 10/12" (lun mar mié jue vie sáb dom).
     * Si el año no es el de [hoy], se agrega: "mié 06/01/2027". No usar formateadores con Locale.
     */
    fun fecha(d: LocalDate, hoy: LocalDate): String {
        when (d) {
            hoy -> return "hoy"
            hoy.plusDays(1) -> return "mañana"
            hoy.minusDays(1) -> return "ayer"
        }
        val dia = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")[d.dayOfWeek.value - 1]
        val base = "$dia %02d/%02d".format(d.dayOfMonth, d.monthValue)
        return if (d.year == hoy.year) base else "$base/${d.year}"
    }
}

data class FilaMedicamento(val medicamentoId: String, val titulo: String, val detalle: String, val alerta: Boolean)

data class TarjetaVisita(val fecha: LocalDate, val titulo: String, val medicamentoIds: List<String>, val critica: Boolean)

data class TarjetaReceta(
    val medicoId: String,
    val fecha: LocalDate,
    val titulo: String,
    val medicamentoIds: List<String>,
    val atrasada: Boolean,
)

data class PantallaHoyUi(
    val visitas: List<TarjetaVisita>,
    val recetas: List<TarjetaReceta>,
    val medicamentos: List<FilaMedicamento>,
)

object Presentacion {
    /**
     * visitas: una por resumen.visitas. titulo "<fecha> · 1 remedio" o "<fecha> · N remedios".
     *   critica = algún ítem con urgencia != NORMAL.
     * recetas: una por resumen.gestiones. titulo "<fecha> · <médico> (<canal>)",
     *   con canal "WhatsApp", "turno presencial" o "videollamada".
     * medicamentos: uno por medicamento ACTIVO. titulo "<nombre> · <persona>". detalle y alerta:
     *   sin recuento (no está en resumen.estados) → "Falta cargar el stock", alerta
     *   agotamiento == null                       → "Quedan <cantidad>", sin alerta
     *   agotamiento <= hoy                        → "Quedan <cantidad> · hoy no alcanza", alerta
     *   otro caso → "Quedan <cantidad> · alcanza hasta <fecha(agotamiento − 1)>",
     *               alerta si días(hoy → agotamiento) < config.colchonDias
     *   Orden: primero los sin recuento, después por agotamiento (null al final) y luego por titulo.
     * <fecha> es Formato.fecha(x, resumen.hoy); <cantidad> es Formato.cantidad(stockHoy).
     */
    fun hoy(resumen: Resumen, datos: Datos): PantallaHoyUi {
        val hoy = resumen.hoy
        fun canal(c: Canal?) = when (c) {
            Canal.WHATSAPP -> "WhatsApp"
            Canal.PRESENCIAL -> "turno presencial"
            Canal.VIDEOLLAMADA -> "videollamada"
            null -> "?"
        }
        val visitas = resumen.visitas.map { v ->
            val n = v.items.size
            TarjetaVisita(v.fecha, "${Formato.fecha(v.fecha, hoy)} · $n ${if (n == 1) "remedio" else "remedios"}",
                v.items.map { it.medicamentoId }, v.items.any { it.urgencia != Urgencia.NORMAL })
        }
        val recetas = resumen.gestiones.map { g ->
            val m = datos.medicos.firstOrNull { it.id == g.medicoId }
            TarjetaReceta(g.medicoId, g.fecha, "${Formato.fecha(g.fecha, hoy)} · ${m?.nombre ?: "?"} (${canal(m?.canal)})",
                g.medicamentoIds, g.atrasada)
        }
        val estados = resumen.estados.associateBy { it.medicamentoId }
        val filas = datos.medicamentos.filter { it.activo }.map { med ->
            val persona = datos.personas.firstOrNull { it.id == med.personaId }?.nombre ?: "?"
            val titulo = "${med.nombre} · $persona"
            val e = estados[med.id]
            val a = e?.agotamiento
            val fila = when {
                e == null -> FilaMedicamento(med.id, titulo, "Falta cargar el stock", true)
                a == null -> FilaMedicamento(med.id, titulo, "Quedan ${Formato.cantidad(e.stockHoy)}", false)
                !a.isAfter(hoy) -> FilaMedicamento(med.id, titulo, "Quedan ${Formato.cantidad(e.stockHoy)} · hoy no alcanza", true)
                else -> FilaMedicamento(med.id, titulo,
                    "Quedan ${Formato.cantidad(e.stockHoy)} · alcanza hasta ${Formato.fecha(a.minusDays(1), hoy)}",
                    java.time.temporal.ChronoUnit.DAYS.between(hoy, a) < datos.config.colchonDias)
            }
            Triple(e != null, a ?: LocalDate.MAX, fila)
        }
        val ordenadas = filas.sortedWith(compareBy<Triple<Boolean, LocalDate, FilaMedicamento>> { it.first }
            .thenBy { it.second }.thenBy { it.third.titulo }).map { it.third }
        return PantallaHoyUi(visitas, recetas, ordenadas)
    }
}
