import cl.aquacheck.model.*
import cl.aquacheck.util.*

fun main() {
    fun comprobar(condicion: Boolean, nombre: String) {
        check(condicion) { nombre }
        println("OK: $nombre")
    }
    val a = ChecklistBase.para("Reparación de red pecera", true)
    comprobar(a.map { if (it.porBuzo) 3 else 1 }.sum() == 16, "Checklist nuevo de 16 verificaciones")
    comprobar(ChecklistBase.para("Reparación de red pecera").map { if (it.porBuzo) 3 else 1 }.sum() == 27,
        "Plantilla anterior conservada")
    comprobar(a.count { it.critico && it.nombre.endsWith("(evidencia)") } == 4, "Cuatro evidencias de equipo obligatorias")
    comprobar(a != ChecklistBase.para("Extracción de mortalidad", true), "Adaptación por tarea")
    val t = a.first { it.critico }
    val item = ItemChequeo(preChequeoId = 1, categoria = t.categoria, nombre = t.nombre, critico = t.critico,
        estado = EstadoItem.NO_CUMPLE)
    comprobar(Reglas.calcularResultado(listOf(item), NivelSalud.OK) == Resultado.REQUIERE_REVISION, "Bloqueo crítico")
    comprobar(Reglas.erroresItem(item).any { it.campo == Reglas.CampoItem.FOTO }, "Evidencia de grupo crítico obligatoria")
    comprobar(PlantillasAst.controles("Reparación", 2) != PlantillasAst.controles("Extracción", 2), "Medidas sugeridas por tarea")
}
