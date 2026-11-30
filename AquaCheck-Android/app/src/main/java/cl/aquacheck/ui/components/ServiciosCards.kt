package cl.aquacheck.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EstadoConexion() {
    val context = LocalContext.current
    var online by remember { mutableStateOf(SyncTrabajo.red(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            online = SyncTrabajo.red(context);
            delay(2000)
        }
    }
    if (!online) Text("Modo offline · Los registros quedan pendientes", color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.labelMedium)
}

@Composable
fun MarineCard(centro: String, integrado: Boolean = false) {
    var datos by remember(centro) { mutableStateOf<MarineCurrent?>(null) }
    var estado by remember(centro) { mutableStateOf("Consultando…") }
    val repo = remember { MarineRepository() }
    LaunchedEffect(centro) {
        if (centro.isNotBlank()) try {
            datos = repo.consultar(centro);
            estado = "Sin datos disponibles"
        } catch (e: CancellationException) { throw e } catch (e: Exception) { estado = "Sin conexión al servicio marítimo" }
    }
    if (centro.isNotBlank()) {
        val contenido: @Composable () -> Unit = {
            Text("Contexto marítimo · Open-Meteo", style = MaterialTheme.typography.titleSmall)
            val d = datos
            if (d == null) Text(estado) else {
                Text("Oleaje: ${d.wave_height?.let { "$it m" } ?: "Sin dato"} · Dirección: ${d.wave_direction?.let { "$it°" } ?: "Sin dato"} · Período: ${d.wave_period?.let { "$it s" } ?: "Sin dato"}")
                Text(d.time.orEmpty(), style = MaterialTheme.typography.labelSmall)
            }
            Text("Punto costero aproximado. Solo informativo; no autoriza faenas.", style = MaterialTheme.typography.bodySmall)
        }
        if (integrado) contenido() else AquaCard { contenido() }
    }
}

@Composable
fun AlertasCard() {
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val scope = rememberCoroutineScope()
    var alertas by remember { mutableStateOf<List<AlertaRemota>>(emptyList()) }
    var estado by remember { mutableStateOf("Consultando…") }
    var expandido by remember { mutableStateOf(false) }
    suspend fun cargar() {
        try {
            alertas = app.sesionRepository.actual()?.second?.alertas() ?: emptyList();
            estado = if (alertas.isEmpty()) "Sin alertas" else "${alertas.count { it.estado == "PENDIENTE" }} pendientes"
        }
        catch (e: CancellationException) { throw e } catch (e: Exception) { estado = "No se pudieron consultar las alertas" }
    }
    LaunchedEffect(Unit) { cargar() }
    AquaCard {
        Text("Alertas del jefe de centro", style = MaterialTheme.typography.titleMedium)
        Text(estado)
        TextButton(onClick = {
            expandido = !expandido;
            if (expandido) scope.launch { cargar() }
            }) { Text(if (expandido) "Ocultar" else "Ver alertas") }
        if (expandido) alertas.forEach {
            a ->
            HorizontalDivider()
            Text(a.motivo, style = MaterialTheme.typography.bodyMedium)
            Text("${a.fecha} · ${a.estado}", style = MaterialTheme.typography.labelSmall)
            if (a.estado == "PENDIENTE") TextButton(onClick = {
                scope.launch {
                    try {
                        app.sesionRepository.actual()?.second?.revisar(a.id);
                        cargar()
                    } catch (e: CancellationException) { throw e } catch (e: Exception) { estado = "No se pudo registrar revisión" }
                }
                }) { Text("Marcar revisada") }
        }
    }
}

@Composable
fun OleajeInicio(centros: List<String>) {
    val opciones = centros.distinct()
    var seleccionado by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val centro = seleccionado.takeIf { it in opciones } ?: opciones.firstOrNull().orEmpty()
    if (centro.isNotBlank()) {
        AquaCard(espacio = 8.dp) {
            Text("Condiciones marítimas", style = MaterialTheme.typography.titleMedium)
            if (opciones.size > 1) Selector("Centro", opciones, centro, { seleccionado = it })
            else Text(centro, style = MaterialTheme.typography.bodySmall)
            MarineCard(centro, integrado = true)
        }
    } else AquaCard { Text("Oleaje · selecciona un centro disponible al sincronizar.") }
}
