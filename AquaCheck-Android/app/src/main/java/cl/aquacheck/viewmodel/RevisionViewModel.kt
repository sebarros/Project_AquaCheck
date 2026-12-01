package cl.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.data.remote.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RevisionUiState(val bandeja: BandejaRemota = BandejaRemota(), val detalle: DetalleRemoto? = null,
    val cargando: Boolean = false, val error: String? = null, val actualizado: Long? = null, val desdeCache: Boolean = false,
    val detalleCache: Boolean = false)
class RevisionViewModel(private val repo: RevisionRepository, private val reconciliar: suspend (List<FaenaRemota>) -> Unit = {},
    private val cargarCopia: (suspend () -> CopiaHistorial<BandejaRemota>)? = null, private val cargarDetalle: (suspend (String) -> CopiaHistorial<DetalleRemoto>)? = null,
    private val leerCopia: (suspend () -> CopiaHistorial<BandejaRemota>?)? = null,
    private val cargarNovedades: (suspend () -> CopiaHistorial<BandejaRemota>)? = null) : ViewModel() {
    private val _state = MutableStateFlow(RevisionUiState())
    val state = _state.asStateFlow()
    private var consultaAutomatica: Job? = null
    private var ultimaCargaCompleta = 0L
    private fun ejecutar(tarea: suspend () -> Unit) {
        if (_state.value.cargando) return
        consultaAutomatica?.cancel()
        _state.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try { tarea() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val denegado = e is retrofit2.HttpException && e.code() in listOf(401, 403);
                val http = e as? retrofit2.HttpException
                val conflicto = http?.code() == 409 || http?.code() == 400
                val motivo = http?.response()?.errorBody()?.let { cuerpo ->
                    runCatching { com.google.gson.JsonParser.parseString(cuerpo.string()).asJsonObject.get("message")?.asString }
                        .getOrNull()?.takeIf { it.isNotBlank() && it != "No message available" }?.take(1000)
                }
                val mensaje = when (http?.code()) {
                    400, 409 -> motivo ?: "La operación no cumple los requisitos o el registro cambió. Actualiza la faena."
                    401 -> "Tu sesión no es válida. Vuelve a iniciar sesión."
                    403 -> "No tienes permisos para esta operación o centro."
                    404 -> "La faena ya no está disponible. Actualiza la bandeja."
                    else -> if (e is java.io.IOException) "No hay conexión con el servidor. Reintenta con conexión." else "No se pudo completar la operación. Reintenta o revisa el servidor."
                }
                _state.update {
                    it.copy(error = mensaje,
                        desdeCache = if (conflicto) it.desdeCache else true, detalleCache = if (conflicto) it.detalleCache else true,
                        bandeja = if (denegado) BandejaRemota() else it.bandeja,
                        detalle = if (denegado || http?.code() == 404) null else it.detalle)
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
        if (!c.desdeCache) {
            ultimaCargaCompleta = System.currentTimeMillis()
            reconciliar(c.datos.faenas)
        }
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
            val anterior = it.detalle?.takeIf { d -> d.faena.id == id }
            val detalle = if (c.desdeCache && anterior != null && anterior.faena.version > c.datos.faena.version) anterior else c.datos
            it.copy(detalle = detalle, detalleCache = c.desdeCache)
        }
    }
    fun actualizar() = ejecutar {
        cargar();
        _state.value.detalle?.let { d -> abrirDetalle(d.faena.id) }
    }
    fun actualizarAutomatico() {
        if (_state.value.cargando || _state.value.detalle != null || consultaAutomatica?.isActive == true) return
        consultaAutomatica = viewModelScope.launch {
            try {
                val completa = cargarNovedades == null || _state.value.actualizado == null || System.currentTimeMillis() - ultimaCargaCompleta >= 60000L
                val c = if (completa) cargarCopia?.invoke() ?: CopiaHistorial(repo.cargar(), System.currentTimeMillis(), false)
                    else requireNotNull(cargarNovedades).invoke()
                if (completa && !c.desdeCache) ultimaCargaCompleta = System.currentTimeMillis()
                _state.update { it.copy(bandeja = c.datos, actualizado = c.actualizado, desdeCache = c.desdeCache) }
                if (!c.desdeCache) reconciliar(c.datos.faenas)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val denegado = e is retrofit2.HttpException && e.code() in listOf(401, 403)
                _state.update { it.copy(desdeCache = true,
                    bandeja = if (denegado) BandejaRemota() else it.bandeja,
                    actualizado = if (denegado) null else it.actualizado,
                    error = if (denegado) "Sesión o permisos no válidos. Vuelve a iniciar sesión." else it.error) }
            }
        }
    }
    fun detenerActualizacionAutomatica() { consultaAutomatica?.cancel() }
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
    fun decidir(accion: String, texto: String, consultaPortuaria: String? = null) = ejecutar {
        check(!_state.value.detalleCache);
        val f = requireNotNull(_state.value.detalle).faena;
        val confirmada = repo.decidir(f, accion, texto, consultaPortuaria)
        // Mostrar la decisión confirmada por el servidor incluso si una lectura posterior falla.
        _state.update { s -> s.copy(
            detalle = s.detalle?.let { d -> d.copy(faena = confirmada,
                revision = d.revision.copy(estado = confirmada.estadoRevision ?: accion)) },
            bandeja = s.bandeja.copy(faenas = s.bandeja.faenas.map { if (it.id == confirmada.id) confirmada else it })) }
        try {
            cargar(); abrirDetalle(f.id)
            if (_state.value.detalleCache || _state.value.desdeCache) {
                _state.update { s -> s.copy(error = "Decisión guardada en el servidor. Actualiza para consultar el detalle completo.",
                    bandeja = s.bandeja.copy(faenas = s.bandeja.faenas.map { if (it.id == confirmada.id && it.version < confirmada.version) confirmada else it })) }
            }
        }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            val denegado = e is retrofit2.HttpException && e.code() in listOf(401, 403)
            if (denegado) throw e
            _state.update { it.copy(error = "Decisión guardada en el servidor. No se pudo actualizar el detalle; vuelve a actualizar.", desdeCache = true, detalleCache = true) }
        }
    }
    fun revisar(id: String) = ejecutar {
        check(!_state.value.desdeCache);
        repo.revisar(id);
        cargar()
    }
}
