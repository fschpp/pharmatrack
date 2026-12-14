package farmacia.app.pantallas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import farmacia.app.AppEstado
import farmacia.app.sync.DiagnosticoPantalla

/** Por ahora muestra la prueba de Drive; T17 la reemplaza por la pantalla de sincronización. */
@Composable
fun SyncPantalla(estado: AppEstado) {
    Box(Modifier.fillMaxSize().testTag("pantalla-sync")) {
        DiagnosticoPantalla()
    }
}
