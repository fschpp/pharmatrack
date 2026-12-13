package farmacia

class FormatoInvalido(mensaje: String) : Exception(mensaje)

object FormatoRegistros {
    const val CABECERA = "farmacia-v1"

    private fun escapar(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")

    private fun desescapar(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c != '\\') { append(c); i++; continue }
            when (s.getOrNull(i + 1)) {
                '\\' -> append('\\')
                't' -> append('\t')
                'n' -> append('\n')
                'r' -> append('\r')
                else -> throw FormatoInvalido("escape desconocido")
            }
            i += 2
        }
    }

    private fun linea(r: Registro): String =
        (listOf(escapar(r.tipo), escapar(r.id), r.actualizadoEn.toString(), if (r.borrado) "1" else "0") +
            r.campos.toSortedMap().map { (k, v) -> "$k=${escapar(v)}" }).joinToString("\t")

    private val orden = compareBy<Registro> { it.tipo }.thenBy { it.id }

    fun codificar(registros: List<Registro>): String = buildString {
        append(CABECERA).append('\n')
        registros.sortedWith(orden).forEach { append(linea(it)).append('\n') }
        append("fin\t").append(registros.size).append('\n')
    }

    fun decodificar(texto: String): List<Registro> {
        val lineas = texto.split('\n').map { it.removeSuffix("\r") }.toMutableList()
        if (lineas.isNotEmpty() && lineas.last().isEmpty()) lineas.removeAt(lineas.lastIndex)
        if (lineas.size < 2 || lineas.first() != CABECERA) throw FormatoInvalido("falta la cabecera o el final")
        val fin = lineas.last().split('\t')
        val cuerpo = lineas.subList(1, lineas.size - 1)
        if (fin.size != 2 || fin[0] != "fin" || fin[1] != cuerpo.size.toString()) throw FormatoInvalido("archivo incompleto")
        return cuerpo.map { l ->
            val c = l.split('\t')
            if (c.size < 4) throw FormatoInvalido("línea corta")
            val en = c[2].toLongOrNull() ?: throw FormatoInvalido("fecha mala")
            if (c[3] != "0" && c[3] != "1") throw FormatoInvalido("borrado malo")
            val campos = c.drop(4).associate {
                val i = it.indexOf('=')
                if (i < 0) throw FormatoInvalido("campo sin =")
                it.substring(0, i) to desescapar(it.substring(i + 1))
            }
            Registro(desescapar(c[0]), desescapar(c[1]), en, c[3] == "1", campos)
        }
    }

    fun fusionar(a: List<Registro>, b: List<Registro>): List<Registro> =
        (a + b).groupBy { it.tipo to it.id }.values.map { iguales ->
            iguales.maxWith(compareBy<Registro> { it.actualizadoEn }.thenBy { it.borrado }.thenBy { linea(it) })
        }.sortedWith(orden)
}
