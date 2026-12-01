package cl.aquacheck.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.withTransaction
import androidx.work.*
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.model.*
import cl.aquacheck.util.Almacenamiento
import cl.aquacheck.util.Reglas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

object SyncTrabajo {
    fun programar(context: Context) {
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork("aquacheck-sync", ExistingWorkPolicy.APPEND_OR_REPLACE,
            req)
    }
    fun red(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AquaCheckApp
        val (usuario, api) = app.sesionRepository.actual() ?: return Result.success()
        val enviados = app.syncRepository.sincronizar(usuario.usuario, api)
        if (app.sesionRepository.actual()?.second !== api) return Result.success()
        try {
            val copia = app.historialCompartido.actualizar(usuario, api)
            if (!copia.desdeCache) app.buzoRepositorio.actualizarCatalogo(copia.datos.buzos)
            if (!copia.desdeCache && usuario.rol == Rol.SUPERVISOR) app.syncRepository.reconciliar(usuario.usuario,
                api, copia.datos.faenas)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {   }
        return if (enviados) Result.success() else Result.retry()
    }
}

class SyncRepository(private val db: AquaCheckDatabase, private val context: Context) {
    private val dao = db.dao()
    private val exclusionEnvio = Mutex()
    private val alcanceEnvio = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun intentarAhora(owner: String) {
        val app = context.applicationContext as? AquaCheckApp ?: return
        val sesion = app.sesionRepository.actual() ?: return
        if (sesion.first.usuario != owner || !SyncTrabajo.red(context)) return
        alcanceEnvio.launch {
            try {
                if (app.sesionRepository.actual()?.second === sesion.second) sincronizar(owner, sesion.second)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                // El envío persistente de WorkManager sigue programado si falla este intento.
            }
        }
    }
    suspend fun encolar(r: PreChequeo, owner: String): Boolean {
        if (r.syncOwner.isNotEmpty() && r.syncOwner != owner) return false
        val ok = dao.encolar(r.id, r.remotoId.ifBlank { UUID.randomUUID().toString() }, owner) == 1
        if (ok) {
            SyncTrabajo.programar(context)
            intentarAhora(owner)
        }
        return ok
    }
    suspend fun reintentar(id: Long, owner: String) {
        if (dao.reintentar(id, owner) == 1) {
            SyncTrabajo.programar(context)
            intentarAhora(owner)
        }
    }
    suspend fun sincronizar(owner: String, api: AquaApi): Boolean = exclusionEnvio.withLock {
        var reintentar = false
        for (r in dao.pendientes(owner)) {
            try { enviar(r, owner, api) }
            catch (e: CancellationException) { throw e }
            catch (e: IOException) {
                dao.estadoSync(r.id, r.syncEstado, "Pendiente de sincronizar: servidor no disponible");
                reintentar = true
            }
            catch (e: HttpException) {
                val retry = e.code() >= 500 || e.code() == 429 || e.code() == 401
                dao.estadoSync(r.id, if (retry) r.syncEstado else "ERROR", "HTTP ${e.code()}: revisar servidor, sesión o conflicto")
                reintentar = reintentar || retry
            }
            catch (e: Exception) {
                dao.estadoSync(r.id, "ERROR", e.message ?: "Error de sincronización")
            }
        }
        !reintentar
    }
    suspend fun reconciliar(owner: String, api: AquaApi, remotas: List<FaenaRemota>) {
        val locales = dao.observarTodos().first().filter {
            it.syncOwner == owner && it.syncEstado in setOf("BLOQUEADO", "POR_AUTORIZAR", "RECHAZADA", "SINCRONIZADO") && !it.postCompletado
        }
        if (locales.isEmpty()) return
        val buzos = api.buzos()
        for (local in locales) {
            val f = remotas.firstOrNull { it.id == local.remotoId && it.supervisor == owner } ?: continue
            val e = f.evaluacion ?: continue
            db.withTransaction {
                val actual = dao.observar(local.id).first() ?: return@withTransaction
                if (actual.syncEstado !in setOf("BLOQUEADO", "POR_AUTORIZAR", "RECHAZADA", "SINCRONIZADO") || actual.postCompletado) return@withTransaction
                val personas = dao.observarParticipantes(local.id).first()
                val ids = personas.associate {
                    p -> p.id to (buzos.singleOrNull {
                        it.nombre == p.nombre && it.empresa == local.empresaBuceo
                        }?.id ?: return@withTransaction)
                }
                val items = dao.observarItems(local.id).first()
                val pares = items.map {
                    i -> i to (f.datos.items.singleOrNull {
                        it.nombre == i.nombre && it.participanteId == i.participanteId?.let { pid -> ids[pid] }
                        } ?: return@withTransaction)
                }
                if (pares.size != f.datos.items.size) return@withTransaction
                for ((i, remoto) in pares) {
                    dao.actualizarEstado(i.id, EstadoItem.valueOf(remoto.estado));
                    dao.actualizarObservacion(i.id, remoto.observacion)
                }
                val cierre = f.cierre?.let {
                    java.time.Instant.parse(it).atZone(java.time.ZoneId.systemDefault())
                }
                val conforme = f.cerrado && e.aprobado && e.resultado == "CUMPLE" && cierre != null
                dao.actualizar(actual.copy(resultado = Resultado.valueOf(e.resultado), cerrado = conforme, faseOperacion = f.estadoRevision.orEmpty(),
                        cierreFecha = if (conforme) cierre?.format(Reglas.FORMATO_FECHA) else null, cierreHora = if (conforme) cierre?.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) else null,
                        syncEstado = if (conforme) "SINCRONIZADO" else estadoPendiente(e, f.estadoRevision),
                        syncMensaje = if (conforme) "Autorización interna registrada por el jefe" else mensajePendiente(e,
                        f.estadoRevision)))
            }
        }
    }
    private suspend fun enviar(r: PreChequeo, owner: String, api: AquaApi) {
        val id = r.remotoId
        require(id.isNotBlank()) { "Falta ID remoto" }
        val (personas, items, pasos) = db.withTransaction {
            Triple(dao.observarParticipantes(r.id).first(), dao.observarItems(r.id).first(), dao.observarPasos(r.id).first())
        }
        val (catalogo, centros) = coroutineScope {
            val buzos = async { api.buzos() }
            val centros = async { api.centros() }
            buzos.await() to centros.await()
        }
        val ids = personas.associate {
            p -> p.id to (catalogo.singleOrNull { it.nombre == p.nombre && it.empresa == r.empresaBuceo }?.id ?: error("Buzo ${p.nombre} no está en catálogo del servidor"))
        }
        val personasDto = personas.map {
            p -> PersonaRemota(ids.getValue(p.id), p.funcion.name, p.saludRegistrada, p.temperatura, p.sistolica,
                p.diastolica, p.saturacion, p.pulso, p.glicemia, p.sintomas, p.malDescanso, p.medicamentos,
                p.halito)
        }
        val itemsBase = items.map {
            i -> ItemRemoto(i.participanteId?.let { ids.getValue(it) }, i.nombre, i.estado.name, i.observacion,
                null)
        }
        val centro = centros.singleOrNull { it.nombre == r.centro } ?: error("Centro no registrado en servidor")
        val plan = if (r.asistente.isBlank()) null else PlanRemoto(r.asistente, r.tiempoPrevisto, r.tablaReferencia,
            r.referenciaPlan, r.planRevisado, r.confirmacionesAst.split("\n").filter { it.isNotBlank() },
            r.limiteReferencia)
        val base = DatosRemotos(centro.id, r.empresaBuceo, r.supervisorBuceo, r.profundidad, r.tipoFaena,
            r.astEntiende, r.astPermisos, pasos.map {
            PasoRemoto(it.descripcion, it.medidaControl, it.riesgo.ifBlank { null })
            }, personasDto, itemsBase, plan)
        val consulta = api.faena(id)
        var remota = when {
            consulta.isSuccessful -> consulta.body() ?: error("Respuesta vacía")
            consulta.code() == 404 && r.syncEstado == "PENDIENTE" -> api.crear(CrearRemoto(id, base))
            else -> throw HttpException(consulta)
        }
        require(remota.supervisor == owner) { "Conflicto de responsable" }
        if (r.syncEstado == "POST_PENDIENTE") {
            require(remota.cerrado && remota.evaluacion?.aprobado == true) { "No hay aprobación del servidor" }
            val post = personas.flatMap { p ->
                cl.aquacheck.util.BitacoraLocal.leer(p, r.postObservacion).map { it.copy(buzoId = ids.getValue(p.id)) }
            }
            remota = api.post(id, PostRemoto(remota.version, post, r.postObservacion))
            require(remota.bitacoras == post) { "Conflicto de bitácora: revisar servidor" }
            dao.actualizar(r.copy(syncEstado = "SINCRONIZADO", syncMensaje = "Bitácora sincronizada", faseOperacion = remota.estadoRevision ?: "FINALIZADA"))
            return
        }
        require(remota.datos.copy(items = remota.datos.items.map { it.copy(evidenciaId = null) }) == base) {
            "Conflicto: datos remotos diferentes; no se sobrescribieron"
        }
        if (!remota.cerrado) {
            if (remota.evaluacion != null) {
                bloquear(r, remota.evaluacion!!, remota.estadoRevision);
                return
            }
            dao.estadoSync(r.id, r.syncEstado, "Enviando evidencias al servidor…")
            val fotosExistentes = api.evidencias(id).map { it.id }.toSet()
            suspend fun subir(uri: String, nombre: String, itemId: Long?, buzoId: Long?, equipo: String?): String? {
                if (uri.isBlank()) return null
                val f = File(Almacenamiento.rutaDe(uri) ?: error("Ruta de foto inválida"))
                require(f.isFile) { "Falta archivo: $nombre" }
                val fotoId = UUID.nameUUIDFromBytes("$id|$nombre|$itemId|${f.name}".toByteArray()).toString()
                if (fotoId !in fotosExistentes) api.foto(id, fotoId, equipo, nombre, buzoId, MultipartBody.Part.createFormData("archivo",
                        f.name, f.asRequestBody("image/jpeg".toMediaType())))
                return fotoId
            }
            val equipos = mapOf(
                "Maleta de suministro de aire (evidencia)" to "MALETA",
                "Maleta de suministro de aire" to "MALETA",
                "Filtros del compresor (evidencia)" to "FILTROS",
                "Filtros del compresor" to "FILTROS",
                "Aletas (evidencia)" to "ALETAS",
                "Aletas" to "ALETAS",
                "Dispositivo Census (evidencia)" to "CENSUS",
                "Dispositivo Census" to "CENSUS"
            )
            // Solapar transferencias sin saturar el servidor. El backend serializa la escritura de una misma faena.
            val limite = Semaphore(3)
            val conFotos = coroutineScope {
                val individuales = items.mapIndexed { idx, i -> async {
                    itemsBase[idx].copy(evidenciaId = limite.withPermit {
                        subir(i.fotoUri, i.nombre, i.id, itemsBase[idx].participanteId, equipos[i.nombre])
                    })
                } }
                val generales = listOf(r.fotoEquipo to "Equipo de buceo", r.fotoBuzos to "Buzos equipados", r.fotoCheck to "Check pre-buceo firmado").map { (uri, nombre) -> async {
                    limite.withPermit { subir(uri, nombre, null, null, null) }
                } }
                individuales.awaitAll().also { generales.awaitAll() }
            }
            dao.estadoSync(r.id, r.syncEstado, "Verificando pre-chequeo en el servidor…")
            val final = base.copy(items = conFotos)
            if (remota.datos != final) remota = api.editar(id, ActualizarRemoto(remota.version, final))
            val cierre = api.cerrar(id, CerrarRemoto(remota.version))
            if (!cierre.isSuccessful && cierre.code() != 409) throw HttpException(cierre)
             
            val actual = api.faena(id)
            if (!actual.isSuccessful) throw HttpException(actual)
            remota = actual.body() ?: error("Respuesta vacía")
        }
        val e = remota.evaluacion ?: error("Conflicto: cierre sin resultado")
        if (remota.cerrado && e.aprobado && e.resultado == "CUMPLE") {
            val sello = remota.cierre?.let {
                java.time.Instant.parse(it).atZone(java.time.ZoneId.systemDefault())
            } ?: error("El servidor no devolvió fecha de cierre")
            val fecha = sello.format(Reglas.FORMATO_FECHA)
            val hora = sello.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            db.withTransaction {
                dao.actualizar(r.copy(resultado = cl.aquacheck.model.Resultado.CUMPLE, cerrado = true, faseOperacion = remota.estadoRevision.orEmpty(),
                        cierreFecha = fecha, cierreHora = hora, syncEstado = "SINCRONIZADO", syncMensaje = "Validado por servidor"))
            }
        } else bloquear(r, e, remota.estadoRevision)
    }
    private fun estadoPendiente(e: EvaluacionRemota, revision: String?) = when {
        revision == "RECHAZADA" -> "RECHAZADA";
        e.aprobado -> "POR_AUTORIZAR";
        else -> "BLOQUEADO"
    }
    private fun mensajePendiente(e: EvaluacionRemota, revision: String?) = when {
        revision == "RECHAZADA" -> "Rechazada por el jefe de centro";
        e.aprobado -> "Pendiente de autorización del jefe de centro";
        else -> e.motivos.joinToString("\n")
    }
    private suspend fun bloquear(r: PreChequeo, e: EvaluacionRemota, revision:String?) {
        dao.actualizar(r.copy(resultado = Resultado.valueOf(e.resultado), cerrado = false, faseOperacion = revision.orEmpty(), syncEstado = estadoPendiente(e,
                revision), syncMensaje = mensajePendiente(e, revision)))
    }
}
