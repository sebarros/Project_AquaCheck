package cl.aquacheck.viewmodel

// ARCHIVO: ViewModel del flujo: crear, checklist, fotos, salud, resultado, post-chequeo y borrado.

import android.app.Application
import android.net.Uri
import java.io.File
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.util.Almacenamiento
import cl.aquacheck.util.ArchivoExportado
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport
import cl.aquacheck.util.Reglas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PreChequeoUiState(
    val cargando: Boolean = true,
    val registro: PreChequeo? = null,
    val items: List<ItemChequeo> = emptyList(),
    val errores: Map<String, String> = emptyMap(),
    val mensaje: String? = null,
    val exportando: Boolean = false,
    val archivo: ArchivoExportado? = null
)

class PreChequeoViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AquaCheckApp).repositorio

    private val _uiState = MutableStateFlow(PreChequeoUiState())
    val uiState: StateFlow<PreChequeoUiState> = _uiState.asStateFlow()

    private var idCargado: Long? = null
    private var jobCarga: Job? = null
    private var creando = false

    // region: cargar
    /** Room es la fuente de verdad: cada pantalla carga el registro por id y se actualiza sola. */
    fun cargar(id: Long) {
        if (id == idCargado) return
        idCargado = id
        jobCarga?.cancel()
        jobCarga = viewModelScope.launch {
            combine(repo.registro(id), repo.items(id)) { registro, items -> registro to items }
                .collect { (registro, items) ->
                    _uiState.update { it.copy(cargando = false, registro = registro, items = items) }
                }
        }
    }

    fun mostrarMensaje(texto: String) = _uiState.update { it.copy(mensaje = texto) }
    fun consumirMensaje() = _uiState.update { it.copy(mensaje = null) }
    // endregion

    // region: crear
    fun crear(
        centro: String, fecha: String, hora: String, buzo: String, supervisor: String,
        onCreado: (Long) -> Unit
    ) {
        val errores = Reglas.validarFormulario(centro, fecha, hora, buzo)
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty() || creando) return
        creando = true
        viewModelScope.launch {
            val id = repo.crear(
                PreChequeo(centro = centro, fecha = fecha, hora = hora, buzo = buzo, supervisor = supervisor)
            )
            creando = false
            onCreado(id)
        }
    }
    // endregion

    // region: checklist
    fun cambiarEstado(itemId: Long, estado: EstadoItem) {
        viewModelScope.launch { repo.actualizarEstado(itemId, estado) }
    }

    fun cambiarObservacion(itemId: Long, texto: String) {
        viewModelScope.launch { repo.actualizarObservacion(itemId, texto) }
    }

    /** Foto tomada con la cámara: se reduce en segundo plano y se asocia al ítem. */
    fun guardarFotoCamara(itemId: Long, archivo: File) {
        viewModelScope.launch {
            val listo = withContext(Dispatchers.IO) { Almacenamiento.procesarArchivo(archivo) }
            if (listo) asociarFoto(itemId, Almacenamiento.comoTexto(archivo))
            else {
                archivo.delete()
                mostrarMensaje("No se pudo guardar la foto")
            }
        }
    }

    /** Copia (reducida) la imagen de la galería a la carpeta de la app y la asocia al ítem. */
    fun importarFoto(itemId: Long, origen: Uri) {
        viewModelScope.launch {
            val copia = withContext(Dispatchers.IO) {
                runCatching { Almacenamiento.copiarDesdeGaleria(getApplication(), origen) }.getOrNull()
            }
            if (copia != null) asociarFoto(itemId, copia) else mostrarMensaje("No se pudo cargar la imagen")
        }
    }

    private suspend fun asociarFoto(itemId: Long, foto: String) {
        val anterior = _uiState.value.items.firstOrNull { it.id == itemId }?.fotoUri.orEmpty()
        repo.actualizarFoto(itemId, foto)
        // La foto reemplazada ya no se usa: se borra para no dejar archivos huérfanos.
        if (anterior.isNotBlank() && anterior != foto) withContext(Dispatchers.IO) { Almacenamiento.borrar(anterior) }
    }

    /**
     * Validación del checklist (la lógica vive en [Reglas]). [borradores] trae lo que el usuario
     * está escribiendo y quizá aún no llegó a la base de datos.
     */
    fun erroresChecklist(borradores: Map<Long, String> = emptyMap()): List<Reglas.ErrorItem> =
        Reglas.erroresChecklist(_uiState.value.items.map { it.copy(observacion = borradores[it.id] ?: it.observacion) })
    // endregion

    // region: salud
    fun guardarSalud(
        sistolica: String, diastolica: String, saturacion: String, pulso: String,
        sintomas: Boolean, malDescanso: Boolean, medicamentos: Boolean,
        onOk: () -> Unit
    ) {
        val errores = Reglas.validarSalud(sistolica, diastolica, saturacion, pulso)
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        val actual = _uiState.value.registro ?: return
        viewModelScope.launch {
            repo.actualizar(
                actual.copy(
                    saludRegistrada = true,
                    sistolica = sistolica.trim().toInt(),
                    diastolica = diastolica.trim().toInt(),
                    saturacion = saturacion.trim().toInt(),
                    pulso = pulso.trim().toInt(),
                    sintomas = sintomas,
                    malDescanso = malDescanso,
                    medicamentos = medicamentos
                )
            )
            onOk()
        }
    }
    // endregion

    // region: cierre
    /** Calcula el resultado preliminar y cierra el pre-chequeo. */
    fun confirmar(onOk: () -> Unit) {
        val actual = _uiState.value.registro ?: return
        val items = _uiState.value.items
        val error = Reglas.errorChecklist(items)
        if (error != null) {
            mostrarMensaje(error)
            return
        }
        if (!actual.saludRegistrada) {
            mostrarMensaje("Registra la salud del buzo antes de cerrar el pre-chequeo")
            return
        }
        val resultado = Reglas.calcularResultado(items, Reglas.nivelDe(actual))
        viewModelScope.launch {
            repo.actualizar(actual.copy(resultado = resultado, cerrado = true))
            onOk()
        }
    }

    fun guardarPost(condicion: String, saturacion: String, observacion: String, onOk: () -> Unit) {
        val errores = Reglas.validarPost(condicion, saturacion, observacion)
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        val actual = _uiState.value.registro ?: return
        viewModelScope.launch {
            repo.actualizar(
                actual.copy(
                    postCompletado = true,
                    postCondicion = condicion,
                    postSaturacion = saturacion.trim().toIntOrNull(),
                    postObservacion = observacion.trim()
                )
            )
            onOk()
        }
    }

    fun eliminar(onOk: () -> Unit) {
        val id = _uiState.value.registro?.id ?: return
        val fotos = _uiState.value.items.map { it.fotoUri }
        viewModelScope.launch {
            repo.eliminar(id)
            withContext(Dispatchers.IO) { fotos.forEach { Almacenamiento.borrar(it) } }
            onOk()
        }
    }
    // endregion

    // region: exportar
    /** Genera el informe en el formato elegido y lo guarda en Descargas/AquaCheck. */
    fun exportar(formato: FormatoExport) {
        val estado = _uiState.value
        val registro = estado.registro ?: return
        if (estado.exportando) return
        val items = estado.items
        _uiState.update { it.copy(exportando = true) }
        viewModelScope.launch {
            val resultado = withContext(Dispatchers.IO) {
                runCatching { Exportador.exportar(getApplication(), registro, items, formato) }
            }
            resultado
                .onSuccess { archivo -> _uiState.update { it.copy(exportando = false, archivo = archivo) } }
                .onFailure { _uiState.update { it.copy(exportando = false, mensaje = "No se pudo generar el archivo") } }
        }
    }

    fun consumirArchivo() = _uiState.update { it.copy(archivo = null) }
    // endregion
}
