import cl.aquacheck.model.*
import cl.aquacheck.util.*
fun main() {
    fun comprobar(condicion: Boolean, nombre: String) {
        check(condicion) { nombre }
        println("OK: $nombre")
    }
    val a = ChecklistBase.para("Reparación de red pecera", equipoV4 = true)
    comprobar(a.sumOf { if (it.porBuzo) 3L else 1L } == 16L, "16 verificaciones, tres buzos")
    comprobar(a.count { it.porBuzo } == 2, "Dos grupos por buzo")
    comprobar(a.any { it.porBuzo && "manifold block" in it.nombre }, "Manifold personal")
    comprobar(a.any { !it.porBuzo && "consola" in it.nombre }, "Consola común")
    comprobar(a.count { it.critico && it.nombre.endsWith("(evidencia)") } == 4, "Cuatro evidencias conservadas")
    comprobar(a != ChecklistBase.para("Reparación de red pecera", true), "Versión anterior conservada")
    comprobar(a != ChecklistBase.para("Extracción de mortalidad", equipoV4 = true), "Control según tarea")
    val t = a.first { it.critico }
    val item = ItemChequeo(preChequeoId = 1, categoria = t.categoria, nombre = t.nombre, critico = t.critico, estado = EstadoItem.NO_CUMPLE)
    comprobar(Reglas.calcularResultado(listOf(item), NivelSalud.OK) == Resultado.REQUIERE_REVISION, "Bloqueo crítico")
    comprobar(Reglas.erroresItem(item).any { it.campo == Reglas.CampoItem.FOTO }, "Evidencia crítica obligatoria")
}
