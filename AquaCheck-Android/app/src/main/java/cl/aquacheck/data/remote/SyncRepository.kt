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
        WorkManager.getInstance(context).enqueueUniqueWork("aquacheck-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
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
        return if (app.syncRepository.sincronizar(usuario.usuario, api)) Result.success() else Result.retry()
    }
}

class SyncRepository(private val db: AquaCheckDatabase, private val context: Context) {
    private val dao = db.dao()
    suspend fun encolar(r: PreChequeo, owner: String): Boolean {
        if (r.syncOwner.isNotEmpty() && r.syncOwner != owner) return false
        val ok = dao.encolar(r.id, r.remotoId.ifBlank { UUID.randomUUID().toString() }, owner) == 1
        if (ok) SyncTrabajo.programar(context)
        return ok
    }
    suspend fun reintentar(id: Long, owner: String) { if (dao.reintentar(id,owner)==1) SyncTrabajo.programar(context) }
    suspend fun sincronizar(owner: String, api: AquaApi): Boolean {
        var reintentar = false
        for (r in dao.pendientes(owner)) {
            try { enviar(r, owner, api) }
            catch (e: CancellationException) { throw e }
            catch (e: IOException) { dao.estadoSync(r.id, r.syncEstado, "Pendiente de sincronizar: servidor no disponible"); reintentar = true }
            catch (e: HttpException) {
                val retry = e.code() >= 500 || e.code() == 429 || e.code() == 401
                dao.estadoSync(r.id, if (retry) r.syncEstado else "ERROR", "HTTP ${e.code()}: revisar servidor, sesión o conflicto")
                reintentar = reintentar || retry
            }
            catch (e: Exception) { dao.estadoSync(r.id, "ERROR", e.message ?: "Error de sincronización") }
        }
        return !reintentar
    }
    private suspend fun enviar(r: PreChequeo, owner: String, api: AquaApi) {
        val id = r.remotoId
        require(id.isNotBlank()) { "Falta ID remoto" }
        val (personas, items, pasos) = db.withTransaction { Triple(dao.observarParticipantes(r.id).first(), dao.observarItems(r.id).first(), dao.observarPasos(r.id).first()) }
        val catalogo = api.buzos()
        val ids = personas.associate { p -> p.id to (catalogo.singleOrNull { it.nombre == p.nombre && it.empresa == r.empresaBuceo }?.id ?: error("Buzo ${p.nombre} no está en catálogo del servidor")) }
        val personasDto = personas.map { p -> PersonaRemota(ids.getValue(p.id), p.funcion.name, p.saludRegistrada, p.temperatura, p.sistolica, p.diastolica, p.saturacion, p.pulso, p.glicemia, p.sintomas, p.malDescanso, p.medicamentos, p.halito) }
        val itemsBase = items.map { i -> ItemRemoto(i.participanteId?.let { ids.getValue(it) }, i.nombre, i.estado.name, i.observacion, null) }
        val centro = api.centros().singleOrNull { it.nombre == r.centro } ?: error("Centro no registrado en servidor")
        val base = DatosRemotos(centro.id, r.empresaBuceo, r.supervisorBuceo, r.profundidad, r.tipoFaena, r.astEntiende, r.astPermisos, pasos.map { PasoRemoto(it.descripcion,it.medidaControl) }, personasDto, itemsBase)
        val consulta = api.faena(id)
        var remota = when {
            consulta.isSuccessful -> consulta.body() ?: error("Respuesta vacía")
            consulta.code() == 404 && r.syncEstado == "PENDIENTE" -> api.crear(CrearRemoto(id, base))
            else -> throw HttpException(consulta)
        }
        require(remota.supervisor == owner) { "Conflicto de responsable" }
        if (r.syncEstado == "POST_PENDIENTE") {
            require(remota.cerrado && remota.evaluacion?.aprobado == true) { "No hay aprobación del servidor" }
            val post = personas.map { p -> BitacoraRemota(ids.getValue(p.id), p.postProfundidad,p.postTiempo,p.postVelDescenso,p.postVelAscenso,p.postCondicion,r.postObservacion) }
            if (remota.bitacoras.isEmpty()) remota = api.post(id,PostRemoto(remota.version,post))
            require(remota.bitacoras == post) { "Conflicto de bitácora: revisar servidor" }
            dao.estadoSync(r.id,"SINCRONIZADO", "Bitácora sincronizada")
            return
        }
        require(remota.datos.copy(items = remota.datos.items.map { it.copy(evidenciaId = null) }) == base) { "Conflicto: datos remotos diferentes; no se sobrescribieron" }
        if (!remota.cerrado) {
            if (remota.evaluacion?.aprobado == false) {
                bloquear(r, remota.evaluacion!!); return
            }
            val fotosExistentes = api.evidencias(id).map { it.id }.toSet()
            suspend fun subir(uri: String, nombre: String, itemId: Long?, buzoId: Long?, equipo: String?): String? {
                if (uri.isBlank()) return null
                val f = File(Almacenamiento.rutaDe(uri) ?: error("Ruta de foto inválida"))
                require(f.isFile) { "Falta archivo: $nombre" }
                val fotoId = UUID.nameUUIDFromBytes("$id|$nombre|$itemId|${f.name}".toByteArray()).toString()
                if (fotoId !in fotosExistentes) api.foto(id,fotoId,equipo,nombre,buzoId,MultipartBody.Part.createFormData("archivo",f.name,f.asRequestBody("image/jpeg".toMediaType())))
                return fotoId
            }
            val equipos = mapOf("Maleta de suministro de aire (evidencia)" to "MALETA", "Filtros del compresor (evidencia)" to "FILTROS", "Aletas (evidencia)" to "ALETAS", "Dispositivo Census (evidencia)" to "CENSUS")
            val conFotos = items.mapIndexed { idx, i -> itemsBase[idx].copy(evidenciaId = subir(i.fotoUri,i.nombre,i.id,itemsBase[idx].participanteId,equipos[i.nombre])) }
            subir(r.fotoEquipo,"Equipo de buceo",null,null,null)
            subir(r.fotoBuzos,"Buzos equipados",null,null,null)
            subir(r.fotoCheck,"Check pre-buceo firmado",null,null,null)
            val final = base.copy(items = conFotos)
            if (remota.datos != final) remota = api.editar(id,ActualizarRemoto(remota.version,final))
            val cierre = api.cerrar(id,CerrarRemoto(remota.version))
            if (!cierre.isSuccessful && cierre.code()!=409) throw HttpException(cierre)
            // Releer estado persistido, incluso si la respuesta del cierre fue un bloqueo.
            val actual = api.faena(id)
            if (!actual.isSuccessful) throw HttpException(actual)
            remota = actual.body() ?: error("Respuesta vacía")
        }
        val e = remota.evaluacion ?: error("Conflicto: cierre sin resultado")
        if (remota.cerrado && e.aprobado && e.resultado == "CUMPLE") {
            val sello = remota.cierre?.let { java.time.Instant.parse(it).atZone(java.time.ZoneId.systemDefault()) } ?: error("El servidor no devolvió fecha de cierre")
            val fecha = sello.format(Reglas.FORMATO_FECHA)
            val hora = sello.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            db.withTransaction { dao.actualizar(r.copy(resultado=cl.aquacheck.model.Resultado.CUMPLE,cerrado=true,cierreFecha=fecha,cierreHora=hora,syncEstado="SINCRONIZADO",syncMensaje="Validado por servidor")) }
        } else bloquear(r,e)
    }
    private suspend fun bloquear(r: PreChequeo,e: EvaluacionRemota) {
        dao.actualizar(r.copy(resultado=cl.aquacheck.model.Resultado.valueOf(e.resultado),cerrado=false,syncEstado="BLOQUEADO",syncMensaje=e.motivos.joinToString("\n")))
    }
}
