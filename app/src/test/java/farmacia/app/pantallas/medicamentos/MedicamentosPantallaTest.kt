package farmacia.app.pantallas.medicamentos

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import farmacia.Canal
import farmacia.Frecuencia
import farmacia.Medicamento
import farmacia.Medico
import farmacia.Momento
import farmacia.Pauta
import farmacia.Persona
import farmacia.app.AppEstado
import farmacia.app.esqueleto.Ayuda
import farmacia.app.pantallas.MedicamentosPantalla
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.DayOfWeek

@RunWith(RobolectricTestRunner::class)
class MedicamentosPantallaTest {
    @get:Rule
    val compose = createComposeRule()

    private fun base(): AppEstado {
        val estado = Ayuda.estado()
        estado.repo.guardar(Persona("p1", "Persona 1"))
        estado.repo.guardar(Medico("m1", "Médico 1", Canal.WHATSAPP))
        estado.recargar()
        return estado
    }

    private fun mostrar(estado: AppEstado) = compose.setContent { MaterialTheme { MedicamentosPantalla(estado) } }

    private fun escribir(tag: String, texto: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(texto)
    }

    private fun tocar(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun existe(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun datosBasicos(nombre: String, receta: String) {
        escribir("med-nombre", nombre)
        tocar("med-persona-p1")
        tocar("med-medico-m1")
        escribir("med-caja", "30")
        escribir("med-receta", receta)
    }

    @Test
    fun `alta completa`() {
        val estado = base()
        mostrar(estado)
        tocar("agregar-medicamento")
        datosBasicos("Remedio B", "60")
        tocar("toma-agregar")
        escribir("toma-0-cantidad", "½")
        tocar("toma-agregar")
        escribir("toma-1-cantidad", "1")
        tocar("toma-1-momento-TARDE")
        escribir("stock-recuento", "40")
        tocar("med-guardar")

        val d = estado.repo.datos()
        val m = d.medicamentos.single()
        assertEquals("Remedio B", m.nombre)
        assertEquals(60, m.comprimidosPorReceta)
        assertEquals(30, m.intervaloMinCompraDias)
        val pautas = d.pautas.filter { it.medicamentoId == m.id }
        assertEquals(2, pautas.size)
        val manana = pautas.single { it.momento == Momento.MANANA }
        val tarde = pautas.single { it.momento == Momento.TARDE }
        assertEquals(2, manana.cantidad)
        assertEquals(4, tarde.cantidad)
        assertEquals(Frecuencia.Diaria, manana.frecuencia)
        assertEquals(Frecuencia.Diaria, tarde.frecuencia)
        assertEquals(Ayuda.HOY, manana.inicio)
        val stock = d.stocks.single { it.medicamentoId == m.id }
        assertEquals(160, stock.cantidad)
        assertEquals(Ayuda.HOY, stock.fecha)
        assertFalse(existe("med-guardar"))
    }

    @Test
    fun `aviso de sin margen`() {
        val estado = base()
        mostrar(estado)
        tocar("agregar-medicamento")
        datosBasicos("Remedio B", "30")
        tocar("toma-agregar")
        assertTrue(existe("sin-margen"))
        escribir("med-receta", "60")
        compose.waitForIdle()
        assertFalse(existe("sin-margen"))
    }

    @Test
    fun `pausar y reactivar`() {
        val estado = base()
        estado.repo.guardar(Medicamento("a", "p1", "m1", "Remedio A", 30, 60))
        estado.recargar()
        mostrar(estado)
        tocar("medicamento-a")
        tocar("med-activo")
        assertFalse(estado.datos.medicamentos.single().activo)
        tocar("med-activo")
        assertTrue(estado.datos.medicamentos.single().activo)
    }

    @Test
    fun `pauta de dias de la semana`() {
        val estado = base()
        mostrar(estado)
        tocar("agregar-medicamento")
        datosBasicos("Remedio B", "60")
        tocar("toma-agregar")
        tocar("toma-0-frecuencia-S")
        tocar("toma-0-dia-1")
        tocar("toma-0-dia-4")
        tocar("med-guardar")
        val p = estado.repo.datos().pautas.single()
        assertEquals(Frecuencia.DiasDeSemana(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)), p.frecuencia)
    }

    @Test
    fun `validaciones`() {
        val estado = base()
        mostrar(estado)
        tocar("agregar-medicamento")
        datosBasicos("   ", "60")
        tocar("med-guardar")
        assertNotNull(estado.error)
        assertTrue(existe("med-guardar"))
        assertEquals(0, estado.datos.medicamentos.size)

        escribir("med-nombre", "Remedio B")
        escribir("stock-recuento", "abc")
        tocar("med-guardar")
        assertTrue(existe("error-formulario"))

        escribir("stock-recuento", "40")
        escribir("ultima-compra", Ayuda.HOY.toString())
        tocar("med-guardar")
        assertTrue(existe("error-formulario"))
        assertEquals(0, estado.datos.medicamentos.size)
    }

    @Test
    fun `borrar un medicamento`() {
        val estado = base()
        estado.repo.guardar(Medicamento("a", "p1", "m1", "Remedio A", 30, 60))
        estado.repo.reemplazarPautas("a", listOf(Pauta("pa", "a", 4, Momento.MANANA, Frecuencia.Diaria, Ayuda.HOY)), Ayuda.HOY)
        estado.recargar()
        mostrar(estado)
        tocar("medicamento-a")
        tocar("borrar-medicamento-a")
        compose.onNodeWithTag("confirmar-borrado").performClick()
        compose.waitForIdle()
        assertEquals(0, estado.datos.medicamentos.size)
    }
}
