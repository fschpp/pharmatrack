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
    ): ItemVisita? = TODO("T02")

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
    fun planificar(datos: Datos, hoy: LocalDate, horizonteDias: Int = Planificador.HORIZONTE_DIAS): List<Visita> =
        TODO("T02")
}
