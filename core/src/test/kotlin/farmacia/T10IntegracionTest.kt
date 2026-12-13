// Prueba integral de T10. No modificar.
// Reemplaza el control manual: simula tres meses en los que se hace caso a cada aviso.
package farmacia

import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertTrue

class T10IntegracionTest {
    private fun cargar(r: Repositorio) {
        r.guardar(persona("p1", "Persona 1"))
        r.guardar(persona("p2", "Persona 2"))
        r.guardar(medico("whatsapp"))
        r.guardar(medico("turno", anticipacion = 4, canal = Canal.PRESENCIAL))
        r.guardar(medico("lento", anticipacion = 8, noAntes = 12, canal = Canal.PRESENCIAL))
        r.guardar(medico("video", canal = Canal.VIDEOLLAMADA))
        fun alta(id: String, persona: String, medico: String, porReceta: Int, tiene: Int, vararg pautas: Pauta) {
            r.guardar(remedio(id, medico = medico, persona = persona, porReceta = porReceta))
            r.reemplazarPautas(id, pautas.toList(), HOY)
            r.recontar(id, comprimidos(tiene), HOY)
        }
        alta("a", "p1", "whatsapp", 30, 40, diaria("a", 4))
        alta("b", "p1", "whatsapp", 60, 55, diaria("b", 4, Momento.MANANA), diaria("b", 4, Momento.TARDE))
        alta("c", "p1", "turno", 30, 20, diaria("c", 2))
        alta("d", "p1", "lento", 30, 33, diaria("d", 4))
        alta("e", "p2", "video", 30, 25, diaria("e", 4))
        alta("f", "p2", "turno", 30, 5, semanal("f", 4, DayOfWeek.MONDAY))
        alta("g", "p2", "whatsapp", 60, 44, diaria("g", 8))
        alta("h", "p2", "lento", 30, 14, cadaNDias("h", 4, 2))
    }

    @Test fun `tres meses haciendo caso a los avisos`() {
        val dir = createTempDirectory("simulacion").toFile().apply { deleteOnExit() }
        val repo = Repositorio(File(dir, "datos.txt")) { 1000L }
        cargar(repo)
        val porLlegar = mutableMapOf<String, LocalDate>()
        var idasALaFarmacia = 0
        var compras = 0
        for (n in 0L until 90L) {
            val hoy = HOY.plusDays(n)
            val antes = repo.datos()
            val plan = Planificador.resumen(antes, hoy)
            val avisos = Avisos.delDia(plan, antes)
            assertTrue(avisos.none { it.tipo == TipoAviso.STOCK_CRITICO }, "$hoy: stock crítico $avisos")

            for (gestion in plan.gestiones.filter { it.fecha == hoy }) {
                assertTrue(avisos.any { it.id == "receta:${gestion.medicoId}" }, "$hoy: pedido sin aviso")
                val demora = antes.medicos.first { it.id == gestion.medicoId }.anticipacionDias
                for (id in gestion.medicamentoIds) {
                    repo.marcarRecetaPedida(id, hoy)
                    porLlegar.getOrPut(id) { hoy.plusDays(demora.toLong()) }
                }
            }
            for (id in porLlegar.filterValues { !it.isAfter(hoy) }.keys.toList()) {
                repo.marcarRecetaRecibida(id, hoy)
                porLlegar.remove(id)
            }

            val datos = repo.datos()
            val nuevoPlan = Planificador.resumen(datos, hoy)
            val visita = nuevoPlan.visitas.firstOrNull()
            if (visita != null && visita.fecha == hoy) {
                assertTrue(Avisos.delDia(nuevoPlan, datos).any { it.tipo == TipoAviso.COMPRAR }, "$hoy: sin aviso")
                val conReceta = visita.items.map { it.medicamentoId }.filter { id ->
                    datos.recetas.any { it.medicamentoId == id && it.estado == EstadoReceta.RECIBIDA }
                }
                for (id in conReceta) {
                    val porReceta = datos.medicamentos.first { it.id == id }.comprimidosPorReceta
                    repo.registrarCompra(id, comprimidos(porReceta), hoy)
                    compras++
                }
                if (conReceta.isNotEmpty()) idasALaFarmacia++
            }

            val alFinal = repo.datos()
            for (base in alFinal.stocks) {
                val tiene = CalculoStock.stockAlInicio(base, alFinal.compras, alFinal.pautas, hoy)
                val pautas = alFinal.pautas.filter { it.medicamentoId == base.medicamentoId }
                val necesita = CalculoStock.dosisDelDia(pautas, hoy)
                assertTrue(tiene >= necesita, "$hoy: falta ${base.medicamentoId}")
            }
        }
        println("Simulación de 90 días: $compras compras en $idasALaFarmacia idas a la farmacia")
        assertTrue(compras >= 15, "muy pocas compras: $compras")
        assertTrue(idasALaFarmacia <= MAXIMO_DE_IDAS, "demasiadas idas a la farmacia: $idasALaFarmacia")
    }

    private companion object {
        const val MAXIMO_DE_IDAS = 8
    }
}
