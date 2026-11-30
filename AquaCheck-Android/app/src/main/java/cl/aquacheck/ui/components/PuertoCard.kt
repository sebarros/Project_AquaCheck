package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.time.Instant

@Composable
fun PuertoCard(centro: String, centroId: Long? = null, editable: Boolean = false) {
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val api = app.sesionRepository.actual()?.second
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var puerto by remember(centro, centroId) { mutableStateOf<PuertoRemoto?>(null) }
    var id by remember(centro, centroId) { mutableStateOf(centroId) }
    var estado by remember(centro, centroId) { mutableStateOf("Pendiente de verificar") }
    var motivo by remember(centro, centroId) { mutableStateOf("") }
    var mensaje by remember(centro, centroId) { mutableStateOf("") }
    var ocupado by remember(centro, centroId) { mutableStateOf(false) }
    val estados = mapOf(
        "Pendiente de verificar" to "DESCONOCIDO",
        "Sin restricción aplicable" to "SIN_RESTRICCION",
        "Restricción aplicable" to "RESTRINGIDO"
    )

    suspend fun cargar() {
        ocupado = true
        try {
            if (api == null) error("Sin sesión disponible")
            id = centroId ?: api.centros().firstOrNull { it.nombre == centro }?.id
            puerto = id?.let { api.puerto(it) }
            mensaje = if (puerto == null) "Sin verificación disponible" else ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            puerto = null
            mensaje = "No se pudo consultar el registro. Reintenta con conexión."
        } finally {
            ocupado = false
        }
    }

    LaunchedEffect(centro, centroId) { cargar() }
    AquaCard(espacio = 12.dp) {
        Text("Comprobación portuaria para autorizar", style = MaterialTheme.typography.titleMedium)
        val ahora = Instant.now()
        val vigente = runCatching {
            puerto?.fecha?.let { Instant.parse(it) }?.let {
                !it.isAfter(ahora) && it.plusSeconds(14400).isAfter(ahora)
            } == true
        }.getOrDefault(false)
        val sinRestriccion = vigente && puerto?.estado == "SIN_RESTRICCION"
        val restringido = vigente && puerto?.estado == "RESTRINGIDO"
        val etiqueta = when {
            sinRestriccion -> "Sin restricción registrada"
            restringido -> "Restricción registrada"
            else -> "Pendiente de verificación"
        }
        Surface(
            color = if (sinRestriccion) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(etiqueta, style = MaterialTheme.typography.titleSmall)
                Text(if (sinRestriccion) "Verificación manual vigente" else "Autorización interna bloqueada",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        puerto?.let {
            Text(it.motivo, style = MaterialTheme.typography.bodyMedium)
            Text(listOfNotNull(it.responsable, it.fecha).joinToString(" · "), style = MaterialTheme.typography.labelSmall)
        }
        Text("Registro manual basado en SITPORT. No es una consulta automática ni sustituye la información oficial.",
            style = MaterialTheme.typography.bodySmall)
        BotonSecundario("Consultar SITPORT", onClick = {
            uri.openUri("https://sitport.directemar.cl/#/general")
            })
        TextButton(onClick = { scope.launch { cargar() } }, enabled = !ocupado) { Text("Actualizar registro") }
        if (editable) {
            HorizontalDivider()
            Text("Confirmar consulta oficial", style = MaterialTheme.typography.titleSmall)
            Selector("Estado consultado", estados.keys.toList(), estado, { estado = it })
            CampoTexto(motivo, { motivo = it.take(1000) }, "Referencia y observación", lineas = 2)
            BotonPrimario("Guardar verificación", onClick = {
                scope.launch {
                    ocupado = true
                    try {
                        val servicio = requireNotNull(api)
                        puerto = servicio.cambiarPuerto(requireNotNull(id), CambioPuerto(estados.getValue(estado),
                                motivo.trim()))
                        mensaje = "Verificación registrada"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        mensaje = "No se pudo registrar la verificación"
                    } finally {
                        ocupado = false
                    }
                }
                }, habilitado = !ocupado && id != null && motivo.trim().length >= 8)
        }
        if (ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (mensaje.isNotBlank()) Text(mensaje, style = MaterialTheme.typography.bodySmall)
    }
}
