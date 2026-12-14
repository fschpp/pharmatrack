package farmacia.app.pantallas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.app.AppEstado
import farmacia.app.pantallas.medicamentos.EditorMedicamento

@Composable
fun MedicamentosPantalla(estado: AppEstado) {
    var abierto by remember { mutableStateOf(false) }
    var editandoId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).testTag("pantalla-medicamentos"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (abierto) {
            EditorMedicamento(estado, editandoId) { abierto = false }
        } else {
            estado.datos.medicamentos.forEach { m ->
                val persona = estado.datos.personas.firstOrNull { it.id == m.personaId }?.nombre ?: ""
                val pausa = if (m.activo) "" else " (pausado)"
                Text(
                    "${m.nombre} · $persona$pausa",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editandoId = m.id
                            abierto = true
                        }
                        .padding(vertical = 8.dp)
                        .testTag("medicamento-${m.id}"),
                )
            }
            Button(
                onClick = {
                    editandoId = null
                    abierto = true
                },
                modifier = Modifier.testTag("agregar-medicamento"),
            ) { Text("Agregar medicamento") }
        }
    }
}
