// T02 — Plan de compras. Implementar los TODO sin cambiar las firmas. Usa CalculoStock (T01).
package farmacia

import java.time.LocalDate

/**
 * Cuándo comprar cada medicamento, agrupando para ir la menor cantidad de veces a la farmacia.
 * Regla de oro: la seguridad de stock gana siempre sobre el ahorro de viajes.
 */
object PlanCompras {
    /**
     * Próxima compra de un medicamento, o null si no hace falta (inactivo, sin StockBase o no se agota).
     *
     * @param comprasExtra compras hipotéticas ya planificadas; se suman a datos.compras.
     * @param desde día desde el que se busca el agotamiento (hoy, o la última visita planificada).
     * @param recetaLista primer día en que puede estar la receta para esta compra; null = sin restricción.
     *
     * Definiciones (colchón y adelanto salen de datos.config):
     *   A = CalculoStock.fechaAgotamiento(base, compras, pautas, desde)
     *   L = A − colchonDias                                   (fecha límite de compra)
     *   P = el mayor entre (última compra + intervaloMinCompraDias) y recetaLista; puede no existir.
     *       "última compra" = la fecha más reciente entre todas las compras del medicamento, incluidas
     *       las anteriores al recuento y las de comprasExtra. Un intervalo menor que 1 cuenta como 1.
     *
     * Si L >= hoy y (P no existe o P <= L):
     *     ventana = [ mayor(P, L − adelantoMaxCompraDias), L ], urgencia NORMAL
     *     (el inicio puede quedar antes de hoy: indica cuándo se abrió la ventana)
     * Si no (se pasó el límite, o no se puede comprar a tiempo):
     *     d = mayor(hoy, P), ventana = [d, d]
     *     urgencia = FALTANTE si d >= A; si no, BAJO_COLCHON
     * El ItemVisita lleva agotamiento = A.
     */
    fun proximaCompra(
        datos: Datos,
        medicamentoId: String,
        hoy: LocalDate,
        comprasExtra: List<Compra> = emptyList(),
        desde: LocalDate = hoy,
        recetaLista: LocalDate? = null,
    ): ItemVisita? {
        val med = datos.medicamentos.firstOrNull { it.id == medicamentoId } ?: return null
        if (!med.activo) return null
        val base = datos.stocks.firstOrNull { it.medicamentoId == medicamentoId } ?: return null
        val compras = (datos.compras + comprasExtra).filter { it.medicamentoId == medicamentoId }
        val a = CalculoStock.fechaAgotamiento(base, compras, datos.pautas, desde) ?: return null
        val l = a.minusDays(datos.config.colchonDias.toLong())
        val porIntervalo = compras.maxByOrNull { it.fecha }?.fecha?.plusDays(maxOf(1, med.intervaloMinCompraDias).toLong())
        val p = listOfNotNull(porIntervalo, recetaLista).maxOrNull()
        return if (!l.isBefore(hoy) && (p == null || !p.isAfter(l))) {
            val abre = l.minusDays(datos.config.adelantoMaxCompraDias.toLong())
            val d = if (p == null) abre else maxFecha(p, abre)
            ItemVisita(medicamentoId, Ventana(d, l), a, Urgencia.NORMAL)
        } else {
            val d = if (p == null) hoy else maxFecha(hoy, p)
            ItemVisita(medicamentoId, Ventana(d, d), a, if (!d.isBefore(a)) Urgencia.FALTANTE else Urgencia.BAJO_COLCHON)
        }
    }

    /**
     * Visitas sugeridas a partir de hoy, en orden de fecha, mirando hoy + horizonteDias.
     *
     * recetaLista para la PRIMERA compra de cada medicamento:
     *     tiene receta RECIBIDA sin usar → null
     *     tiene receta PEDIDA            → pedidaEl + anticipacionDias del médico
     *     sin receta                     → hoy + anticipacionDias del médico  (médico inexistente: 0)
     *   Para las compras siguientes, null.
     *
     * Repetir:
     *   1. Calcular la próxima compra de cada medicamento.
     *   2. Terminar si no queda ninguna, o si en todas `ventana.hasta` Y `agotamiento` son
     *      posteriores a hoy + horizonteDias. (Así un faltante cercano no queda fuera del plan.)
     *   3. V = el menor `ventana.hasta`. La visita del día V lleva todos los ítems cuya ventana contiene V.
     *   4. Por cada uno: agregar una compra hipotética de comprimidosPorReceta (en cuartos) con fecha V
     *      y registradoEn = Long.MAX_VALUE; su siguiente cálculo usa desde = V.
     * Los ítems de cada visita van ordenados por (agotamiento, medicamentoId).
     */
    fun planificar(datos: Datos, hoy: LocalDate, horizonteDias: Int = Planificador.HORIZONTE_DIAS): List<Visita> {
        val fin = hoy.plusDays(horizonteDias.toLong())
        val extra = mutableListOf<Compra>()
        val desde = mutableMapOf<String, LocalDate>()
        val receta = datos.medicamentos.associate { m -> m.id to recetaLista(datos, m, hoy) }.toMutableMap()
        val visitas = mutableListOf<Visita>()
        while (true) {
            val proximas = datos.medicamentos.mapNotNull { m ->
                proximaCompra(datos, m.id, hoy, extra, desde[m.id] ?: hoy, receta[m.id])
            }
            if (proximas.all { it.ventana.hasta.isAfter(fin) && it.agotamiento.isAfter(fin) }) return visitas
            val v = proximas.minOf { it.ventana.hasta }
            val items = proximas.filter { v in it.ventana }
                .sortedWith(compareBy<ItemVisita> { it.agotamiento }.thenBy { it.medicamentoId })
            visitas += Visita(v, items)
            for (item in items) {
                val med = datos.medicamentos.first { it.id == item.medicamentoId }
                extra += Compra("plan-${med.id}-$v", med.id, v, med.comprimidosPorReceta * CUARTOS_POR_COMPRIMIDO, Long.MAX_VALUE)
                desde[med.id] = v
                receta[med.id] = null
            }
        }
    }

    private fun recetaLista(datos: Datos, m: Medicamento, hoy: LocalDate): LocalDate? {
        val sinUsar = datos.recetas.filter { it.medicamentoId == m.id && it.estado != EstadoReceta.USADA }
        if (sinUsar.any { it.estado == EstadoReceta.RECIBIDA }) return null
        val demora = (datos.medicos.firstOrNull { it.id == m.medicoId }?.anticipacionDias ?: 0).toLong()
        val pedida = sinUsar.firstOrNull { it.estado == EstadoReceta.PEDIDA }
        return (pedida?.pedidaEl ?: hoy).plusDays(demora)
    }
}
