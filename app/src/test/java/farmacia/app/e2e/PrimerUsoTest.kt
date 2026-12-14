package farmacia.app.e2e

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import farmacia.app.AppEstado
import farmacia.app.MainActivity
import farmacia.app.Repos
import farmacia.app.avisos.Revision
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate

/** Prueba A: una persona usa la app por primera vez, solo con la interfaz. */
@RunWith(RobolectricTestRunner::class)
class PrimerUsoTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @After
    fun limpiar() {
        Repos.reemplazar(null)
    }

    private val hoy1 = LocalDate.of(2026, 12, 7)
    private val hoy2 = LocalDate.of(2026, 12, 10)

    private fun estado() = ViewModelProvider(compose.activity)[AppEstado::class.java]

    private fun existe(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun tocar(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun ir(tag: String) {
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun escribir(tag: String, texto: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(texto)
    }

    private fun dentroDe(tag: String, texto: String): SemanticsMatcher =
        hasText(texto, substring = true) and hasAnyAncestor(hasTestTag(tag))

    private fun ponerHoy(dia: LocalDate) {
        compose.runOnIdle {
            val e = estado()
            e.hoy = { dia }
            e.recargar()
        }
        compose.waitForIdle()
    }

    private fun notificaciones() =
        shadowOf(compose.activity.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)

    private fun titulo(n: Notification) = n.extras.getString(Notification.EXTRA_TITLE)
    private fun texto(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    @Test
    fun `primer uso completo`() {
        ponerHoy(hoy1)

        // 1. Hoy vacío
        assertEquals(true, existe("todo-en-orden"))

        // 2. Personas
        ir("nav-personas")
        escribir("persona-nombre", "Persona 1")
        tocar("persona-guardar")
        escribir("medico-nombre", "Médico 1")
        tocar("canal-PRESENCIAL")
        escribir("medico-anticipacion", "3")
        tocar("medico-guardar")
        val personaId = estado().datos.personas.single().id
        val medicoId = estado().datos.medicos.single().id

        // 3. Remedios
        ir("nav-medicamentos")
        tocar("agregar-medicamento")
        escribir("med-nombre", "Remedio A")
        tocar("med-persona-$personaId")
        tocar("med-medico-$medicoId")
        escribir("med-caja", "30")
        escribir("med-receta", "60")
        tocar("toma-agregar")
        escribir("toma-0-cantidad", "1")
        escribir("stock-recuento", "10")
        tocar("med-guardar")
        val medId = estado().datos.medicamentos.single().id

        // 4. Hoy con datos
        ir("nav-hoy")
        val gestion = "gestion-$medicoId-2026-12-07"
        assertEquals(true, existe(gestion))
        compose.onNode(dentroDe(gestion, "ATRASADA")).assertExists()
        assertEquals(true, existe("visita-2026-12-10"))
        compose.onNode(dentroDe("med-$medId", "Falta pedir la receta")).assertExists()
        compose.onNode(dentroDe("stock-$medId", "Quedan 10 · alcanza hasta mié 16/12")).assertExists()

        // 5. Avisos del día
        compose.runOnIdle { Revision.publicar(compose.activity, hoy1) }
        val gestor = notificaciones()
        val critico = gestor.getNotification("critico:$medId", 1)
        val receta = gestor.getNotification("receta:$medicoId", 1)
        assertNotNull(critico)
        assertNotNull(receta)
        assertEquals("Poco stock: Remedio A", titulo(critico))
        assertEquals("Persona 1: quedan 10 días", texto(critico))
        assertEquals("Pedir receta: Médico 1", titulo(receta))
        assertEquals("hoy, turno presencial: Remedio A", texto(receta))

        // 6. Ya pedí las recetas
        tocar("pedida-$medicoId-2026-12-07")
        compose.runOnIdle { Revision.publicar(compose.activity, hoy1, soloCancelar = true) }
        assertNotNull(gestor.getNotification("critico:$medId", 1))
        assertNull(gestor.getNotification("receta:$medicoId", 1))
        assertEquals(1, gestor.allNotifications.size)
        compose.onNode(dentroDe("med-$medId", "Receta pedida: hoy")).assertExists()

        // 7. Pasan tres días y llega la receta
        ponerHoy(hoy2)
        tocar("recibida-$medId")
        compose.runOnIdle { Revision.publicar(compose.activity, hoy2) }
        val critico2 = gestor.getNotification("critico:$medId", 1)
        val compra = gestor.getNotification("compra", 1)
        assertNotNull(critico2)
        assertNotNull(compra)
        assertEquals("Persona 1: quedan 7 días", texto(critico2))
        assertEquals("Farmacia: hoy", titulo(compra))
        assertEquals("Remedio A", texto(compra))

        // 8. Compré
        tocar("comprado-$medId")
        compose.onNodeWithTag("cantidad-compra").assertTextContains("60")
        compose.onNodeWithTag("confirmar-compra").performClick()
        compose.waitForIdle()
        compose.onNode(dentroDe("stock-$medId", "Quedan 67 · alcanza hasta dom 14/02/2027")).assertExists()
        assertEquals(false, existe("visita-2026-12-10"))
        compose.runOnIdle { Revision.publicar(compose.activity, hoy2, soloCancelar = true) }
        assertEquals(0, gestor.allNotifications.size)
    }
}
