package farmacia.app.esqueleto

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import farmacia.Persona
import farmacia.app.AppEstado
import farmacia.app.MainActivity
import farmacia.app.Repos
import farmacia.app.Rutas
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EsqueletoTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @After
    fun limpiar() {
        Repos.reemplazar(null)
    }

    private fun estadoDeLaActividad() = ViewModelProvider(compose.activity)[AppEstado::class.java]

    @Test
    fun `arranca en Hoy`() {
        compose.onNodeWithTag("pantalla-hoy").assertIsDisplayed()
    }

    @Test
    fun `cada pestana muestra su pantalla`() {
        for ((ruta, _) in Rutas.todas) {
            compose.onNodeWithTag("nav-$ruta").performClick()
            compose.waitForIdle()
            compose.onNodeWithTag("pantalla-$ruta").assertIsDisplayed()
        }
    }

    @Test
    fun `una accion rechazada deja el error en pantalla`() {
        val estado = estadoDeLaActividad()
        var salio = true
        compose.runOnIdle { salio = estado.hacer { it.guardar(Persona("p1", " ")) } }
        compose.waitForIdle()
        assertFalse(salio)
        compose.onNodeWithTag("error").assertIsDisplayed()
    }

    @Test
    fun `una accion valida guarda y recarga`() {
        val estado = estadoDeLaActividad()
        var salio = false
        compose.runOnIdle { salio = estado.hacer { it.guardar(Persona("p1", "Persona 1")) } }
        assertTrue(salio)
        assertEquals(1, estado.datos.personas.size)
    }
}
