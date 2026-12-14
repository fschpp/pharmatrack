package farmacia.app

import android.content.Context
import farmacia.Repositorio
import java.io.File

/** Un único [Repositorio] por proceso: la app, las alarmas y la sincronización comparten el objeto. */
object Repos {
    @Volatile private var instancia: Repositorio? = null

    fun obtener(contexto: Context): Repositorio =
        instancia ?: synchronized(this) {
            instancia ?: Repositorio(File(contexto.applicationContext.filesDir, "farmacia.txt")).also { instancia = it }
        }

    /** Solo para pruebas. */
    fun reemplazar(repo: Repositorio?) {
        instancia = repo
    }
}
