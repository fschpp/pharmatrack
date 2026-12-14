package farmacia.app.pantallas.hoy

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.and
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNode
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
import farmacia.app.pantallas.HoyPantalla
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class HoyPantallaTest {
    @get:Rule
    val compose = createComposeRule()

    private fun escenario(): AppEstado {
        val estado = Ayuda.estado()
        val r = estado.repo
        r.guardar(Persona("p1", "Persona 1"))
        r.guardar(Medico("m1", "Médico 1", Canal.PRESENCIAL, anticipacionDias = 3))
        r.guardar(Medicamento("a", "p1", "m1", "Remedio A", comprimidosPorCaja = 30, comprimidosPorReceta = 30))
        r.reemplazarPautas("a", listOf(Pauta("pa", "a", 4, Momento.MANANA, Frecuencia.Diaria, Ayuda.HOY)), Ayuda.HOY)
        r.recontar("a", 4 * 10, Ayuda.HOY)
        estado.recargar()
        return estado
    }

    private fun existe(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun dentroDe(tag: String): (String) -> SemanticsMatcher =
        { texto -> hasText(texto, substring = true) and hasAnyAncestor(hasTestTag(tag)) }

    private fun tocar(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun `flujo completo de receta y compra`() {
        val estado = escenario()
        compose.setContent { MaterialTheme { HoyPantalla(estado) } }

        // 1. Hoy
        assertEquals(true, existe("gestion-m1-2026-12-07"))
        compose.onNode(dentroDe("gestion-m1-2026-12-07")("hoy · Médico 1 (turno presencial)")).assertExists()
        compose.onNode(dentroDe("gestion-m1-2026-12-07")("ATRASADA")).assertExists()
        assertEquals(true, existe("gestion-m1-2027-01-06"))
        compose.onNode(dentroDe("visita-2026-12-10")("jue 10/12 · 1 remedio")).assertExists()
        compose.onNode(dentroDe("visita-2026-12-10")("URGENTE")).assertExists()
        compose.onNode(dentroDe("med-a")("Falta pedir la receta")).assertExists()
        compose.onNode(dentroDe("stock-a")("Remedio A · Persona 1")).assertExists()
        compose.onNode(dentroDe("stock-a")("Quedan 10 · alcanza hasta mié 16/12")).assertExists()
        assertEquals(true, existe("pedida-m1-2026-12-07"))
        assertEquals(false, existe("pedida-m1-2027-01-06"))

        // 2. Ya pedí las recetas
        tocar("pedida-m1-2026-12-07")
        assertEquals(false, existe("gestion-m1-2026-12-07"))
        compose.onNode(dentroDe("med-a")("Receta pedida: hoy")).assertExists()
        assertEquals(true, existe("recibida-a"))

        // 3. Pasan tres días y llega la receta
        estado.hoy = { LocalDate.of(2026, 12, 10) }
        compose.runOnIdle { estado.recargar() }
        compose.waitForIdle()
        compose.onNode(dentroDe("visita-2026-12-10")("hoy · 1 remedio")).assertExists()
        tocar("recibida-a")
        compose.onNode(dentroDe("med-a")("Receta lista")).assertExists()
        assertEquals(false, existe("recibida-a"))
        assertEquals(true, existe("comprado-a"))

        // 4. Compré
        tocar("comprado-a")
        compose.onNodeWithTag("cantidad-compra").assertTextContains("30")
        compose.onNodeWithTag("confirmar-compra").performClick()
        compose.waitForIdle()
        val compras = estado.repo.datos().compras
        assertEquals(1, compras.size)
        assertEquals("a", compras[0].medicamentoId)
        assertEquals(LocalDate.of(2026, 12, 10), compras[0].fecha)
        assertEquals(120, compras[0].cantidad)
        assertEquals(false, existe("visita-2026-12-10"))
        compose.onNode(dentroDe("stock-a")("Quedan 37 · alcanza hasta vie 15/01/2027")).assertExists()

        // 5. Cantidad inválida
        compose.onNode(dentroDe("visita-2027-01-09")("Remedio A")).assertExists()
        tocar("comprado-a")
        compose.onNodeWithTag("cantidad-compra").performTextReplacement("abc")
        compose.onNodeWithTag("confirmar-compra").performClick()
        compose.waitForIdle()
        assertEquals(true, existe("error-cantidad"))
        assertEquals(1, estado.repo.datos().compras.size)
    }

    @Test
    fun `sin nada para hacer dice que todo esta en orden`() {
        val estado = Ayuda.estado()
        compose.setContent { MaterialTheme { HoyPantalla(estado) } }
        assertEquals(true, existe("todo-en-orden"))
    }
}
