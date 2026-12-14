package farmacia.app.sync

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import farmacia.FormatoRegistros
import farmacia.Registro
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ArchivoDriveTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    private fun archivoTemporal(): File = File.createTempFile("farmacia", ".txt").also { it.deleteOnExit() }

    @Test
    fun `escribir un texto corto despues de uno largo no deja basura`() {
        val archivo = archivoTemporal()
        val drive = ArchivoDrive(contexto.contentResolver, Uri.fromFile(archivo))
        drive.escribir("un texto bastante largo para que sobre algo al final".repeat(5))
        drive.escribir("corto")
        assertEquals("corto", archivo.readText())
        assertEquals("corto", drive.leer())
    }

    @Test
    fun `ida y vuelta con el formato de registros`() {
        val drive = ArchivoDrive(contexto.contentResolver, Uri.fromFile(archivoTemporal()))
        val registros = listOf(Registro("persona", "p1", 5L, false, mapOf("nombre" to "Persona ñ\ty\nz")))
        drive.escribir(FormatoRegistros.codificar(registros))
        assertEquals(registros, FormatoRegistros.decodificar(drive.leer()!!))
    }

    @Test(expected = Exception::class)
    fun `leer un archivo que no existe lanza una excepcion`() {
        val inexistente = File(archivoTemporal().parentFile, "no-existe-${System.nanoTime()}.txt")
        ArchivoDrive(contexto.contentResolver, Uri.fromFile(inexistente)).leer()
    }
}
