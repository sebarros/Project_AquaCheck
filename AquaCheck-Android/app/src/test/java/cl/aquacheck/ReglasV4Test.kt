package cl.aquacheck

import cl.aquacheck.util.ChecklistBase
import org.junit.Assert.*
import org.junit.Test

class ReglasV4Test {
    @Test fun checklistPorRol() {
        val plantilla = ChecklistBase.para("Reparación de red pecera", equipoV4 = true)
        assertEquals(16L, plantilla.sumOf { if (it.porBuzo) 3L else 1L })
        assertEquals(2, plantilla.count { it.porBuzo })
        assertEquals(4, plantilla.count { it.critico && it.nombre.endsWith("(evidencia)") })
        assertTrue(plantilla.any { it.porBuzo && "manifold block" in it.nombre })
        assertTrue(plantilla.any { !it.porBuzo && "consola" in it.nombre })
        assertNotEquals(ChecklistBase.para("Reparación de red pecera", true), plantilla)
    }
}
