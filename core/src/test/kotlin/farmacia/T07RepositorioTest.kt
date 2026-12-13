// Pruebas de aceptación de T07. No modificar.
package farmacia

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class T07RepositorioTest {
    private fun carpeta(): File = createTempDirectory("farmacia").toFile().apply { deleteOnExit() }

    // Reloj clavado a propósito: el orden lo tiene que garantizar el repositorio.
    private fun repo(dir: File = carpeta()) = Repositorio(File(dir, "datos.txt")) { 1000L }

    /** Remedio "a": 30 comprimidos hoy y 1 por día. */
    private fun Repositorio.cargar(): Repositorio {
        guardar(persona())
        guardar(medico())
        guardar(remedio("a"))
        reemplazarPautas("a", listOf(diaria("a", 4)), HOY)
        recontar("a", comprimidos(30), HOY)
        return this
    }

    private fun Repositorio.stockEl(dia: java.time.LocalDate): Cuartos {
        val d = datos()
        return CalculoStock.stockAlInicio(d.stocks.single(), d.compras, d.pautas, dia)
    }

    @Test fun `lo guardado se puede leer despues`() {
        val dir = carpeta()
        repo(dir).cargar()
        val datos = repo(dir).datos()
        assertEquals("Remedio A", datos.medicamentos.single().nombre)
        assertEquals(120, datos.stocks.single().cantidad)
        assertEquals(1, datos.pautas.size)
    }

    @Test fun `si el archivo se daña usa la copia y no la pisa con basura`() {
        val dir = carpeta()
        repo(dir).cargar().guardar(persona("p2", "Otra"))
        File(dir, "datos.txt").writeText("farmacia-v1\nbasura")
        assertEquals(1, repo(dir).datos().medicamentos.size)
        repo(dir).guardar(persona("p3", "Tercera"))
        File(dir, "datos.txt").writeText("otra vez basura")
        assertEquals(1, repo(dir).datos().medicamentos.size)
        File(dir, "datos.txt.bak").writeText("basura")
        assertFailsWith<FormatoInvalido> { repo(dir).datos() }
    }

    @Test fun `rechaza datos invalidos`() {
        val r = repo().cargar()
        assertFailsWith<IllegalArgumentException> { r.guardar(medico("m9", anticipacion = 8, noAntes = 4)) }
        assertFailsWith<IllegalArgumentException> { r.guardar(remedio("z", intervalo = 0)) }
        assertFailsWith<IllegalArgumentException> { r.guardar(remedio("z", porReceta = 0)) }
        assertFailsWith<IllegalArgumentException> { r.guardar(Persona("p9", "  ")) }
        assertFailsWith<IllegalArgumentException> { r.guardar(Config(horaAviso = 24)) }
        assertFailsWith<IllegalArgumentException> { r.registrarCompra("a", 0, HOY) }
        assertEquals(1, r.datos().medicamentos.size)
    }

    @Test fun `al cambiar las tomas no se reescribe el pasado`() {
        val r = repo().cargar()
        val dia10 = HOY.plusDays(10)
        r.registrarCompra("a", comprimidos(30), dia10)
        r.reemplazarPautas("a", listOf(diaria("a", 8, id = "nueva")), dia10)
        assertEquals(listOf("nueva"), r.datos().pautas.map { it.id })
        assertEquals(dia10, r.datos().stocks.single().fecha)
        assertEquals(200, r.stockEl(dia10))
        assertEquals(192, r.stockEl(dia10.plusDays(1)))
    }

    @Test fun `pausar y reactivar no consume`() {
        val r = repo().cargar()
        r.cambiarActivo("a", false, HOY.plusDays(5))
        assertFalse(r.datos().medicamentos.single().activo)
        r.guardar(remedio("a"))
        assertFalse(r.datos().medicamentos.single().activo)
        r.cambiarActivo("a", true, HOY.plusDays(25))
        assertEquals(100, r.datos().stocks.single().cantidad)
        assertEquals(HOY.plusDays(25), r.datos().stocks.single().fecha)
    }

    @Test fun `flujo pedida, recibida y comprada`() {
        val r = repo().cargar()
        r.marcarRecetaPedida("a", HOY)
        r.marcarRecetaPedida("a", HOY)
        assertEquals(EstadoReceta.PEDIDA, r.datos().recetas.single().estado)
        r.marcarRecetaRecibida("a", HOY.plusDays(1))
        assertEquals(EstadoReceta.RECIBIDA, r.datos().recetas.single().estado)
        assertEquals(HOY.plusDays(1), r.datos().recetas.single().recibidaEl)
        r.registrarCompra("a", comprimidos(30), HOY.plusDays(2))
        assertEquals(EstadoReceta.USADA, r.datos().recetas.single().estado)
        assertEquals(comprimidos(58), r.stockEl(HOY.plusDays(2)))
    }

    @Test fun `anotar una compra vieja no consume una receta posterior`() {
        val r = repo().cargar()
        r.marcarRecetaRecibida("a", HOY)
        r.registrarCompra("a", 120, HOY.minusDays(20))
        assertEquals(EstadoReceta.RECIBIDA, r.datos().recetas.single().estado)
        assertEquals(comprimidos(30), r.stockEl(HOY))
    }

    @Test fun `una edicion propia gana aunque el otro celular tenga el reloj adelantado`() {
        val r = repo().cargar()
        val remoto = r.registros().first { it.tipo == "persona" }
            .copy(actualizadoEn = 9_000_000, campos = mapOf("nombre" to "Remoto"))
        r.fusionar(listOf(remoto))
        assertEquals("Remoto", r.datos().personas.single().nombre)
        r.guardar(persona("p1", "Local"))
        r.fusionar(listOf(remoto))
        assertEquals("Local", r.datos().personas.single().nombre)
        assertTrue(r.registros().first { it.tipo == "persona" }.actualizadoEn > 9_000_000)
    }

    @Test fun `borrar`() {
        val r = repo().cargar()
        assertFailsWith<IllegalStateException> { r.borrarPersona("p1") }
        assertFailsWith<IllegalStateException> { r.borrarMedico("m1") }
        r.borrarMedicamento("a")
        assertTrue(r.datos().medicamentos.isEmpty())
        assertTrue(r.datos().stocks.isEmpty())
        assertTrue(r.registros().any { it.tipo == "medicamento" && it.borrado })
        r.borrarPersona("p1")
        r.borrarMedico("m1")
        assertTrue(r.datos().personas.isEmpty())
        assertTrue(r.datos().medicos.isEmpty())
    }
}
