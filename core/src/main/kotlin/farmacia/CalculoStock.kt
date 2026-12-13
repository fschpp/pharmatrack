// T01 — Consumo y stock. Implementar los TODO sin cambiar las firmas.
package farmacia

import java.time.LocalDate

object CalculoStock {
    const val HORIZONTE_DIAS = 400

    /**
     * Cuartos que se toman el día [dia]: la suma de las pautas que tocan ese día.
     * - Ninguna pauta cuenta antes de su `inicio`.
     * - Diaria: todos los días.  DiasDeSemana: si dia.dayOfWeek está en el conjunto.
     * - CadaNDias(n): si (días entre inicio y dia) % n == 0.
     * Suma todas las pautas recibidas (el que llama ya filtró por medicamento).
     */
    fun dosisDelDia(pautas: List<Pauta>, dia: LocalDate): Cuartos = TODO("T01")

    /**
     * Stock disponible al empezar el día [dia], antes de sus tomas.
     * - Parte de base.cantidad en base.fecha. Si dia < base.fecha, se trata como base.fecha.
     * - Cada día: primero se suman las compras de ese día y después se descuenta la dosis.
     * - El stock nunca baja de 0 (una toma que faltó no queda "debiéndose").
     * - Una compra cuenta si compra.fecha > base.fecha, o si es del mismo día y
     *   compra.registradoEn > base.registradoEn. Las demás ya están dentro del recuento.
     * - Compras posteriores a [dia] no cuentan.
     * - Las listas pueden traer otros medicamentos: usar solo los de base.medicamentoId.
     */
    fun stockAlInicio(base: StockBase, compras: List<Compra>, pautas: List<Pauta>, dia: LocalDate): Cuartos =
        TODO("T01")

    /**
     * Primer día >= [desde] (y >= base.fecha) que tiene dosis y no alcanza para completarla.
     * null si no pasa dentro de los HORIZONTE_DIAS siguientes. Tiene en cuenta las compras futuras.
     */
    fun fechaAgotamiento(base: StockBase, compras: List<Compra>, pautas: List<Pauta>, desde: LocalDate): LocalDate? =
        TODO("T01")

    /**
     * Un EstadoStock por cada medicamento activo que tenga StockBase, ordenados por medicamentoId.
     * stockHoy = stockAlInicio(hoy); agotamiento = fechaAgotamiento(desde = hoy).
     */
    fun estados(datos: Datos, hoy: LocalDate): List<EstadoStock> = TODO("T01")
}
