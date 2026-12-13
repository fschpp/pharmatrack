// Pruebas de aceptación de T02. No modificar.
package farmacia

import java.time.temporal.ChronoUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class T02ComprasTest {
    private val config = Config(colchonDias = 7, adelantoMaxCompraDias = 10)

    /** Un comprimido por día; el número es cuántos comprimidos hay hoy. */
    private fun datosDe(vararg stocks: Pair<String, Int>, anticipacion: Int = 0) = Datos(
        medicos = listOf(medico("m1", anticipacion = anticipacion)),
        medicamentos = stocks.map { remedio(it.first) },
        pautas = stocks.map { diaria(it.first, 4) },
        stocks = stocks.map { stock(it.first, comprimidos(it.second)) },
        config = config,
    )

    private fun proxima(datos: Datos, recetaLista: java.time.LocalDate? = null) =
        PlanCompras.proximaCompra(datos, "a", HOY, recetaLista = recetaLista)!!

    @Test fun `la ventana normal termina un colchon antes de agotarse`() {
        val item = proxima(datosDe("a" to 30))
        assertEquals(Ventana(f("2026-12-20"), f("2026-12-30")), item.ventana)
        assertEquals(f("2027-01-06"), item.agotamiento)
        assertEquals(Urgencia.NORMAL, item.urgencia)
    }

    @Test fun `el intervalo minimo recorta la ventana`() {
        val datos = datosDe("a" to 30).copy(compras = listOf(compra("a", f("2026-11-23"))))
        assertEquals(Ventana(f("2026-12-23"), f("2026-12-30")), proxima(datos).ventana)
    }

    @Test fun `si el intervalo no deja llegar a tiempo se compra apenas se pueda`() {
        val item = proxima(datosDe("a" to 30).copy(compras = listOf(compra("a", f("2026-12-05")))))
        assertEquals(Ventana(f("2027-01-04"), f("2027-01-04")), item.ventana)
        assertEquals(Urgencia.BAJO_COLCHON, item.urgencia)
    }

    @Test fun `marca faltante si no se puede comprar antes de agotarse`() {
        val datos = datosDe("a" to 30).copy(
            medicamentos = listOf(remedio("a", intervalo = 40)),
            compras = listOf(compra("a", f("2026-12-05"))),
        )
        val item = proxima(datos)
        assertEquals(f("2027-01-14"), item.ventana.hasta)
        assertEquals(Urgencia.FALTANTE, item.urgencia)
    }

    @Test fun `pasado el limite se compra hoy`() {
        val item = proxima(datosDe("a" to 5))
        assertEquals(Ventana(HOY, HOY), item.ventana)
        assertEquals(Urgencia.BAJO_COLCHON, item.urgencia)
        assertEquals(Urgencia.FALTANTE, proxima(datosDe("a" to 0)).urgencia)
    }

    @Test fun `la receta lista corre el inicio de la ventana`() {
        val datos = datosDe("a" to 30)
        val dentro = proxima(datos, recetaLista = f("2026-12-25"))
        assertEquals(Ventana(f("2026-12-25"), f("2026-12-30")), dentro.ventana)
        val tarde = proxima(datos, recetaLista = f("2027-01-02"))
        assertEquals(Ventana(f("2027-01-02"), f("2027-01-02")), tarde.ventana)
        assertEquals(Urgencia.BAJO_COLCHON, tarde.urgencia)
    }

    @Test fun `no propone nada para inactivos, sin recuento o sin tomas`() {
        val datos = datosDe("a" to 30)
        val inactivo = datos.copy(medicamentos = listOf(remedio("a", activo = false)))
        assertNull(PlanCompras.proximaCompra(inactivo, "a", HOY))
        assertNull(PlanCompras.proximaCompra(datos.copy(stocks = emptyList()), "a", HOY))
        assertNull(PlanCompras.proximaCompra(datos.copy(pautas = emptyList()), "a", HOY))
    }

    @Test fun `agrupa en una visita lo que se puede y separa el resto`() {
        val visitas = PlanCompras.planificar(datosDe("a" to 30, "b" to 33, "c" to 60), HOY)
        assertEquals(
            listOf(f("2026-12-30") to listOf("a", "b"), f("2027-01-29") to listOf("a", "c", "b")),
            visitas.map { v -> v.fecha to v.items.map { it.medicamentoId } },
        )
    }

    @Test fun `la compra no se adelanta a la receta`() {
        // Agota el 22/12 y el límite es el 15/12; el médico tarda 8 días.
        val datos = datosDe("a" to 15, anticipacion = 8)
        fun ventana(d: Datos) = PlanCompras.planificar(d, HOY, 20).single().items.single().ventana
        assertEquals(Ventana(f("2026-12-15"), f("2026-12-15")), ventana(datos))
        val pedida = Receta("r", "a", EstadoReceta.PEDIDA, f("2026-12-01"))
        assertEquals(f("2026-12-09"), ventana(datos.copy(recetas = listOf(pedida))).desde)
        val recibida = Receta("r", "a", EstadoReceta.RECIBIDA, f("2026-12-01"), HOY)
        assertEquals(f("2026-12-05"), ventana(datos.copy(recetas = listOf(recibida))).desde)
    }

    @Test fun `seguridad - lo que se agota dentro del plan siempre queda marcado`() {
        val azar = Random(7)
        repeat(300) { caso ->
            val medicos = listOf(medico("m0"), medico("m4", 4), medico("m8", 8, noAntes = 12))
            val meds = (1..azar.nextInt(1, 7)).map {
                remedio(
                    "r$it",
                    medico = medicos[azar.nextInt(3)].id,
                    porReceta = listOf(30, 60)[azar.nextInt(2)],
                    intervalo = listOf(15, 30)[azar.nextInt(2)],
                )
            }
            val datos = Datos(
                medicos = medicos,
                medicamentos = meds,
                pautas = meds.map { diaria(it.id, listOf(2, 4, 8)[azar.nextInt(3)]) },
                stocks = meds.map { stock(it.id, comprimidos(azar.nextInt(0, 70))) },
                config = config,
            )
            val fin = HOY.plusDays(90)
            val visitas = PlanCompras.planificar(datos, HOY, 90)
            assertTrue(visitas.zipWithNext().all { (x, y) -> x.fecha.isBefore(y.fecha) }, "caso $caso: fechas")
            for (m in meds) {
                val items = visitas.flatMap { v ->
                    v.items.filter { it.medicamentoId == m.id }.map { v.fecha to it }
                }
                for ((fecha, item) in items) {
                    assertTrue(!fecha.isBefore(HOY), "caso $caso: visita en el pasado")
                    assertTrue(fecha in item.ventana, "caso $caso: ${m.id} fuera de su ventana el $fecha")
                }
                assertTrue(
                    items.zipWithNext().all { (x, y) ->
                        ChronoUnit.DAYS.between(x.first, y.first) >= m.intervaloMinCompraDias
                    },
                    "caso $caso: no respeta el intervalo de ${m.id}",
                )
                if (items.none { it.second.urgencia == Urgencia.FALTANTE }) {
                    val compras = items.map { (fecha, _) ->
                        compra(m.id, fecha, comprimidos(m.comprimidosPorReceta), en = Long.MAX_VALUE)
                    }
                    val base = datos.stocks.first { it.medicamentoId == m.id }
                    val agota = CalculoStock.fechaAgotamiento(base, compras, datos.pautas, HOY)
                    assertTrue(agota == null || agota.isAfter(fin), "caso $caso: ${m.id} se agota el $agota sin aviso")
                }
            }
        }
    }

    @Test fun `usa el minimo de visitas cuando cada remedio se compra una sola vez`() {
        val azar = Random(11)
        repeat(100) { caso ->
            val meds = (1..azar.nextInt(2, 8)).map { remedio("r$it", porReceta = 90, intervalo = 365) }
            val datos = Datos(
                medicos = listOf(medico()),
                medicamentos = meds,
                pautas = meds.map { diaria(it.id, 4) },
                stocks = meds.map { stock(it.id, comprimidos(azar.nextInt(10, 50))) },
                config = config,
            )
            val ventanas = meds.map { PlanCompras.proximaCompra(datos, it.id, HOY, recetaLista = HOY)!!.ventana }
            // Mínimo teórico: la mayor cantidad de ventanas que no se pisan entre sí.
            val minimo = (1 until (1 shl ventanas.size)).maxOf { mascara ->
                val elegidas = ventanas.filterIndexed { i, _ -> mascara and (1 shl i) != 0 }.sortedBy { it.desde }
                val sinPisarse = elegidas.zipWithNext().all { (x, y) -> x.hasta.isBefore(y.desde) }
                if (sinPisarse) elegidas.size else 0
            }
            assertEquals(minimo, PlanCompras.planificar(datos, HOY).size, "caso $caso: $ventanas")
        }
    }
}
