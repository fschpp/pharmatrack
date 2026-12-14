package farmacia.app.pantallas.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.Config
import farmacia.app.AppEstado
import farmacia.app.avisos.Programador

@Composable
private fun CampoNumero(tag: String, etiqueta: String, valor: String, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
fun BloqueAvisos(estado: AppEstado) {
    val contexto = LocalContext.current
    val config = estado.datos.config
    var colchon by remember { mutableStateOf(config.colchonDias.toString()) }
    var adelanto by remember { mutableStateOf(config.adelantoMaxCompraDias.toString()) }
    var holgura by remember { mutableStateOf(config.holguraRecetaDias.toString()) }
    var hora by remember { mutableStateOf(config.horaAviso.toString()) }
    var errorForm by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Avisos", style = MaterialTheme.typography.titleLarge)
        CampoNumero("ajuste-colchon", "Días de colchón: stock que no debería bajar nunca", colchon) { colchon = it }
        Text("Recomendado: 14. Con menos, un atraso de unos días puede dejarte sin remedio.", style = MaterialTheme.typography.bodySmall)
        CampoNumero("ajuste-adelanto", "Máximo de días para adelantar una compra", adelanto) { adelanto = it }
        CampoNumero("ajuste-holgura", "Días de holgura para pedir recetas", holgura) { holgura = it }
        CampoNumero("ajuste-hora", "Hora del aviso diario, de 0 a 23", hora) { hora = it }
        errorForm?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("error-formulario")) }
        Button(
            onClick = {
                val c = colchon.trim().toIntOrNull()
                val a = adelanto.trim().toIntOrNull()
                val h = holgura.trim().toIntOrNull()
                val hr = hora.trim().toIntOrNull()
                val malo = when {
                    c == null -> "Días de colchón"
                    a == null -> "Máximo de días para adelantar una compra"
                    h == null -> "Días de holgura"
                    hr == null -> "Hora del aviso"
                    else -> null
                }
                if (malo != null || c == null || a == null || h == null || hr == null) {
                    errorForm = "Escribí un número entero en $malo"
                } else {
                    errorForm = null
                    if (estado.hacer { it.guardar(Config(c, a, h, hr)) }) {
                        runCatching { Programador.programar(contexto) }
                    }
                }
            },
            modifier = Modifier.testTag("ajustes-guardar"),
        ) { Text("Guardar") }
    }
}
