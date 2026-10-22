package cl.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import cl.aquacheck.ui.components.FlujoAqua
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.Usuario
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.util.DatosDemo
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun NuevoPreChequeoScreen(usuario: Usuario, onVolver: () -> Unit, onCreado: (Long) -> Unit, vm: PreChequeoViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var centro by rememberSaveable { mutableStateOf("") }
    var buzo by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf(Reglas.fechaHoy()) }
    var hora by rememberSaveable { mutableStateOf(Reglas.horaAhora()) }

    Scaffold(topBar = { AquaTopBar("Nueva faena", onVolver) }) { padding ->
        Column(Modifier.padding(padding).imePadding().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FlujoAqua(1, 4, "Datos de la faena")
            Text("Datos de la operación", style = MaterialTheme.typography.headlineSmall)
            Text("Antes de comenzar el checklist, identifica la faena que será registrada.", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Selector("Centro de operación", DatosDemo.centros, centro, { centro = it }, state.errores["centro"])
                    Selector("Buzo asociado", DatosDemo.buzos, buzo, { buzo = it }, state.errores["buzo"])
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoTexto(fecha, { fecha = it }, "Fecha", Modifier.weight(1f), state.errores["fecha"])
                        CampoTexto(hora, { hora = it }, "Hora", Modifier.weight(1f), state.errores["hora"])
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.DirectionsBoat, null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Supervisor responsable", style = MaterialTheme.typography.labelMedium)
                        Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Button(onClick = { vm.crear(centro, fecha, hora, buzo, usuario.nombre, onCreado) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CalendarToday, null)
                Text("  Crear registro y comenzar")
            }
        }
    }
}
