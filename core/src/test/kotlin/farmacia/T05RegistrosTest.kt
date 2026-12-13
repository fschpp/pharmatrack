// Pruebas de aceptación de T05. No modificar.
package farmacia

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class T05RegistrosTest {
    private fun r(
        id: String,
        en: Long = 1,
        borrado: Boolean = false,
        campos: Map<String, String> = mapOf("nombre" to "x"),
        tipo: String = "persona",
    ) = Registro(tipo, id, en, borrado, campos)

    @Test fun `formato exacto`() {
        val ana = Registro("persona", "p1", 5, false, mapOf("nombre" to "Ana"))
        assertEquals("farmacia-v1\npersona\tp1\t5\t0\tnombre=Ana\nfin\t1\n", FormatoRegistros.codificar(listOf(ana)))
        assertEquals("farmacia-v1\nfin\t0\n", FormatoRegistros.codificar(emptyList()))
        assertEquals(emptyList(), FormatoRegistros.decodificar("farmacia-v1\nfin\t0\n"))
    }

    @Test fun `ida y vuelta con caracteres especiales`() {
        val raros = listOf(
            r("a", campos = mapOf("notas" to "uno\ndos\tcon tab \\ barra \\n texto = igual\r", "vacio" to "")),
            r("b", borrado = true, campos = emptyMap()),
        )
        val texto = FormatoRegistros.codificar(raros)
        assertEquals(4, texto.count { it == '\n' })
        assertEquals(raros, FormatoRegistros.decodificar(texto))
    }

    @Test fun `la misma entrada en otro orden da el mismo texto`() {
        val a = r("2", tipo = "medico", campos = mapOf("b" to "2", "a" to "1"))
        val b = r("1", tipo = "medico")
        val c = r("9", tipo = "compra")
        val texto = FormatoRegistros.codificar(listOf(a, b, c))
        assertEquals(texto, FormatoRegistros.codificar(listOf(c, b, a)))
        assertEquals(listOf("compra", "medico", "medico"), FormatoRegistros.decodificar(texto).map { it.tipo })
        assertEquals(listOf("9", "1", "2"), FormatoRegistros.decodificar(texto).map { it.id })
    }

    @Test fun `rechaza archivos cortados o dañados`() {
        val bueno = FormatoRegistros.codificar((1..12).map { r("id$it") })
        for (largo in 0 until bueno.length - 1) {
            assertFailsWith<FormatoInvalido>("cortado en $largo") { FormatoRegistros.decodificar(bueno.take(largo)) }
        }
        val malos = listOf(
            "otra-cosa\nfin\t0\n",
            "farmacia-v1\npersona\tp1\tX\t0\nfin\t1\n",
            "farmacia-v1\npersona\tp1\t1\t7\nfin\t1\n",
            "farmacia-v1\npersona\tp1\t1\t0\tsinigual\nfin\t1\n",
            bueno.replace("fin\t12", "fin\t11"),
        )
        for (texto in malos) assertFailsWith<FormatoInvalido>(texto.take(40)) { FormatoRegistros.decodificar(texto) }
    }

    @Test fun `acepta finales de linea de Windows`() {
        val lista = listOf(r("a"), r("b"))
        val texto = FormatoRegistros.codificar(lista).replace("\n", "\r\n")
        assertEquals(lista, FormatoRegistros.decodificar(texto))
    }

    @Test fun `gana el mas nuevo y en empate el borrado`() {
        val viejo = r("a", en = 1, campos = mapOf("nombre" to "viejo"))
        val nuevo = r("a", en = 2, campos = mapOf("nombre" to "nuevo"))
        assertEquals(listOf(nuevo), FormatoRegistros.fusionar(listOf(viejo), listOf(nuevo)))
        val borrado = r("a", en = 2, borrado = true, campos = emptyMap())
        assertEquals(listOf(borrado), FormatoRegistros.fusionar(listOf(nuevo), listOf(borrado)))
        val otroTipo = r("a", tipo = "medico")
        assertEquals(2, FormatoRegistros.fusionar(listOf(viejo), listOf(otroTipo)).size)
    }

    @Test fun `fusionar es conmutativa, asociativa e idempotente`() {
        val azar = Random(3)
        fun lista() = (0 until azar.nextInt(0, 6)).map {
            r(
                "id${azar.nextInt(4)}",
                en = azar.nextInt(3).toLong(),
                borrado = azar.nextBoolean(),
                campos = mapOf("v" to "${azar.nextInt(3)}"),
            )
        }.distinctBy { it.id }
        fun une(x: List<Registro>, y: List<Registro>) = FormatoRegistros.fusionar(x, y)
        repeat(500) {
            val a = lista()
            val b = lista()
            val c = lista()
            assertEquals(une(a, b), une(b, a))
            assertEquals(une(a, une(b, c)), une(une(a, b), c))
            assertEquals(a.sortedBy { it.id }, une(a, a))
        }
    }
}
