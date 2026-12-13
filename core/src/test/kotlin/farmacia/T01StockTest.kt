// Pruebas de aceptación de T01. No modificar.
package farmacia

import java.time.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class T01StockTest {
    @Test fun `suma las tomas de la mañana y de la tarde`() {
        val pautas = listOf(diaria("a", 4, Momento.MANANA), diaria("a", 2, Momento.TARDE))
        assertEquals(6, CalculoStock.dosisDelDia(pautas, HOY))
    }

    @Test fun `no cuenta dosis antes del inicio de la pauta`() {
        val pautas = listOf(diaria("a", 4, inicio = HOY))
        assertEquals(0, CalculoStock.dosisDelDia(pautas, HOY.minusDays(1)))
        assertEquals(4, CalculoStock.dosisDelDia(pautas, HOY))
    }

    @Test fun `semanal solo en sus dias`() {
        val pautas = listOf(semanal("a", 8, DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        val semana = (0L..7L).map { CalculoStock.dosisDelDia(pautas, HOY.plusDays(it)) }
        assertEquals(listOf(8, 0, 0, 8, 0, 0, 0, 8), semana)
    }

    @Test fun `cada dos dias contando desde el inicio`() {
        val pautas = listOf(cadaNDias("a", 4, 2))
        assertEquals(listOf(4, 0, 4, 0, 4), (0L..4L).map { CalculoStock.dosisDelDia(pautas, HOY.plusDays(it)) })
    }

    @Test fun `el stock descuenta medios comprimidos dia a dia`() {
        val base = stock("a", comprimidos(30))
        val pautas = listOf(diaria("a", 2))
        assertEquals(120, CalculoStock.stockAlInicio(base, emptyList(), pautas, HOY))
        assertEquals(100, CalculoStock.stockAlInicio(base, emptyList(), pautas, HOY.plusDays(10)))
        assertEquals(120, CalculoStock.stockAlInicio(base, emptyList(), pautas, HOY.minusDays(3)))
    }

    @Test fun `una compra anterior al recuento ya esta incluida`() {
        val base = stock("a", 40, en = 100)
        val compras = listOf(
            compra("a", HOY.minusDays(1), 120, en = 500),
            compra("a", HOY, 120, en = 50, id = "mismo-dia-antes"),
        )
        assertEquals(40, CalculoStock.stockAlInicio(base, compras, emptyList(), HOY))
    }

    @Test fun `una compra del mismo dia registrada despues del recuento se suma`() {
        val compras = listOf(compra("a", HOY, 120, en = 101))
        assertEquals(160, CalculoStock.stockAlInicio(stock("a", 40, en = 100), compras, emptyList(), HOY))
    }

    @Test fun `una compra se suma el dia en que se hace y no antes`() {
        val base = stock("a", 40)
        val compras = listOf(compra("a", HOY.plusDays(3), 120))
        val pautas = listOf(diaria("a", 4))
        assertEquals(32, CalculoStock.stockAlInicio(base, compras, pautas, HOY.plusDays(2)))
        assertEquals(148, CalculoStock.stockAlInicio(base, compras, pautas, HOY.plusDays(3)))
        assertEquals(144, CalculoStock.stockAlInicio(base, compras, pautas, HOY.plusDays(4)))
    }

    @Test fun `el stock no queda negativo`() {
        val base = stock("a", 4)
        val pautas = listOf(diaria("a", 4))
        assertEquals(0, CalculoStock.stockAlInicio(base, emptyList(), pautas, HOY.plusDays(5)))
        val compras = listOf(compra("a", HOY.plusDays(5), 120))
        assertEquals(120, CalculoStock.stockAlInicio(base, compras, pautas, HOY.plusDays(5)))
    }

    @Test fun `ignora compras y pautas de otros medicamentos`() {
        val base = stock("a", 40)
        val resultado = CalculoStock.stockAlInicio(
            base, listOf(compra("b", HOY, 120)), listOf(diaria("b", 4)), HOY.plusDays(3),
        )
        assertEquals(40, resultado)
    }

    @Test fun `agotamiento con un comprimido por dia`() {
        val agota = CalculoStock.fechaAgotamiento(stock("a", comprimidos(30)), emptyList(), listOf(diaria("a", 4)), HOY)
        assertEquals(f("2027-01-06"), agota)
    }

    @Test fun `agotamiento cuando queda una dosis incompleta`() {
        val agota = CalculoStock.fechaAgotamiento(stock("a", 10), emptyList(), listOf(diaria("a", 4)), HOY)
        assertEquals(f("2026-12-09"), agota)
    }

    @Test fun `agotamiento semanal cae en un dia de toma`() {
        val pautas = listOf(semanal("a", 8, DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        assertEquals(f("2026-12-14"), CalculoStock.fechaAgotamiento(stock("a", 16), emptyList(), pautas, HOY))
    }

    @Test fun `sin tomas no se agota`() {
        assertNull(CalculoStock.fechaAgotamiento(stock("a", 0), emptyList(), emptyList(), HOY))
    }

    @Test fun `una compra futura corre el agotamiento si se busca desde ese dia`() {
        val base = stock("a", comprimidos(2))
        val compras = listOf(compra("a", f("2026-12-20"), comprimidos(30)))
        val pautas = listOf(diaria("a", 4))
        assertEquals(f("2026-12-09"), CalculoStock.fechaAgotamiento(base, compras, pautas, HOY))
        assertEquals(f("2027-01-19"), CalculoStock.fechaAgotamiento(base, compras, pautas, f("2026-12-20")))
    }

    @Test fun `estados solo de activos con recuento y ordenados`() {
        val datos = Datos(
            medicamentos = listOf(remedio("c"), remedio("a"), remedio("b", activo = false), remedio("d")),
            pautas = listOf(diaria("a", 4), diaria("c", 2)),
            stocks = listOf(stock("c", 20), stock("a", 8), stock("b", 8)),
        )
        val esperado = listOf(EstadoStock("a", 8, f("2026-12-09")), EstadoStock("c", 20, f("2026-12-17")))
        assertEquals(esperado, CalculoStock.estados(datos, HOY))
    }
}
