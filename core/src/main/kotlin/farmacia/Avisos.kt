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
    fun delDia(resumen: Resumen, datos: Datos): List<Aviso> = TODO("T04")
}
