package farmacia.app.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.EstadoReceta
import farmacia.Formato
import farmacia.Presentacion
import farmacia.app.AppEstado
import farmacia.app.pantallas.hoy.DialogoCompra
import java.time.LocalDate

@Composable
fun HoyPantalla(estado: AppEstado) {
    val datos = estado.datos
    val dia = estado.dia
    val ui = remember(datos, dia) { Presentacion.hoy(estado.resumen(), datos) }
    var comprando by remember { mutableStateOf<String?>(null) }

    fun nombreDe(id: String) = datos.medicamentos.firstOrNull { it.id == id }?.nombre ?: id
    fun personaDe(id: String): String {
        val personaId = datos.medicamentos.firstOrNull { it.id == id }?.personaId
        return datos.personas.firstOrNull { it.id == personaId }?.nombre ?: ""
    }
    fun recetaSinUsar(id: String) = datos.recetas.firstOrNull { it.medicamentoId == id && it.estado != EstadoReceta.USADA }

    // Cada medicamento tiene sus botones solo en la primera visita en que aparece.
    val vistos = mutableSetOf<String>()
    val primeraAparicion = ui.visitas.map { visita -> visita.fecha to visita.medicamentoIds.filter { vistos.add(it) }.toSet() }.toMap()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).testTag("pantalla-hoy"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ui.recetas.isEmpty() && ui.visitas.isEmpty()) {
            Text("Todo en orden: no hay nada para hacer hoy.", Modifier.testTag("todo-en-orden"))
        }

        if (ui.recetas.isNotEmpty()) {
            Text("Pedir recetas", style = MaterialTheme.typography.titleLarge)
            ui.recetas.forEach { tarjeta ->
                val sufijo = "${tarjeta.medicoId}-${tarjeta.fecha}"
                Card(Modifier.fillMaxWidth().testTag("gestion-$sufijo")) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tarjeta.titulo, style = MaterialTheme.typography.titleMedium)
                        if (tarjeta.atrasada) Text("ATRASADA", color = MaterialTheme.colorScheme.error)
                        tarjeta.medicamentoIds.forEach { Text("${nombreDe(it)} · ${personaDe(it)}") }
                        if (!tarjeta.fecha.isAfter(dia)) {
                            Button(
                                onClick = {
                                    estado.hacer { repo -> tarjeta.medicamentoIds.forEach { repo.marcarRecetaPedida(it, dia) } }
                                },
                                modifier = Modifier.testTag("pedida-$sufijo"),
                            ) { Text("Ya pedí las recetas") }
                        }
                    }
                }
            }
        }

        if (ui.visitas.isNotEmpty()) {
            Text("Ir a la farmacia", style = MaterialTheme.typography.titleLarge)
            ui.visitas.forEach { visita ->
                Card(Modifier.fillMaxWidth().testTag("visita-${visita.fecha}")) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(visita.titulo, style = MaterialTheme.typography.titleMedium)
                        if (visita.critica) Text("URGENTE", color = MaterialTheme.colorScheme.error)
                        visita.medicamentoIds.forEach { id ->
                            val receta = recetaSinUsar(id)
                            val estadoReceta = when (receta?.estado) {
                                EstadoReceta.RECIBIDA -> "Receta lista"
                                EstadoReceta.PEDIDA -> "Receta pedida: ${Formato.fecha(receta.pedidaEl, dia)}"
                                else -> "Falta pedir la receta"
                            }
                            val conBotones = id in (primeraAparicion[visita.fecha] ?: emptySet())
                            Column(Modifier.then(if (conBotones) Modifier.testTag("med-$id") else Modifier)) {
                                Text("${nombreDe(id)} · ${personaDe(id)}")
                                Text(estadoReceta)
                                if (conBotones) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (receta?.estado == EstadoReceta.PEDIDA) {
                                            Button(
                                                onClick = { estado.hacer { it.marcarRecetaRecibida(id, dia) } },
                                                modifier = Modifier.testTag("recibida-$id"),
                                            ) { Text("Llegó la receta") }
                                        }
                                        Button(onClick = { comprando = id }, modifier = Modifier.testTag("comprado-$id")) { Text("Compré") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Text("Cómo está cada remedio", style = MaterialTheme.typography.titleLarge)
        ui.medicamentos.forEach { fila ->
            Column(Modifier.fillMaxWidth().testTag("stock-${fila.medicamentoId}")) {
                Text(fila.titulo, style = MaterialTheme.typography.titleMedium)
                Text(fila.detalle, color = if (fila.alerta) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
        }
    }

    comprando?.let { id ->
        val medicamento = datos.medicamentos.firstOrNull { it.id == id }
        if (medicamento != null) {
            DialogoCompra(
                comprimidosPorReceta = medicamento.comprimidosPorReceta,
                alCancelar = { comprando = null },
                alConfirmar = { cuartos ->
                    if (estado.hacer { it.registrarCompra(id, cuartos, estado.dia) }) comprando = null
                },
            )
        }
    }
}
