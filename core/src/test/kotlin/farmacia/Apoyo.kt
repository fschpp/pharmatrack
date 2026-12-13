// Apoyo compartido de las pruebas. No modificar.
package farmacia

import java.time.DayOfWeek
import java.time.LocalDate

fun f(texto: String): LocalDate = LocalDate.parse(texto)

/** Un lunes. */
val HOY: LocalDate = f("2026-12-07")

fun comprimidos(n: Int): Cuartos = n * CUARTOS_POR_COMPRIMIDO

fun persona(id: String = "p1", nombre: String = "Persona 1") = Persona(id, nombre)

fun medico(
    id: String = "m1",
    anticipacion: Int = 0,
    noAntes: Int? = null,
    canal: Canal = Canal.WHATSAPP,
    nombre: String = "Médico $id",
) = Medico(id, nombre, canal, anticipacion, noAntes)

fun remedio(
    id: String,
    medico: String = "m1",
    persona: String = "p1",
    porReceta: Int = 30,
    intervalo: Int = 30,
    activo: Boolean = true,
) = Medicamento(id, persona, medico, "Remedio ${id.uppercase()}", 30, porReceta, intervalo, activo)

fun diaria(
    med: String,
    cuartos: Cuartos,
    momento: Momento = Momento.MANANA,
    inicio: LocalDate = f("2026-01-01"),
    id: String = "$med-$momento",
) = Pauta(id, med, cuartos, momento, Frecuencia.Diaria, inicio)

fun semanal(med: String, cuartos: Cuartos, vararg dias: DayOfWeek) =
    Pauta("$med-semanal", med, cuartos, Momento.MANANA, Frecuencia.DiasDeSemana(dias.toSet()), HOY)

fun cadaNDias(med: String, cuartos: Cuartos, n: Int) =
    Pauta("$med-cada", med, cuartos, Momento.MANANA, Frecuencia.CadaNDias(n), HOY)

fun stock(med: String, cuartos: Cuartos, fecha: LocalDate = HOY, en: Long = 100) =
    StockBase(med, cuartos, fecha, en)

fun compra(
    med: String,
    fecha: LocalDate,
    cuartos: Cuartos = comprimidos(30),
    en: Long = 200,
    id: String = "c-$med-$fecha",
) = Compra(id, med, fecha, cuartos, en)
