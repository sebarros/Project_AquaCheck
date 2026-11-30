package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.aquacheck.data.remote.AlertaRemota

@Composable
fun Notificaciones(alertas: List<AlertaRemota>, desdeCache: Boolean, actualizar: () -> Unit, abrir: (String) -> Unit) {
    var mostrar by remember { mutableStateOf(false) }
    val pendientes = alertas.count { it.estado == "PENDIENTE" }
    IconButton(onClick = { mostrar = true; actualizar() }) {
        BadgedBox(badge = { if (pendientes > 0) Badge { Text(if (pendientes > 99) "99+" else pendientes.toString()) } }) {
            Icon(Icons.Default.Notifications, "Notificaciones")
        }
    }
    if (mostrar) AlertDialog(onDismissRequest = { mostrar = false }, title = { Text("Notificaciones") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (desdeCache) Text("Copia local · Actualiza con conexión", style = MaterialTheme.typography.labelMedium)
            if (alertas.isEmpty()) Text("No hay notificaciones disponibles")
            LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(alertas.sortedByDescending { it.fecha }, key = { it.id }) { a ->
                    AquaCard(espacio = 4.dp) {
                        Text(a.motivo, style = MaterialTheme.typography.titleSmall)
                        Text(a.fecha.replace('T',' ').take(16), style = MaterialTheme.typography.bodySmall)
                        Text(if (a.estado == "PENDIENTE") "Pendiente" else "Revisada", style = MaterialTheme.typography.labelSmall)
                        a.faenaId?.let { id -> TextButton(onClick = { mostrar = false; abrir(id) }) { Text("Ver faena") } }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { mostrar = false }) { Text("Cerrar") } }, dismissButton = { TextButton(onClick = actualizar) { Text("Actualizar") } })
}
