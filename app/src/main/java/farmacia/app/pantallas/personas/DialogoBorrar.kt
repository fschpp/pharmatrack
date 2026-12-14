package farmacia.app.pantallas.personas

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Confirmación de borrado compartida por personas y médicos. */
@Composable
fun DialogoBorrar(nombre: String, alCancelar: () -> Unit, alConfirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("¿Borrar $nombre?") },
        confirmButton = {
            TextButton(onClick = alConfirmar, modifier = Modifier.testTag("confirmar-borrado")) { Text("Borrar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}
