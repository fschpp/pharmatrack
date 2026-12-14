package farmacia.app.sync

import android.content.ContentResolver
import android.net.Uri
import farmacia.ArchivoRemoto

/** Un archivo elegido con el selector de documentos del sistema (por ejemplo, en Drive). */
class ArchivoDrive(private val resolver: ContentResolver, private val uri: Uri) : ArchivoRemoto {
    override fun leer(): String? =
        resolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }

    override fun escribir(texto: String) {
        // "wt" trunca: sin eso, un texto más corto que el anterior deja basura al final del archivo.
        val salida = resolver.openOutputStream(uri, "wt") ?: error("No se pudo abrir el archivo para escribir")
        salida.use { it.write(texto.toByteArray(Charsets.UTF_8)) }
    }
}
