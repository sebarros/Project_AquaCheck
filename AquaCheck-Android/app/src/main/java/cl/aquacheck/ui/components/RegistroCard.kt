package cl.aquacheck.ui.components

 

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.AzulOceano
import cl.aquacheck.ui.theme.Verde




@Composable
fun RegistroCard(registro: PreChequeo, onClick: () -> Unit, modifier: Modifier = Modifier, aviso: String? = null) {
    AquaCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(0.dp), espacio = 0.dp) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
             
            Box(Modifier.width(5.dp).fillMaxHeight().background(if (aviso != null) Ambar else registro.colorEstado()))
            Row(
                Modifier.weight(1f).padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        registro.centro,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Person, null, Modifier.height(14.dp).width(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(registro.buzo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Schedule, null, Modifier.height(14.dp).width(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${registro.fecha} · ${registro.hora}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    when {
                        registro.syncEstado in listOf("PENDIENTE", "POST_PENDIENTE") -> Insignia("Pendiente de sincronizar", Ambar)
                        registro.syncEstado == "POR_AUTORIZAR" -> Insignia("Pendiente de autorización", Ambar)
                        registro.syncEstado == "RECHAZADA" -> Insignia("Rechazada por jefe", MaterialTheme.colorScheme.error)
                        registro.syncEstado == "LEGADO" -> Insignia("Sin validar en servidor", Ambar)
                        registro.syncEstado == "ERROR" -> Insignia("Error de sincronización", Ambar)
                        registro.postCompletado && registro.syncEstado == "SINCRONIZADO" -> Insignia(cl.aquacheck.util.EstadoFaena.etiqueta(registro), if (registro.faseOperacion == "FINALIZADA_CON_ALERTAS") Ambar else Verde)
                        aviso != null -> Insignia(aviso, Ambar)
                        registro.cerrado -> Insignia(cl.aquacheck.util.EstadoFaena.etiqueta(registro), AzulOceano)
                        registro.resultado != null -> Insignia(registro.resultado.etiqueta, registro.resultado.color())
                        else -> Insignia("En proceso", Color(0xFF5B6B7F))
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}
