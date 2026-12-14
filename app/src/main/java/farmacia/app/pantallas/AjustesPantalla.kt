package farmacia.app.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import farmacia.app.AppEstado
import farmacia.app.pantallas.ajustes.BloqueAvisos
import farmacia.app.pantallas.ajustes.BloquePermisos
import farmacia.app.pantallas.ajustes.BloqueProbar

@Composable
fun AjustesPantalla(estado: AppEstado) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).testTag("pantalla-ajustes"),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        BloqueAvisos(estado)
        BloquePermisos()
        BloqueProbar()
    }
}
