package farmacia.app.ganchos

import android.content.Context
import farmacia.ResultadoSync

/** Punto de enchufe de la sincronización. T17 lo completa sin cambiar las firmas. */
object GanchoSync {
    /** Se llama al abrir la app. Hay que llamar a [alTerminar] cuando se termine (T17: sincroniza). */
    fun alIniciar(contexto: Context, alTerminar: () -> Unit) {
        alTerminar()
    }

    /** Se llama después de cada cambio de datos (T17: sincroniza en segundo plano con un retraso). */
    fun alCambiarDatos(contexto: Context) {}

    /** Sincroniza ya, en segundo plano. [alTerminar] se llama en un hilo cualquiera. */
    fun sincronizarAhora(contexto: Context, alTerminar: (ResultadoSync) -> Unit = {}) {
        alTerminar(ResultadoSync.Ok)
    }
}
