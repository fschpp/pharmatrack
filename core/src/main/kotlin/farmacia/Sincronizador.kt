// T09 — Sincronización entre dos celulares. Implementar los TODO sin cambiar las firmas.
// Usa FormatoRegistros (T05).
package farmacia

sealed interface ResultadoSync {
    data object Ok : ResultadoSync
    data class Error(val mensaje: String) : ResultadoSync
}

/**
 * Cada celular escribe SOLO su propio archivo y lee el del otro, así no hay escrituras en conflicto.
 */
class Sincronizador(
    private val local: AlmacenLocal,
    private val propio: ArchivoRemoto,
    private val ajeno: ArchivoRemoto?,
) {
    /**
     * 1. Leer `ajeno` (si existe) y `propio`. null o texto en blanco = todavía sin contenido.
     * 2. Fusionar en `local` cada texto que se pueda decodificar. Un error al leer o decodificar
     *    se anota y se sigue con el otro archivo.
     * 3. Escribir en `propio` la codificación de local.registros(), EXCEPTO:
     *      - si es idéntica a lo que se leyó de `propio`;
     *      - si `propio` no se pudo leer (no se sabe qué hay: no pisarlo);
     *      - si `propio` está dañado y `local` no tiene registros.
     * 4. Devolver Error (con el detalle) si algo falló al leer, decodificar o escribir; si no, Ok.
     *    Nunca lanza excepciones.
     */
    fun sincronizar(): ResultadoSync = TODO("T09")
}
