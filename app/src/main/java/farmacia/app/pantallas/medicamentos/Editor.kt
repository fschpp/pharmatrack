package farmacia.app.pantallas.medicamentos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.CUARTOS_POR_COMPRIMIDO
import farmacia.Formato
import farmacia.Momento
import farmacia.app.AppEstado
import farmacia.app.pantallas.personas.DialogoBorrar
import farmacia.sinMargenParaAtrasos
import java.util.UUID

@Composable
private fun Opcion(tag: String, texto: String, elegida: Boolean, alElegir: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { alElegir() }.testTag(tag),
    ) {
        RadioButton(selected = elegida, onClick = alElegir)
        Text(texto)
    }
}

@Composable
private fun Campo(tag: String, etiqueta: String, valor: String, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
private fun FormularioToma(i: Int, toma: TomaForm, alQuitar: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Toma ${i + 1}", style = MaterialTheme.typography.titleMedium)
            Campo("toma-$i-cantidad", "Cantidad de comprimidos (por ejemplo ½, 1 o 1,5)", toma.cantidad) { toma.cantidad = it }
            Opcion("toma-$i-momento-MANANA", "Mañana", toma.momento == Momento.MANANA) { toma.momento = Momento.MANANA }
            Opcion("toma-$i-momento-TARDE", "Tarde", toma.momento == Momento.TARDE) { toma.momento = Momento.TARDE }
            Opcion("toma-$i-frecuencia-D", "Todos los días", toma.frecuencia == 'D') { toma.frecuencia = 'D' }
            Opcion("toma-$i-frecuencia-S", "Días de la semana", toma.frecuencia == 'S') { toma.frecuencia = 'S' }
            Opcion("toma-$i-frecuencia-N", "Cada N días", toma.frecuencia == 'N') { toma.frecuencia = 'N' }
            if (toma.frecuencia == 'S') {
                val nombres = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    nombres.forEachIndexed { k, nombre ->
                        val dia = k + 1
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(nombre, style = MaterialTheme.typography.labelSmall)
                            Checkbox(
                                checked = dia in toma.dias,
                                onCheckedChange = { marcado -> toma.dias = if (marcado) toma.dias + dia else toma.dias - dia },
                                modifier = Modifier.testTag("toma-$i-dia-$dia"),
                            )
                        }
                    }
                }
            }
            if (toma.frecuencia == 'N') Campo("toma-$i-n", "Cada cuántos días", toma.n) { toma.n = it }
            Campo("toma-$i-inicio", "Desde (AAAA-MM-DD)", toma.inicio) { toma.inicio = it }
            TextButton(onClick = alQuitar, modifier = Modifier.testTag("toma-$i-quitar")) { Text("Quitar") }
        }
    }
}

