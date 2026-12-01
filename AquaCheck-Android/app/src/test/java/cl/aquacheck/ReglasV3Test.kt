package cl.aquacheck

import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.NivelSalud
import cl.aquacheck.model.Resultado
import cl.aquacheck.util.ChecklistBase
import cl.aquacheck.util.Reglas
import org.junit.Assert.*
import org.junit.Test

class ReglasV3Test {
    @Test
    fun plantillaReducidaSinPerderEvidencias() {
        val items = ChecklistBase.para("Reparación de red pecera", true)
        assertEquals(16, items.map { if (it.porBuzo) 3 else 1 }.sum())
        assertEquals(27, ChecklistBase.para("Reparación de red pecera").map { if (it.porBuzo) 3 else 1 }.sum())
        val evidencias = setOf("Aletas", "Dispositivo Census", "Maleta de suministro de aire", "Filtros del compresor")
        val puntosEvidencia = items.filter { it.nombre in evidencias }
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
        assertNotEquals(items, ChecklistBase.para("Extracción de mortalidad", true))
    }

    @Test
    fun grupoCriticoConservaBloqueoYFoto() {
        val t = ChecklistBase.resumido.first { it.critico }
        val item = ItemChequeo(preChequeoId = 1, categoria = t.categoria, nombre = t.nombre, critico = t.critico,
            estado = EstadoItem.NO_CUMPLE)
        assertEquals(Resultado.REQUIERE_REVISION, Reglas.calcularResultado(listOf(item), NivelSalud.OK))
        assertTrue(Reglas.erroresItem(item).any { it.campo == Reglas.CampoItem.FOTO })
    }
}
