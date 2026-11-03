package cl.aquacheck.viewmodel

// ARCHIVO: ViewModel del historial: lista de registros con búsqueda y filtro por estado o resultado.

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Filtros del historial: todos, los que aún están en proceso o uno de los tres resultados. */
enum class FiltroHistorial(val etiqueta: String) {
    TODOS("Todos"),
    EN_PROCESO("En proceso"),
    CUMPLE("Aptas"),
    OBSERVADO("Con observaciones"),
    REQUIERE_REVISION("No aptas");

    fun acepta(r: PreChequeo): Boolean = when (this) {
        TODOS -> true
        EN_PROCESO -> r.resultado == null
        CUMPLE -> r.resultado == Resultado.CUMPLE
        OBSERVADO -> r.resultado == Resultado.OBSERVADO
        REQUIERE_REVISION -> r.resultado == Resultado.REQUIERE_REVISION
    }
}

data class HistorialUiState(
    val registros: List<PreChequeo> = emptyList(),
    val busqueda: String = "",
    val filtro: FiltroHistorial = FiltroHistorial.TODOS
) {
    /** Lista ya filtrada por texto (buzo, centro, fecha o supervisor) y por el filtro elegido. */
    val visibles: List<PreChequeo>
        get() {
            val texto = busqueda.trim()
            return registros.filter { r ->
                val coincideTexto = texto.isEmpty() ||
                    listOf(r.buzo, r.centro, r.fecha, r.supervisor, r.empresaBuceo).any { it.contains(texto, ignoreCase = true) }
                filtro.acepta(r) && coincideTexto
            }
        }

    /** Cuántos registros hay por filtro (se muestra en los chips). */
    fun cantidad(f: FiltroHistorial): Int = registros.count { f.acepta(it) }
}

class HistorialViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AquaCheckApp).repositorio

    private val _uiState = MutableStateFlow(HistorialUiState())
    val uiState: StateFlow<HistorialUiState> = _uiState.asStateFlow()

    init {
        // Room emite una lista nueva cada vez que cambia la tabla.
        viewModelScope.launch {
            repo.todos().collect { lista -> _uiState.update { it.copy(registros = lista) } }
        }
    }

    fun buscar(texto: String) = _uiState.update { it.copy(busqueda = texto) }
    fun filtrar(filtro: FiltroHistorial) = _uiState.update { it.copy(filtro = filtro) }
}
