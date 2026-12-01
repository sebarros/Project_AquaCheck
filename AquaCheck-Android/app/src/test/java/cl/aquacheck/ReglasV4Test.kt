package cl.aquacheck

import cl.aquacheck.util.ChecklistBase
import org.junit.Assert.*
import org.junit.Test

class ReglasV4Test {
    @Test fun checklistPorRol() {
        val plantilla = ChecklistBase.para("Reparación de red pecera", equipoV4 = true)
        assertEquals(16L, plantilla.sumOf { if (it.porBuzo) 3L else 1L })
        assertEquals(2, plantilla.count { it.porBuzo })
        val evidencias = setOf("Aletas", "Dispositivo Census", "Maleta de suministro de aire", "Filtros del compresor")
        val puntosEvidencia = plantilla.filter { it.nombre in evidencias }
        assertEquals(4, puntosEvidencia.size)
        assertEquals(evidencias, puntosEvidencia.map { it.nombre }.toSet())
        puntosEvidencia.forEach { punto ->
            assertTrue(punto.critico)
            assertFalse(punto.porBuzo)
            val item = cl.aquacheck.model.ItemChequeo(preChequeoId = 1, categoria = punto.categoria,
                nombre = punto.nombre, critico = punto.critico, estado = cl.aquacheck.model.EstadoItem.CUMPLE)
            assertTrue(cl.aquacheck.util.Reglas.erroresItem(item).any { it.campo == cl.aquacheck.util.Reglas.CampoItem.FOTO })
            assertTrue(cl.aquacheck.util.Reglas.erroresItem(item.copy(fotoUri = "foto.jpg")).isEmpty())
            assertEquals(cl.aquacheck.model.Resultado.REQUIERE_REVISION, cl.aquacheck.util.Reglas.calcularResultado(
                listOf(item.copy(estado = cl.aquacheck.model.EstadoItem.NO_CUMPLE)), cl.aquacheck.model.NivelSalud.OK))
        }
        assertTrue(plantilla.any { it.porBuzo && "manifold block" in it.nombre })
        assertTrue(plantilla.any { !it.porBuzo && "consola" in it.nombre })
        assertNotEquals(ChecklistBase.para("Reparación de red pecera", true), plantilla)
    }
}
