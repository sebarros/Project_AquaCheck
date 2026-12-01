package cl.aquacheck.data.remote

import cl.aquacheck.BuildConfig
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario
import okhttp3.Credentials
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.Retrofit
import retrofit2.Response
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class CentroRemoto(val id: Long, val nombre: String, val region: String? = null)
data class BuzoRemoto(val id: Long, val nombre: String, val empresa: String, val categoria: String, val edad: Int,
    val examenVigente: Boolean, val testEsfuerzo: Boolean, val notaEscuela: Int?, val restriccion: String?,
    val imc: Double?)
data class SesionRemota(val nombre: String, val usuario: String, val rol: Rol, val centroId: String? = null)
data class PersonaRemota(val buzoId: Long, val funcion: String, val saludRegistrada: Boolean, val temperatura: Double?,
    val sistolica: Int?, val diastolica: Int?, val saturacion: Int?, val pulso: Int?, val glicemia: Int?,
    val sintomas: Boolean, val malDescanso: Boolean, val medicamentos: Boolean, val halito: Boolean)
data class ItemRemoto(val participanteId: Long?, val nombre: String, val estado: String, val observacion: String,
    val evidenciaId: String?)
data class PasoRemoto(val descripcion: String, val medidaControl: String, val riesgo: String? = null)
data class PlanRemoto(val asistente: String, val tiempoPrevisto: Int, val tabla: String, val referencia: String,
    val revisada: Boolean, val confirmaciones: List<String>, val limiteReferencia: Int? = null)
data class PuertoRemoto(val centroId: Long, val estado: String, val motivo: String, val responsable: String?,
    val fecha: String?)
data class CambioPuerto(val estado: String, val motivo: String)
data class DecisionRemota(val version: Long, val accion: String, val comentario: String, val consultaPortuaria: String? = null)
data class DatosRemotos(val centroId: Long, val empresaBuceo: String, val supervisorBuceo: String, val profundidad: Int,
    val tipoFaena: String, val astEntiende: Boolean, val astPermisos: Boolean, val pasos: List<PasoRemoto>,
    val participantes: List<PersonaRemota>, val items: List<ItemRemoto>, val plan: PlanRemoto? = null)
data class CrearRemoto(val id: String, val datos: DatosRemotos)
data class ActualizarRemoto(val version: Long, val datos: DatosRemotos)
data class CerrarRemoto(val version: Long)
data class EvaluacionRemota(val resultado: String, val aprobado: Boolean, val motivos: List<String>)
data class FaenaRemota(val id: String, val version: Long, val datos: DatosRemotos, val supervisor: String,
    val cerrado: Boolean, val evaluacion: EvaluacionRemota?, val cierre: String?, val bitacoras: List<BitacoraRemota>,
    val creada: String? = null, val estadoRevision: String? = null)
data class BitacoraRemota(val buzoId: Long, val postProfundidad: Int?, val postTiempo: Int?, val postVelDescenso: Int?,
    val postVelAscenso: Int?, val postCondicion: String, val observaciones: String, val origen: String = "SIMULACION",
    val postSaturacion: Int? = null, val numero: Int? = null, val intervaloSuperficieMin: Int? = null)
data class PostRemoto(val version: Long, val bitacoras: List<BitacoraRemota>, val observacionSuperficie: String? = null)
data class EvidenciaRemota(val id: String, val faenaId: String, val equipo: String?, val nombreItem: String?,
    val fecha: String, val referenciaId: String?, val participanteId: Long? = null, val responsable: String? = null)
data class AlertaRemota(val id: String, val motivo: String, val fecha: String, val estado: String, val faenaId: String? = null)

data class EventoRevisionRemoto(val accion: String, val comentario: String, val fecha: String, val responsable: String)
data class RevisionRemota(val estado: String, val eventos: List<EventoRevisionRemoto>)
data class SolicitudRevisionRemota(val version: Long, val comentario: String)
data class CorreccionRemota(val version: Long, val items: List<ItemRemoto>, val comentario: String)

