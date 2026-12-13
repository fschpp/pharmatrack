// Pruebas de aceptación de T08. No modificar.
package farmacia

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class T08PresentacionTest {
    @Test fun `muestra cantidades con cuartos`() {
        val casos = mapOf(0 to "0", 1 to "¼", 2 to "½", 3 to "¾", 4 to "1", 6 to "1½", 120 to "30")
        for ((cuartos, texto) in casos) assertEquals(texto, Formato.cantidad(cuartos))
    }

    @Test fun `lee cantidades`() {
        val casos = mapOf(
            "1" to 4, " 2 " to 8, "30" to 120, "0" to 0, "0,5" to 2, "0.5" to 2, ",5" to 2, "1,25" to 5,
            "1/2" to 2, "½" to 2, "¾" to 3, "1½" to 6, "1 ½" to 6, "1 1/2" to 6,
        )
        for ((texto, cuartos) in casos) assertEquals(cuartos, Formato.leerCantidad(texto), "'$texto'")
        for (texto in listOf("", "  ", "abc", "-1", "0,3", "1/3", "1.1", "½½")) {
            assertNull(Formato.leerCantidad(texto), "'$texto'")
        }
    }

    @Test fun `fechas en castellano`() {
        assertEquals("hoy", Formato.fecha(HOY, HOY))
        assertEquals("mañana", Formato.fecha(HOY.plusDays(1), HOY))
        assertEquals("ayer", Formato.fecha(HOY.minusDays(1), HOY))
        assertEquals("jue 10/12", Formato.fecha(f("2026-12-10"), HOY))
        assertEquals("mié 06/01/2027", Formato.fecha(f("2027-01-06"), HOY))
    }

    @Test fun `pantalla hoy`() {
        val datos = Datos(
            personas = listOf(persona("p1", "Ana")),
            medicos = listOf(medico("m1", canal = Canal.VIDEOLLAMADA, nombre = "Dra Uno")),
            medicamentos = listOf(remedio("a"), remedio("b"), remedio("c"), remedio("d", activo = false)),
        )
        val resumen = Resumen(
            HOY,
            estados = listOf(
                EstadoStock("a", 120, f("2027-01-06")),
                EstadoStock("b", 2, f("2026-12-08")),
            ),
            visitas = listOf(
                Visita(
                    f("2026-12-10"),
                    listOf(ItemVisita("b", Ventana(HOY, f("2026-12-10")), f("2026-12-08"), Urgencia.FALTANTE)),
                ),
            ),
            gestiones = listOf(GestionReceta("m1", HOY, listOf("b"), f("2026-12-10"), true)),
        )
        val ui = Presentacion.hoy(resumen, datos)

        assertEquals(listOf("c", "b", "a"), ui.medicamentos.map { it.medicamentoId })
        val (c, b, a) = ui.medicamentos
        assertEquals("Falta cargar el stock", c.detalle)
        assertTrue(c.alerta)
        assertEquals("Quedan ½ · alcanza hasta hoy", b.detalle)
        assertTrue(b.alerta)
        assertEquals("Remedio A · Ana", a.titulo)
        assertEquals("Quedan 30 · alcanza hasta mar 05/01/2027", a.detalle)
        assertFalse(a.alerta)

        val visita = ui.visitas.single()
        assertEquals("jue 10/12 · 1 remedio", visita.titulo)
        assertTrue(visita.critica)
        assertEquals(listOf("b"), visita.medicamentoIds)

        val receta = ui.recetas.single()
        assertEquals("hoy · Dra Uno (videollamada)", receta.titulo)
        assertTrue(receta.atrasada)
        assertContains(receta.medicamentoIds, "b")
    }

    @Test fun `sin dosis suficiente para hoy o sin consumo`() {
        val datos = Datos(personas = listOf(persona()), medicamentos = listOf(remedio("a"), remedio("b")))
        val resumen = Resumen(
            HOY,
            listOf(EstadoStock("a", 2, HOY), EstadoStock("b", 8, null)),
            emptyList(),
            emptyList(),
        )
        val ui = Presentacion.hoy(resumen, datos)
        assertEquals("Quedan ½ · hoy no alcanza", ui.medicamentos[0].detalle)
        assertEquals("Quedan 2", ui.medicamentos[1].detalle)
        assertFalse(ui.medicamentos[1].alerta)
    }
}
