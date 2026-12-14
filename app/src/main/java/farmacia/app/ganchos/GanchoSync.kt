package farmacia.app.ganchos

import android.content.Context
import android.os.Handler
import android.os.Looper
import farmacia.ResultadoSync
import farmacia.Sincronizador
import farmacia.app.Repos
import farmacia.app.sync.ArchivosSync
import java.util.concurrent.Executors

data class EstadoSync(val ultimaSync: Long?, val resultado: String?)

/** Sincronización por Drive: cada celular escribe su archivo y lee el del otro. Todo en un hilo de fondo. */
object GanchoSync {
    private val ejecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "sync").apply { isDaemon = true } }
    private val principal = Handler(Looper.getMainLooper())
    private const val RETRASO_MS = 3000L

    @Volatile private var contextoPendiente: Context? = null
    private val retardada = Runnable { contextoPendiente?.let { sincronizarAhora(it) } }

    private fun prefs(c: Context) = c.getSharedPreferences("sync", Context.MODE_PRIVATE)

    fun estado(contexto: Context): EstadoSync {
        val p = prefs(contexto.applicationContext)
        val t = p.getLong("ultimaSync", -1L)
        return EstadoSync(if (t < 0) null else t, p.getString("ultimoResultado", null))
    }

    private fun sincronizar(c: Context): ResultadoSync {
        val propio = ArchivosSync.archivo(c, ArchivosSync.PROPIO)
            ?: return ResultadoSync.Error("Todavía no elegiste tu archivo de Drive")
        val ajeno = ArchivosSync.archivo(c, ArchivosSync.AJENO)
        val resultado = Sincronizador(Repos.obtener(c), propio, ajeno).sincronizar()
        runCatching {
            prefs(c).edit()
                .putLong("ultimaSync", System.currentTimeMillis())
                .putString("ultimoResultado", if (resultado is ResultadoSync.Error) resultado.mensaje else "OK")
                .apply()
        }
        return resultado
    }

    /** Se llama al abrir la app: sincroniza y avisa en el hilo principal. */
    fun alIniciar(contexto: Context, alTerminar: () -> Unit) {
        sincronizarAhora(contexto) { principal.post { alTerminar() } }
    }

    /** Se llama después de cada cambio de datos: espera 3 s sin más cambios y sincroniza. */
    fun alCambiarDatos(contexto: Context) {
        runCatching {
            val c = contexto.applicationContext
            if (ArchivosSync.uri(c, ArchivosSync.PROPIO) == null) return
            contextoPendiente = c
            principal.removeCallbacks(retardada)
            principal.postDelayed(retardada, RETRASO_MS)
        }
    }

    /** Sincroniza ya, en segundo plano. [alTerminar] se llama en el hilo de sincronización, siempre. */
    fun sincronizarAhora(contexto: Context, alTerminar: (ResultadoSync) -> Unit = {}) {
        val c = contexto.applicationContext
        ejecutor.execute {
            val resultado = try {
                sincronizar(c)
            } catch (e: Exception) {
                ResultadoSync.Error(e.message ?: "Error desconocido")
            }
            runCatching { alTerminar(resultado) }
        }
    }
}
