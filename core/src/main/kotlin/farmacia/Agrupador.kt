// CONTRATO COMPARTIDO (ya implementado). No modificar.
package farmacia

import java.time.LocalDate

/**
 * Menor cantidad de fechas tal que cada ventana contenga al menos una
 * (voraz por fecha límite más próxima; es óptimo para intervalos).
 * Devuelve (fecha, claves cubiertas) en orden creciente de fecha.
 */
fun <K> agruparVentanas(ventanas: List<Pair<K, Ventana>>): List<Pair<LocalDate, List<K>>> {
    var pendientes = ventanas.sortedBy { it.second.hasta }
    val grupos = mutableListOf<Pair<LocalDate, List<K>>>()
    while (pendientes.isNotEmpty()) {
        val fecha = pendientes.first().second.hasta
        val (dentro, fuera) = pendientes.partition { fecha in it.second }
        grupos.add(fecha to dentro.map { it.first })
        pendientes = fuera
    }
    return grupos
}
