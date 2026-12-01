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
            it.nombre == "Dispositivo Census" && it.critico
            })
        assertTrue(items.any {
            it.nombre == "Filtros del compresor" && it.critico
            })
        assertNotEquals(items, ChecklistBase.para("Extracción de mortalidad"))
    }
    @Test fun riesgoEditablePorTarea() {
        assertNotEquals(PlantillasAst.riesgos("Reparación de red pecera", 2), PlantillasAst.riesgos("Inspección y mantención de estructuras", 2))
    }
}
