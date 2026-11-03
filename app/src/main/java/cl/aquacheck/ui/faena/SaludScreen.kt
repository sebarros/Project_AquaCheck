package cl.aquacheck.ui.faena

// ARCHIVO: Paso 4: salud de los buzos de la faena (operativo y de emergencia): estado de cada evaluación.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.theme.Gris
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun SaludScreen(
    id: Long,
    onVolver: () -> Unit,
    onRegistrar: (Long) -> Unit,
    onContinuar: () -> Unit,
    vm: PreChequeoViewModel = viewModel()
) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val participantes = state.participantes
    val todosListos = participantes.isNotEmpty() && participantes.all { it.saludRegistrada }

    Scaffold(topBar = { AquaTopBar("Salud de los buzos", onVolver) }) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PasosFaena(4)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Evaluación previa a la inmersión", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Mide y registra la salud de cada buzo. Es una evaluación preventiva y no constituye un diagnóstico médico.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            participantes.forEach { p ->
                val nivel = Reglas.nivelDe(p)
                AquaCard(onClick = { onRegistrar(p.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconoCirculo(Icons.Outlined.Person, tamano = 44.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(p.nombre, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${p.funcion.etiqueta} · ${p.categoria.etiqueta}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (nivel != null) Insignia(nivel.etiqueta, nivel.color()) else Insignia("Pendiente", Gris)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
                    }
                    if (nivel != null) {
                        Reglas.motivosDe(p).forEach {
                            Text("• ${it.texto}", style = MaterialTheme.typography.bodySmall, color = it.nivel.color())
                        }
                    }
                }
            }

            if (!todosListos) {
                Text(
                    "Registra la salud de ambos buzos para ver el resultado de la faena.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BotonPrimario(
                "Ver resultado de la faena",
                onClick = onContinuar,
                icono = Icons.AutoMirrored.Filled.ArrowForward,
                habilitado = todosListos
            )
        }
    }
}
