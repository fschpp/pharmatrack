package farmacia.app.avisos

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import farmacia.app.Repos
import java.time.ZonedDateTime

object Programador {
    /** Hoy a [horaAviso]:00 si todavía es futuro; si no, mañana a esa hora. */
    fun proximoDisparo(ahora: ZonedDateTime, horaAviso: Int): ZonedDateTime {
        val hoy = ahora.toLocalDate().atTime(horaAviso, 0).atZone(ahora.zone)
        return if (hoy.isAfter(ahora)) hoy else hoy.plusDays(1)
    }

    /** Programa UNA alarma diaria; programar de nuevo reemplaza la anterior. */
    fun programar(contexto: Context) {
        val c = contexto.applicationContext
        val hora = runCatching { Repos.obtener(c).datos().config.horaAviso }.getOrDefault(9)
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendiente = PendingIntent.getBroadcast(
            c,
            1,
            Intent(c, AlarmaReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cuando = proximoDisparo(ZonedDateTime.now(), hora).toInstant().toEpochMilli()
        val exacta = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (exacta) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente)
        }
    }
}
