package farmacia.app.pantallas.personas

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import farmacia.Canal
import farmacia.Medicamento
import farmacia.Medico
import farmacia.Persona
import farmacia.app.AppEstado
import farmacia.app.esqueleto.Ayuda
import farmacia.app.pantallas.PersonasPantalla
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PersonasPantallaTest {
    @get:Rule
    val compose = createComposeRule()

    private fun mostrar(estado: AppEstado) = compose.setContent { MaterialTheme { PersonasPantalla(estado) } }

    private fun escribir(tag: String, texto: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(texto)
    }

    private fun tocar(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun confirmarBorrado() {
        compose.onNodeWithTag("confirmar-borrado").performClick()
        compose.waitForIdle()
    }

    private fun existe(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `guardar una persona`() {
        val estado = Ayuda.estado()
        mostrar(estado)
        escribir("persona-nombre", "Persona 1")
        tocar("persona-guardar")
        assertEquals(listOf("Persona 1"), estado.datos.personas.map { it.nombre })
        compose.onNodeWithTag("persona-nombre").assertTextEquals("Nombre", "")
    }

    @Test
    fun `nombre en blanco no guarda`() {
        val estado = Ayuda.estado()
        mostrar(estado)
        escribir("persona-nombre", "   ")
        tocar("persona-guardar")
        assertNotNull(estado.error)
        assertEquals(0, estado.datos.personas.size)
    }

    @Test
    fun `guardar un medico y validar el maximo`() {
        val estado = Ayuda.estado()
        mostrar(estado)
        escribir("medico-nombre", "Médico 1")
        tocar("canal-PRESENCIAL")
        escribir("medico-anticipacion", "8")
        escribir("medico-noantes", "12")
        tocar("medico-guardar")
        val m = estado.datos.medicos.single()
        assertEquals("Médico 1", m.nombre)
        assertEquals(Canal.PRESENCIAL, m.canal)
        assertEquals(8, m.anticipacionDias)
        assertEquals(12, m.noAntesDeDias)

        escribir("medico-nombre", "Médico 2")
        escribir("medico-anticipacion", "8")
        escribir("medico-noantes", "5")
        tocar("medico-guardar")
        assertNotNull(estado.error)
        assertEquals(1, estado.datos.medicos.size)
    }

    @Test
    fun `tocar un medico lo edita sin duplicarlo`() {
        val estado = Ayuda.estado()
        estado.repo.guardar(Medico("m1", "Médico 1", Canal.VIDEOLLAMADA, 4, 9, "nota"))
        estado.recargar()
        mostrar(estado)
        tocar("medico-m1")
        compose.onNodeWithTag("medico-anticipacion").assertTextEquals("Días que tarda en estar la receta", "4")
        escribir("medico-nombre", "Médico 1 B")
        tocar("medico-guardar")
        val m = estado.datos.medicos.single()
        assertEquals("m1", m.id)
        assertEquals("Médico 1 B", m.nombre)
        assertEquals(Canal.VIDEOLLAMADA, m.canal)
        assertEquals(9, m.noAntesDeDias)
    }

    @Test
    fun `un numero que no es entero muestra error y no guarda`() {
        val estado = Ayuda.estado()
        mostrar(estado)
        escribir("medico-nombre", "Médico 1")
        escribir("medico-anticipacion", "ocho")
        tocar("medico-guardar")
        assertEquals(true, existe("error-formulario"))
        assertEquals(0, estado.datos.medicos.size)
    }

    @Test
    fun `borrar personas`() {
        val estado = Ayuda.estado()
        val r = estado.repo
        r.guardar(Persona("p1", "Persona 1"))
        r.guardar(Persona("p2", "Persona 2"))
        r.guardar(Medico("m1", "Médico 1", Canal.WHATSAPP))
        r.guardar(Medicamento("a", "p2", "m1", "Remedio A", comprimidosPorCaja = 30, comprimidosPorReceta = 30))
        estado.recargar()
        mostrar(estado)

        tocar("borrar-persona-p1")
        confirmarBorrado()
        assertEquals(listOf("p2"), estado.datos.personas.map { it.id })
        assertNull(estado.error)

        tocar("borrar-persona-p2")
        confirmarBorrado()
        assertNotNull(estado.error)
        assertEquals(listOf("p2"), estado.datos.personas.map { it.id })
    }
}
