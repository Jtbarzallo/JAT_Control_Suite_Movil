package ec.jat.controlsuite

import java.text.Normalizer

/**
 * Nombre de archivo de un egreso (14 dic 2026, pedido de Jorge): primero el local de destino y después el número
 * corto, ej. "CCI QUITO - 25091". Es la misma regla que nombreArchivoEgreso() de las páginas de JAT.
 * Se prueba fuera del teléfono con android/pruebas/nombre_egreso.test.js (que copia esta misma regla).
 */
object NombreEgreso {
    private fun limpiar(t: String) = Normalizer.normalize(t, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[\\\\/:*?\"<>|#&'()]+"), " ")
        .replace(Regex("\\s+"), " ").trim().uppercase()

    private fun corto(sec: String): String =
        Regex("\\d+").findAll(sec).lastOrNull()?.value?.trimStart('0')?.ifEmpty { "0" } ?: ""

    /** todos = (destino, secuencial) de todos los egresos del paquete, en orden, para no repetir nombre. */
    fun archivo(destino: String, secuencial: String, todos: List<Pair<String, String>> = emptyList()): String {
        val sec = secuencial.replace(Regex("\\s+"), "")
        val local = limpiar(destino)
        val num = corto(sec)
        if (local.isEmpty() || num.isEmpty()) return sec.ifEmpty { "egreso" }.replace(Regex("[\\\\/:*?\"<>|]+"), "_")
        var base = "$local - $num"
        // el nombre sin serie es del PRIMER egreso de la lista con ese local y número corto
        val dueno = todos.firstOrNull { (d, s) -> s.isNotBlank() && limpiar(d) == local && corto(s) == num }
        if (dueno != null && dueno.second.replace(Regex("\\s+"), "") != sec) {
            val serie = Regex("\\d+").findAll(sec).map { it.value }.toList().dropLast(1).joinToString("-")
            if (serie.isNotEmpty()) base += " serie $serie"
        }
        return base.take(120)
    }
}
