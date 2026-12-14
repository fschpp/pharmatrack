package farmacia.app.pantallas.hoy

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import farmacia.CUARTOS_POR_COMPRIMIDO
import farmacia.Cuartos
import farmacia.Formato

/** Pide cuántos comprimidos se compraron. [alConfirmar] recibe la cantidad ya válida (en cuartos). */
@Composable
fun DialogoCompra(comprimidosPorReceta: Int, alCancelar: () -> Unit, alConfirmar: (Cuartos) -> Unit) {
    var texto by remember { mutableStateOf(Formato.cantidad(comprimidosPorReceta * CUARTOS_POR_COMPRIMIDO)) }
    var invalido by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("¿Cuántos comprimidos compraste?") },
        text = {
            androidx.compose.foundation.layout.Column {
                OutlinedTextField(
                    value = texto,
                    onValueChange = {
                        texto = it
                        invalido = false
                    },
                    singleLine = true,
                    modifier = Modifier.testTag("cantidad-compra"),
                )
                if (invalido) {
                    Text("Cantidad no válida", color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("error-cantidad"))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cuartos = Formato.leerCantidad(texto)
                    if (cuartos == null || cuartos <= 0) invalido = true else alConfirmar(cuartos)
                },
                modifier = Modifier.testTag("confirmar-compra"),
            ) { Text("Confirmar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
