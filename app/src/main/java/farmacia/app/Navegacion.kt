package farmacia.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import farmacia.app.pantallas.AjustesPantalla
import farmacia.app.pantallas.HoyPantalla
import farmacia.app.pantallas.MedicamentosPantalla
import farmacia.app.pantallas.PersonasPantalla
import farmacia.app.pantallas.SyncPantalla

object Rutas {
    const val HOY = "hoy"
    const val MEDICAMENTOS = "medicamentos"
    const val PERSONAS = "personas"
    const val SYNC = "sync"
    const val AJUSTES = "ajustes"
    val todas = listOf(
        HOY to "Hoy",
        MEDICAMENTOS to "Remedios",
        PERSONAS to "Personas",
        SYNC to "Drive",
        AJUSTES to "Ajustes",
    )
}

@Composable
fun Navegacion(estado: AppEstado) {
    val nav = rememberNavController()
    val ruta = nav.currentBackStackEntryAsState().value?.destination?.route
    Scaffold(
        bottomBar = {
            NavigationBar {
                Rutas.todas.forEach { (destino, titulo) ->
                    NavigationBarItem(
                        selected = ruta == destino,
                        onClick = {
                            nav.navigate(destino) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {},
                        label = { Text(titulo) },
                        modifier = Modifier.testTag("nav-$destino"),
                    )
                }
            }
        },
    ) { margen ->
        Column(Modifier.padding(margen)) {
            estado.error?.let { mensaje ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().testTag("error"),
                ) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(mensaje, Modifier.weight(1f))
                        TextButton(onClick = { estado.error = null }) { Text("Cerrar") }
                    }
                }
            }
            NavHost(nav, startDestination = Rutas.HOY, modifier = Modifier.weight(1f)) {
                composable(Rutas.HOY) { HoyPantalla(estado) }
                composable(Rutas.MEDICAMENTOS) { MedicamentosPantalla(estado) }
                composable(Rutas.PERSONAS) { PersonasPantalla(estado) }
                composable(Rutas.SYNC) { SyncPantalla(estado) }
                composable(Rutas.AJUSTES) { AjustesPantalla(estado) }
            }
        }
    }
}
