// Pruebas de aceptación de T06. No modificar.
package farmacia

import java.time.DayOfWeek
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class T06MapeoTest {
    private val datos = Datos(
        personas = listOf(Persona("p1", "Ana"), Persona("p2", "Beto")),
        medicos = listOf(
            Medico("m1", "Dra Uno", Canal.WHATSAPP),
            Medico("m2", "Dr Dos", Canal.PRESENCIAL, 8, 12, "pedir temprano\ncon turno"),
        ),
        medicamentos = listOf(
            Medicamento("a", "p1", "m1", "Remedio A", 30, 60, 28, true),
            Medicamento("b", "p2", "m2", "Remedio B", 20, 30, 30, false),
        ),
        pautas = listOf(
            Pauta("a1", "a", 2, Momento.MANANA, Frecuencia.Diaria, HOY),
            Pauta(
                "a2", "a", 4, Momento.TARDE,
                Frecuencia.DiasDeSemana(setOf(DayOfWeek.THURSDAY, DayOfWeek.MONDAY)), HOY,
            ),
            Pauta("b1", "b", 8, Momento.MANANA, Frecuencia.CadaNDias(3), HOY),
        ),
        stocks = listOf(StockBase("a", 120, HOY, 5), StockBase("b", 7, HOY, 6)),
        compras = listOf(Compra("c1", "a", HOY, 240, 9)),
        recetas = listOf(
            Receta("r1", "a", EstadoReceta.PEDIDA, HOY),
            Receta("r2", "b", EstadoReceta.RECIBIDA, HOY, HOY.plusDays(2)),
        ),
        config = Config(10, 12, 3, 8),
    )

    private fun registros(d: Datos): List<Registro> =
        d.personas.map { Mapeo.registro(it, 1) } +
            d.medicos.map { Mapeo.registro(it, 1) } +
            d.medicamentos.map { Mapeo.registro(it, 1) } +
            d.pautas.map { Mapeo.registro(it, 1) } +
            d.stocks.map { Mapeo.registro(it, 1) } +
            d.compras.map { Mapeo.registro(it, 1) } +
            d.recetas.map { Mapeo.registro(it, 1) } +
            Mapeo.registro(d.config, 1)

    @Test fun `ida y vuelta de todos los tipos`() {
        assertEquals(datos, Mapeo.datos(registros(datos).shuffled(Random(1))))
    }

    @Test fun `tipos, ids y formatos acordados`() {
        val porId = registros(datos).associateBy { "${it.tipo}/${it.id}" }
        assertEquals("D", porId.getValue("pauta/a1").campos["frecuencia"])
        assertEquals("S:1,4", porId.getValue("pauta/a2").campos["frecuencia"])
        assertEquals("N:3", porId.getValue("pauta/b1").campos["frecuencia"])
        assertEquals("2026-12-07", porId.getValue("stock/a").campos["fecha"])
        assertEquals("true", porId.getValue("medicamento/a").campos["activo"])
        assertEquals("PRESENCIAL", porId.getValue("medico/m2").campos["canal"])
        assertEquals("8", porId.getValue("config/config").campos["horaAviso"])
        assertFalse("noAntesDeDias" in porId.getValue("medico/m1").campos)
        assertFalse("recibidaEl" in porId.getValue("receta/r1").campos)
        assertEquals(1L, porId.getValue("persona/p1").actualizadoEn)
        assertFalse(porId.getValue("persona/p1").borrado)
    }

    @Test fun `los borrados y los huerfanos no aparecen`() {
        val sinA = registros(datos).map {
            if (it.tipo == "medicamento" && it.id == "a") it.copy(borrado = true, campos = emptyMap()) else it
        }
        val resultado = Mapeo.datos(sinA)
        assertEquals(listOf("b"), resultado.medicamentos.map { it.id })
        assertEquals(listOf("b1"), resultado.pautas.map { it.id })
        assertEquals(listOf("b"), resultado.stocks.map { it.medicamentoId })
        assertEquals(emptyList(), resultado.compras)
        assertEquals(listOf("r2"), resultado.recetas.map { it.id })
    }

    @Test fun `un medicamento sin medico se conserva`() {
        val resultado = Mapeo.datos(registros(datos.copy(medicos = emptyList(), personas = emptyList())))
        assertEquals(datos.medicamentos, resultado.medicamentos)
    }

    @Test fun `ignora tipos desconocidos y usa la config por defecto`() {
        val raro = Registro("algo-nuevo", "x", 1, false, mapOf("a" to "b"))
        assertEquals(Datos(), Mapeo.datos(listOf(raro)))
    }
}
