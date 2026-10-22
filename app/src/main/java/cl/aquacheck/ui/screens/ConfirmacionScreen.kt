package cl.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import cl.aquacheck.ui.components.DialogoDescarga
import cl.aquacheck.ui.components.EfectosMensajes
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun ConfirmacionScreen(id: Long, onInicio: () -> Unit, onDetalle: () -> Unit, onPostChequeo: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val registro = state.registro
    var descargando by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    EfectosMensajes(state.mensaje, state.archivo, snackbar, vm::consumirMensaje, vm::consumirArchivo)

    Scaffold(
        topBar = { AquaTopBar("Registro guardado") },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(Icons.Default.CheckCircle, null, tint = Verde)
            Text("Pre-chequeo registrado", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("La información quedó disponible para consulta en el historial.", style = MaterialTheme.typography.bodyLarge)
            if (registro != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(registro.centro, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Buzo: ${registro.buzo}")
                        Text("Fecha: ${registro.fecha} · ${registro.hora}")
                        Text("Supervisor: ${registro.supervisor}")
                        registro.resultado?.let { Insignia(it.etiqueta, it.color()) }
                    }
                }
            }
            Button(onClick = { descargando = true }, enabled = registro != null && !state.exportando, modifier = Modifier.fillMaxWidth()) {
                if (state.exportando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Download, null)
                Text(if (state.exportando) "  Generando archivo…" else "  Descargar chequeo")
            }
            OutlinedButton(onClick = onPostChequeo, modifier = Modifier.fillMaxWidth()) { Text("Registrar post-chequeo") }
            OutlinedButton(onClick = onDetalle, modifier = Modifier.fillMaxWidth()) { Text("Ver detalle") }
            OutlinedButton(onClick = onInicio, modifier = Modifier.fillMaxWidth()) { Text("Volver al inicio") }
        }
    }

    if (descargando) {
        DialogoDescarga(
            onElegir = { descargando = false; vm.exportar(it) },
            onCancelar = { descargando = false }
        )
    }
}
