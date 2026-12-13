// T03 — Pedidos de receta. Implementar los TODO sin cambiar las firmas.
// No depende de T01 ni de T02: recibe las visitas ya calculadas.
package farmacia

import java.time.LocalDate

/**
 * Pedidos de receta agrupados por médico.
 *
 * 1. Por medicamento, tomar sus apariciones en `visitas` en orden de fecha. Si tiene una receta
 *    PEDIDA o RECIBIDA, la primera aparición ya está cubierta: se saltea.
 * 2. Por cada aparición restante (visita del día V), con m = el médico del medicamento
 *    (médico inexistente: anticipación 0 y sin límite):
 *        hasta = V − m.anticipacionDias
 *        desde = hasta − config.holguraRecetaDias
 *        si m.noAntesDeDias != null: desde = mayor(desde, V − mayor(m.noAntesDeDias, m.anticipacionDias))
 *        si hasta < hoy: la ventana es [hoy, hoy]
 *        si no:          la ventana es [mayor(desde, hoy), hasta]
 *    La aparición está "atrasada" si hasta < hoy, o si hasta == hoy y su urgencia no es NORMAL.
 * 3. Por médico, agrupar las ventanas con agruparVentanas(). Cada grupo es una GestionReceta con
 *        fecha = la del grupo, medicamentoIds sin repetir y ordenados,
 *        paraVisita = la V más temprana del grupo, atrasada = alguna aparición del grupo lo está.
 * 4. Devolver ordenadas por (fecha, medicoId).
 */
object PlanRecetas {
    fun planificar(visitas: List<Visita>, datos: Datos, hoy: LocalDate): List<GestionReceta> {
        data class Aparicion(val medicamentoId: String, val visita: LocalDate, val atrasada: Boolean)
        val porMedico = mutableMapOf<String, MutableList<Pair<Aparicion, Ventana>>>()
        val apariciones = visitas.sortedBy { it.fecha }.flatMap { v -> v.items.map { v.fecha to it } }
            .groupBy { it.second.medicamentoId }
        for ((medId, lista) in apariciones) {
            val med = datos.medicamentos.firstOrNull { it.id == medId } ?: continue
            val cubierta = datos.recetas.any { it.medicamentoId == medId && it.estado != EstadoReceta.USADA }
            val medico = datos.medicos.firstOrNull { it.id == med.medicoId }
            val anticipacion = (medico?.anticipacionDias ?: 0).toLong()
            for ((v, item) in lista.drop(if (cubierta) 1 else 0)) {
                val hasta = v.minusDays(anticipacion)
                var desde = hasta.minusDays(datos.config.holguraRecetaDias.toLong())
                medico?.noAntesDeDias?.let { desde = maxFecha(desde, v.minusDays(maxOf(it.toLong(), anticipacion))) }
                val ventana = if (hasta.isBefore(hoy)) Ventana(hoy, hoy) else Ventana(maxFecha(desde, hoy), hasta)
                val atrasada = hasta.isBefore(hoy) || (hasta == hoy && item.urgencia != Urgencia.NORMAL)
                porMedico.getOrPut(med.medicoId) { mutableListOf() }.add(Aparicion(medId, v, atrasada) to ventana)
            }
        }
        return porMedico.flatMap { (medicoId, lista) ->
            agruparVentanas(lista).map { (fecha, grupo) ->
                GestionReceta(medicoId, fecha, grupo.map { it.medicamentoId }.distinct().sorted(),
                    grupo.minOf { it.visita }, grupo.any { it.atrasada })
            }
        }.sortedWith(compareBy<GestionReceta> { it.fecha }.thenBy { it.medicoId })
    }
}
