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
import farmacia.Persona
import farmacia.app.AppEstado
import java.util.UUID

@Composable
fun SeccionPersonas(estado: AppEstado) {
    var editando by remember { mutableStateOf<String?>(null) }
    var nombre by remember { mutableStateOf("") }
    var aBorrar by remember { mutableStateOf<Persona?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Personas", style = MaterialTheme.typography.titleLarge)
        estado.datos.personas.forEach { persona ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    persona.nombre,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            editando = persona.id
                            nombre = persona.nombre
                        }
                        .padding(vertical = 8.dp)
                        .testTag("persona-${persona.id}"),
                )
                TextButton(onClick = { aBorrar = persona }, modifier = Modifier.testTag("borrar-persona-${persona.id}")) { Text("Borrar") }
            }
        }
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("persona-nombre"),
        )
        Button(
            onClick = {
                val id = editando ?: UUID.randomUUID().toString()
                if (estado.hacer { it.guardar(Persona(id, nombre)) }) {
                    editando = null
                    nombre = ""
                }
            },
            modifier = Modifier.testTag("persona-guardar"),
        ) { Text("Guardar") }
    }

    aBorrar?.let { persona ->
        DialogoBorrar(
            nombre = persona.nombre,
            alCancelar = { aBorrar = null },
            alConfirmar = {
                aBorrar = null
                estado.hacer { it.borrarPersona(persona.id) }
            },
        )
    }
}
