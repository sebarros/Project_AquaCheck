package cl.aquacheck

import cl.aquacheck.model.Buzo
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.util.Reglas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests unitarios de las reglas de negocio de AquaCheck.
 * No necesitan emulador porque Reglas contiene funciones puras.
 */
class ReglasTest {

    @Test
    fun validarBuzo_rechazaDatosInvalidos() {
        val errores = Reglas.validarBuzo("Ana", "", "17", "101")

        assertEquals("Ingresa el nombre completo", errores["nombre"])
        assertEquals("Selecciona la empresa", errores["empresa"])
        assertEquals("Edad no válida", errores["edad"])
        assertEquals("Porcentaje no válido", errores["nota"])
    }

    @Test
    fun validarBuzo_aceptaDatosValidos() {
        val errores = Reglas.validarBuzo("Ana Torres", "AquaChile", "30", "85")

        assertTrue(errores.isEmpty())
    }

    @Test
    fun buzoMayorDe45SinTestDeEsfuerzo_noEstaHabilitado() {
        val buzo = Buzo(
            nombre = "Buzo de Prueba",
            categoria = CategoriaBuzo.INTERMEDIO,
            empresa = "Empresa",
            edad = 50,
            testEsfuerzo = false,
            notaEscuela = 90
        )

        assertFalse(Reglas.estaHabilitado(buzo))
        assertTrue(Reglas.motivosHabilitacion(buzo).any { it.contains("test de esfuerzo") })
    }

    @Test
    fun validarFaena_rechazaBuzosIguales() {
        val buzo = Buzo(
            nombre = "Buzo de Prueba",
            categoria = CategoriaBuzo.PROFESIONAL,
            empresa = "Empresa",
            edad = 30,
            notaEscuela = 90
        )

        val errores = Reglas.validarFaena(
            centro = "Centro 1",
            empresa = "Empresa",
            supervisorBuceo = "Supervisor Test",
            profundidad = "20",
            operativo = buzo,
            emergencia = buzo
        )

        assertEquals("Debe ser un buzo distinto del operativo", errores["emergencia"])
    }

    @Test
    fun validarAst_rechazaMenosDeTresPasos() {
        val errores = Reglas.validarAst(
            tipo = "Inspección",
            pasos = listOf("Paso 1" to "Control 1", "Paso 2" to "Control 2"),
            entiende = true,
            permisos = true
        )

        assertEquals("Planifica al menos ${Reglas.MIN_PASOS_AST} pasos", errores["pasos"])
    }

    @Test
    fun peorNivel_devuelveElNivelMasCritico() {
        val resultado = Reglas.peorNivel(listOf(null, cl.aquacheck.model.NivelSalud.ALERTA, cl.aquacheck.model.NivelSalud.CRITICO))

        assertEquals(cl.aquacheck.model.NivelSalud.CRITICO, resultado)
    }
}
