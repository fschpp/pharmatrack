// Pruebas de aceptación de T04. No modificar.
package farmacia

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class T04AvisosTest {
    private val datos = Datos(
        personas = listOf(persona()),
        medicos = listOf(
            medico("m1", nombre = "Dra Uno"),
            medico("m2", canal = Canal.PRESENCIAL, nombre = "Dr Dos"),
        ),
        medicamentos = listOf(remedio("a"), remedio("b", "m2")),
        config = Config(colchonDias = 7),
    )

    private fun avisos(
        estados: List<EstadoStock> = emptyList(),
        visitas: List<Visita> = emptyList(),
        gestiones: List<GestionReceta> = emptyList(),
        datos: Datos = this.datos,
    ) = Avisos.delDia(Resumen(HOY, estados, visitas, gestiones), datos)

    private fun item(med: String, desde: LocalDate, hasta: LocalDate, urgencia: Urgencia = Urgencia.NORMAL) =
        ItemVisita(med, Ventana(desde, hasta), hasta.plusDays(7), urgencia)

    private fun gestion(dia: LocalDate, atrasada: Boolean = false, medico: String = "m1", med: String = "a") =
        GestionReceta(medico, dia, listOf(med), dia.plusDays(3), atrasada)

    @Test fun `pedir receta se avisa un dia antes sin ser critico`() {
        val aviso = avisos(gestiones = listOf(gestion(HOY.plusDays(1)))).single()
        assertEquals("receta:m1", aviso.id)
        assertEquals(TipoAviso.PEDIR_RECETA, aviso.tipo)
        assertFalse(aviso.critico)
        assertContains(aviso.titulo, "Dra Uno")
        assertContains(aviso.texto, "Remedio A")
        assertContains(aviso.texto, "mañana")
        assertContains(aviso.texto, "WhatsApp")
    }

    @Test fun `pedir receta atrasada es critico y las lejanas no se avisan`() {
        assertTrue(avisos(gestiones = listOf(gestion(HOY, atrasada = true))).single().critico)
        assertFalse(avisos(gestiones = listOf(gestion(HOY))).single().critico)
        assertEquals(emptyList(), avisos(gestiones = listOf(gestion(HOY.plusDays(2)))))
    }

    @Test fun `un solo aviso por medico`() {
        val resultado = avisos(gestiones = listOf(gestion(HOY), gestion(HOY.plusDays(1))))
        assertEquals(1, resultado.size)
        assertContains(resultado.single().texto, "hoy")
    }

    @Test fun `comprar se avisa el dia antes de la visita`() {
        val visita = Visita(HOY.plusDays(1), listOf(item("a", HOY.minusDays(3), HOY.plusDays(1))))
        val aviso = avisos(visitas = listOf(visita)).single()
        assertEquals("compra", aviso.id)
        assertEquals("Farmacia: mañana", aviso.titulo)
        assertFalse(aviso.critico)
        assertContains(aviso.texto, "Remedio A")
    }

    @Test fun `comprar se avisa cuando se abre la ventana`() {
        val abreHoy = Visita(f("2026-12-12"), listOf(item("a", HOY, f("2026-12-12"))))
        assertEquals("Farmacia: 12/12", avisos(visitas = listOf(abreHoy)).single().titulo)
        val abrioAyer = Visita(f("2026-12-12"), listOf(item("a", HOY.minusDays(1), f("2026-12-12"))))
        assertEquals(emptyList(), avisos(visitas = listOf(abrioAyer)))
    }

    @Test fun `solo mira la primera visita`() {
        val primera = Visita(HOY.plusDays(5), listOf(item("a", HOY.minusDays(1), HOY.plusDays(5))))
        val segunda = Visita(HOY.plusDays(10), listOf(item("b", HOY, HOY.plusDays(10))))
        assertEquals(emptyList(), avisos(visitas = listOf(primera, segunda)))
    }

    @Test fun `la compra urgente es critica y dice que receta falta`() {
        val conReceta = datos.copy(recetas = listOf(Receta("r", "a", EstadoReceta.RECIBIDA, HOY, HOY)))
        val visita = Visita(HOY, listOf(item("a", HOY, HOY, Urgencia.BAJO_COLCHON), item("b", HOY, HOY)))
        val aviso = avisos(visitas = listOf(visita), datos = conReceta).single()
        assertEquals("Farmacia: hoy", aviso.titulo)
        assertTrue(aviso.critico)
        assertContains(aviso.texto, "Remedio A")
        val falta = aviso.texto.substringAfter("Falta receta:", missingDelimiterValue = "")
        assertContains(falta, "Remedio B")
        assertFalse(falta.contains("Remedio A"))
    }

    @Test fun `stock critico por debajo del colchon`() {
        val aviso = avisos(estados = listOf(EstadoStock("a", 12, HOY.plusDays(3)))).single()
        assertEquals("critico:a", aviso.id)
        assertTrue(aviso.critico)
        assertContains(aviso.titulo, "Remedio A")
        assertContains(aviso.texto, "Persona 1")
        assertContains(aviso.texto, "quedan 3 días")
        assertContains(avisos(estados = listOf(EstadoStock("a", 0, HOY))).single().texto, "quedan 0 días")
        assertEquals(emptyList(), avisos(estados = listOf(EstadoStock("a", 28, HOY.plusDays(7)))))
        assertEquals(emptyList(), avisos(estados = listOf(EstadoStock("a", 28, null))))
    }

    @Test fun `orden de los avisos`() {
        val resultado = avisos(
            estados = listOf(EstadoStock("b", 4, HOY.plusDays(1)), EstadoStock("a", 4, HOY.plusDays(1))),
            visitas = listOf(Visita(HOY, listOf(item("a", HOY, HOY)))),
            gestiones = listOf(gestion(HOY, medico = "m2", med = "b"), gestion(HOY)),
        )
        assertEquals(
            listOf("critico:a", "critico:b", "compra", "receta:m1", "receta:m2"),
            resultado.map { it.id },
        )
    }
}
