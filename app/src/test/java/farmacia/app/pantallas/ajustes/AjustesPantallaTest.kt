package farmacia.app.pantallas.ajustes

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import farmacia.Config
import farmacia.app.AppEstado
import farmacia.app.Repos
import farmacia.app.esqueleto.Ayuda
import farmacia.app.pantallas.AjustesPantalla
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class AjustesPantallaTest {
    @get:Rule
    val compose = createComposeRule()

    private val c: Application get() = ApplicationProvider.getApplicationContext()

    @After
    fun despues() {
        Repos.reemplazar(null)
    }

    private fun estado(): AppEstado {
        val e = Ayuda.estado()
        Repos.reemplazar(e.repo) // Programador lee la configuración de Repos
        return e
    }

    private fun mostrar(estado: AppEstado) = compose.setContent { MaterialTheme { AjustesPantalla(estado) } }

    private fun escribir(tag: String, texto: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextReplacement(texto)
    }

    private fun tocar(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun existe(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `guardar la configuracion y reprogramar la alarma`() {
        val estado = estado()
        mostrar(estado)
        compose.onNodeWithTag("ajuste-colchon").assertTextContains("14")
        compose.onNodeWithTag("ajuste-adelanto").assertTextContains("10")
        compose.onNodeWithTag("ajuste-holgura").assertTextContains("5")
        compose.onNodeWithTag("ajuste-hora").assertTextContains("9")

        escribir("ajuste-colchon", "10")
        escribir("ajuste-adelanto", "7")
        escribir("ajuste-holgura", "3")
        escribir("ajuste-hora", "21")
        tocar("ajustes-guardar")

        assertEquals(Config(10, 7, 3, 21), estado.datos.config)
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarma = shadowOf(am).peekNextScheduledAlarm()
        assertNotNull(alarma)
        assertEquals(21, Instant.ofEpochMilli(alarma!!.triggerAtMs).atZone(ZoneId.systemDefault()).hour)
    }

    @Test
    fun `valores invalidos no se guardan`() {
        val estado = estado()
        mostrar(estado)
        escribir("ajuste-hora", "25")
        tocar("ajustes-guardar")
        assertNotNull(estado.error)
        assertEquals(Config(), estado.datos.config)

        escribir("ajuste-hora", "abc")
        tocar("ajustes-guardar")
        assertTrue(existe("error-formulario"))
        assertEquals(Config(), estado.datos.config)
    }

    @Test
    fun `probar aviso deja una notificacion`() {
        val estado = estado()
        mostrar(estado)
        tocar("probar-aviso")
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(shadowOf(nm).getNotification("prueba", 1))
    }

    @Test
    fun `muestra permisos y version`() {
        val estado = estado()
        mostrar(estado)
        compose.onNodeWithTag("permiso-notificaciones").assertExists()
        compose.onNodeWithTag("permiso-bateria").assertExists()
        compose.onNodeWithTag("ajustes-version").assertExists()
    }
}
