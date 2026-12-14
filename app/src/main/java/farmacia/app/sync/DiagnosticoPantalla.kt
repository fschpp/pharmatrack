package farmacia.app.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/** Prueba de Drive para los dos celulares (paso H2 del README). */
@Composable
fun DiagnosticoPantalla() {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(ArchivosSync.nombreDelCelular(contexto)) }
    var resultado by remember { mutableStateOf<ResultadoDiagnostico?>(null) }
    var trabajando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Prueba de Drive", style = MaterialTheme.typography.titleLarge)
        Text("1) Escribí un nombre distinto en cada celular.")
        Text("2) Creá tu archivo en la carpeta compartida de Drive.")
        Text("3) Elegí el archivo del otro.")
        Text("4) Apretá Probar en un celular, después en el otro y otra vez en el primero: los dos tienen que decir PASA.")
        SelectorArchivos(nombre) {
            nombre = it
            ArchivosSync.guardarNombre(contexto, it)
        }
        Button(
            onClick = {
                alcance.launch {
                    trabajando = true
                    val nombreActual = nombre.trim()
                    ArchivosSync.guardarNombre(contexto, nombreActual)
                    resultado = withContext(Dispatchers.IO) {
                        Diagnostico.probar(
                            ArchivosSync.archivo(contexto, ArchivosSync.PROPIO),
                            ArchivosSync.archivo(contexto, ArchivosSync.AJENO),
                            nombreActual,
                            Instant.now(),
                        )
                    }
                    trabajando = false
                }
            },
            enabled = !trabajando,
            modifier = Modifier.testTag("probar"),
        ) { Text("Probar") }
        resultado?.let { r ->
            Text(r.veredicto.name, style = MaterialTheme.typography.displaySmall, modifier = Modifier.testTag("veredicto"))
            Column(modifier = Modifier.testTag("detalle"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                r.lineas.forEach { Text(it) }
            }
        }
    }
}
