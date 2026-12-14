package farmacia.app.pantallas.personas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.Canal
import farmacia.Medico
import farmacia.app.AppEstado
import java.util.UUID

fun textoCanal(canal: Canal): String = when (canal) {
    Canal.WHATSAPP -> "WhatsApp"
    Canal.PRESENCIAL -> "Turno presencial"
    Canal.VIDEOLLAMADA -> "Videollamada"
}

@Composable
fun SeccionMedicos(estado: AppEstado) {
    var editando by remember { mutableStateOf<String?>(null) }
    var nombre by remember { mutableStateOf("") }
    var canal by remember { mutableStateOf(Canal.WHATSAPP) }
    var anticipacion by remember { mutableStateOf("0") }
    var noAntes by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var errorForm by remember { mutableStateOf<String?>(null) }
    var aBorrar by remember { mutableStateOf<Medico?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Médicos", style = MaterialTheme.typography.titleLarge)
        estado.datos.medicos.forEach { medico ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${medico.nombre} · ${textoCanal(medico.canal)}",
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            editando = medico.id
                            nombre = medico.nombre
                            canal = medico.canal
                            anticipacion = medico.anticipacionDias.toString()
                            noAntes = medico.noAntesDeDias?.toString() ?: ""
                            notas = medico.notas
                            errorForm = null
                        }
                        .padding(vertical = 8.dp)
                        .testTag("medico-${medico.id}"),
                )
                TextButton(onClick = { aBorrar = medico }, modifier = Modifier.testTag("borrar-medico-${medico.id}")) { Text("Borrar") }
            }
        }
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("medico-nombre"),
        )
        Canal.values().forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { canal = c }.testTag("canal-${c.name}")) {
                RadioButton(selected = canal == c, onClick = { canal = c })
                Text(textoCanal(c))
            }
        }
        OutlinedTextField(
            value = anticipacion,
            onValueChange = { anticipacion = it },
            label = { Text("Días que tarda en estar la receta") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("medico-anticipacion"),
        )
        OutlinedTextField(
            value = noAntes,
            onValueChange = { noAntes = it },
            label = { Text("Máximo de días antes de la compra en que acepta el pedido (vacío = sin límite)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("medico-noantes"),
        )
        OutlinedTextField(
            value = notas,
            onValueChange = { notas = it },
            label = { Text("Notas") },
            modifier = Modifier.fillMaxWidth().testTag("medico-notas"),
        )
        errorForm?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("error-formulario")) }
        Button(
            onClick = {
                val dias = if (anticipacion.isBlank()) 0 else anticipacion.trim().toIntOrNull()
                val maximo = if (noAntes.isBlank()) null else noAntes.trim().toIntOrNull()
                when {
                    dias == null -> errorForm = "Escribí un número entero en Días que tarda en estar la receta"
                    noAntes.isNotBlank() && maximo == null -> errorForm = "Escribí un número entero en Máximo de días antes de la compra"
                    else -> {
                        errorForm = null
                        val id = editando ?: UUID.randomUUID().toString()
                        if (estado.hacer { it.guardar(Medico(id, nombre, canal, dias, maximo, notas)) }) {
                            editando = null
                            nombre = ""
                            canal = Canal.WHATSAPP
                            anticipacion = "0"
                            noAntes = ""
                            notas = ""
                        }
                    }
                }
            },
            modifier = Modifier.testTag("medico-guardar"),
        ) { Text("Guardar") }
    }

    aBorrar?.let { medico ->
        DialogoBorrar(
            nombre = medico.nombre,
            alCancelar = { aBorrar = null },
            alConfirmar = {
                aBorrar = null
                estado.hacer { it.borrarMedico(medico.id) }
            },
        )
    }
}
