// T05 — Formato del archivo de datos y fusión entre celulares. Implementar los TODO sin cambiar las firmas.
package farmacia

class FormatoInvalido(mensaje: String) : Exception(mensaje)

/**
 * El mismo formato se usa para el archivo del celular y para los de Drive.
 * Texto UTF-8, líneas separadas por "\n", y el archivo termina con "\n":
 *
 *     farmacia-v1
 *     <tipo>\t<id>\t<actualizadoEn>\t<0|1 borrado>\t<clave>=<valor>\t<clave>=<valor>...
 *     fin\t<cantidad de registros>
 *
 * (\t es un tabulador real). Escape en tipo, id y valores, como texto de 2 caracteres:
 *     barra invertida → \\    tabulador → \t    salto de línea → \n    retorno de carro → \r
 * Las claves son identificadores simples; el valor es todo lo que sigue al primer "=" y puede ser vacío.
 */
object FormatoRegistros {
    const val CABECERA = "farmacia-v1"

    /** Registros ordenados por (tipo, id) y claves ordenadas: la misma entrada da el mismo texto. */
    fun codificar(registros: List<Registro>): String = TODO("T05")

    /**
     * Lanza FormatoInvalido si falta la cabecera, falta la línea "fin", la cantidad no coincide
     * (archivo cortado a medio sincronizar) o hay una línea mal formada. Acepta finales "\r\n".
     */
    fun decodificar(texto: String): List<Registro> = TODO("T05")

    /**
     * Unión por (tipo, id). Gana el actualizadoEn mayor; en empate gana el borrado; si sigue el empate,
     * gana el de la línea codificada mayor (así el resultado no depende del orden de los argumentos).
     * Resultado ordenado por (tipo, id).
     */
    fun fusionar(a: List<Registro>, b: List<Registro>): List<Registro> = TODO("T05")
}