/** Editor de un medicamento. [id] = null para uno nuevo. [alCerrar] se llama al guardar o cancelar. */
@Composable
fun EditorMedicamento(estado: AppEstado, id: String?, alCerrar: () -> Unit) {
    val datos = estado.datos
    val existente = id?.let { i -> datos.medicamentos.firstOrNull { it.id == i } }
    val medId = remember { id ?: UUID.randomUUID().toString() }

    var nombre by remember { mutableStateOf(existente?.nombre ?: "") }
    var personaId by remember { mutableStateOf(existente?.personaId ?: "") }
    var medicoId by remember { mutableStateOf(existente?.medicoId ?: "") }
    var caja by remember { mutableStateOf(existente?.comprimidosPorCaja?.toString() ?: "") }
    var receta by remember { mutableStateOf(existente?.comprimidosPorReceta?.toString() ?: "") }
    var intervalo by remember { mutableStateOf((existente?.intervaloMinCompraDias ?: 30).toString()) }
    val tomas = remember {
        mutableStateListOf<TomaForm>().also { lista ->
            datos.pautas.filter { it.medicamentoId == medId }.forEach { lista.add(tomaDesdePauta(it)) }
        }
    }
    var recuento by remember { mutableStateOf("") }
    var ultimaCompra by remember { mutableStateOf("") }
    var errorForm by remember { mutableStateOf<String?>(null) }
    var borrando by remember { mutableStateOf(false) }

    val hayBase = datos.personas.isNotEmpty() && datos.medicos.isNotEmpty()
    if (personaId.isEmpty() && datos.personas.isNotEmpty()) personaId = datos.personas.first().id
    if (medicoId.isEmpty() && datos.medicos.isNotEmpty()) medicoId = datos.medicos.first().id

    // Aviso en vivo: si algo no se entiende todavía, no se muestra.
    val sinMargen = runCatching {
        val m = medicamentoDe(medId, nombre, personaId, medicoId, caja, receta, intervalo)
        sinMargenParaAtrasos(m, pautasDe(tomas, medId))
    }.getOrDefault(false)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (existente == null) "Nuevo medicamento" else "Editar medicamento", style = MaterialTheme.typography.titleLarge)
        if (!hayBase) {
            Text("Primero cargá al menos una persona y un médico (pestaña Personas)", Modifier.testTag("falta-persona-medico"))
        }
        Campo("med-nombre", "Nombre", nombre) { nombre = it }
        Text("Persona", style = MaterialTheme.typography.titleMedium)
        datos.personas.forEach { p -> Opcion("med-persona-${p.id}", p.nombre, personaId == p.id) { personaId = p.id } }
        Text("Médico", style = MaterialTheme.typography.titleMedium)
        datos.medicos.forEach { m -> Opcion("med-medico-${m.id}", m.nombre, medicoId == m.id) { medicoId = m.id } }
        Campo("med-caja", "Comprimidos por caja", caja) { caja = it }
        Campo("med-receta", "Comprimidos por receta", receta) { receta = it }
        Campo("med-intervalo", "Días mínimos entre compras", intervalo) { intervalo = it }

        Text("Tomas", style = MaterialTheme.typography.titleMedium)
        tomas.forEachIndexed { i, toma -> FormularioToma(i, toma) { tomas.removeAt(i) } }
        Button(onClick = { tomas.add(TomaForm(inicio = estado.dia.toString())) }, modifier = Modifier.testTag("toma-agregar")) {
            Text("Agregar toma")
        }
        if (sinMargen) {
            Text(
                "Sin margen para atrasos: la receta alcanza justo para el intervalo mínimo entre compras. " +
                    "Pedí recetas de más comprimidos o poné un intervalo menor.",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("sin-margen"),
            )
        }

        Text("Stock", style = MaterialTheme.typography.titleMedium)
        Campo("stock-recuento", "Comprimidos que había esta mañana, antes de las tomas de hoy (si ya tomó algo hoy, sumalo)", recuento) { recuento = it }
        Campo("ultima-compra", "Fecha de la última compra, para respetar el intervalo entre compras (AAAA-MM-DD)", ultimaCompra) { ultimaCompra = it }

        errorForm?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("error-formulario")) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = hayBase,
                modifier = Modifier.testTag("med-guardar"),
                onClick = {
                    val preparado = runCatching {
                        val medicamento = medicamentoDe(medId, nombre, personaId, medicoId, caja, receta, intervalo)
                        val pautas = pautasDe(tomas, medId)
                        val cuartos = if (recuento.isBlank()) null else
                            Formato.leerCantidad(recuento) ?: throw IllegalArgumentException("Escribí una cantidad válida en el recuento")
                        val fecha = if (ultimaCompra.isBlank()) null else leerFecha(ultimaCompra, "Fecha de la última compra")
                        if (fecha != null) {
                            require(cuartos != null) { "Para indicar la última compra también hace falta el recuento" }
                            require(fecha.isBefore(estado.dia)) { "La última compra tiene que ser anterior a hoy" }
                        }
                        Triple(medicamento, pautas, cuartos to fecha)
                    }
                    val datosForm = preparado.getOrNull()
                    if (datosForm == null) {
                        errorForm = preparado.exceptionOrNull()?.message ?: "Revisá los datos"
                    } else {
                        errorForm = null
                        val (medicamento, pautas, extra) = datosForm
                        val (cuartos, fecha) = extra
                        val ok = estado.hacer { r ->
                            r.guardar(medicamento)
                            r.reemplazarPautas(medId, pautas, estado.dia)
                            cuartos?.let { r.recontar(medId, it, estado.dia) }
                            fecha?.let { r.registrarCompra(medId, medicamento.comprimidosPorReceta * CUARTOS_POR_COMPRIMIDO, it) }
                        }
                        if (ok) alCerrar()
                    }
                },
            ) { Text("Guardar") }
            Button(onClick = alCerrar, modifier = Modifier.testTag("med-cancelar")) { Text("Cancelar") }
        }

        if (existente != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Activo", Modifier.padding(end = 8.dp))
                Switch(
                    checked = existente.activo,
                    onCheckedChange = { valor -> estado.hacer { it.cambiarActivo(existente.id, valor, estado.dia) } },
                    modifier = Modifier.testTag("med-activo"),
                )
            }
            TextButton(onClick = { borrando = true }, modifier = Modifier.testTag("borrar-medicamento-${existente.id}")) { Text("Borrar") }
        }
    }

    if (borrando && existente != null) {
        DialogoBorrar(
            nombre = existente.nombre,
            alCancelar = { borrando = false },
            alConfirmar = {
                borrando = false
                if (estado.hacer { it.borrarMedicamento(existente.id) }) alCerrar()
            },
        )
    }
}
