package cl.aquacheck

import cl.aquacheck.util.Catalogos
import cl.aquacheck.util.PlantillasAst
import cl.aquacheck.util.Reglas
import org.junit.Assert.*
import org.junit.Test

class PlantillasAstTest {
    @Test fun todasLasFaenasTienenPlantillaValida() {
        val plantillas = Catalogos.tiposFaena.map { PlantillasAst.descripciones(it) }
        assertEquals(5, plantillas.distinct().size)
        plantillas.forEach {
            pasos ->
            assertTrue(pasos.size in Reglas.MIN_PASOS_AST..Reglas.MAX_PASOS_AST)
            assertTrue(pasos.all { it.length in 5..120 })
        }
    }

    @Test fun tipoDesconocidoUsaPlantillaGenerica() {
        assertEquals(PlantillasAst.descripciones("Otra faena crítica de buceo"), PlantillasAst.descripciones(""))
    }

    @Test fun plantillaNoCompletaControlesNiConfirmaciones() {
        val tipo = Catalogos.tiposFaena.first()
        val pasos = PlantillasAst.descripciones(tipo).map { it to "" }
        val errores = Reglas.validarAst(tipo, pasos, false, false)
        assertTrue(errores.containsKey("entiende"))
        assertTrue(errores.containsKey("permisos"))
        pasos.indices.forEach { assertTrue(errores.containsKey("paso_${it}_ctrl")) }
    }
}
