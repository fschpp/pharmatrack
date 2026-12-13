// T04 — Avisos del día. Implementar los TODO sin cambiar las firmas.
// No depende de T01–T03: recibe el Resumen ya calculado.
package farmacia

/**
 * Avisos que corresponden a resumen.hoy. Las visitas y gestiones del resumen tienen fecha >= hoy.
 * La app llama esto una vez por día: mientras una acción no se marque como hecha, el plan la vuelve
 * a poner en "hoy" y el aviso se repite solo.
 *
 * STOCK_CRITICO — id "critico:<medicamentoId>", critico = true
 *     uno por cada estado con agotamiento != null y días(hoy → agotamiento) < config.colchonDias.
 *     titulo: incluye el nombre del medicamento.
 *     texto: incluye el nombre de la persona y "quedan N días" (N >= 0).
 *
 * COMPRAR — id "compra", como máximo uno, mirando SOLO la primera visita
 *     si visita.fecha es hoy o mañana, o algún ítem tiene ventana.desde == hoy.
 *     critico = algún ítem con urgencia != NORMAL.
 *     titulo: "Farmacia: hoy", "Farmacia: mañana" o "Farmacia: DD/MM".
 *     texto: los nombres de todos los medicamentos de la visita; si alguno no tiene una receta
 *     RECIBIDA, termina con "Falta receta: <nombres de esos>".
 *
 * PEDIR_RECETA — id "receta:<medicoId>", uno por médico, usando su gestión más temprana
 *     si esa fecha es hoy o mañana. critico = (fecha == hoy && atrasada).
 *     titulo: incluye el nombre del médico.
 *     texto: "hoy" o "mañana", el canal ("WhatsApp", "turno presencial", "videollamada")
 *     y los nombres de los medicamentos.
 *
 * Orden del resultado: por tipo (orden del enum TipoAviso) y dentro de cada tipo por id.
 */
object Avisos {
    fun delDia(resumen: Resumen, datos: Datos): List<Aviso> {
        val hoy = resumen.hoy
        val manana = hoy.plusDays(1)
        fun nombre(id: String) = datos.medicamentos.firstOrNull { it.id == id }?.nombre ?: id
        val criticos = resumen.estados.mapNotNull { e ->
            val a = e.agotamiento ?: return@mapNotNull null
            val dias = maxOf(0, java.time.temporal.ChronoUnit.DAYS.between(hoy, a))
            if (dias >= datos.config.colchonDias) return@mapNotNull null
            val persona = datos.medicamentos.firstOrNull { it.id == e.medicamentoId }?.let { m ->
                datos.personas.firstOrNull { it.id == m.personaId }?.nombre
            } ?: ""
            Aviso("critico:${e.medicamentoId}", TipoAviso.STOCK_CRITICO, "Poco stock: ${nombre(e.medicamentoId)}",
                "$persona: quedan $dias días", true)
        }
        val compra = resumen.visitas.firstOrNull()?.takeIf { v ->
            v.fecha == hoy || v.fecha == manana || v.items.any { it.ventana.desde == hoy }
        }?.let { v ->
            val cuando = when (v.fecha) {
                hoy -> "hoy"
                manana -> "mañana"
                else -> "%02d/%02d".format(v.fecha.dayOfMonth, v.fecha.monthValue)
            }
            val faltan = v.items.map { it.medicamentoId }.filter { id ->
                datos.recetas.none { it.medicamentoId == id && it.estado == EstadoReceta.RECIBIDA }
            }
            var texto = v.items.joinToString { nombre(it.medicamentoId) }
            if (faltan.isNotEmpty()) texto += ". Falta receta: " + faltan.joinToString { nombre(it) }
            Aviso("compra", TipoAviso.COMPRAR, "Farmacia: $cuando", texto, v.items.any { it.urgencia != Urgencia.NORMAL })
        }
        val recetas = resumen.gestiones.groupBy { it.medicoId }.mapNotNull { (medicoId, lista) ->
            val g = lista.minBy { it.fecha }
            if (g.fecha != hoy && g.fecha != manana) return@mapNotNull null
            val medico = datos.medicos.firstOrNull { it.id == medicoId }
            val canal = when (medico?.canal) {
                Canal.WHATSAPP -> "WhatsApp"
                Canal.PRESENCIAL -> "turno presencial"
                Canal.VIDEOLLAMADA -> "videollamada"
                null -> ""
            }
            val cuando = if (g.fecha == hoy) "hoy" else "mañana"
            Aviso("receta:$medicoId", TipoAviso.PEDIR_RECETA, "Pedir receta: ${medico?.nombre ?: medicoId}",
                "$cuando, $canal: ${g.medicamentoIds.joinToString { nombre(it) }}", g.fecha == hoy && g.atrasada)
        }
        return (criticos + listOfNotNull(compra) + recetas).sortedWith(compareBy<Aviso> { it.tipo }.thenBy { it.id })
    }
}
