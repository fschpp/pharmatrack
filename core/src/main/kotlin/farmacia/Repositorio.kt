package farmacia

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.util.UUID

class Repositorio(
    private val archivo: File,
    private val reloj: () -> Long = System::currentTimeMillis,
) : AlmacenLocal {
    private val copia = File(archivo.path + ".bak")
    private val temporal = File(archivo.path + ".tmp")

    private fun leer(f: File) = FormatoRegistros.decodificar(f.readText())

    @Synchronized
    override fun registros(): List<Registro> {
        if (!archivo.exists()) return emptyList()
        return try {
            leer(archivo)
        } catch (e: FormatoInvalido) {
            if (!copia.exists()) throw e
            leer(copia)
        }
    }

    private fun escribir(lista: List<Registro>) {
        archivo.absoluteFile.parentFile?.mkdirs()
        if (archivo.exists() && runCatching { leer(archivo) }.isSuccess) {
            Files.copy(archivo.toPath(), copia.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        temporal.writeText(FormatoRegistros.codificar(lista))
        Files.move(temporal.toPath(), archivo.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun marca(actuales: List<Registro>) = maxOf(reloj(), (actuales.maxOfOrNull { it.actualizadoEn } ?: 0L) + 1)

    private fun cambiar(bloque: (t: Long, d: Datos) -> List<Registro>) {
        val actuales = registros()
        val nuevos = bloque(marca(actuales), Mapeo.datos(actuales))
        if (nuevos.isEmpty()) return
        val porClave = actuales.associateBy { it.tipo to it.id }.toMutableMap()
        nuevos.forEach { porClave[it.tipo to it.id] = it }
        escribir(porClave.values.toList())
    }

    @Synchronized
    override fun fusionar(otros: List<Registro>) {
        val actuales = registros()
        val fusion = FormatoRegistros.fusionar(actuales, otros)
        if (fusion != FormatoRegistros.fusionar(actuales, emptyList())) escribir(fusion)
    }

    @Synchronized
    fun datos(): Datos = Mapeo.datos(registros())

    @Synchronized
    fun guardar(persona: Persona) {
        require(persona.nombre.isNotBlank()) { "Falta el nombre" }
        cambiar { t, _ -> listOf(Mapeo.registro(persona, t)) }
    }

    @Synchronized
    fun guardar(medico: Medico) {
        require(medico.nombre.isNotBlank()) { "Falta el nombre" }
        require(medico.anticipacionDias >= 0) { "La anticipación no puede ser negativa" }
        require(medico.noAntesDeDias == null || medico.noAntesDeDias >= medico.anticipacionDias) {
            "El límite no puede ser menor que la anticipación"
        }
        cambiar { t, _ -> listOf(Mapeo.registro(medico, t)) }
    }

    @Synchronized
    fun guardar(medicamento: Medicamento) {
        require(medicamento.nombre.isNotBlank()) { "Falta el nombre" }
        require(medicamento.comprimidosPorCaja >= 1 && medicamento.comprimidosPorReceta >= 1) { "Cantidad inválida" }
        require(medicamento.intervaloMinCompraDias >= 1) { "El intervalo debe ser de al menos un día" }
        cambiar { t, d ->
            val activo = d.medicamentos.firstOrNull { it.id == medicamento.id }?.activo ?: medicamento.activo
            listOf(Mapeo.registro(medicamento.copy(activo = activo), t))
        }
    }

    @Synchronized
    fun guardar(config: Config) {
        require(config.colchonDias >= 0 && config.adelantoMaxCompraDias >= 0 && config.holguraRecetaDias >= 0) { "Días inválidos" }
        require(config.horaAviso in 0..23) { "Hora inválida" }
        cambiar { t, _ -> listOf(Mapeo.registro(config, t)) }
    }

    private fun stockCalculado(d: Datos, medicamentoId: String, hoy: LocalDate): Cuartos? =
        d.stocks.firstOrNull { it.medicamentoId == medicamentoId }
            ?.let { CalculoStock.stockAlInicio(it, d.compras, d.pautas, hoy) }

    @Synchronized
    fun reemplazarPautas(medicamentoId: String, pautas: List<Pauta>, hoy: LocalDate) {
        cambiar { t, d ->
            val ancla = stockCalculado(d, medicamentoId, hoy)?.let { Mapeo.registro(StockBase(medicamentoId, it, hoy, t), t) }
            val nuevas = pautas.map { it.copy(medicamentoId = medicamentoId) }
            val ids = nuevas.map { it.id }.toSet()
            val borradas = d.pautas.filter { it.medicamentoId == medicamentoId && it.id !in ids }
                .map { Registro("pauta", it.id, t, true, emptyMap()) }
            listOfNotNull(ancla) + borradas + nuevas.map { Mapeo.registro(it, t) }
        }
    }

    @Synchronized
    fun recontar(medicamentoId: String, cantidad: Cuartos, hoy: LocalDate) {
        require(cantidad >= 0) { "Cantidad inválida" }
        cambiar { t, _ -> listOf(Mapeo.registro(StockBase(medicamentoId, cantidad, hoy, t), t)) }
    }

    @Synchronized
    fun cambiarActivo(medicamentoId: String, activo: Boolean, hoy: LocalDate) {
        cambiar { t, d ->
            val med = d.medicamentos.firstOrNull { it.id == medicamentoId }
            if (med == null || med.activo == activo) return@cambiar emptyList()
            val base = d.stocks.firstOrNull { it.medicamentoId == medicamentoId }
            val cantidad = if (activo) base?.cantidad else stockCalculado(d, medicamentoId, hoy)
            listOfNotNull(
                Mapeo.registro(med.copy(activo = activo), t),
                cantidad?.let { Mapeo.registro(StockBase(medicamentoId, it, hoy, t), t) },
            )
        }
    }

    private fun Datos.sinUsar(medicamentoId: String) =
        recetas.filter { it.medicamentoId == medicamentoId && it.estado != EstadoReceta.USADA }

    @Synchronized
    fun marcarRecetaPedida(medicamentoId: String, hoy: LocalDate) {
        cambiar { t, d ->
            if (d.sinUsar(medicamentoId).isNotEmpty()) emptyList()
            else listOf(Mapeo.registro(Receta(UUID.randomUUID().toString(), medicamentoId, EstadoReceta.PEDIDA, hoy), t))
        }
    }

    @Synchronized
    fun marcarRecetaRecibida(medicamentoId: String, hoy: LocalDate) {
        cambiar { t, d ->
            val pendientes = d.sinUsar(medicamentoId)
            if (pendientes.any { it.estado == EstadoReceta.RECIBIDA }) return@cambiar emptyList()
            val pedida = pendientes.firstOrNull()
                ?: Receta(UUID.randomUUID().toString(), medicamentoId, EstadoReceta.PEDIDA, hoy)
            listOf(Mapeo.registro(pedida.copy(estado = EstadoReceta.RECIBIDA, recibidaEl = hoy), t))
        }
    }

    @Synchronized
    fun registrarCompra(medicamentoId: String, cantidad: Cuartos, fecha: LocalDate) {
        require(cantidad > 0) { "La cantidad debe ser mayor que cero" }
        cambiar { t, d ->
            val usadas = d.sinUsar(medicamentoId).filter { !it.pedidaEl.isAfter(fecha) }
                .map { Mapeo.registro(it.copy(estado = EstadoReceta.USADA), t) }
            usadas + Mapeo.registro(Compra(UUID.randomUUID().toString(), medicamentoId, fecha, cantidad, t), t)
        }
    }

    private fun borrar(tipo: String, id: String) = cambiar { t, _ -> listOf(Registro(tipo, id, t, true, emptyMap())) }

    @Synchronized
    fun borrarMedicamento(id: String) = borrar("medicamento", id)

    @Synchronized
    fun borrarPersona(id: String) {
        check(datos().medicamentos.none { it.personaId == id }) { "Tiene medicamentos cargados" }
        borrar("persona", id)
    }

    @Synchronized
    fun borrarMedico(id: String) {
        check(datos().medicamentos.none { it.medicoId == id }) { "Tiene medicamentos cargados" }
        borrar("medico", id)
    }
}
