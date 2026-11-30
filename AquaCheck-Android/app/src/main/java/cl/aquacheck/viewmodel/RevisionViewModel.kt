package cl.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.data.remote.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RevisionUiState(val bandeja: BandejaRemota = BandejaRemota(), val detalle: DetalleRemoto? = null,
    val cargando: Boolean = false, val error: String? = null, val actualizado: Long? = null, val desdeCache: Boolean = false,
    val detalleCache: Boolean = false)
class RevisionViewModel(private val repo: RevisionRepository, private val reconciliar: suspend (List<FaenaRemota>) -> Unit = {},
    private val cargarCopia: (suspend () -> CopiaHistorial<BandejaRemota>)? = null, private val cargarDetalle: (suspend (String) -> CopiaHistorial<DetalleRemoto>)? = null,
    private val leerCopia: (suspend () -> CopiaHistorial<BandejaRemota>?)? = null) : ViewModel() {
    private val _state = MutableStateFlow(RevisionUiState())
    val state = _state.asStateFlow()
    private fun ejecutar(tarea: suspend () -> Unit) {
        if (_state.value.cargando) return
        _state.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try { tarea() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val denegado = e is retrofit2.HttpException && e.code() in listOf(401, 403);
                _state.update {
                    it.copy(error = "No se pudo completar la operación. Actualiza y verifica la conexión o los permisos.",
                        desdeCache = true, detalleCache = true, bandeja = if (denegado) BandejaRemota() else it.bandeja,
                        detalle = if (denegado || e is retrofit2.HttpException && e.code() == 404) null else it.detalle)
                }
            }
            finally { _state.update { it.copy(cargando = false) } }
        }
    }
    private suspend fun cargar() {
        if (_state.value.actualizado == null) leerCopia?.invoke()?.let {
            previa ->
            _state.update {
                it.copy(bandeja = previa.datos, actualizado = previa.actualizado, desdeCache = true)
            }
        }
        val c = cargarCopia?.invoke() ?: CopiaHistorial(repo.cargar(), System.currentTimeMillis(), false)
        _state.update {
            it.copy(bandeja = c.datos, actualizado = c.actualizado, desdeCache = c.desdeCache)
        }
        if (!c.desdeCache) reconciliar(c.datos.faenas)
    }
    private suspend fun abrirDetalle(id: String) {
        if (_state.value.actualizado == null) leerCopia?.invoke()?.let {
            previa ->
            _state.update {
                it.copy(bandeja = previa.datos, actualizado = previa.actualizado, desdeCache = true)
            }
        }
        val c = cargarDetalle?.invoke(id) ?: CopiaHistorial(repo.detalle(id), System.currentTimeMillis(),
            false)
        _state.update {
            it.copy(detalle = c.datos, detalleCache = c.desdeCache)
        }
    }
    fun actualizar() = ejecutar {
        cargar();
        _state.value.detalle?.let { d -> abrirDetalle(d.faena.id) }
    }
    fun abrir(id: String) = ejecutar { abrirDetalle(id) }
    fun cerrar() {
        if (!_state.value.cargando) _state.update { it.copy(detalle = null) }
    }
    fun solicitar(texto: String) = ejecutar {
        check(!_state.value.detalleCache);
        val f = requireNotNull(_state.value.detalle).faena;
        repo.solicitar(f, texto);
        cargar();
        abrirDetalle(f.id)
    }
    fun corregir(seleccion: Set<Int>, texto: String) = ejecutar {
        check(!_state.value.detalleCache);
        val f = requireNotNull(_state.value.detalle).faena;
        repo.corregir(f, seleccion, texto);
        cargar();
        abrirDetalle(f.id)
    }
    fun decidir(accion: String, texto: String) = ejecutar {
        check(!_state.value.detalleCache);
        val f = requireNotNull(_state.value.detalle).faena;
        repo.decidir(f, accion, texto);
        cargar();
        abrirDetalle(f.id)
    }
    fun revisar(id: String) = ejecutar {
        check(!_state.value.desdeCache);
        repo.revisar(id);
        cargar()
    }
}
