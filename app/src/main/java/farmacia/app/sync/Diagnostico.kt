package farmacia.app.sync

import farmacia.ArchivoRemoto
import farmacia.FormatoInvalido
import farmacia.FormatoRegistros
import farmacia.Registro
import java.time.Duration
import java.time.Instant

enum class Veredicto { PASA, PENDIENTE, FALLA }

data class ResultadoDiagnostico(val veredicto: Veredicto, val lineas: List<String>)

/** Comprueba que este celular escribe su archivo y lee el del otro. Sin Android: se prueba con archivos falsos. */
object Diagnostico {
    private const val TIPO = "diagnostico"

    private fun detalle(e: Throwable) = "${e.javaClass.simpleName}: ${e.message}"

    fun probar(propio: ArchivoRemoto?, ajeno: ArchivoRemoto?, nombre: String, ahora: Instant): ResultadoDiagnostico {
        if (propio == null) return ResultadoDiagnostico(Veredicto.FALLA, listOf("Falta crear mi archivo."))
        if (ajeno == null) return ResultadoDiagnostico(Veredicto.FALLA, listOf("Falta elegir el archivo del otro celular."))
        val lineas = mutableListOf<String>()
        fun corta(v: Veredicto, linea: String): ResultadoDiagnostico {
            lineas.add(linea)
            return ResultadoDiagnostico(v, lineas.toList())
        }

        val ms = ahora.toEpochMilli()
        try {
            propio.escribir(
                FormatoRegistros.codificar(listOf(Registro(TIPO, nombre, ms, false, mapOf("texto" to "prueba")))),
            )
        } catch (e: Exception) {
            return corta(Veredicto.FALLA, "No pude escribir mi archivo: ${detalle(e)}")
        }

        val aviso = "Escribí mi archivo pero al releerlo no está lo escrito: "
        try {
            val releido = FormatoRegistros.decodificar(propio.leer() ?: "")
            if (releido.none { it.tipo == TIPO && it.id == nombre && it.actualizadoEn == ms }) {
                return corta(Veredicto.FALLA, aviso + "falta el registro de prueba")
            }
        } catch (e: Exception) {
            return corta(Veredicto.FALLA, aviso + detalle(e))
        }
        lineas.add("Mi archivo: escribí y releí bien.")

        val texto = try {
            ajeno.leer()
        } catch (e: Exception) {
            return corta(Veredicto.FALLA, "No pude leer el archivo del otro: ${detalle(e)}")
        }
        if (texto.isNullOrBlank()) {
            return corta(
                Veredicto.PENDIENTE,
                "El archivo del otro todavía está vacío. Pedile que apriete Probar en su celular y volvé a probar acá.",
            )
        }
        val registros = try {
            FormatoRegistros.decodificar(texto)
        } catch (e: FormatoInvalido) {
            return corta(Veredicto.FALLA, "El archivo del otro no tiene el formato esperado: ${e.message}")
        }
        val diagnosticos = registros.filter { it.tipo == TIPO }
        if (diagnosticos.any { it.id == nombre }) {
            return corta(
                Veredicto.FALLA,
                "El otro celular usa el mismo nombre que este (o elegiste tu propio archivo como el del otro): cambialo.",
            )
        }
        val ultimo = diagnosticos.maxByOrNull { it.actualizadoEn }
        if (ultimo != null) {
            val minutos = Duration.between(Instant.ofEpochMilli(ultimo.actualizadoEn), ahora).toMinutes().coerceAtLeast(0)
            return corta(Veredicto.PASA, "El otro celular (${ultimo.id}) escribió hace $minutos min.")
        }
        return corta(Veredicto.PASA, "El archivo del otro se lee bien (${registros.size} registros).")
    }
}
