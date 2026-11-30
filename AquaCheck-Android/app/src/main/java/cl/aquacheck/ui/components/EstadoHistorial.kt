package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.AzulOceano
import java.text.DateFormat
import java.util.Date

@Composable
fun EstadoHistorial(actualizado: Long?, cache: Boolean, cargando: Boolean) {
    val fecha = actualizado?.let {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Sync, null, tint = if (cache) Ambar else AzulOceano, modifier = Modifier.size(18.dp))
        Text(when {
            cargando -> "Actualizando historial…";
            cache && fecha != null -> "Copia local · $fecha";
            fecha != null -> "Última actualización · $fecha";
            else -> "Historial local · Sin actualización del servidor"
            }, style = MaterialTheme.typography.labelSmall, color = if (cache) Ambar else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
