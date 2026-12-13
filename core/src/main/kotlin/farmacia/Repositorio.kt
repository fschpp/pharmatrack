// T07 — Datos en el celular y acciones del usuario. Implementar los TODO sin cambiar las firmas.
// Usa CalculoStock (T01), FormatoRegistros (T05) y Mapeo (T06).
package farmacia

import java.io.File
import java.time.LocalDate

/**
 * Un solo archivo en el formato de FormatoRegistros, con todos los registros (también los borrados).
 *
 * Lectura: si no existe, no hay datos. Si está dañado, leer "<archivo>.bak"; si tampoco se puede,
 *   dejar salir FormatoInvalido (nunca empezar de cero en silencio). Se lee en cada llamada.
 * Escritura: copiar el archivo actual a "<archivo>.bak" SOLO si se puede decodificar, escribir
 *   "<archivo>.tmp" y renombrarlo sobre el original (nunca queda un archivo a medias).
 * Marca de tiempo de cada operación: t = máximo(reloj(), mayor actualizadoEn guardado + 1).
 *   Ese t se usa como actualizadoEn y como registradoEn.
 * Los ids nuevos son UUID.randomUUID().toString(). Los métodos públicos van @Synchronized.
 */
class Repositorio(
    private val archivo: File,
    private val reloj: () -> Long = System::currentTimeMillis,
) : AlmacenLocal {
    override fun registros(): List<Registro> = TODO("T07")

    /** FormatoRegistros.fusionar(propios, otros); solo escribe si algo cambió. */
    override fun fusionar(otros: List<Registro>): Unit = TODO("T07")

    fun datos(): Datos = TODO("T07")

    // guardar: crea o actualiza por id. IllegalArgumentException (mensaje en castellano) si:
    // nombre en blanco; medico: anticipacionDias < 0 o noAntesDeDias < anticipacionDias;
    // medicamento: comprimidosPorCaja, comprimidosPorReceta o intervaloMinCompraDias < 1;
    // config: algún número de días < 0 u horaAviso fuera de 0..23.
    fun guardar(persona: Persona): Unit = TODO("T07")
    fun guardar(medico: Medico): Unit = TODO("T07")

    /** En un medicamento que ya existe conserva su `activo` guardado (se cambia solo con cambiarActivo). */
    fun guardar(medicamento: Medicamento): Unit = TODO("T07")
    fun guardar(config: Config): Unit = TODO("T07")

    /**
     * Reemplaza todas las pautas del medicamento (borra las que no están en la lista).
     * Si ya hay StockBase, PRIMERO fija un recuento a [hoy] con el stock calculado con las pautas viejas.
     */
    fun reemplazarPautas(medicamentoId: String, pautas: List<Pauta>, hoy: LocalDate): Unit = TODO("T07")

    /** Nuevo StockBase: [cantidad] cuartos antes de las tomas de [hoy]. */
    fun recontar(medicamentoId: String, cantidad: Cuartos, hoy: LocalDate): Unit = TODO("T07")

    /**
     * Sin efecto si ya está en ese estado. Con StockBase:
     * al desactivar, recuenta el stock calculado a [hoy];
     * al reactivar, vuelve a fechar en [hoy] la cantidad guardada (la pausa no consume).
     */
    fun cambiarActivo(medicamentoId: String, activo: Boolean, hoy: LocalDate): Unit = TODO("T07")

    /** Crea una receta PEDIDA. Sin efecto si ya hay una PEDIDA o RECIBIDA. */
    fun marcarRecetaPedida(medicamentoId: String, hoy: LocalDate): Unit = TODO("T07")

    /** La PEDIDA pasa a RECIBIDA. Si no había ninguna sin usar, crea una RECIBIDA. */
    fun marcarRecetaRecibida(medicamentoId: String, hoy: LocalDate): Unit = TODO("T07")

    /**
     * Agrega una compra de [cantidad] cuartos (> 0) con fecha [fecha] (puede ser pasada).
     * Las recetas sin usar con pedidaEl <= fecha pasan a USADA.
     */
    fun registrarCompra(medicamentoId: String, cantidad: Cuartos, fecha: LocalDate): Unit = TODO("T07")

    /** Borrar = marcar el registro como borrado (con campos vacíos). */
    fun borrarMedicamento(id: String): Unit = TODO("T07")

    /** IllegalStateException si algún medicamento la usa. */
    fun borrarPersona(id: String): Unit = TODO("T07")

    /** IllegalStateException si algún medicamento lo usa. */
    fun borrarMedico(id: String): Unit = TODO("T07")
}
