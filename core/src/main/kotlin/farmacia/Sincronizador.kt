package farmacia

sealed interface ResultadoSync {
    data object Ok : ResultadoSync
    data class Error(val mensaje: String) : ResultadoSync
}

class Sincronizador(
    private val local: AlmacenLocal,
    private val propio: ArchivoRemoto,
    private val ajeno: ArchivoRemoto?,
) {
    fun sincronizar(): ResultadoSync {
        val problemas = mutableListOf<String>()
        fun leer(a: ArchivoRemoto, nombre: String): Result<String?> =
            runCatching { a.leer() }.onFailure { problemas += "No se pudo leer $nombre: ${it.message}" }
        fun incorporar(texto: String?, nombre: String): Boolean {
            if (texto.isNullOrBlank()) return true
            return try {
                local.fusionar(FormatoRegistros.decodificar(texto))
                true
            } catch (e: Exception) {
                problemas += "$nombre dañado: ${e.message}"
                false
            }
        }
        ajeno?.let { a -> leer(a, "el archivo del otro celular").onSuccess { incorporar(it, "El archivo del otro celular") } }
        val mio = leer(propio, "el archivo propio")
        if (mio.isSuccess) {
            val texto = mio.getOrNull()
            val sano = incorporar(texto, "El archivo propio")
            runCatching {
                val registros = local.registros()
                val nuevo = FormatoRegistros.codificar(registros)
                if (nuevo != texto && (sano || registros.isNotEmpty())) propio.escribir(nuevo)
            }.onFailure { problemas += "No se pudo escribir: ${it.message}" }
        }
        return if (problemas.isEmpty()) ResultadoSync.Ok else ResultadoSync.Error(problemas.joinToString(". "))
    }
}
