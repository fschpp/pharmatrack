package farmacia.app.avisos

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Red de seguridad: cada 6 horas reprograma la alarma y publica los avisos si el día no se revisó. */
class RespaldoWorker(contexto: Context, parametros: WorkerParameters) : Worker(contexto, parametros) {
    override fun doWork(): Result {
        runCatching { Programador.programar(applicationContext) }
        runCatching { Revision.siCorresponde(applicationContext) }
        return Result.success()
    }

    companion object {
        fun encolar(contexto: Context) {
            val pedido = PeriodicWorkRequestBuilder<RespaldoWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(contexto.applicationContext)
                .enqueueUniquePeriodicWork("respaldo", ExistingPeriodicWorkPolicy.KEEP, pedido)
        }
    }
}
