// Corre las pruebas del núcleo. Uso: Runner <carpeta de clases> [prefijos...]
package farmacia.runner

import java.io.File
import java.lang.reflect.InvocationTargetException

fun main(args: Array<String>) {
    val raiz = File(args[0])
    val filtros = args.drop(1)
    val clases = raiz.walk()
        .filter { it.isFile && it.name.endsWith("Test.class") }
        .map { it.relativeTo(raiz).path.removeSuffix(".class").replace(File.separatorChar, '.') }
        .filter { nombre ->
            val corto = nombre.substringAfterLast('.')
            filtros.isEmpty() || filtros.any { corto.startsWith(it) }
        }
        .sorted()
        .toList()
    // Las tareas de la app no tienen pruebas acá: avisarlo para que un "OK" no engañe.
    val sinPruebas = filtros.filter { f -> clases.none { it.substringAfterLast('.').startsWith(f) } }
    if (sinPruebas.isNotEmpty()) {
        println("AVISO: sin pruebas del núcleo para ${sinPruebas.joinToString()} (la app se verifica en GitHub Actions)")
    }
    var pasaron = 0
    val fallas = mutableListOf<String>()
    for (nombre in clases) {
        val clase = Class.forName(nombre)
        val pruebas = clase.declaredMethods
            .filter { it.isAnnotationPresent(kotlin.test.Test::class.java) }
            .sortedBy { it.name }
        for (metodo in pruebas) {
            try {
                metodo.invoke(clase.getDeclaredConstructor().newInstance())
                pasaron++
            } catch (e: InvocationTargetException) {
                val causa = e.targetException
                val enPrueba = causa.stackTrace.firstOrNull { it.fileName?.endsWith("Test.kt") == true }
                val enCodigo = causa.stackTrace.firstOrNull { it.className.startsWith("farmacia.") && it != enPrueba }
                fallas += "FALLA ${clase.simpleName} · ${metodo.name}\n" +
                    "      ${causa.javaClass.simpleName}: ${causa.message}\n" +
                    "      prueba: ${enPrueba?.fileName}:${enPrueba?.lineNumber}" +
                    (enCodigo?.let { "  código: ${it.fileName}:${it.lineNumber}" } ?: "")
            }
        }
    }
    fallas.forEach(::println)
    val estado = if (fallas.isEmpty()) "OK" else "CON FALLAS"
    println("RESULTADO: $estado · $pasaron pasaron, ${fallas.size} fallaron")
    if (fallas.isNotEmpty()) kotlin.system.exitProcess(1)
}
