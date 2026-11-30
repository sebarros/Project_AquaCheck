package cl.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class SesionUiState(val usuario: Usuario? = null, val error: String? = null, val cargando: Boolean = false)

class SesionViewModel(
    private val autenticar: suspend (String, String) -> Usuario,
    private val salir: () -> Unit,
    private val alIngresar: () -> Unit = {}
) : ViewModel() {
    private val _uiState = MutableStateFlow(SesionUiState())
    val uiState = _uiState.asStateFlow()
    fun login(usuario: String, clave: String) {
        if (_uiState.value.cargando) return
        if (usuario.isBlank() || clave.isBlank()) {
            _uiState.update { it.copy(error = "Ingresa tu usuario y clave") };
            return
        }
        _uiState.value = SesionUiState(cargando = true)
        viewModelScope.launch {
            try {
                val u = autenticar(usuario.trim().lowercase(), clave)
                alIngresar()
                _uiState.value = SesionUiState(usuario = u)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _uiState.value = SesionUiState(error = if (e is HttpException && e.code() == 401) "Usuario o clave incorrectos" else if (e is IllegalArgumentException && e.message == "Administrador: utiliza el panel web") e.message else "No se pudo conectar al servidor. Inicia sesión con conexión.")
            }
        }
    }
    suspend fun restaurar(cargar: suspend () -> Usuario?): Boolean {
        val u = cargar() ?: return false;
        _uiState.value = SesionUiState(usuario = u);
        alIngresar();
        return true
    }
    fun cerrarSesion() {
        salir();
        _uiState.value = SesionUiState()
    }
}
