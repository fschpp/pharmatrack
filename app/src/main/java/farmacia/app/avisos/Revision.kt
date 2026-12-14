package farmacia.app.avisos

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import farmacia.Avisos
import farmacia.Planificador
import farmacia.app.MainActivity
import farmacia.app.Repos
import farmacia.app.ganchos.GanchoSync
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object Revision {
    const val CANAL_CRITICOS = "criticos"
    const val CANAL_RECORDATORIOS = "recordatorios"

    private fun crearCanales(c: Context) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CANAL_CRITICOS, "Avisos importantes", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CANAL_RECORDATORIOS, "Recordatorios", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun abrirApp(c: Context): PendingIntent = PendingIntent.getActivity(
        c,
        0,
        Intent(c, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Publica los avisos del día y cancela los que ya no corresponden. Con [soloCancelar] no publica nuevos. */
    @SuppressLint("MissingPermission")
    fun publicar(contexto: Context, hoy: LocalDate = LocalDate.now(), soloCancelar: Boolean = false) {
        val c = contexto.applicationContext
        val nm = NotificationManagerCompat.from(c)
        if (!nm.areNotificationsEnabled()) return
        val datos = Repos.obtener(c).datos()
        val avisos = Avisos.delDia(Planificador.resumen(datos, hoy), datos)
        crearCanales(c)
        if (!soloCancelar) {
            avisos.forEach { aviso ->
                val notificacion = NotificationCompat.Builder(c, if (aviso.critico) CANAL_CRITICOS else CANAL_RECORDATORIOS)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(aviso.titulo)
                    .setContentText(aviso.texto)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(!aviso.critico)
                    .setContentIntent(abrirApp(c))
                    .build()
                nm.notify(aviso.id, 1, notificacion)
            }
        }
        val vigentes = avisos.map { it.id }.toSet()
        val manager = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.activeNotifications
            .filter { n ->
                val tag = n.tag
                tag != null && tag !in vigentes && (tag.startsWith("critico:") || tag.startsWith("compra") || tag.startsWith("receta:"))
            }
            .forEach { nm.cancel(it.tag, it.id) }
    }

    /** Bloquea: llamarla desde un hilo de fondo. */
    fun ejecutar(contexto: Context, hoy: LocalDate = LocalDate.now()) {
        val c = contexto.applicationContext
        runCatching { publicar(c, hoy) }
        val espera = CountDownLatch(1)
        runCatching { GanchoSync.sincronizarAhora(c) { espera.countDown() } }.onFailure { espera.countDown() }
        espera.await(8, TimeUnit.SECONDS)
        runCatching { publicar(c, hoy) }
        c.getSharedPreferences("avisos", Context.MODE_PRIVATE).edit().putString("ultimoDia", hoy.toString()).commit()
    }

    fun siCorresponde(contexto: Context, ahora: ZonedDateTime = ZonedDateTime.now()) {
        val c = contexto.applicationContext
        val ultimo = c.getSharedPreferences("avisos", Context.MODE_PRIVATE).getString("ultimoDia", null)
        val hora = runCatching { Repos.obtener(c).datos().config.horaAviso }.getOrDefault(9)
        if (ultimo != ahora.toLocalDate().toString() && ahora.hour >= hora) {
            ejecutar(c, ahora.toLocalDate())
        }
    }

    @SuppressLint("MissingPermission")
    fun publicarPrueba(contexto: Context) {
        val c = contexto.applicationContext
        crearCanales(c)
        val notificacion = NotificationCompat.Builder(c, CANAL_RECORDATORIOS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Aviso de prueba")
            .setContentText("Si ves esto, los avisos funcionan")
            .setAutoCancel(true)
            .setContentIntent(abrirApp(c))
            .build()
        NotificationManagerCompat.from(c).notify("prueba", 1, notificacion)
    }
}
