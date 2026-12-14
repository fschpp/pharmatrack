package farmacia.app.pantallas

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.app.AppEstado
import farmacia.app.ganchos.EstadoSync
import farmacia.app.ganchos.GanchoSync
import farmacia.app.sync.ArchivosSync
import farmacia.app.sync.SelectorArchivos

private fun textoEstado(e: EstadoSync, ahora: Long): String {
    val t = e.ultimaSync ?: return "Todavía no se sincronizó"
    val minutos = (ahora - t) / 60000
    val hace = if (minutos < 1) "hace menos de 1 min" else "hace $minutos min"
    val resultado = if (e.resultado == null || e.resultado == "OK") "OK" else "Error: ${e.resultado}"
    return "Última sincronización: $hace · $resultado"
}

@Composable
fun SyncPantalla(estado: AppEstado) {
    val c = LocalContext.current
    var nombre by remember { mutableStateOf(ArchivosSync.nombreDelCelular(c)) }
    var version by remember { mutableIntStateOf(0) }
    val info = remember(version) { GanchoSync.estado(c) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).testTag("pantalla-sync"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Sincronización por Drive", style = MaterialTheme.typography.titleLarge)
        SelectorArchivos(nombre) {
            nombre = it
            ArchivosSync.guardarNombre(c, it)
        }
        Button(
            onClick = {
                GanchoSync.sincronizarAhora(c) {
                    Handler(Looper.getMainLooper()).post {
                        estado.recargar()
                        version++
                    }
                }
            },
            modifier = Modifier.testTag("sincronizar-ahora"),
        ) { Text("Sincronizar ahora") }
        Text(textoEstado(info, System.currentTimeMillis()), Modifier.testTag("estado-sync"))
    }
}
