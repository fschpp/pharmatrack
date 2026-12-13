// Pruebas de lo que ya viene implementado en el contrato. No modificar.
package farmacia

import java.time.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContratoTest {
    @Test fun `agrupa ventanas con la menor cantidad de fechas`() {
        fun v(desde: Long, hasta: Long) = Ventana(HOY.plusDays(desde), HOY.plusDays(hasta))
        val grupos = agruparVentanas(listOf("c" to v(8, 9), "a" to v(0, 3), "b" to v(2, 5)))
        assertEquals(listOf(HOY.plusDays(3) to listOf("a", "b"), HOY.plusDays(9) to listOf("c")), grupos)
    }

    @Test fun `detecta los remedios que no pueden recuperar un atraso`() {
        val a = remedio("a", porReceta = 30, intervalo = 30)
        assertTrue(sinMargenParaAtrasos(a, listOf(diaria("a", 4))))
        assertFalse(sinMargenParaAtrasos(a, listOf(diaria("a", 2))))
        assertFalse(sinMargenParaAtrasos(a.copy(comprimidosPorReceta = 60), listOf(diaria("a", 4))))
        assertFalse(sinMargenParaAtrasos(a.copy(intervaloMinCompraDias = 25), listOf(diaria("a", 4))))
        assertFalse(sinMargenParaAtrasos(a, listOf(semanal("a", 4, DayOfWeek.MONDAY))))
        assertFalse(sinMargenParaAtrasos(a, emptyList()))
    }
}
