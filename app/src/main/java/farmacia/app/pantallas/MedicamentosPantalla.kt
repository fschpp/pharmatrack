package farmacia.app.pantallas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import farmacia.app.AppEstado

/** Versión mínima del esqueleto: la tarea de esta pantalla la reemplaza completa. */
@Composable
fun MedicamentosPantalla(estado: AppEstado) {
    Box(Modifier.fillMaxSize().testTag("pantalla-medicamentos")) {
        Text("Medicamentos")
    }
}
