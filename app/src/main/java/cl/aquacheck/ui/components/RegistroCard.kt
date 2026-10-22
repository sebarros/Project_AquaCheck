package cl.aquacheck.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.ui.theme.Gris

@Composable
fun RegistroCard(registro: PreChequeo, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(registro.centro, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Buzo: ${registro.buzo}", style = MaterialTheme.typography.bodyMedium)
                Text("${registro.fecha} · ${registro.hora}", style = MaterialTheme.typography.bodySmall, color = Gris)
            }
            if (registro.resultado != null) Insignia(registro.resultado.etiqueta, registro.resultado.color()) else Insignia("En proceso", Gris)
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Gris)
        }
    }
}

@Composable
fun BarraInferior(seleccion: Int, onInicio: () -> Unit, onHistorial: () -> Unit) {
    NavigationBar {
        NavigationBarItem(seleccion == 0, onInicio, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Inicio") })
        NavigationBarItem(seleccion == 1, onHistorial, icon = { Icon(Icons.Default.History, null) }, label = { Text("Historial") })
    }
}
