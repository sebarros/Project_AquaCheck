package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.aquacheck.data.remote.AlertaRemota

fun alertasPendientes(alertas: List<AlertaRemota>) = alertas.count { it.estado == "PENDIENTE" }

@androidx.compose.runtime.Composable
fun BotonNotificaciones(alertas: List<AlertaRemota>, onClick: () -> Unit) {
    val pendientes = alertasPendientes(alertas)
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (pendientes > 0) Badge { Text(if (pendientes > 99) "99+" else pendientes.toString()) } }) {
            Icon(Icons.Default.Notifications, contentDescription = "Notificaciones")
        }
    }
}

@androidx.compose.runtime.Composable
fun NotificacionesScreen(
    titulo: String,
    alertas: List<AlertaRemota>,
    desdeCache: Boolean,
    onActualizar: () -> Unit,
    onAbrir: (String) -> Unit,
    onVolver: () -> Unit
) {
    Scaffold(topBar = { AquaTopBar(titulo, onVolver = onVolver, acciones = {
        IconButton(onClick = onActualizar) { Icon(Icons.Default.Notifications, contentDescription = "Notificaciones") }
    }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AquaCard {
                    Text("Bandeja de notificaciones", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (desdeCache) "Mostrando la última copia disponible. Actualiza con conexión para obtener los últimos cambios."
                        else "Revisa alertas, observaciones y accesos rápidos a las faenas que requieren atención.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (alertas.isEmpty()) {
                item {
                    EstadoVacio(
                        Icons.Outlined.Description,
                        "Sin notificaciones",
                        "Cuando existan alertas o solicitudes de revisión aparecerán aquí."
                    )
                }
            } else {
                items(alertas.sortedByDescending { it.fecha }, key = { it.id }) { alerta ->
                    AquaCard(modifier = Modifier.fillMaxWidth(), onClick = { alerta.faenaId?.let(onAbrir) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(alerta.motivo, style = MaterialTheme.typography.titleMedium)
                            Text(alerta.fecha.replace('T', ' ').take(16), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Insignia(if (alerta.estado == "PENDIENTE") "Pendiente" else "Revisada", if (alerta.estado == "PENDIENTE") cl.aquacheck.ui.theme.Ambar else cl.aquacheck.ui.theme.Verde)
                            alerta.faenaId?.let {
                                Text("Toca la tarjeta para abrir la faena relacionada.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
