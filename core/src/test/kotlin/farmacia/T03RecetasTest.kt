// Pruebas de aceptación de T03. No modificar.
package farmacia

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class T03RecetasTest {
    private fun item(med: String, dia: LocalDate, urgencia: Urgencia = Urgencia.NORMAL) =
        ItemVisita(med, Ventana(dia, dia), dia.plusDays(7), urgencia)

    private fun visita(fecha: String, vararg meds: String) = Visita(f(fecha), meds.map { item(it, f(fecha)) })

    private fun unMedico(anticipacion: Int = 0, noAntes: Int? = null, vararg meds: String = arrayOf("a")) = Datos(
        medicos = listOf(medico("m1", anticipacion, noAntes)),
        medicamentos = meds.map { remedio(it) },
    )

    @Test fun `se pide con la anticipacion del medico`() {
        val gestiones = PlanRecetas.planificar(listOf(visita("2026-12-30", "a")), unMedico(4), HOY)
        assertEquals(listOf(GestionReceta("m1", f("2026-12-26"), listOf("a"), f("2026-12-30"))), gestiones)
    }

    @Test fun `un solo pedido por medico cuando las ventanas se pisan`() {
        val visitas = listOf(visita("2026-12-30", "a"), visita("2027-01-02", "b"))
        val gestiones = PlanRecetas.planificar(visitas, unMedico(4, null, "a", "b"), HOY)
        assertEquals(listOf(GestionReceta("m1", f("2026-12-26"), listOf("a", "b"), f("2026-12-30"))), gestiones)
    }

    @Test fun `medicos distintos van por separado y ordenados por fecha`() {
        val datos = Datos(
            medicos = listOf(medico("m1"), medico("m2", anticipacion = 4)),
            medicamentos = listOf(remedio("a", "m1"), remedio("b", "m2")),
        )
        val gestiones = PlanRecetas.planificar(listOf(visita("2026-12-30", "a", "b")), datos, HOY)
        assertEquals(
            listOf("m2" to f("2026-12-26"), "m1" to f("2026-12-30")),
            gestiones.map { it.medicoId to it.fecha },
        )
    }

    @Test fun `respeta el limite de anticipacion del medico`() {
        val visitas = listOf(visita("2026-12-26", "b"), visita("2026-12-30", "a"))
        val sinLimite = PlanRecetas.planificar(visitas, unMedico(8, null, "a", "b"), HOY)
        assertEquals(1, sinLimite.size)
        val conLimite = PlanRecetas.planificar(visitas, unMedico(8, 10, "a", "b"), HOY)
        assertEquals(listOf(f("2026-12-18"), f("2026-12-22")), conLimite.map { it.fecha })
    }

    @Test fun `una receta sin usar cubre la primera compra`() {
        val recibida = Receta("r", "a", EstadoReceta.RECIBIDA, HOY, HOY)
        val datos = unMedico().copy(recetas = listOf(recibida))
        val visitas = listOf(visita("2026-12-30", "a"), visita("2027-01-29", "a"))
        assertEquals(listOf(f("2027-01-29")), PlanRecetas.planificar(visitas, datos, HOY).map { it.fecha })
        val usada = datos.copy(recetas = listOf(recibida.copy(estado = EstadoReceta.USADA)))
        assertEquals(2, PlanRecetas.planificar(visitas, usada, HOY).size)
    }

    @Test fun `si ya es tarde se pide hoy y queda atrasada`() {
        val gestion = PlanRecetas.planificar(listOf(visita("2026-12-09", "a")), unMedico(4), HOY).single()
        assertEquals(HOY, gestion.fecha)
        assertTrue(gestion.atrasada)
    }

    @Test fun `el dia limite con urgencia cuenta como atrasada`() {
        val urgente = Visita(HOY, listOf(item("a", HOY, Urgencia.BAJO_COLCHON)))
        assertTrue(PlanRecetas.planificar(listOf(urgente), unMedico(), HOY).single().atrasada)
        val futura = Visita(f("2026-12-20"), listOf(item("a", f("2026-12-20"), Urgencia.BAJO_COLCHON)))
        assertFalse(PlanRecetas.planificar(listOf(futura), unMedico(), HOY).single().atrasada)
    }

    @Test fun `nunca sugiere pedir en el pasado`() {
        val gestion = PlanRecetas.planificar(listOf(visita("2026-12-09", "a")), unMedico(), HOY).single()
        assertEquals(f("2026-12-09"), gestion.fecha)
        assertFalse(gestion.atrasada)
    }
}
