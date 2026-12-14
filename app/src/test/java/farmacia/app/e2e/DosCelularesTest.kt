package farmacia.app.e2e

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import farmacia.Avisos
import farmacia.Canal
import farmacia.Frecuencia
import farmacia.Medicamento
import farmacia.Medico
import farmacia.Momento
import farmacia.Pauta
import farmacia.Persona
import farmacia.Planificador
import farmacia.Repositorio
import farmacia.ResultadoSync
import farmacia.Sincronizador
import farmacia.app.esqueleto.Ayuda
import farmacia.app.sync.ArchivoDrive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Prueba B: dos celulares con su propio archivo "de Drive" cada uno. */
@RunWith(RobolectricTestRunner::class)
class DosCelularesTest {
    private val c: Application get() = ApplicationProvider.getApplicationContext()
    private val hoy = Ayuda.HOY

    private fun repo() = Repositorio(File.createTempFile("farmacia", ".txt").also { it.delete(); it.deleteOnExit() })

    private fun drive() = ArchivoDrive(c.contentResolver, Uri.fromFile(File.createTempFile("drive", ".txt").also { it.deleteOnExit() }))

    private fun avisos(r: Repositorio): List<String> {
        val datos = r.datos()
        return Avisos.delDia(Planificador.resumen(datos, hoy), datos).map { it.id }
    }

    @Test
    fun `lo que hace un celular lo ve el otro`() {
        val repoA = repo()
        val repoB = repo()
        val archivoA = drive()
        val archivoB = drive()

        repoA.guardar(Persona("p1", "Persona 1"))
        repoA.guardar(Medico("m1", "Médico 1", Canal.PRESENCIAL, anticipacionDias = 3))
        repoA.guardar(Medicamento("a", "p1", "m1", "Remedio A", comprimidosPorCaja = 30, comprimidosPorReceta = 60))
        repoA.reemplazarPautas("a", listOf(Pauta("pa", "a", 4, Momento.MANANA, Frecuencia.Diaria, hoy)), hoy)
        repoA.recontar("a", 4 * 10, hoy)

        assertEquals(ResultadoSync.Ok, Sincronizador(repoA, archivoA, archivoB).sincronizar())
        assertEquals(ResultadoSync.Ok, Sincronizador(repoB, archivoB, archivoA).sincronizar())
        assertEquals(1, repoB.datos().medicamentos.size)
        assertEquals(1, repoB.datos().personas.size)
        assertTrue("receta:m1" in avisos(repoB))

        repoB.marcarRecetaPedida("a", hoy)
        assertEquals(ResultadoSync.Ok, Sincronizador(repoB, archivoB, archivoA).sincronizar())

        assertTrue("receta:m1" in avisos(repoA))
        assertEquals(ResultadoSync.Ok, Sincronizador(repoA, archivoA, archivoB).sincronizar())
        assertEquals(false, "receta:m1" in avisos(repoA))
        assertTrue("critico:a" in avisos(repoA))
    }
}
