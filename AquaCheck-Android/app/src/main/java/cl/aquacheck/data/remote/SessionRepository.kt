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
    @Volatile private var activa: Pair<Usuario, AquaApi>? = null
    fun actual() = activa
    suspend fun login(usuario: String, clave: String): Usuario {
        val api = ApiFactory.crear(usuario, clave)
        val remota = api.sesion()
        val u = Usuario(remota.nombre, remota.usuario, "", remota.rol)
        context.preferencias.edit { it[claveUsuario] = u.usuario }
        activa = u to api
        return u
    }
    fun salir() { activa = null }
}
