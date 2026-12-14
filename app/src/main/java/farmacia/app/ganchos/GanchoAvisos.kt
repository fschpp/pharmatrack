package farmacia.app.ganchos

import android.content.Context

/** Punto de enchufe de los avisos. T16 lo completa sin cambiar las firmas. */
object GanchoAvisos {
    /** Se llama al abrir la app (T16: programa la alarma diaria y el respaldo). */
    fun alIniciar(contexto: Context) {}

    /** Se llama después de cada cambio de datos (T16: cancela los avisos que ya no corresponden). */
    fun alCambiarDatos(contexto: Context) {}
}
