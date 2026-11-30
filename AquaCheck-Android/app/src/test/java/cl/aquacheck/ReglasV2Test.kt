package cl.aquacheck
import cl.aquacheck.model.*
import cl.aquacheck.util.*
import org.junit.Test
import org.junit.Assert.*
class ReglasV2Test {
    @Test fun plantillaCompactaConEvidencias() {
        val items = ChecklistBase.para("Reparación de red pecera")
        assertTrue(items.size<ChecklistBase.items.size)
        assertTrue(items.any {
            it.nombre == "Dispositivo Census (evidencia)" && it.critico
            })
        assertTrue(items.any {
            it.nombre == "Filtros del compresor (evidencia)" && it.critico
            })
        assertNotEquals(items, ChecklistBase.para("Extracción de mortalidad"))
    }
    @Test fun riesgoEditablePorTarea() {
        assertNotEquals(PlantillasAst.riesgo("Reparación", 2), PlantillasAst.riesgo("Inspección", 2))
    }
}
