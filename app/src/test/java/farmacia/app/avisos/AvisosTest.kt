package farmacia.app.avisos

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import farmacia.Canal
import farmacia.Config
import farmacia.Frecuencia
import farmacia.Medicamento
import farmacia.Medico
import farmacia.Momento
import farmacia.Pauta
import farmacia.Persona
import farmacia.app.Repos
import farmacia.app.esqueleto.Ayuda
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
class AvisosTest {
    private val c: Application get() = ApplicationProvider.getApplicationContext()
    private val zona = ZoneId.of("America/Argentina/Buenos_Aires")

    @Before
    fun antes() {
        Repos.reemplazar(Ayuda.estado().repo)
    }

    @After
    fun despues() {
        Repos.reemplazar(null)
    }

    private fun escenario() {
        val r = Repos.obtener(c)
        r.guardar(Persona("p1", "Persona 1"))
        r.guardar(Medico("m1", "Médico 1", Canal.PRESENCIAL, anticipacionDias = 3))
        r.guardar(Medicamento("a", "p1", "m1", "Remedio A", comprimidosPorCaja = 30, comprimidosPorReceta = 30))
        r.reemplazarPautas("a", listOf(Pauta("pa", "a", 4, Momento.MANANA, Frecuencia.Diaria, Ayuda.HOY)), Ayuda.HOY)
        r.recontar("a", 4 * 10, Ayuda.HOY)
    }

    private fun gestor() = shadowOf(c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)

    private fun titulo(n: Notification) = n.extras.getString(Notification.EXTRA_TITLE)
    private fun texto(n: Notification) = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

    private fun en(h: Int, m: Int = 0, dia: Int = 7) = ZonedDateTime.of(2026, 12, dia, h, m, 0, 0, zona)

    @Test
    fun `proximo disparo`() {
        assertEquals(en(9), Programador.proximoDisparo(en(8), 9))
        assertEquals(en(9, dia = 8), Programador.proximoDisparo(en(9), 9))
        assertEquals(en(9, dia = 8), Programador.proximoDisparo(en(15, 30), 9))
        assertEquals(en(0, dia = 8), Programador.proximoDisparo(en(23, 59), 0))
    }

    @Test
    fun `programar deja una sola alarma exacta a la hora configurada`() {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        Programador.programar(c)
        Programador.programar(c)
        val sombra = shadowOf(am)
        assertEquals(1, sombra.scheduledAlarms.size)
        val alarma = sombra.peekNextScheduledAlarm()
        assertNotNull(alarma)
        assertEquals(AlarmManager.RTC_WAKEUP, alarma!!.type)
        val hora = Instant.ofEpochMilli(alarma.triggerAtMs).atZone(ZoneId.systemDefault())
        assertEquals(9, hora.hour)
        assertEquals(0, hora.minute)

        Repos.obtener(c).guardar(Config(horaAviso = 21))
        Programador.programar(c)
        assertEquals(1, shadowOf(am).scheduledAlarms.size)
        val nueva = Instant.ofEpochMilli(shadowOf(am).peekNextScheduledAlarm()!!.triggerAtMs).atZone(ZoneId.systemDefault())
        assertEquals(21, nueva.hour)
    }

    @Test
    fun `publicar crea y cancela los avisos`() {
        escenario()
        Revision.publicar(c, Ayuda.HOY)
        val gestor = gestor()
        val critico = gestor.getNotification("critico:a", 1)
        val receta = gestor.getNotification("receta:m1", 1)
        assertNotNull(critico)
        assertNotNull(receta)
        assertEquals("Poco stock: Remedio A", titulo(critico))
        assertEquals("Persona 1: quedan 10 días", texto(critico))
        assertEquals("Pedir receta: Médico 1", titulo(receta))
        assertEquals("hoy, turno presencial: Remedio A", texto(receta))
        assertEquals(Revision.CANAL_CRITICOS, critico.channelId)
        assertEquals(Revision.CANAL_CRITICOS, receta.channelId)

        Revision.publicar(c, Ayuda.HOY)
        assertEquals(2, gestor.allNotifications.size)

        Repos.obtener(c).marcarRecetaPedida("a", Ayuda.HOY)
        Revision.publicar(c, Ayuda.HOY, soloCancelar = true)
        assertNotNull(gestor.getNotification("critico:a", 1))
        assertNull(gestor.getNotification("receta:m1", 1))
        assertEquals(1, gestor.allNotifications.size)
    }

    @Test
    fun `si corresponde publica una vez por dia y despues de la hora`() {
        escenario()
        val gestor = gestor()
        Revision.siCorresponde(c, en(8))
        assertEquals(0, gestor.allNotifications.size)

        Revision.siCorresponde(c, en(10))
        assertEquals(2, gestor.allNotifications.size)
        assertEquals("2026-12-07", c.getSharedPreferences("avisos", Context.MODE_PRIVATE).getString("ultimoDia", null))

        (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
        Revision.siCorresponde(c, en(11))
        assertEquals(0, gestor.allNotifications.size)
    }

    @Test
    fun `el manifiesto declara receivers y permisos`() {
        val pm = c.packageManager
        listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        ).forEach { accion ->
            val nombres = pm.queryBroadcastReceivers(Intent(accion), 0).map { it.activityInfo.name }
            assertTrue("falta el receiver para $accion", "farmacia.app.avisos.ArranqueReceiver" in nombres)
        }
        val permisos = pm.getPackageInfo(c.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions!!.toList()
        listOf(
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.USE_EXACT_ALARM",
            "android.permission.RECEIVE_BOOT_COMPLETED",
        ).forEach { assertTrue("falta $it", it in permisos) }
    }

    @Test
    fun `arranque deja programada la alarma`() {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ArranqueReceiver.procesar(c, en(8))
        assertNotNull(shadowOf(am).peekNextScheduledAlarm())
    }
}
