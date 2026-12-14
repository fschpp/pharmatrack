package farmacia.app.sync

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Nombre de este celular y elección de los dos archivos (el propio y el del otro). */
@Composable
fun SelectorArchivos(nombre: String, alCambiarNombre: (String) -> Unit) {
    val contexto = LocalContext.current
    var version by remember { mutableIntStateOf(0) }

    val crear = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            ArchivosSync.elegir(contexto, ArchivosSync.PROPIO, uri, escritura = true)
            version++
        }
    }
    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            ArchivosSync.elegir(contexto, ArchivosSync.AJENO, uri, escritura = false)
            version++
        }
    }

    fun descripcion(clave: String): String {
        if (ArchivosSync.uri(contexto, clave) == null) return "sin elegir"
        return ArchivosSync.nombreDelArchivo(contexto, clave) ?: "elegido"
    }
    val mio = remember(version) { descripcion(ArchivosSync.PROPIO) }
    val ajeno = remember(version) { descripcion(ArchivosSync.AJENO) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = nombre,
            onValueChange = alCambiarNombre,
            label = { Text("Nombre de este celular") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("nombre-celular"),
        )
        Button(
            onClick = { crear.launch("farmacia-$nombre.txt") },
            enabled = nombre.isNotBlank(),
            modifier = Modifier.testTag("crear-mio"),
        ) { Text("Crear mi archivo") }
        Button(
            onClick = { elegir.launch(arrayOf("*/*")) },
            modifier = Modifier.testTag("elegir-ajeno"),
        ) { Text("Elegir el archivo del otro") }
        Text("Mi archivo: $mio", Modifier.testTag("mi-archivo"))
        Text("Archivo del otro: $ajeno", Modifier.testTag("archivo-ajeno"))
    }
}