interface AquaApi {
    @GET("api/v1/puertos/{id}") suspend fun puerto(@Path("id") id: Long): PuertoRemoto
    @POST("api/v1/puertos/{id}") suspend fun cambiarPuerto(@Path("id") id: Long, @Body datos: CambioPuerto): PuertoRemoto
    @POST("api/v1/faenas/{id}/decision") suspend fun decidir(@Path("id") id: String, @Body datos: DecisionRemota): FaenaRemota
    @GET("api/v1/faenas/{id}/revision") suspend fun revision(@Path("id") id: String): RevisionRemota
    @POST("api/v1/faenas/{id}/revision") suspend fun solicitar(@Path("id") id: String, @Body solicitud: SolicitudRevisionRemota): RevisionRemota
    @POST("api/v1/faenas/{id}/correccion") suspend fun corregir(@Path("id") id: String, @Body correccion: CorreccionRemota): FaenaRemota
    @GET("api/v1/sesion") suspend fun sesion(): SesionRemota
    @GET("api/v1/centros") suspend fun centros(): List<CentroRemoto>
    @GET("api/v1/buzos") suspend fun buzos(): List<BuzoRemoto>
    @POST("api/v1/buzos") suspend fun crearBuzo(@Body buzo: BuzoRemoto): BuzoRemoto
    @PUT("api/v1/buzos/{id}") suspend fun editarBuzo(@Path("id") id: Long, @Body buzo: BuzoRemoto): BuzoRemoto
    @GET("api/v1/faenas/{id}") suspend fun faena(@Path("id") id: String): Response<FaenaRemota>
    @POST("api/v1/faenas") suspend fun crear(@Body datos: CrearRemoto): FaenaRemota
    @PUT("api/v1/faenas/{id}") suspend fun editar(@Path("id") id: String, @Body datos: ActualizarRemoto): FaenaRemota
    @POST("api/v1/faenas/{id}/cierre") suspend fun cerrar(@Path("id") id: String, @Body datos: CerrarRemoto): Response<EvaluacionRemota>
    @GET("api/v1/faenas/{id}/evidencias") suspend fun evidencias(@Path("id") id: String): List<EvidenciaRemota>
    @GET("api/v1/faenas/{id}/evidencias/{fotoId}/archivo") suspend fun archivo(@Path("id") id: String,
        @Path("fotoId") fotoId: String): okhttp3.ResponseBody
    @GET("api/v1/faenas/{id}/evidencias/{fotoId}/referencia") suspend fun referencia(@Path("id") id: String,
        @Path("fotoId") fotoId: String): okhttp3.ResponseBody
    @GET("api/v1/faenas") suspend fun faenas(): List<FaenaRemota>
    @Multipart @POST("api/v1/faenas/{id}/evidencias") suspend fun foto(@Path("id") id: String, @Query("evidenciaId") evidenciaId: String,
        @Query("equipo") equipo: String?, @Query("nombreItem") nombreItem: String, @Query("participanteId") participanteId: Long?,
        @Part archivo: MultipartBody.Part): EvidenciaRemota
    @POST("api/v1/faenas/{id}/inicio-operacion") suspend fun iniciarOperacion(@Path("id") id: String): FaenaRemota
    @POST("api/v1/faenas/{id}/fin-operacion") suspend fun terminarOperacion(@Path("id") id: String): FaenaRemota
    @POST("api/v1/faenas/{id}/bitacora") suspend fun post(@Path("id") id: String, @Body datos: PostRemoto): FaenaRemota
    @GET("api/v1/alertas") suspend fun alertas(): List<AlertaRemota>
    @PUT("api/v1/alertas/{id}/revision") suspend fun revisar(@Path("id") id: String): AlertaRemota
}

object ApiFactory {
    fun crear(usuario: String, clave: String): AquaApi {
        val url = BuildConfig.API_URL
        val catalogo = BuildConfig.CATALOGO_URL.toHttpUrl()
        require(BuildConfig.DEBUG || (url.startsWith("https://") && catalogo.isHttps)) { "La versión release requiere HTTPS" }
        val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false)
        .addInterceptor {
            chain ->
            val req = chain.request()
            val path = req.url.encodedPath
            val destino = if (path.startsWith("/api/v1/buzos") || path.startsWith("/api/v1/centros") || path == "/api/v1/sesion")
            req.url.newBuilder().scheme(catalogo.scheme).host(catalogo.host).port(catalogo.port).build() else req.url
            chain.proceed(req.newBuilder().url(destino).header("Authorization", Credentials.basic(usuario,
                    clave)).build())
        }.build()
        return Retrofit.Builder().baseUrl(url).client(client).addConverterFactory(GsonConverterFactory.create()).build().create(AquaApi::class.java)
    }
}
