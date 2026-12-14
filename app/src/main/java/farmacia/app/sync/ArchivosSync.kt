package farmacia.app.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns

/** Guarda qué archivos eligió la persona: el propio (se escribe) y el del otro celular (solo se lee). */
object ArchivosSync {
    const val PROPIO = "propio"
    const val AJENO = "ajeno"
    private const val NOMBRE = "nombre"

    private fun prefs(c: Context) = c.getSharedPreferences("sync", Context.MODE_PRIVATE)

    fun uri(c: Context, clave: String): Uri? = prefs(c).getString(clave, null)?.let { Uri.parse(it) }

    fun archivo(c: Context, clave: String): ArchivoDrive? =
        uri(c, clave)?.let { ArchivoDrive(c.contentResolver, it) }

    fun nombreDelCelular(c: Context): String = prefs(c).getString(NOMBRE, "") ?: ""

    fun guardarNombre(c: Context, n: String) {
        prefs(c).edit().putString(NOMBRE, n).apply()
    }

    /** El archivo del otro se pide solo con lectura: el selector no concede escritura y pedirla lanza SecurityException. */
    fun elegir(c: Context, clave: String, uri: Uri, escritura: Boolean) {
        prefs(c).edit().putString(clave, uri.toString()).apply()
        var flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (escritura) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { c.contentResolver.takePersistableUriPermission(uri, flags) }
    }

    fun nombreDelArchivo(c: Context, clave: String): String? {
        val u = uri(c, clave) ?: return null
        return runCatching {
            c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull()
    }
}
