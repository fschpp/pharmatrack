package farmacia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import farmacia.app.ganchos.GanchoAvisos
import farmacia.app.ganchos.GanchoSync

class MainActivity : ComponentActivity() {
    private val estado: AppEstado by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GanchoAvisos.alIniciar(this)
        GanchoSync.alIniciar(this) { estado.recargar() }
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Navegacion(estado)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Si pasó la medianoche con la app abierta, "hoy" cambia.
        estado.recargar()
    }
}
