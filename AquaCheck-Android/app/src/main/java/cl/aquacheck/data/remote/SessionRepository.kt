package cl.aquacheck.data.remote

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.aquacheck.model.Usuario
import kotlinx.coroutines.flow.map

private val Context.preferencias by preferencesDataStore("aquacheck_settings")
class SessionRepository(private val context: Context) {
    private val claveUsuario = stringPreferencesKey("ultimo_usuario")
    val ultimoUsuario = context.preferencias.data.map { it[claveUsuario].orEmpty() }
    private val segura = SesionSegura(context)
    @Volatile private var activa: Pair<Usuario, AquaApi>? = null
    fun actual() = activa
    suspend fun login(usuario: String, clave: String): Usuario {
        val api = ApiFactory.crear(usuario, clave)
        val remota = api.sesion()
        require(remota.rol != cl.aquacheck.model.Rol.ADMIN) { "Administrador: utiliza el panel web" }
        val u = Usuario(remota.nombre, remota.usuario, "", remota.rol, remota.centroId?.toLongOrNull())
        context.preferencias.edit { it[claveUsuario] = u.usuario }
        try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                segura.guardar(SesionSegura.Sobre(u, clave, System.currentTimeMillis()))
            }
        } catch (e:kotlinx.coroutines.CancellationException) { throw e } catch (e:Exception) { segura.borrar() }
        activa = u to api
        return u
    }
    suspend fun restaurar(): Usuario? {
        val s = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { segura.leer() } ?: return null
        if (s.usuario.rol == cl.aquacheck.model.Rol.ADMIN) { salir();
            return null }
        if (SyncTrabajo.red(context)) {
            try { return login(s.usuario.usuario, s.clave) } catch (e:kotlinx.coroutines.CancellationException) { throw e } catch (e:retrofit2.HttpException) {
                if (e.code() == 401 || e.code() == 403) { salir();
                    return null };
                if (e.code()<500)return null
            } catch (e:java.io.IOException) {} catch (e:Exception) { return null }
        }
        activa = s.usuario to ApiFactory.crear(s.usuario.usuario, s.clave)
        return s.usuario
    }
    fun salir() {
        activa = null;
        segura.borrar()
    }
}
