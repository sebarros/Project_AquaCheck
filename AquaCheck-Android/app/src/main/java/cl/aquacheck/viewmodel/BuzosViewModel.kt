package cl.aquacheck.viewmodel

// ARCHIVO: ViewModel de las fichas de buzos: lista con búsqueda y filtros, y guardado con validación.

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.model.Buzo
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.util.Reglas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuzosUiState(
    val buzos: List<Buzo> = emptyList(),
    val busqueda: String = "",
    val categoria: CategoriaBuzo? = null,
    val soloNoHabilitados: Boolean = false,
    val errores: Map<String, String> = emptyMap()
) {
    /** Lista filtrada por texto (nombre o empresa), categoría y habilitación. */
    val visibles: List<Buzo>
    get() {
        val texto = busqueda.trim()
        return buzos.filter {
            b ->
            (texto.isEmpty() || b.nombre.contains(texto, ignoreCase = true) || b.empresa.contains(texto,
                    ignoreCase = true)) &&
            (categoria == null || b.categoria == categoria) &&
            (!soloNoHabilitados || !Reglas.estaHabilitado(b))
        }
    }
}

class BuzosViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AquaCheckApp).buzoRepositorio

    private val _uiState = MutableStateFlow(BuzosUiState())
    val uiState: StateFlow<BuzosUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repo.todos().collect { lista -> _uiState.update { it.copy(buzos = lista) } }
        }
    }

    fun buscar(texto: String) = _uiState.update { it.copy(busqueda = texto) }
    fun filtrarCategoria(categoria: CategoriaBuzo?) = _uiState.update { it.copy(categoria = categoria) }
    fun filtrarNoHabilitados(activo: Boolean) = _uiState.update { it.copy(soloNoHabilitados = activo) }

    /** Valida y guarda la ficha. [id] = 0 crea un buzo nuevo; otro valor actualiza el existente. */
    fun guardar(
        id: Long, nombre: String, categoria: CategoriaBuzo, empresa: String, edad: String, nota: String,
        examenVigente: Boolean, testEsfuerzo: Boolean, restriccion: String, imc: String, onOk: () -> Unit
    ) {
        val errores = Reglas.validarBuzo(nombre, empresa, edad, nota).toMutableMap()
        val valorImc = imc.replace(',', '.').toDoubleOrNull()
        if (valorImc == null || !valorImc.isFinite() || valorImc <= 0) errores["imc"] = "Ingresa el IMC"
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        viewModelScope.launch {
            val sesion = getApplication<AquaCheckApp>().sesionRepository.actual()
            if (sesion?.first?.rol != cl.aquacheck.model.Rol.ADMIN) {
                _uiState.update {
                    it.copy(errores = mapOf("servidor" to "Requiere perfil jefe de centro"))
                };
                return@launch
            }
            try {
                repo.guardarRemoto(sesion.second,
                    Buzo(
                        id = id, nombre = nombre.trim(), categoria = categoria, empresa = empresa,
                        edad = edad.trim().toInt(), examenVigente = examenVigente, testEsfuerzo = testEsfuerzo,
                        notaEscuela = nota.trim().toInt(), restriccion = restriccion.trim(), imc = valorImc
                    )
                )
                onOk()
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                _uiState.update {
                    it.copy(errores = mapOf("servidor" to "No se pudo guardar la ficha en el servidor"))
                }
            }
        }
    }

    fun limpiarErrores() = _uiState.update { it.copy(errores = emptyMap()) }
}
