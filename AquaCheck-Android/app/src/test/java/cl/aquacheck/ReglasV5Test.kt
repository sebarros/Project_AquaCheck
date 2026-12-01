package cl.aquacheck
import cl.aquacheck.util.ChecklistBase
import cl.aquacheck.util.PlanInmersion
import org.junit.Assert.*
import org.junit.Test
class ReglasV5Test {
    @Test fun referenciaOficial() {
        assertEquals(48, PlanInmersion.limite(20, "AMERICANA"))
        assertEquals(50, PlanInmersion.limite(20, "ESPANOLA"))
        assertNull(PlanInmersion.limite(6, "AMERICANA"))
        assertTrue(PlanInmersion.desviaciones(20, 60, "AMERICANA", 20, 25, 24, 9, false).any { "tabulado" in it })
        assertTrue(PlanInmersion.desviaciones(20, 20, "AMERICANA", 20, 25, 24, 9, true).any { "residual" in it })
    }
    @Test fun controlesIndividualesYVersionAnterior() {
        val t = ChecklistBase.para("Reparación de red pecera", equipoV5 = true)
        assertEquals(52L, t.sumOf { if (it.porBuzo) 3L else 1L })
        assertTrue(t.any { it.nombre == "Aletas" && it.porBuzo && it.critico })
        val compacto = ChecklistBase.para("Reparación de red pecera", equipoV6 = true)
        assertEquals(36L, compacto.sumOf { if (it.porBuzo) 3L else 1L })
        listOf("Aletas", "Dispositivo Census", "Manifold block").forEach { nombre ->
            assertTrue(compacto.any { it.nombre == nombre && it.porBuzo && it.critico })
        }
        assertEquals(16L, ChecklistBase.para("Reparación de red pecera", equipoV4 = true).sumOf { if (it.porBuzo) 3L else 1L })
    }
}
