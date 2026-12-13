package farmacia

import java.time.DayOfWeek
import java.time.LocalDate

object Mapeo {
    private fun r(tipo: String, id: String, en: Long, vararg campos: Pair<String, Any?>) =
        Registro(tipo, id, en, false, campos.filter { it.second != null }.associate { it.first to it.second.toString() })

    fun registro(persona: Persona, en: Long) = r("persona", persona.id, en, "nombre" to persona.nombre)
    fun registro(medico: Medico, en: Long) = r(
        "medico", medico.id, en, "nombre" to medico.nombre, "canal" to medico.canal.name,
        "anticipacionDias" to medico.anticipacionDias, "noAntesDeDias" to medico.noAntesDeDias, "notas" to medico.notas,
    )
    fun registro(medicamento: Medicamento, en: Long) = with(medicamento) {
        r("medicamento", id, en, "personaId" to personaId, "medicoId" to medicoId, "nombre" to nombre,
            "comprimidosPorCaja" to comprimidosPorCaja, "comprimidosPorReceta" to comprimidosPorReceta,
            "intervaloMinCompraDias" to intervaloMinCompraDias, "activo" to activo)
    }
    fun registro(pauta: Pauta, en: Long) = r(
        "pauta", pauta.id, en, "medicamentoId" to pauta.medicamentoId, "cantidad" to pauta.cantidad,
        "momento" to pauta.momento.name, "inicio" to pauta.inicio,
        "frecuencia" to when (val f = pauta.frecuencia) {
            Frecuencia.Diaria -> "D"
            is Frecuencia.DiasDeSemana -> "S:" + f.dias.map { it.value }.sorted().joinToString(",")
            is Frecuencia.CadaNDias -> "N:${f.n}"
        },
    )
    fun registro(stock: StockBase, en: Long) = r(
        "stock", stock.medicamentoId, en, "medicamentoId" to stock.medicamentoId, "cantidad" to stock.cantidad,
        "fecha" to stock.fecha, "registradoEn" to stock.registradoEn,
    )
    fun registro(compra: Compra, en: Long) = r(
        "compra", compra.id, en, "medicamentoId" to compra.medicamentoId, "fecha" to compra.fecha,
        "cantidad" to compra.cantidad, "registradoEn" to compra.registradoEn,
    )
    fun registro(receta: Receta, en: Long) = r(
        "receta", receta.id, en, "medicamentoId" to receta.medicamentoId, "estado" to receta.estado.name,
        "pedidaEl" to receta.pedidaEl, "recibidaEl" to receta.recibidaEl,
    )
    fun registro(config: Config, en: Long) = r(
        "config", "config", en, "colchonDias" to config.colchonDias, "adelantoMaxCompraDias" to config.adelantoMaxCompraDias,
        "holguraRecetaDias" to config.holguraRecetaDias, "horaAviso" to config.horaAviso,
    )

    fun datos(registros: List<Registro>): Datos {
        val vivos = registros.filter { !it.borrado }.groupBy { it.tipo }
        fun de(tipo: String) = vivos[tipo].orEmpty().sortedBy { it.id }
        fun Registro.s(k: String) = requireNotNull(campos[k]) { "falta $k en $tipo/$id" }
        fun Registro.i(k: String) = s(k).toInt()
        fun Registro.d(k: String) = LocalDate.parse(s(k))
        val meds = de("medicamento").map {
            Medicamento(it.id, it.s("personaId"), it.s("medicoId"), it.s("nombre"), it.i("comprimidosPorCaja"),
                it.i("comprimidosPorReceta"), it.i("intervaloMinCompraDias"), it.s("activo").toBoolean())
        }
        val ids = meds.map { it.id }.toSet()
        return Datos(
            personas = de("persona").map { Persona(it.id, it.s("nombre")) },
            medicos = de("medico").map {
                Medico(it.id, it.s("nombre"), Canal.valueOf(it.s("canal")), it.i("anticipacionDias"),
                    it.campos["noAntesDeDias"]?.toInt(), it.s("notas"))
            },
            medicamentos = meds,
            pautas = de("pauta").map {
                val f = it.s("frecuencia")
                val frecuencia = when {
                    f == "D" -> Frecuencia.Diaria
                    f.startsWith("S:") -> Frecuencia.DiasDeSemana(f.drop(2).split(",").map { n -> DayOfWeek.of(n.toInt()) }.toSet())
                    else -> Frecuencia.CadaNDias(f.drop(2).toInt())
                }
                Pauta(it.id, it.s("medicamentoId"), it.i("cantidad"), Momento.valueOf(it.s("momento")), frecuencia, it.d("inicio"))
            }.filter { it.medicamentoId in ids },
            stocks = de("stock").map { StockBase(it.s("medicamentoId"), it.i("cantidad"), it.d("fecha"), it.s("registradoEn").toLong()) }
                .filter { it.medicamentoId in ids },
            compras = de("compra").map { Compra(it.id, it.s("medicamentoId"), it.d("fecha"), it.i("cantidad"), it.s("registradoEn").toLong()) }
                .filter { it.medicamentoId in ids },
            recetas = de("receta").map {
                Receta(it.id, it.s("medicamentoId"), EstadoReceta.valueOf(it.s("estado")), it.d("pedidaEl"),
                    it.campos["recibidaEl"]?.let(LocalDate::parse))
            }.filter { it.medicamentoId in ids },
            config = de("config").firstOrNull()?.let {
                Config(it.i("colchonDias"), it.i("adelantoMaxCompraDias"), it.i("holguraRecetaDias"), it.i("horaAviso"))
            } ?: Config(),
        )
    }
}
