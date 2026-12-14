package farmacia.app.esqueleto

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import farmacia.Repositorio
import farmacia.app.AppEstado
import java.io.File
import java.time.LocalDate

object Ayuda {
    val HOY: LocalDate = LocalDate.of(2026, 12, 7)

    /** AppEstado con un Repositorio en un archivo temporal vacío y la fecha fija. */
    fun estado(hoy: LocalDate = HOY): AppEstado {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val estado = AppEstado(app)
        estado.repo = Repositorio(File.createTempFile("farmacia", ".txt").also { it.delete(); it.deleteOnExit() })
        estado.hoy = { hoy }
        estado.recargar()
        return estado
    }
}
