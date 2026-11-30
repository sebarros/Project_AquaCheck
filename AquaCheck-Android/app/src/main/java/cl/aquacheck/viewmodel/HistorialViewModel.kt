package cl.aquacheck.viewmodel

// ARCHIVO: ViewModel del historial: lista de registros con búsqueda y filtro por estado o resultado.

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.*
import cl.aquacheck.model.PreChequeo
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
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
    val filtro: FiltroHistorial = FiltroHistorial.TODOS,
    val bandeja: BandejaRemota = BandejaRemota(),
    val actualizado: Long? = null,
    val desdeCache: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null
) {
    /** Lista ya filtrada por texto (buzo, centro, fecha o supervisor) y por el filtro elegido. */
    val visibles: List<PreChequeo>
    get() {
        val texto = busqueda.trim()
        return localesEnHistorial.filter {
            r ->
            val coincideTexto = texto.isEmpty() ||
            listOf(r.buzo, r.centro, r.fecha, r.supervisor, r.empresaBuceo).any { it.contains(texto, ignoreCase = true) }
            filtro.acepta(r) && coincideTexto
        }
    }

    val localesEnHistorial: List<PreChequeo> get() = faenasLocalesVisibles(registros, bandeja.faenas)
    val compartidas: List<FaenaRemota> get() = faenasSoloRemotas(registros, bandeja.faenas)
    fun centro(f: FaenaRemota) = bandeja.centros.firstOrNull { it.id == f.datos.centroId }?.nombre ?: "Centro #${f.datos.centroId}"
    fun buzos(f: FaenaRemota) = f.datos.participantes.joinToString(", ") {
        p -> bandeja.buzos.firstOrNull { it.id == p.buzoId }?.nombre ?: "Buzo #${p.buzoId}"
    }
    private fun acepta(f: FiltroHistorial, r: FaenaRemota): Boolean = when (f) {
        FiltroHistorial.TODOS -> true
        FiltroHistorial.EN_PROCESO -> r.evaluacion == null
        FiltroHistorial.CUMPLE -> r.evaluacion?.resultado == "CUMPLE" && r.evaluacion.aprobado && r.cerrado
        FiltroHistorial.OBSERVADO -> r.evaluacion?.resultado == "OBSERVADO"
        FiltroHistorial.REQUIERE_REVISION -> r.evaluacion?.resultado == "REQUIERE_REVISION"
    }
    val remotasVisibles: List<FaenaRemota> get() = compartidas.filter {
        r ->
        acepta(filtro, r) && listOf(centro(r), buzos(r), r.datos.tipoFaena, r.datos.supervisorBuceo, r.creada.orEmpty(),
            r.datos.empresaBuceo).any { it.contains(busqueda.trim(), true) }
    }.sortedByDescending { it.creada }
    fun cantidad(f: FiltroHistorial): Int = localesEnHistorial.count { f.acepta(it) } + compartidas.count { acepta(f,
            it) }
}

class HistorialViewModel(app: Application) : AndroidViewModel(app) {

    private val aplicacion = app as AquaCheckApp
    private val repo = aplicacion.repositorio

    private val _uiState = MutableStateFlow(HistorialUiState())
    val uiState: StateFlow<HistorialUiState> = _uiState.asStateFlow()

    init {
        // Room emite una lista nueva cada vez que cambia la tabla.
        viewModelScope.launch {
            repo.todos().collect {
                lista -> _uiState.update {
                    it.copy(registros = lista.filter {
                        r -> r.syncOwner.isBlank() || r.syncOwner == (app as AquaCheckApp).sesionRepository.actual()?.first?.usuario
                        })
                }
            }
        }
    }

    fun actualizar() {
        if (_uiState.value.cargando) return
        val (usuario, api) = aplicacion.sesionRepository.actual() ?: return
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val previa = aplicacion.historialCompartido.cache(usuario)
                if (previa != null && _uiState.value.actualizado == null) _uiState.update {
                    it.copy(bandeja = previa.datos, actualizado = previa.actualizado, desdeCache = true)
                }
                val copia = aplicacion.historialCompartido.actualizar(usuario, api)
                if (aplicacion.sesionRepository.actual()?.second !== api) return@launch
                _uiState.update {
                    it.copy(bandeja = copia.datos, actualizado = copia.actualizado, desdeCache = copia.desdeCache)
                }
                if (!copia.desdeCache) {
                    aplicacion.syncRepository.reconciliar(usuario.usuario, api, copia.datos.faenas)
                    aplicacion.buzoRepositorio.actualizarCatalogo(copia.datos.buzos)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val denegado = e is HttpException && e.code() in listOf(401, 403)
                _uiState.update {
                    it.copy(error = "No se pudo actualizar el historial. Comprueba la conexión o la sesión.",
                        desdeCache = true, bandeja = if (denegado) BandejaRemota() else it.bandeja, actualizado = if (denegado) null else it.actualizado)
                }
            } finally { _uiState.update { it.copy(cargando = false) } }
        }
    }

    fun buscar(texto: String) = _uiState.update { it.copy(busqueda = texto) }
    fun filtrar(filtro: FiltroHistorial) = _uiState.update { it.copy(filtro = filtro) }
}
