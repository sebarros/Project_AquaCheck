package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.CentroRemoto
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario
import kotlinx.coroutines.CancellationException

@Composable
fun PuertosScreen(usuario: Usuario, onVolver: () -> Unit) {
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val jefe = usuario.rol == Rol.JEFE_CENTRO
    var centros by remember(usuario.usuario) { mutableStateOf<List<CentroRemoto>>(emptyList()) }
    var seleccionado by rememberSaveable(usuario.usuario) { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var recarga by remember { mutableStateOf(0) }
    LaunchedEffect(usuario.usuario, recarga) {
        try {
            val datos = requireNotNull(app.sesionRepository.actual()?.second).centros()
            centros = datos.filter { !jefe || it.id == usuario.centroId }
            if (centros.none { it.nombre == seleccionado }) seleccionado = centros.firstOrNull()?.nombre.orEmpty()
            mensaje = if (centros.isEmpty()) "No hay centros disponibles" else ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            centros = emptyList()
            mensaje = "No se pudieron consultar los centros. Revisa tu conexión."
        }
    }
    Scaffold(topBar = { AquaTopBar("Consultar puerto", onVolver) }) {
        padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EstadoConexion()
            SeccionTitulo("Situación portuaria", "Consulta y registro de restricciones por centro")
            if (centros.isNotEmpty()) {
                AquaCard {
                    if (jefe) DatoFila("Centro asignado", seleccionado)
                    else Selector("Centro", centros.map { it.nombre }, seleccionado, { seleccionado = it })
                }
                centros.firstOrNull { it.nombre == seleccionado }?.let {
                    centro ->
                    key(centro.id) { PuertoCard(centro.nombre, centro.id, jefe) }
                    MarineCard(centro.nombre)
                }
            } else {
                AquaCard {
                    Text(mensaje.ifBlank { "Consultando centros…" })
                    TextButton(onClick = { recarga++ }) { Text("Reintentar") }
                }
            }
        }
    }
}
