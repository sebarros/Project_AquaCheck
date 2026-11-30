package cl.aquacheck
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario
import cl.aquacheck.viewmodel.SesionViewModel
import io.mockk.mockk
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {
    private val auth = mockk<suspend (String, String) -> Usuario>()
    private val logout = mockk<() -> Unit>(relaxed = true)
    @Before fun preparar() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun limpiar() { Dispatchers.resetMain() }
    @Test fun loginCorrecto() = runTest {
        coEvery { auth("supervisor", "clave") } returns Usuario("Supervisor", "supervisor", "", Rol.SUPERVISOR)
        val vm = SesionViewModel(auth, logout)
        vm.login(" SUPERVISOR ", "clave");
        advanceUntilIdle()
        assertEquals("supervisor", vm.uiState.value.usuario?.usuario)
        coVerify(exactly = 1) { auth("supervisor", "clave") }
    }
    @Test fun camposVacios() {
        val vm = SesionViewModel(auth, logout);
        vm.login("", "");
        assertEquals("Ingresa tu usuario y clave", vm.uiState.value.error)
    }
    @Test fun servidorCaido() = runTest {
        coEvery { auth(any(), any()) } throws java.io.IOException()
        val vm = SesionViewModel(auth, logout);
        vm.login("supervisor", "clave");
        advanceUntilIdle();
        assertNull(vm.uiState.value.usuario);
        assertNotNull(vm.uiState.value.error)
    }
    @Test fun cerrarSesion() {
        val vm = SesionViewModel(auth, logout);
        vm.cerrarSesion();
        verify(exactly = 1) { logout() };
        assertNull(vm.uiState.value.usuario)
    }
}
