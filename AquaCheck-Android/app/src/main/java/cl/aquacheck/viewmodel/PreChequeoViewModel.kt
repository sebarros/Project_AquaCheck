package cl.aquacheck.viewmodel

 

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.model.Buzo
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.PasoAst
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.SlotEvidencia
import cl.aquacheck.util.Almacenamiento
import cl.aquacheck.util.ArchivoExportado
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport
import cl.aquacheck.util.ModoPresentacion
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
import java.io.File

data class PreChequeoUiState(
    val cargando: Boolean = true,
    val registro: PreChequeo? = null,
    val items: List<ItemChequeo> = emptyList(),
    val participantes: List<Participante> = emptyList(),
    val pasos: List<PasoAst> = emptyList(),
    val errores: Map<String, String> = emptyMap(),
    val mensaje: String? = null,
    val exportando: Boolean = false,
    val archivo: ArchivoExportado? = null,
    val archivoCorreo: ArchivoExportado? = null,    
    val ultimoPdf: ArchivoExportado? = null         
)

 
data class DatosSalud(
    val temperatura: String, val sistolica: String, val diastolica: String, val saturacion: String,
    val pulso: String, val glicemia: String,
    val sintomas: Boolean, val malDescanso: Boolean, val medicamentos: Boolean, val halito: Boolean
)

class PreChequeoViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AquaCheckApp).repositorio

    private val _uiState = MutableStateFlow(PreChequeoUiState())
    val uiState: StateFlow<PreChequeoUiState> = _uiState.asStateFlow()

    private var idCargado: Long? = null
    private var jobCarga: Job? = null
    private var creando = false

     
     
    fun cargar(id: Long) {
        if (id == idCargado) return
        idCargado = id
        jobCarga?.cancel()
        jobCarga = viewModelScope.launch {
            combine(repo.registro(id), repo.items(id), repo.participantes(id), repo.pasos(id)) {
                r, i, p, a ->
                PreChequeoUiState(cargando = false, registro = r, items = i, participantes = p, pasos = a)
            }.collect {
                datos ->
                _uiState.update {
                    it.copy(cargando = false, registro = datos.registro, items = datos.items,
                        participantes = datos.participantes, pasos = datos.pasos)
                }
            }
        }
    }

    fun reintentarSync() {
        val r = _uiState.value.registro ?: return
        val app = getApplication<AquaCheckApp>()
        val owner = app.sesionRepository.actual()?.first?.usuario ?: return
        viewModelScope.launch { app.syncRepository.reintentar(r.id,owner) }
    }

    fun mostrarMensaje(texto: String) = _uiState.update { it.copy(mensaje = texto) }
    fun consumirMensaje() = _uiState.update { it.copy(mensaje = null) }
     
    private fun checklistBloqueado() = _uiState.value.registro?.let {
        it.cerrado || it.checklistConfirmado || it.remotoId.isNotBlank()
    } == true
     

     
     
    fun crear(
        centro: String, empresa: String, supervisorBuceo: String, profundidad: String,
        operativo: Buzo?, emergencia: Buzo?, responsable: String,
        asistenteBuzo: Buzo? = null, adicionales: List<Buzo> = emptyList(), tiempoPrevisto: String = "", tabla: String = "", referencia: String = "", revisada: Boolean = false, limiteReferencia: String = "", onCreado: (Long) -> Unit
    ) {
        val sesion = getApplication<AquaCheckApp>().sesionRepository.actual()?.first ?: return
        val nombreSupervisor = sesion.nombre
        val errores = Reglas.validarFaena(centro, empresa, nombreSupervisor, profundidad, operativo, emergencia).toMutableMap()
        val personas = listOfNotNull(operativo, emergencia) + adicionales
        val asistente = asistenteBuzo?.nombre.orEmpty()
        if (asistenteBuzo == null || asistenteBuzo.empresa != empresa || personas.any { it.id == asistenteBuzo.id }) errores["asistente"] = "Selecciona un asistente distinto de la empresa"
        if(asistente.trim().length < 5 || (personas.map { it.nombre } + listOf(nombreSupervisor, asistente)).map { it.trim().lowercase() }.distinct().size != personas.size+2) errores["asistente"] = "Supervisor, asistente y buzos deben ser distintos"
        if(adicionales.isEmpty() || personas.map { it.id }.distinct().size != personas.size || adicionales.any {
            it.empresa != empresa || Reglas.motivosHabilitacion(it, profundidad.toIntOrNull()).isNotEmpty()
            }) errores["adicionales"] = "Selecciona al menos un segundo operativo habilitado y distinto"
        val limiteOficial = cl.aquacheck.util.PlanInmersion.limite(profundidad.toIntOrNull(), tabla)
        if (limiteOficial == null || limiteReferencia.toIntOrNull() != limiteOficial || (tiempoPrevisto.toIntOrNull() ?: 0) !in 1..minOf(limiteOficial ?: 0, 600) || !revisada || referencia != cl.aquacheck.util.PlanInmersion.REFERENCIA) errores["plan"] = "Completa la revisión profesional y un tiempo dentro de la referencia oficial"
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty() || creando || operativo == null || emergencia == null) return
        creando = true
        val (fecha, hora) = Reglas.marcaTiempo()
        viewModelScope.launch {
            val id = repo.crear(
                PreChequeo(
                    centro = centro, fecha = fecha, hora = hora,
                    buzo = personas.joinToString(" / ") { it.nombre },
                    supervisor = nombreSupervisor, empresaBuceo = empresa,
                    supervisorBuceo = nombreSupervisor.trim(), profundidad = profundidad.trim().toInt(),
                    syncOwner = sesion.usuario,
                    asistente = asistente.trim(), tiempoPrevisto = tiempoPrevisto.toInt(), tablaReferencia = tabla, referenciaPlan = referencia.trim(), planRevisado = revisada, limiteReferencia = limiteReferencia.toInt()
                ),
                listOfNotNull(asistenteBuzo?.let { it to FuncionBuzo.ASISTENTE }, operativo?.let { it to FuncionBuzo.OPERATIVO }, emergencia?.let { it to FuncionBuzo.EMERGENCIA }) + adicionales.map { it to FuncionBuzo.OPERATIVO }
            )
            creando = false
            onCreado(id)
        }
    }
     

     
     
    fun guardarAst(tipo: String, pasos: List<Pair<String, String>>, entiende: Boolean, permisos: Boolean, confirmaciones: List<String> = emptyList(), riesgos: List<String> = emptyList(), onOk: () -> Unit) {
        val actual = _uiState.value.registro ?: return
        if (actual.cerrado || actual.checklistConfirmado || actual.remotoId.isNotBlank()) {
            onOk()
            return
        }
        val errores = Reglas.validarAst(tipo, pasos, entiende, permisos).toMutableMap()
        if(actual.asistente.isNotBlank()) pasos.indices.forEach {
            i -> if(riesgos.getOrNull(i).orEmpty().trim().length < 5) errores["paso_${i}_riesgo"]="Describe el riesgo"
        }
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        viewModelScope.launch {
            repo.guardarAst(
                actual.copy(tipoFaena = tipo, astEntiende = entiende, astPermisos = permisos, astCompletado = true, confirmacionesAst = confirmaciones.joinToString("\n")),
                pasos.mapIndexed {
                i, (descripcion, control) ->
                PasoAst(preChequeoId = actual.id, orden = i, descripcion = descripcion.trim(), medidaControl = control.trim(), riesgo = riesgos.getOrNull(i).orEmpty().trim())
                }
            )
            onOk()
        }
    }
     

     
    fun cambiarEstado(itemId: Long, estado: EstadoItem) {
        if (checklistBloqueado()) return
        viewModelScope.launch { repo.actualizarEstado(itemId, estado) }
    }

    fun cambiarObservacion(itemId: Long, texto: String) {
        if (checklistBloqueado()) return
        viewModelScope.launch { repo.actualizarObservacion(itemId, texto) }
    }

     
    fun guardarFotoCamara(itemId: Long, archivo: File) {
        if (checklistBloqueado()) {
            archivo.delete();
            return
        }
        procesarFoto(archivo) {
            foto ->
            val anterior = _uiState.value.items.firstOrNull { it.id == itemId }?.fotoUri.orEmpty()
            repo.actualizarFoto(itemId, foto)
            borrarSiReemplazada(anterior, foto)
        }
    }

     
    fun guardarFotoGeneral(slot: SlotEvidencia, archivo: File) {
        if (checklistBloqueado()) {
            archivo.delete();
            return
        }
        procesarFoto(archivo) {
            foto ->
            val actual = _uiState.value.registro ?: return@procesarFoto
            val anterior = when (slot) {
                SlotEvidencia.EQUIPO -> actual.fotoEquipo
                SlotEvidencia.BUZOS -> actual.fotoBuzos
                SlotEvidencia.CHECK -> actual.fotoCheck
            }
            repo.actualizar(
                when (slot) {
                SlotEvidencia.EQUIPO -> actual.copy(fotoEquipo = foto)
                SlotEvidencia.BUZOS -> actual.copy(fotoBuzos = foto)
                SlotEvidencia.CHECK -> actual.copy(fotoCheck = foto)
                }
            )
            borrarSiReemplazada(anterior, foto)
        }
    }

    private fun procesarFoto(archivo: File, asociar: suspend (String) -> Unit) {
        if (checklistBloqueado()) {
            archivo.delete()
            return
        }
        viewModelScope.launch {
            val listo = withContext(Dispatchers.IO) { Almacenamiento.procesarArchivo(archivo) }
            if (listo) asociar(Almacenamiento.comoTexto(archivo))
            else {
                archivo.delete()
                mostrarMensaje("No se pudo guardar la foto")
            }
        }
    }

     
    private suspend fun borrarSiReemplazada(anterior: String, nueva: String) {
        if (anterior.isNotBlank() && anterior != nueva) withContext(Dispatchers.IO) { Almacenamiento.borrar(anterior) }
    }

    



    fun erroresChecklist(borradores: Map<Long, String> = emptyMap()): List<Reglas.ErrorItem> =
    Reglas.erroresChecklist(_uiState.value.items.map {
        it.copy(observacion = borradores[it.id] ?: it.observacion)
        })

    



    fun registrarChecklist(borradores: Map<Long, String>, onOk: () -> Unit) {
        val estado = _uiState.value
        val actual = estado.registro ?: return
        if (actual.checklistConfirmado || actual.cerrado || actual.remotoId.isNotBlank()) {
            onOk()
            return
        }
        viewModelScope.launch {
            estado.items.forEach {
                item ->
                val texto = borradores[item.id]
                if (texto != null && texto != item.observacion) repo.actualizarObservacion(item.id, texto)
            }
            repo.actualizar(actual.copy(checklistConfirmado = true))
            onOk()
        }
    }
     

     
     
    fun guardarSalud(participanteId: Long, datos: DatosSalud, onOk: () -> Unit) {
        val estado = _uiState.value
        val p = estado.participantes.firstOrNull { it.id == participanteId } ?: return
        if (p.saludRegistrada || (estado.registro?.cerrado == true || estado.registro?.remotoId?.isNotBlank() == true)) {
            onOk()
            return
        }
        val errores = Reglas.validarSalud(datos.sistolica, datos.diastolica, datos.saturacion, datos.pulso, datos.temperatura, datos.glicemia)
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return
        viewModelScope.launch {
            repo.actualizarParticipante(
                p.copy(
                    saludRegistrada = true,
                    temperatura = datos.temperatura.trim().replace(',', '.').toDouble(),
                    sistolica = datos.sistolica.trim().toInt(),
                    diastolica = datos.diastolica.trim().toInt(),
                    saturacion = datos.saturacion.trim().toInt(),
                    pulso = datos.pulso.trim().toInt(),
                    glicemia = datos.glicemia.trim().toIntOrNull(),
                    sintomas = datos.sintomas, malDescanso = datos.malDescanso,
                    medicamentos = datos.medicamentos, halito = datos.halito
                )
            )
            onOk()
        }
    }
     

     
     
    fun confirmar(onOk: () -> Unit) {
        val estado = _uiState.value
        val actual = estado.registro ?: return
        val app = getApplication<AquaCheckApp>()
        val usuario = app.sesionRepository.actual()?.first ?: return mostrarMensaje("Inicia sesión")
        if (usuario.rol != cl.aquacheck.model.Rol.SUPERVISOR) return mostrarMensaje("Solo el supervisor registra faenas")
        if (actual.cerrado || actual.remotoId.isNotBlank() || actual.syncEstado == "PENDIENTE" || actual.syncEstado == "BLOQUEADO") return
        if (!actual.astCompletado || estado.participantes.any { !it.saludRegistrada }) return mostrarMensaje("Completa AST y salud de todos los buzos")
        viewModelScope.launch {
            if (app.syncRepository.encolar(actual, usuario.usuario)) onOk()
            else mostrarMensaje("La faena ya está en proceso o pertenece a otro usuario")
        }
    }

    



    fun cambiarFaseOperacion(iniciar: Boolean) {
        val actual = _uiState.value.registro ?: return
        val sesion = getApplication<AquaCheckApp>().sesionRepository.actual() ?: return
        if (actual.syncOwner != sesion.first.usuario || !actual.cerrado || actual.postCompletado || actual.remotoId.isBlank() || _uiState.value.exportando) return
        _uiState.update { it.copy(exportando = true) }
        viewModelScope.launch {
            try {
                val f = if (iniciar) sesion.second.iniciarOperacion(actual.remotoId) else sesion.second.terminarOperacion(actual.remotoId)
                repo.actualizar(actual.copy(faseOperacion = f.estadoRevision.orEmpty()))
                mostrarMensaje(if (iniciar) "Inicio de operación registrado" else "Fin de operación registrado")
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { mostrarMensaje("No se pudo registrar la etapa. Comprueba conexión, autorización y verificación portuaria.") }
            finally { _uiState.update { it.copy(exportando = false) } }
        }
    }

    fun guardarPostMultiple(registros: Map<Long, List<cl.aquacheck.data.remote.BitacoraRemota>>, observacion: String, onOk: (ArchivoExportado?) -> Unit) {
        val estado = _uiState.value
        val actual = estado.registro ?: return
        if (estado.exportando || !actual.cerrado || actual.postCompletado || actual.syncEstado != "SINCRONIZADO" || actual.syncOwner != getApplication<AquaCheckApp>().sesionRepository.actual()?.first?.usuario) return mostrarMensaje("La faena no está disponible para cierre")
        if (estado.participantes.isEmpty() || estado.participantes.any { registros[it.id].isNullOrEmpty() }) return mostrarMensaje("Completa la participación de cada integrante")
        val (fecha, hora) = Reglas.marcaTiempo()
        val actualizados = estado.participantes.map { p ->
            val entradas = registros.getValue(p.id)
            val ultima = entradas.last()
            p.copy(postRegistrado = true, postCondicion = ultima.postCondicion, postSaturacion = ultima.postSaturacion,
                postProfundidad = ultima.postProfundidad, postTiempo = ultima.postTiempo, postVelDescenso = ultima.postVelDescenso,
                postVelAscenso = ultima.postVelAscenso, postRegistrosJson = cl.aquacheck.util.BitacoraLocal.guardar(entradas))
        }
        val final = actual.copy(postCompletado = true, postObservacion = observacion.trim(), postFecha = fecha, postHora = hora, syncEstado = "POST_PENDIENTE", syncMensaje = "Cierre pendiente de sincronizar")
        _uiState.update { it.copy(exportando = true) }
        viewModelScope.launch {
            try {
                repo.guardarPost(final, actualizados)
                cl.aquacheck.data.remote.SyncTrabajo.programar(getApplication())
                val archivo = withContext(Dispatchers.IO) { runCatching { Exportador.exportar(getApplication(), final, estado.items, actualizados, estado.pasos, FormatoExport.PDF, "_post") }.getOrNull() }
                _uiState.update { it.copy(exportando = false, ultimoPdf = archivo ?: it.ultimoPdf) }
                onOk(archivo)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { _uiState.update { it.copy(exportando = false, mensaje = "No se pudo guardar el cierre") } }
        }
    }

    fun guardarPost(campos: Map<String, String>, observacion: String, onOk: (ArchivoExportado?) -> Unit) {
        val estado = _uiState.value
        val actual = estado.registro ?: return
        if (!actual.cerrado || actual.postCompletado || actual.syncEstado != "SINCRONIZADO" || actual.syncOwner != getApplication<AquaCheckApp>().sesionRepository.actual()?.first?.usuario) {
            onOk(null)
            return
        }
        fun campo(p: Participante, nombre: String) = campos["${p.id}:$nombre"].orEmpty()

        val errores = mutableMapOf<String, String>()
        estado.participantes.forEach {
            p ->
            Reglas.validarPostBuzo(
                p.funcion, campo(p, "condicion"), campo(p, "saturacion"), campo(p, "profundidad"),
                campo(p, "tiempo"), campo(p, "vDesc"), campo(p, "vAsc"), actual.asistente.isNotBlank()
            ).forEach {
                (clave, mensaje) -> errores["${p.id}:$clave"] = mensaje
            }
        }
        Reglas.validarObservacionPost(estado.participantes.map { campo(it, "condicion") }, observacion)
        ?.let { errores["observacion"] = it }
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return

        val (fecha, hora) = Reglas.marcaTiempo()    
        val actualizados = estado.participantes.map {
            p ->
            p.copy(
                postRegistrado = true,
                postCondicion = campo(p, "condicion"),
                postSaturacion = campo(p, "saturacion").trim().toIntOrNull(),
                postProfundidad = campo(p, "profundidad").trim().toIntOrNull(),
                postTiempo = campo(p, "tiempo").trim().toIntOrNull(),
                postVelDescenso = campo(p, "vDesc").trim().toIntOrNull(),
                postVelAscenso = campo(p, "vAsc").trim().toIntOrNull()
            )
        }
        val registroFinal = actual.copy(postCompletado = true, postObservacion = observacion.trim(), postFecha = fecha, postHora = hora, syncEstado = "POST_PENDIENTE", syncMensaje = "Pendiente de sincronizar")
        _uiState.update { it.copy(exportando = true) }    
        viewModelScope.launch {
            repo.guardarPost(registroFinal, actualizados)
            cl.aquacheck.data.remote.SyncTrabajo.programar(getApplication())
             
             
            val archivo = withContext(Dispatchers.IO) {
                runCatching {
                    Exportador.exportar(getApplication(), registroFinal, estado.items, actualizados, estado.pasos, FormatoExport.PDF, "_post")
                }.getOrNull()
            }
            _uiState.update {
                it.copy(exportando = false, ultimoPdf = archivo ?: it.ultimoPdf)
            }
            onOk(archivo)    
        }
    }

    fun eliminar(onOk: () -> Unit) {
        val estado = _uiState.value
        val registro = estado.registro ?: return
        if (registro.remotoId.isNotBlank() || registro.cerrado) return mostrarMensaje("No se elimina una faena enviada o auditada")
        val fotos = estado.items.map { it.fotoUri } + listOf(registro.fotoEquipo, registro.fotoBuzos, registro.fotoCheck)
        viewModelScope.launch {
            repo.eliminar(registro.id)
            withContext(Dispatchers.IO) { fotos.forEach { Almacenamiento.borrar(it) } }
            onOk()
        }
    }
     

     
     
    fun exportar(formato: FormatoExport, paraCorreo: Boolean = false) {
        val estado = _uiState.value
        val registro = estado.registro ?: return
        if (estado.exportando) return
        _uiState.update { it.copy(exportando = true) }
        viewModelScope.launch {
            val resultado = withContext(Dispatchers.IO) {
                runCatching {
                    Exportador.exportar(getApplication(), registro, estado.items, estado.participantes, estado.pasos, formato)
                }
            }
            resultado
            .onSuccess {
                archivo ->
                _uiState.update {
                    it.copy(
                        exportando = false,
                        archivo = if (paraCorreo) null else archivo,
                        archivoCorreo = if (paraCorreo) archivo else null,
                        ultimoPdf = if (formato == FormatoExport.PDF) archivo else it.ultimoPdf
                    )
                }
            }
            .onFailure {
                _uiState.update {
                    it.copy(exportando = false, mensaje = "No se pudo generar el archivo")
                }
            }
        }
    }

     
    fun enviarPorCorreo() {
        val existente = _uiState.value.ultimoPdf
        if (existente != null) _uiState.update { it.copy(archivoCorreo = existente) }
        else exportar(FormatoExport.PDF, paraCorreo = true)
    }

    fun consumirArchivo() = _uiState.update { it.copy(archivo = null) }
    fun consumirArchivoCorreo() = _uiState.update { it.copy(archivoCorreo = null) }
     
}
