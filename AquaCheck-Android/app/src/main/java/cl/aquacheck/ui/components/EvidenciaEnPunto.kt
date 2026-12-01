package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.aquacheck.AquaCheckApp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun EvidenciaEnPunto(faenaId: String, fotoId: String, tieneReferencia: Boolean) {
    val api = (LocalContext.current.applicationContext as AquaCheckApp).sesionRepository.actual()?.second
    var abierta by remember(faenaId, fotoId) { mutableStateOf(false) }
    var actual by remember(faenaId, fotoId) { mutableStateOf<ByteArray?>(null) }
    var referencia by remember(faenaId, fotoId) { mutableStateOf<ByteArray?>(null) }
    var mensaje by remember(faenaId, fotoId) { mutableStateOf("") }
    LaunchedEffect(abierta, faenaId, fotoId) {
        if (abierta) {
            mensaje = "Cargando fotografía…"
            try {
                actual = withContext(Dispatchers.IO) { api?.archivo(faenaId, fotoId)?.use { it.bytes() } }
                mensaje = if (actual == null) "Fotografía no disponible" else ""
                if (tieneReferencia) {
                    referencia = withContext(Dispatchers.IO) { api?.referencia(faenaId, fotoId)?.use { it.bytes() } }
                    if (referencia == null) mensaje = "Referencia histórica no disponible"
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mensaje = "No se pudo cargar la fotografía. Comprueba la conexión y vuelve a abrirla." }
        } else { actual = null; referencia = null }
    }
    TextButton(onClick = { abierta = !abierta }) { Text(if (abierta) "Ocultar fotografía" else "Ver fotografía") }
    if (abierta) {
        if (mensaje.isNotBlank()) Text(mensaje, style = MaterialTheme.typography.bodySmall)
        actual?.let { Text("Evidencia registrada", style = MaterialTheme.typography.labelMedium); AsyncImage(it, "Evidencia registrada", Modifier.fillMaxWidth().height(180.dp)) }
        referencia?.let { Text("Referencia histórica", style = MaterialTheme.typography.labelMedium); AsyncImage(it, "Referencia histórica", Modifier.fillMaxWidth().height(180.dp)) }
    }
}
