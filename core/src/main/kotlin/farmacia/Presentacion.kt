// T08 — Textos y contenido de la pantalla "Hoy". Implementar los TODO sin cambiar las firmas.
// No depende de otras tareas: recibe el Resumen ya calculado.
package farmacia

import java.time.LocalDate

object Formato {
    /** 0 → "0", 1 → "¼", 2 → "½", 3 → "¾", 4 → "1", 6 → "1½", 120 → "30". */
    fun cantidad(c: Cuartos): String = TODO("T08")

    /**
     * Lee lo que escribe el usuario, con espacios de sobra: "1", "0,5", "0.5", ",5", "1/2", "½",
     * "1½", "1 ½", "1 1/2". Solo múltiplos de un cuarto. null si no se entiende o es negativo.
     */
    fun leerCantidad(texto: String): Cuartos? = TODO("T08")

    /**
     * "hoy", "mañana", "ayer", o día y fecha: "jue 10/12" (lun mar mié jue vie sáb dom).
     * Si el año no es el de [hoy], se agrega: "mié 06/01/2027". No usar formateadores con Locale.
     */
    fun fecha(d: LocalDate, hoy: LocalDate): String = TODO("T08")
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
    fun hoy(resumen: Resumen, datos: Datos): PantallaHoyUi = TODO("T08")
}
