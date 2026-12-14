package farmacia.app.sync

import farmacia.ArchivoRemoto
import farmacia.FormatoRegistros
import farmacia.Registro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DiagnosticoTest {
    private val ahora = Instant.parse("2026-12-07T12:00:00Z")

    private class Falso(
        var texto: String? = null,
        val falloAlEscribir: Exception? = null,
        val falloAlLeer: Exception? = null,
        val descartaEscrituras: Boolean = false,
    ) : ArchivoRemoto {
        override fun leer(): String? {
            falloAlLeer?.let { throw it }
            return texto
        }

        override fun escribir(texto: String) {
            falloAlEscribir?.let { throw it }
            if (!descartaEscrituras) this.texto = texto
        }
    }

    private fun diagnostico(id: String, en: Instant) =
        Registro("diagnostico", id, en.toEpochMilli(), false, mapOf("texto" to "prueba"))

    private fun archivoCon(vararg registros: Registro) = Falso(FormatoRegistros.codificar(registros.toList()))

    private fun probar(propio: ArchivoRemoto?, ajeno: ArchivoRemoto?) = Diagnostico.probar(propio, ajeno, "celular-1", ahora)

    @Test
    fun `sin archivo propio falla`() {
        val r = probar(null, Falso())
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertEquals(listOf("Falta crear mi archivo."), r.lineas)
    }

    @Test
    fun `sin archivo del otro falla`() {
        val r = probar(Falso(), null)
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertEquals(listOf("Falta elegir el archivo del otro celular."), r.lineas)
    }

    @Test
    fun `si no puede escribir falla y dice por que`() {
        val r = probar(Falso(falloAlEscribir = IllegalStateException("sin permiso")), Falso())
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertTrue(r.lineas.last().startsWith("No pude escribir mi archivo: IllegalStateException: sin permiso"))
    }

    @Test
    fun `si al releer no esta lo escrito falla`() {
        val r = probar(Falso(descartaEscrituras = true), Falso())
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertTrue(r.lineas.last().startsWith("Escribí mi archivo pero al releerlo no está lo escrito"))
    }

    @Test
    fun `escribe de verdad el registro de prueba en el archivo propio`() {
        val propio = Falso()
        probar(propio, Falso())
        val registros = FormatoRegistros.decodificar(propio.texto!!)
        assertEquals(listOf(diagnostico("celular-1", ahora)), registros)
    }

    @Test
    fun `si no puede leer el del otro falla`() {
        val r = probar(Falso(), Falso(falloAlLeer = java.io.IOException("sin red")))
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertEquals("No pude leer el archivo del otro: IOException: sin red", r.lineas.last())
    }

    @Test
    fun `el archivo del otro vacio queda pendiente`() {
        for (vacio in listOf(null, "", "  \n")) {
            val r = probar(Falso(), Falso(vacio))
            assertEquals(Veredicto.PENDIENTE, r.veredicto)
            assertTrue(r.lineas.last().startsWith("El archivo del otro todavía está vacío."))
        }
    }

    @Test
    fun `el archivo del otro con formato roto falla`() {
        val r = probar(Falso(), Falso("esto no es un archivo de farmacia"))
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertTrue(r.lineas.last().startsWith("El archivo del otro no tiene el formato esperado: "))
    }

    @Test
    fun `mismo nombre en los dos celulares falla`() {
        val r = probar(Falso(), archivoCon(diagnostico("celular-1", ahora)))
        assertEquals(Veredicto.FALLA, r.veredicto)
        assertTrue(r.lineas.last().startsWith("El otro celular usa el mismo nombre"))
    }

    @Test
    fun `pasa y cuenta los minutos desde que escribio el otro`() {
        val otro = archivoCon(
            diagnostico("celular-2", ahora.minusSeconds(60)),
            diagnostico("celular-3", ahora.minusSeconds(3 * 60 + 30)),
        )
        val r = probar(Falso(), otro)
        assertEquals(Veredicto.PASA, r.veredicto)
        assertEquals("Mi archivo: escribí y releí bien.", r.lineas.first())
        assertEquals("El otro celular (celular-2) escribió hace 1 min.", r.lineas.last())
    }

    @Test
    fun `los minutos nunca son negativos`() {
        val r = probar(Falso(), archivoCon(diagnostico("celular-2", ahora.plusSeconds(600))))
        assertEquals(Veredicto.PASA, r.veredicto)
        assertEquals("El otro celular (celular-2) escribió hace 0 min.", r.lineas.last())
    }

    @Test
    fun `un archivo valido sin diagnostico tambien pasa`() {
        val otro = archivoCon(Registro("persona", "p1", 1L, false, mapOf("nombre" to "Persona 1")))
        val r = probar(Falso(), otro)
        assertEquals(Veredicto.PASA, r.veredicto)
        assertEquals("El archivo del otro se lee bien (1 registros).", r.lineas.last())
    }
}
