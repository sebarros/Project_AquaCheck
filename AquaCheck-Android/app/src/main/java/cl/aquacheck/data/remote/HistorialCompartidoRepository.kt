package cl.aquacheck.data.remote

import cl.aquacheck.data.local.HistorialCache
import cl.aquacheck.data.local.HistorialCacheDao
import cl.aquacheck.model.Usuario
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

data class CopiaHistorial<T>(val datos: T, val actualizado: Long, val desdeCache: Boolean)

fun ambitoHistorial(u: Usuario) = "${u.usuario}|${u.rol.name}|${u.centroId ?: "-"}"

class HistorialCompartidoRepository(private val dao: HistorialCacheDao, private val gson: Gson = Gson()) {
    private val mutex = Mutex()
    private suspend fun <T : Any> leer(ambito: String, clave: String, tipo: Class<T>): CopiaHistorial<T>? {
        val fila = dao.obtener(ambito, clave) ?: return null
        return CopiaHistorial(gson.fromJson(fila.json, tipo), fila.actualizado, true)
    }
    suspend fun cache(u: Usuario): CopiaHistorial<BandejaRemota>? = mutex.withLock {
        leer(ambitoHistorial(u), "bandeja", BandejaRemota::class.java)
    }
    suspend fun actualizar(u: Usuario, api: AquaApi): CopiaHistorial<BandejaRemota> = mutex.withLock {
        obtener(ambitoHistorial(u), "bandeja", BandejaRemota::class.java) {
            coroutineScope {
                val catalogo = async { api.buzos() }
                val bandeja = RevisionRepository(api).cargar()
                bandeja.copy(buzos = catalogo.await())
            }
        }
    }
    // En las consultas automáticas no se vuelve a descargar el catálogo completo.
    suspend fun novedades(u: Usuario, api: AquaApi): CopiaHistorial<BandejaRemota> = mutex.withLock {
        val ambito = ambitoHistorial(u)
        val previa = leer(ambito, "bandeja", BandejaRemota::class.java)
        obtener(ambito, "bandeja", BandejaRemota::class.java) {
            if (previa != null) RevisionRepository(api).novedades(previa.datos)
            else coroutineScope {
                val buzos = async { api.buzos() }
                RevisionRepository(api).cargar().copy(buzos = buzos.await())
            }
        }
    }
    suspend fun detalle(u: Usuario, api: AquaApi, id: String): CopiaHistorial<DetalleRemoto> = mutex.withLock {
        val ambito = ambitoHistorial(u)
        val bandeja = leer(ambito, "bandeja", BandejaRemota::class.java)
        if (bandeja != null && bandeja.datos.faenas.none { it.id == id }) {
             
            dao.eliminar(ambito, "detalle:$id")
        }
        try {
            obtener(ambito, "detalle:$id", DetalleRemoto::class.java) { RevisionRepository(api).detalle(id) }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            val temporal = e is IOException || e is HttpException && (e.code() >= 500 || e.code() == 429)
            if (!temporal) throw e
            val f = bandeja?.datos?.faenas?.firstOrNull { it.id == id } ?: throw e
            CopiaHistorial(DetalleRemoto(f, RevisionRemota("DETALLE_NO_DESCARGADO", emptyList()), emptyList()),
                requireNotNull(bandeja).actualizado, true)
        }
    }
    private suspend fun <T : Any> obtener(ambito: String, clave: String, tipo: Class<T>, red: suspend () -> T): CopiaHistorial<T> {
        try {
            val datos = red()
            val ahora = System.currentTimeMillis()
            dao.guardar(HistorialCache(ambito, clave, gson.toJson(datos), ahora))
            return CopiaHistorial(datos, ahora, false)
        } catch (e: CancellationException) { throw e }
        catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                dao.limpiar(ambito);
                throw e
            }
            if (e.code() == 404) {
                dao.eliminar(ambito, clave);
                throw e
            }
            if (e.code() < 500 && e.code() != 429) throw e
            return leer(ambito, clave, tipo) ?: throw e
        } catch (e: IOException) { return leer(ambito, clave, tipo) ?: throw e }
    }
}
