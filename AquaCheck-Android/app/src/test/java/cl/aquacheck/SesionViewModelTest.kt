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
import okhttp3.ResponseBody.Companion.toResponseBody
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

    @Test fun restauracionSinSesionYConSesionValida() = runTest {
        var ingresos = 0
        val vm = SesionViewModel(auth, logout) { ingresos++ }
        assertFalse(vm.restaurar { null })
        assertNull(vm.uiState.value.usuario)
        assertEquals(0, ingresos)
        val usuario = Usuario("Supervisora", "supervisor", "", Rol.SUPERVISOR)
        assertTrue(vm.restaurar { usuario })
        assertEquals(usuario, vm.uiState.value.usuario)
        assertEquals(1, ingresos)
        assertFalse(vm.uiState.value.cargando)
    }
    @Test fun loginDistingueCredencialesInvalidasYPerfilAdministrador() = runTest {
        val vm = SesionViewModel(auth, logout)
        val respuesta = retrofit2.Response.error<Usuario>(401, "".toResponseBody())
        coEvery { auth(any(), any()) } throws retrofit2.HttpException(respuesta)
        vm.login("supervisor", "clave"); advanceUntilIdle()
        assertEquals("Usuario o clave incorrectos", vm.uiState.value.error)
        assertNull(vm.uiState.value.usuario)
        coEvery { auth(any(), any()) } throws IllegalArgumentException("Administrador: utiliza el panel web")
        vm.login("admin", "clave"); advanceUntilIdle()
        assertEquals("Administrador: utiliza el panel web", vm.uiState.value.error)
        assertFalse(vm.uiState.value.cargando)
    }
}
