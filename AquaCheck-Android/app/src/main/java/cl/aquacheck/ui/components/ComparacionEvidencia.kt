package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.EvidenciaRemota
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ComparacionEvidencia(id: String, cache: List<EvidenciaRemota> = emptyList()) {
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val api = app.sesionRepository.actual()?.second
    var fotos by remember(id) { mutableStateOf<List<EvidenciaRemota>>(cache) }
    var seleccion by remember(id) { mutableStateOf<EvidenciaRemota?>(null) }
    var actual by remember(id) { mutableStateOf<ByteArray?>(null) }
    var referencia by remember(id) { mutableStateOf<ByteArray?>(null) }
    var mensaje by remember(id) { mutableStateOf("Consultando evidencias…") }
    LaunchedEffect(id) {
        try {
            fotos = api?.evidencias(id).orEmpty();
            mensaje = if (fotos.isEmpty()) "Aún no hay evidencias sincronizadas" else "Selecciona una evidencia"
        }
        catch (e: CancellationException) { throw e } catch (e: Exception) {
            mensaje = if (fotos.isNotEmpty()) "Metadatos guardados · Las imágenes requieren conexión" else "No se pudo consultar el servidor"
        }
    }
    LaunchedEffect(seleccion) {
        actual = null;
        referencia = null
        val f = seleccion ?: return@LaunchedEffect
        try {
            actual = withContext(Dispatchers.IO) { api?.archivo(id, f.id)?.use { it.bytes() } }
            if (f.referenciaId != null) referencia = withContext(Dispatchers.IO) { api?.referencia(id,
                    f.id)?.use { it.bytes() } }
            mensaje = if (f.referenciaId == null) "Primera evidencia; se usará como referencia futura" else "Comparación con inspección anterior"
        } catch (e: CancellationException) { throw e } catch (e: Exception) { mensaje = "No se pudieron recuperar las fotografías" }
    }
    AquaCard {
        Text("Comparación con línea base", style = MaterialTheme.typography.titleMedium)
        fotos.forEach {
            f -> TextButton(onClick = { seleccion = f }) { Text(f.nombreItem ?: f.equipo ?: "Fotografía") }
        }
        Text(mensaje, style = MaterialTheme.typography.bodySmall)
        seleccion?.let {
            f ->
            Text("Registro: ${f.fecha}", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Actual");
                    actual?.let {
                        AsyncImage(model = it, contentDescription = "Evidencia actual", modifier = Modifier.fillMaxWidth().height(120.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Anterior");
                    referencia?.let {
                        AsyncImage(model = it, contentDescription = "Evidencia de referencia", modifier = Modifier.fillMaxWidth().height(120.dp))
                    }
                }
            }
        }
    }
}
