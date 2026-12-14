package farmacia.app.sync

import android.app.Application
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import farmacia.FormatoRegistros
import farmacia.Persona
import farmacia.Repositorio
import farmacia.ResultadoSync
import farmacia.app.Repos
import farmacia.app.esqueleto.Ayuda
import farmacia.app.ganchos.GanchoSync
import farmacia.app.pantallas.SyncPantalla
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
class GanchoSyncTest {
    @get:Rule
    val compose = createComposeRule()

    private val c: Application get() = ApplicationProvider.getApplicationContext()

    @After
    fun despues() {
        Repos.reemplazar(null)
    }

    private fun temporal(texto: String = ""): File =
        File.createTempFile("sync", ".txt").also { it.writeText(texto); it.deleteOnExit() }

    private fun sincronizar(): ResultadoSync {
        val espera = CountDownLatch(1)
        val resultado = AtomicReference<ResultadoSync>()
        GanchoSync.sincronizarAhora(c) {
            resultado.set(it)
            espera.countDown()
        }
        assertTrue("la sincronización no terminó", espera.await(5, TimeUnit.SECONDS))
        return resultado.get()
    }

    private fun elegir(propio: File?, ajeno: File?) {
        propio?.let { ArchivosSync.elegir(c, ArchivosSync.PROPIO, Uri.fromFile(it), true) }
        ajeno?.let { ArchivosSync.elegir(c, ArchivosSync.AJENO, Uri.fromFile(it), false) }
    }

    @Test
    fun `dos celulares intercambian sus datos`() {
        val repoA = Ayuda.estado().repo
        repoA.guardar(Persona("p1", "Persona 1"))
        Repos.reemplazar(repoA)
        val repoB = Repositorio(File.createTempFile("farmaciaB", ".txt").also { it.delete(); it.deleteOnExit() })
        repoB.guardar(Persona("p2", "Persona 2"))
        val propio = temporal()
        val ajeno = temporal(FormatoRegistros.codificar(repoB.registros()))
        elegir(propio, ajeno)

        assertEquals(ResultadoSync.Ok, sincronizar())

        assertEquals(setOf("p1", "p2"), repoA.datos().personas.map { it.id }.toSet())
        val enPropio = FormatoRegistros.decodificar(propio.readText()).filter { it.tipo == "persona" }.map { it.id }.toSet()
        assertEquals(setOf("p1", "p2"), enPropio)
        assertEquals("OK", GanchoSync.estado(c).resultado)
    }

    @Test
    fun `sin configurar devuelve error y no guarda nada`() {
        Repos.reemplazar(Ayuda.estado().repo)
        val resultado = sincronizar()
        assertTrue(resultado is ResultadoSync.Error)
        assertNull(GanchoSync.estado(c).ultimaSync)
    }

    @Test
    fun `archivo ajeno danado igual escribe el propio`() {
        val repoA = Ayuda.estado().repo
        repoA.guardar(Persona("p1", "Persona 1"))
        Repos.reemplazar(repoA)
        val propio = temporal()
        elegir(propio, temporal("esto no es del formato"))

        assertTrue(sincronizar() is ResultadoSync.Error)
        val enPropio = FormatoRegistros.decodificar(propio.readText()).filter { it.tipo == "persona" }.map { it.id }
        assertEquals(listOf("p1"), enPropio)
    }

    @Test
    fun `al cambiar datos sin configurar no pasa nada`() {
        Repos.reemplazar(Ayuda.estado().repo)
        GanchoSync.alCambiarDatos(c)
    }

    @Test
    fun `la pantalla muestra el estado`() {
        val estado = Ayuda.estado()
        Repos.reemplazar(estado.repo)
        compose.setContent { MaterialTheme { SyncPantalla(estado) } }
        compose.onNodeWithTag("pantalla-sync").assertExists()
        compose.onNodeWithTag("sincronizar-ahora").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("estado-sync").assertTextContains("Todavía no", substring = true)
    }
}
