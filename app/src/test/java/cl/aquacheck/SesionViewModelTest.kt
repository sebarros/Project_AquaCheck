package cl.aquacheck

import cl.aquacheck.viewmodel.SesionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests unitarios del login y cierre de sesión. */
class SesionViewModelTest {

    @Test
    fun login_conCredencialesCorrectas_iniciaSesion() {
        val vm = SesionViewModel()

        vm.login("supervisor", "1234")

        assertNotNull(vm.uiState.value.usuario)
        assertEquals("supervisor", vm.uiState.value.usuario?.usuario)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun login_conCamposVacios_muestraError() {
        val vm = SesionViewModel()

        vm.login("", "")

        assertNull(vm.uiState.value.usuario)
        assertEquals("Ingresa tu usuario y clave", vm.uiState.value.error)
    }

    @Test
    fun cerrarSesion_limpiaEstado() {
        val vm = SesionViewModel()
        vm.login("supervisor", "1234")

        vm.cerrarSesion()

        assertNull(vm.uiState.value.usuario)
        assertNull(vm.uiState.value.error)
    }
}
