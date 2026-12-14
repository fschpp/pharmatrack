package farmacia.app.avisos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendiente = goAsync() // puede ser null en las pruebas
        Thread {
            try {
                runCatching { Revision.ejecutar(context) }
            } finally {
                runCatching { Programador.programar(context) }
                pendiente?.finish()
            }
        }.start()
    }
}
