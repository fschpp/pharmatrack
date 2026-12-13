// T06 — Conversión entre el modelo y los Registros. Implementar los TODO sin cambiar las firmas.
// No depende de otras tareas.
package farmacia

/**
 * tipo          id             campos (todos con registro(...).borrado = false)
 * "persona"     id             nombre
 * "medico"      id             nombre, canal, anticipacionDias, noAntesDeDias, notas
 * "medicamento" id             personaId, medicoId, nombre, comprimidosPorCaja, comprimidosPorReceta,
 *                              intervaloMinCompraDias, activo
 * "pauta"       id             medicamentoId, cantidad, momento, frecuencia, inicio
 * "stock"       medicamentoId  medicamentoId, cantidad, fecha, registradoEn
 * "compra"      id             medicamentoId, fecha, cantidad, registradoEn
 * "receta"      id             medicamentoId, estado, pedidaEl, recibidaEl
 * "config"      "config"       colchonDias, adelantoMaxCompraDias, holguraRecetaDias, horaAviso
 *
 * Formatos: fechas ISO (2026-12-07); enums por su nombre; booleanos "true"/"false";
 * un campo null (noAntesDeDias, recibidaEl) se omite.
 * frecuencia: "D" (diaria), "S:1,4" (días ISO ordenados, 1 = lunes) o "N:2" (cada 2 días).
 */
object Mapeo {
    fun registro(persona: Persona, en: Long): Registro = TODO("T06")
    fun registro(medico: Medico, en: Long): Registro = TODO("T06")
    fun registro(medicamento: Medicamento, en: Long): Registro = TODO("T06")
    fun registro(pauta: Pauta, en: Long): Registro = TODO("T06")
    fun registro(stock: StockBase, en: Long): Registro = TODO("T06")
    fun registro(compra: Compra, en: Long): Registro = TODO("T06")
    fun registro(receta: Receta, en: Long): Registro = TODO("T06")
    fun registro(config: Config, en: Long): Registro = TODO("T06")

    /**
     * Ignora los registros borrados, los tipos desconocidos y las pautas, stocks, compras y recetas
     * de un medicamento que no existe. Un medicamento se conserva aunque falte su persona o su médico
     * (nunca hay que ocultar un remedio). Listas ordenadas por id (stocks por medicamentoId).
     * Sin registro "config" se usa Config().
     */
    fun datos(registros: List<Registro>): Datos = TODO("T06")
}
