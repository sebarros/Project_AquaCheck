package cl.aquacheck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Resultado
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BarraInferior
import cl.aquacheck.ui.components.EstadoCard
import cl.aquacheck.ui.components.RegistroCard
import cl.aquacheck.ui.components.Seccion
import cl.aquacheck.ui.theme.AzulAqua
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.Gris
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.viewmodel.HistorialViewModel

@Composable
fun InicioScreen(usuario: Usuario, onNuevo: () -> Unit, onHistorial: () -> Unit, onDetalle: (Long) -> Unit, onPostChequeo: (Long) -> Unit, onSalir: () -> Unit, vm: HistorialViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { AquaTopBar("AquaCheck", acciones = { IconButton(onClick = onSalir) { Icon(Icons.Default.Logout, "Cerrar sesión") } }) },
        bottomBar = { BarraInferior(0, {}, onHistorial) }
    ) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(AzulAqua, Color(0xFF008C96)))).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Buenos días, ${usuario.nombre}", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text(usuario.rol.etiqueta, color = Color.White.copy(alpha = .85f))
                            }
                            Icon(Icons.Default.Shield, null, tint = Color.White)
                        }
                        Text("Control y trazabilidad de seguridad para faenas de buceo", color = Color.White.copy(alpha = .9f))
                    }
                }
            }

            if (usuario.rol == Rol.SUPERVISOR) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Nueva faena", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Registra los datos de la operación y comienza el control TPR-24.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick = onNuevo, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.AddCircle, null)
                                Text("  Iniciar pre-chequeo")
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("Consulta operacional", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Revisa registros e historial de inspecciones.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            val pendientesPost = state.registros.filter { it.cerrado && !it.postCompletado }
            if (usuario.rol == Rol.SUPERVISOR && pendientesPost.isNotEmpty()) {
                item { Seccion("Post-chequeo pendiente", "${pendientesPost.size} faena(s) esperan su cierre") }
                items(pendientesPost.take(3), key = { "post_${it.id}" }) { registro ->
                    RegistroCard(registro) { onPostChequeo(registro.id) }
                }
            }

            item { Seccion("Resumen de registros", "Vista general de las faenas almacenadas") }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EstadoCard("Cumplen", state.registros.count { it.resultado == Resultado.CUMPLE }.toString(), Verde, Modifier.weight(1f))
                    EstadoCard("Observados", state.registros.count { it.resultado == Resultado.OBSERVADO }.toString(), Ambar, Modifier.weight(1f))
                    EstadoCard("Revisión", state.registros.count { it.resultado == Resultado.REQUIERE_REVISION }.toString(), Rojo, Modifier.weight(1f))
                }
            }

            item { Seccion("Actividad reciente", "Últimos registros de la aplicación") }
            if (state.registros.isEmpty()) item { Text("Todavía no hay registros.", color = Gris) }
            items(state.registros.take(4), key = { it.id }) { registro -> RegistroCard(registro) { onDetalle(registro.id) } }
        }
    }
}
