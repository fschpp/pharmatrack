// CONTRATO COMPARTIDO. Las tareas lo usan pero NO lo modifican.
package farmacia

import java.time.DayOfWeek
import java.time.LocalDate

/** Cantidades de comprimidos en CUARTOS: 1 comprimido = 4, medio = 2. Nunca Float ni Double. */
typealias Cuartos = Int

const val CUARTOS_POR_COMPRIMIDO = 4

// maxOf/minOf con LocalDate devuelven ChronoLocalDate y no compilan donde se espera LocalDate: usar estas.
fun maxFecha(a: LocalDate, b: LocalDate): LocalDate = if (a.isAfter(b)) a else b
fun minFecha(a: LocalDate, b: LocalDate): LocalDate = if (a.isBefore(b)) a else b

// ---------- Datos que carga el usuario ----------

data class Persona(val id: String, val nombre: String)

enum class Canal { WHATSAPP, PRESENCIAL, VIDEOLLAMADA }

data class Medico(
    val id: String,
    val nombre: String,
    val canal: Canal,
    /** Días que tarda en estar la receta desde que se pide. */
    val anticipacionDias: Int = 0,
    /** Máximo de días antes de la compra en que acepta el pedido (>= anticipacionDias). null = sin límite. */
    val noAntesDeDias: Int? = null,
    val notas: String = "",
)

data class Medicamento(
    val id: String,
    val personaId: String,
    val medicoId: String,
    val nombre: String,
    val comprimidosPorCaja: Int,
    /** Comprimidos que se compran con una receta. */
    val comprimidosPorReceta: Int,
    val intervaloMinCompraDias: Int = 30,
    val activo: Boolean = true,
)

enum class Momento { MANANA, TARDE }

sealed interface Frecuencia {
    data object Diaria : Frecuencia
    data class DiasDeSemana(val dias: Set<DayOfWeek>) : Frecuencia
    /** Cada n días contando desde Pauta.inicio (n = 2 es día por medio). */
    data class CadaNDias(val n: Int) : Frecuencia
}

/** Una toma. "Medio a la mañana y uno a la tarde" son dos pautas. */
data class Pauta(
    val id: String,
    val medicamentoId: String,
    val cantidad: Cuartos,
    val momento: Momento,
    val frecuencia: Frecuencia,
    val inicio: LocalDate,
)

/** Recuento: lo que había ANTES de las tomas del día [fecha]. Hay uno por medicamento. */
data class StockBase(val medicamentoId: String, val cantidad: Cuartos, val fecha: LocalDate, val registradoEn: Long)

data class Compra(
    val id: String,
    val medicamentoId: String,
    val fecha: LocalDate,
    val cantidad: Cuartos,
    val registradoEn: Long,
)

enum class EstadoReceta { PEDIDA, RECIBIDA, USADA }

data class Receta(
    val id: String,
    val medicamentoId: String,
    val estado: EstadoReceta,
    val pedidaEl: LocalDate,
    val recibidaEl: LocalDate? = null,
)

data class Config(
    /** Días de stock que no deberían bajar nunca. 14 por defecto: ver PLAN.md, "Colchón". */
    val colchonDias: Int = 14,
    val adelantoMaxCompraDias: Int = 10,
    val holguraRecetaDias: Int = 5,
    val horaAviso: Int = 9,
)

data class Datos(
    val personas: List<Persona> = emptyList(),
    val medicos: List<Medico> = emptyList(),
    val medicamentos: List<Medicamento> = emptyList(),
    val pautas: List<Pauta> = emptyList(),
    val stocks: List<StockBase> = emptyList(),
    val compras: List<Compra> = emptyList(),
    val recetas: List<Receta> = emptyList(),
    val config: Config = Config(),
)

/**
 * true si una compra dura (en promedio) lo mismo o menos que el intervalo mínimo entre compras:
 * en ese caso un atraso no se recupera nunca. La pantalla de medicamentos lo advierte.
 */
fun sinMargenParaAtrasos(medicamento: Medicamento, pautas: List<Pauta>): Boolean {
    // 420 es múltiplo de 1..7: evita decimales.
    val en420Dias = pautas.filter { it.medicamentoId == medicamento.id }.sumOf { p ->
        when (val f = p.frecuencia) {
            Frecuencia.Diaria -> 420 * p.cantidad
            is Frecuencia.DiasDeSemana -> 60 * f.dias.size * p.cantidad
            is Frecuencia.CadaNDias -> 420 * p.cantidad / f.n
        }
    }
    if (en420Dias == 0) return false
    val porReceta = medicamento.comprimidosPorReceta * CUARTOS_POR_COMPRIMIDO
    return porReceta * 420 <= en420Dias * medicamento.intervaloMinCompraDias
}

// ---------- Resultados del cálculo ----------

data class EstadoStock(
    val medicamentoId: String,
    val stockHoy: Cuartos,
    /** Primer día en que no alcanza para completar las tomas. null = no se agota en el horizonte. */
    val agotamiento: LocalDate?,
)

/** Intervalo de fechas con los dos extremos incluidos. */
data class Ventana(val desde: LocalDate, val hasta: LocalDate) {
    init {
        require(!desde.isAfter(hasta)) { "ventana invertida: $desde > $hasta" }
    }

    operator fun contains(d: LocalDate): Boolean = !d.isBefore(desde) && !d.isAfter(hasta)
}

enum class Urgencia { NORMAL, BAJO_COLCHON, FALTANTE }

data class ItemVisita(
    val medicamentoId: String,
    val ventana: Ventana,
    val agotamiento: LocalDate,
    val urgencia: Urgencia = Urgencia.NORMAL,
)

data class Visita(val fecha: LocalDate, val items: List<ItemVisita>)

data class GestionReceta(
    val medicoId: String,
    val fecha: LocalDate,
    val medicamentoIds: List<String>,
    /** La visita a la farmacia más temprana que depende de este pedido. */
    val paraVisita: LocalDate,
    val atrasada: Boolean = false,
)

data class Resumen(
    val hoy: LocalDate,
    val estados: List<EstadoStock>,
    val visitas: List<Visita>,
    val gestiones: List<GestionReceta>,
)

/** El orden del enum es el orden en que se muestran los avisos. */
enum class TipoAviso { STOCK_CRITICO, COMPRAR, PEDIR_RECETA }

data class Aviso(val id: String, val tipo: TipoAviso, val titulo: String, val texto: String, val critico: Boolean)

// ---------- Almacenamiento y sincronización ----------

data class Registro(
    val tipo: String,
    val id: String,
    val actualizadoEn: Long,
    val borrado: Boolean,
    val campos: Map<String, String>,
)

/** Un archivo compartido (en Drive; en las pruebas, un doble). */
interface ArchivoRemoto {
    /** null o "" si todavía no tiene contenido. Puede lanzar una excepción si no se puede leer. */
    fun leer(): String?
    fun escribir(texto: String)
}

interface AlmacenLocal {
    fun registros(): List<Registro>
    fun fusionar(otros: List<Registro>)
}
