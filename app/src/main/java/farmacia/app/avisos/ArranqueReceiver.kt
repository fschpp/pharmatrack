package farmacia.app.avisos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.ZonedDateTime

class ArranqueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendiente = goAsync() // puede ser null en las pruebas
        Log.i("FarmaciaAvisos", "ArranqueReceiver: ${intent?.action}")
        Thread {
            try {
                runCatching { procesar(context) }
                    .onSuccess { Log.i("FarmaciaAvisos", "ArranqueReceiver: alarma programada") }
                    .onFailure { Log.e("FarmaciaAvisos", "ArranqueReceiver: falló", it) }
            } finally {
                pendiente?.finish()
            }
        }.start()
    }

    companion object {
        fun procesar(c: Context, ahora: ZonedDateTime = ZonedDateTime.now()) {
            Programador.programar(c)
            Revision.siCorresponde(c, ahora)
        }
    }
}
