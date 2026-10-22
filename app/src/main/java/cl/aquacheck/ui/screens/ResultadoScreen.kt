package cl.aquacheck.ui.screens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.Resultado
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.EstadoCard
import cl.aquacheck.ui.components.FlujoAqua
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun ResultadoScreen(id: Long, onVolver: () -> Unit, onConfirmado: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    var confirmar by remember { mutableStateOf(false) }
    val registro = state.registro
    val cumplidos = state.items.count { it.estado == EstadoItem.CUMPLE }
    val observados = state.items.count { it.estado == EstadoItem.OBSERVADO }
    val criticos = state.items.count { it.estado == EstadoItem.NO_CUMPLE }
    val nivelSalud = registro?.let { Reglas.nivelDe(it) }
    val resultado = Reglas.calcularResultado(state.items, nivelSalud)
    val alertas = Reglas.alertas(state.items, nivelSalud)

    Scaffold(topBar = { AquaTopBar("Resultado del pre-chequeo", onVolver) }) { padding ->
        Column(Modifier.padding(padding).padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FlujoAqua(4, 4, "Resumen para el registro")
            Card(colors = CardDefaults.cardColors(containerColor = resultado.color().copy(alpha = .10f)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        when (resultado) {
                            Resultado.CUMPLE -> Icons.Default.CheckCircle
                            Resultado.OBSERVADO -> Icons.Default.WarningAmber
                            Resultado.REQUIERE_REVISION -> Icons.Default.ErrorOutline
                        }, null, tint = resultado.color()
                    )
                    Text(resultado.etiqueta, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = resultado.color())
                    Text("Resultado de apoyo para la revisión del supervisor", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EstadoCard("Cumplen", cumplidos.toString(), cl.aquacheck.ui.theme.Verde, Modifier.weight(1f))
                EstadoCard("Observados", observados.toString(), cl.aquacheck.ui.theme.Ambar, Modifier.weight(1f))
                EstadoCard("Críticos", criticos.toString(), cl.aquacheck.ui.theme.Rojo, Modifier.weight(1f))
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Condiciones detectadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (alertas.isEmpty()) Text("No se detectaron alertas en los datos ficticios del MVP.")
                    else alertas.forEach { Text("• $it") }
                }
            }
            Text("AquaCheck es un MVP académico. Este resultado no constituye una autorización operacional ni un diagnóstico médico.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { confirmar = true }, modifier = Modifier.fillMaxWidth()) { Text("Registrar resultado") }
            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) { Text("Volver a revisar") }
        }
    }

    if (confirmar) DialogoConfirmar(
        titulo = "Registrar pre-chequeo",
        texto = "Se guardará el resultado «${resultado.etiqueta}» junto con la información de la faena.",
        onConfirmar = { confirmar = false; vm.confirmar(onConfirmado) },
        onCancelar = { confirmar = false }
    )
}
