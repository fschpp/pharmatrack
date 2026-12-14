package farmacia.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import farmacia.Datos
import farmacia.Planificador
import farmacia.Repositorio
import farmacia.Resumen
import farmacia.app.ganchos.GanchoAvisos
import farmacia.app.ganchos.GanchoSync
import java.time.LocalDate

class AppEstado(app: Application) : AndroidViewModel(app) {
    /** Las pruebas reemplazan estos dos y llaman a recargar(). */
    var repo: Repositorio = Repos.obtener(app)
    var hoy: () -> LocalDate = { LocalDate.now() }

    var datos by mutableStateOf(Datos())
        private set

    /** La fecha de hoy como estado de Compose: las pantallas la leen de acá y se redibujan cuando cambia. */
    var dia by mutableStateOf(LocalDate.now())
        private set

    /** Mensaje de error para mostrar arriba de la pantalla; la pantalla lo borra con `error = null`. */
    var error by mutableStateOf<String?>(null)

    init {
        recargar() // tiene que ir después de las propiedades de arriba
    }

    /** Vuelve a leer la fecha y los datos. Se llama al abrir, al volver a la app y después de cada cambio. */
    fun recargar() {
        dia = hoy()
        try {
            datos = repo.datos()
        } catch (e: Exception) {
            error = "No se pudo leer el archivo de datos: ${e.message}"
        }
    }

    fun resumen(): Resumen = Planificador.resumen(datos, dia)

    /**
     * Ejecuta una acción del usuario. Si el repositorio la rechaza (IllegalArgumentException o
     * IllegalStateException) deja el mensaje en `error` y devuelve false. Si sale bien, recarga
     * los datos y avisa a los avisos y a la sincronización.
     */
    fun hacer(accion: (Repositorio) -> Unit): Boolean = try {
        accion(repo)
        recargar()
        val c = getApplication<Application>()
        GanchoAvisos.alCambiarDatos(c)
        GanchoSync.alCambiarDatos(c)
        true
    } catch (e: IllegalArgumentException) {
        error = e.message
        false
    } catch (e: IllegalStateException) {
        error = e.message
        false
    }
}
