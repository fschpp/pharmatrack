package farmacia.app.ganchos

import android.content.Context
import farmacia.app.avisos.Programador
import farmacia.app.avisos.RespaldoWorker
import farmacia.app.avisos.Revision

/** Punto de enchufe de los avisos. Todo va protegido: las pruebas de las pantallas pasan por acá. */
object GanchoAvisos {
    /** Se llama al abrir la app: programa la alarma diaria y el respaldo, y revisa si hoy faltó el aviso. */
    fun alIniciar(contexto: Context) {
        runCatching { Programador.programar(contexto) }
        runCatching { RespaldoWorker.encolar(contexto) }
        runCatching { Thread { runCatching { Revision.siCorresponde(contexto) } }.start() }
    }

    /** Se llama después de cada cambio de datos: cancela los avisos que ya no corresponden. */
    fun alCambiarDatos(contexto: Context) {
        runCatching { Revision.publicar(contexto, soloCancelar = true) }
    }
}
