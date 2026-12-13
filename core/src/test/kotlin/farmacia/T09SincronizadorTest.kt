// Pruebas de aceptación de T09. No modificar.
package farmacia

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class T09SincronizadorTest {
    private class Remoto(var texto: String? = null, var fallaLectura: Boolean = false) : ArchivoRemoto {
        var escrituras = 0
        override fun leer(): String? {
            if (fallaLectura) throw IOException("sin conexión")
            return texto
        }

        override fun escribir(texto: String) {
            this.texto = texto
            escrituras++
        }
    }

    private class Memoria(vararg iniciales: Registro) : AlmacenLocal {
        var lista = iniciales.toList()
        override fun registros() = lista
        override fun fusionar(otros: List<Registro>) {
            lista = FormatoRegistros.fusionar(lista, otros)
        }
    }

    private fun r(id: String, en: Long = 1, nombre: String = id) =
        Registro("persona", id, en, false, mapOf("nombre" to nombre))

    @Test fun `dos celulares terminan con los mismos datos`() {
        val archivoA = Remoto()
        val archivoB = Remoto()
        val a = Memoria(r("x"))
        val b = Memoria(r("y"))
        val syncA = Sincronizador(a, propio = archivoA, ajeno = archivoB)
        val syncB = Sincronizador(b, propio = archivoB, ajeno = archivoA)
        assertEquals(ResultadoSync.Ok, syncA.sincronizar())
        assertEquals(ResultadoSync.Ok, syncB.sincronizar())
        assertEquals(ResultadoSync.Ok, syncA.sincronizar())
        assertEquals(listOf(r("x"), r("y")), a.lista)
        assertEquals(a.lista, b.lista)

        b.fusionar(listOf(r("x", en = 5, nombre = "editado en B")))
        syncB.sincronizar()
        syncA.sincronizar()
        assertEquals("editado en B", a.lista.first().campos["nombre"])

        val escrituras = archivoA.escrituras
        syncA.sincronizar()
        assertEquals(escrituras, archivoA.escrituras)
    }

    @Test fun `si el archivo del otro esta dañado igual publica lo propio`() {
        val propio = Remoto()
        val resultado = Sincronizador(Memoria(r("x")), propio, Remoto("farmacia-v1\ncortado")).sincronizar()
        assertIs<ResultadoSync.Error>(resultado)
        assertEquals(listOf(r("x")), FormatoRegistros.decodificar(propio.texto!!))
    }

    @Test fun `no pisa su archivo dañado si no tiene nada que poner`() {
        val propio = Remoto("basura")
        assertIs<ResultadoSync.Error>(Sincronizador(Memoria(), propio, null).sincronizar())
        assertEquals(0, propio.escrituras)
    }

    @Test fun `repara su archivo dañado si tiene datos`() {
        val propio = Remoto("basura")
        assertIs<ResultadoSync.Error>(Sincronizador(Memoria(r("x")), propio, null).sincronizar())
        assertEquals(listOf(r("x")), FormatoRegistros.decodificar(propio.texto!!))
    }

    @Test fun `si no puede leer su archivo no lo escribe ni explota`() {
        val propio = Remoto(fallaLectura = true)
        assertIs<ResultadoSync.Error>(Sincronizador(Memoria(r("x")), propio, null).sincronizar())
        assertEquals(0, propio.escrituras)
    }

    @Test fun `un celular nuevo recupera los datos`() {
        val guardado = FormatoRegistros.codificar(listOf(r("x")))
        val nuevo = Memoria()
        assertEquals(ResultadoSync.Ok, Sincronizador(nuevo, Remoto(), Remoto(guardado)).sincronizar())
        assertEquals(listOf(r("x")), nuevo.lista)
    }
}
