package farmacia.app.pantallas.medicamentos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import farmacia.Formato
import farmacia.Frecuencia
import farmacia.Medicamento
import farmacia.Momento
import farmacia.Pauta
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

/** Una toma tal como se escribe en el formulario (todo texto hasta que se guarda). */
class TomaForm(
    cantidad: String = "1",
    momento: Momento = Momento.MANANA,
    frecuencia: Char = 'D',
    dias: Set<Int> = emptySet(),
    n: String = "2",
    inicio: String,
    val id: String = UUID.randomUUID().toString(),
) {
    var cantidad by mutableStateOf(cantidad)
    var momento by mutableStateOf(momento)

    /** 'D' = todos los días, 'S' = días de la semana, 'N' = cada N días. */
    var frecuencia by mutableStateOf(frecuencia)
    var dias by mutableStateOf(dias)
    var n by mutableStateOf(n)
    var inicio by mutableStateOf(inicio)
}

fun tomaDesdePauta(p: Pauta): TomaForm {
    val f = p.frecuencia
    return TomaForm(
        cantidad = Formato.cantidad(p.cantidad),
        momento = p.momento,
        frecuencia = when (f) {
            Frecuencia.Diaria -> 'D'
            is Frecuencia.DiasDeSemana -> 'S'
            is Frecuencia.CadaNDias -> 'N'
        },
        dias = (f as? Frecuencia.DiasDeSemana)?.dias?.map { it.value }?.toSet() ?: emptySet(),
        n = ((f as? Frecuencia.CadaNDias)?.n ?: 2).toString(),
        inicio = p.inicio.toString(),
        id = p.id,
    )
}

private fun entero(texto: String, campo: String): Int =
    texto.trim().toIntOrNull() ?: throw IllegalArgumentException("Escribí un número entero en $campo")

fun leerFecha(texto: String, campo: String): LocalDate =
    runCatching { LocalDate.parse(texto.trim()) }.getOrNull()
        ?: throw IllegalArgumentException("Escribí una fecha AAAA-MM-DD en $campo")

/** Convierte las tomas del formulario en pautas. Lanza IllegalArgumentException con el motivo si algo no se entiende. */
fun pautasDe(tomas: List<TomaForm>, medicamentoId: String): List<Pauta> = tomas.mapIndexed { i, t ->
    val numero = i + 1
    val cuartos = Formato.leerCantidad(t.cantidad)
    require(cuartos != null && cuartos > 0) { "Escribí una cantidad válida en la toma $numero (por ejemplo ½, 1 o 1,5)" }
    val frecuencia = when (t.frecuencia) {
        'S' -> {
            require(t.dias.isNotEmpty()) { "Elegí al menos un día de la semana en la toma $numero" }
            Frecuencia.DiasDeSemana(t.dias.map { DayOfWeek.of(it) }.toSet())
        }
        'N' -> {
            val n = entero(t.n, "Cada N días de la toma $numero")
            require(n >= 1) { "Escribí un número entero en Cada N días de la toma $numero" }
            Frecuencia.CadaNDias(n)
        }
        else -> Frecuencia.Diaria
    }
    Pauta(t.id, medicamentoId, cuartos, t.momento, frecuencia, leerFecha(t.inicio, "Desde de la toma $numero"))
}

fun medicamentoDe(
    id: String,
    nombre: String,
    personaId: String,
    medicoId: String,
    caja: String,
    receta: String,
    intervalo: String,
): Medicamento = Medicamento(
    id = id,
    personaId = personaId,
    medicoId = medicoId,
    nombre = nombre,
    comprimidosPorCaja = entero(caja, "Comprimidos por caja"),
    comprimidosPorReceta = entero(receta, "Comprimidos por receta"),
    intervaloMinCompraDias = entero(intervalo, "Días mínimos entre compras"),
)
