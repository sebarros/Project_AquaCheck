package cl.aquacheck
import cl.aquacheck.model.*
import cl.aquacheck.viewmodel.*
import org.junit.Assert.*
import org.junit.Test

class FiltrosTest {
    @Test fun historialPorTextoYResultado() {
        val base = PreChequeo(centro = "Calbuco", fecha = "25-11-2026", hora = "12:00", buzo = "Ana",
            supervisor = "Luis", empresaBuceo = "Empresa")
        val registros = listOf(base, base.copy(id = 2, resultado = Resultado.CUMPLE), base.copy(id = 3,
                resultado = Resultado.OBSERVADO), base.copy(id = 4, resultado = Resultado.REQUIERE_REVISION))
        val state = HistorialUiState(registros)
        assertEquals(4, state.cantidad(FiltroHistorial.TODOS))
        for (filtro in FiltroHistorial.entries.filter { it != FiltroHistorial.TODOS }) {
            assertEquals(1, state.copy(filtro = filtro, busqueda = " calbuco ").visibles.size)
        }
        assertTrue(state.copy(busqueda = "inexistente").visibles.isEmpty())
    }
    @Test fun buzosPorCategoriaNombreEmpresaYHabilitacion() {
        val b = Buzo(nombre = "Ana Torres", categoria = CategoriaBuzo.PROFESIONAL, empresa = "Empresa Azul",
            edad = 35, notaEscuela = 90, imc = 24.0)
        val no = b.copy(id = 2, nombre = "Pedro Soto", categoria = CategoriaBuzo.BASICO, edad = 50, testEsfuerzo = false)
        val state = BuzosUiState(listOf(b, no))
        assertEquals(listOf(b), state.copy(busqueda = " ana ").visibles)
        assertEquals(2, state.copy(busqueda = "azul").visibles.size)
        assertEquals(listOf(no), state.copy(soloNoHabilitados = true).visibles)
        assertEquals(listOf(b), state.copy(categoria = CategoriaBuzo.PROFESIONAL).visibles)
        assertTrue(state.copy(categoria = CategoriaBuzo.INTERMEDIO).visibles.isEmpty())
    }
}
