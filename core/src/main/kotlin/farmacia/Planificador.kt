// CONTRATO COMPARTIDO (ya implementado): une los módulos. No modificar.
package farmacia

import java.time.LocalDate

object Planificador {
    const val HORIZONTE_DIAS = 60

    fun resumen(datos: Datos, hoy: LocalDate, horizonteDias: Int = HORIZONTE_DIAS): Resumen {
        val visitas = PlanCompras.planificar(datos, hoy, horizonteDias)
        return Resumen(
            hoy = hoy,
            estados = CalculoStock.estados(datos, hoy),
            visitas = visitas,
            gestiones = PlanRecetas.planificar(visitas, datos, hoy),
        )
    }
}
