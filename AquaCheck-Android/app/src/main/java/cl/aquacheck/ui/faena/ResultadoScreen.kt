package cl.aquacheck.ui.faena

// ARCHIVO: Paso 4: resultado preliminar del pre-chequeo con resumen de ítems y alertas detectadas.

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.NivelSalud
import cl.aquacheck.model.Resultado
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.CifraCard
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun ResultadoScreen(id: Long, onInicio: () -> Unit, onConfirmado: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    var confirmar by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val registro = state.registro
    val cumplidos = state.items.count { it.estado == EstadoItem.CUMPLE }
    val observados = state.items.count { it.estado == EstadoItem.OBSERVADO }
    val noCumplen = state.items.count { it.estado == EstadoItem.NO_CUMPLE }
    val nivelSalud = Reglas.peorNivel(state.participantes.map { Reglas.nivelDe(it) })
    val resultado = when {
        registro == null || !registro.astCompletado || state.participantes.size != 2 || state.participantes.any { !it.saludRegistrada } || Reglas.erroresChecklist(state.items).isNotEmpty() || Reglas.evidenciasFaltantes(registro).isNotEmpty() || nivelSalud == NivelSalud.ALERTA -> Resultado.REQUIERE_REVISION
        else -> Reglas.calcularResultado(state.items, nivelSalud)
    }
    val alertas = Reglas.alertas(state.items, state.participantes.associate { it.id to it.nombre })

    // Desde aquí no se vuelve a revisar: los datos ya están completos y la salida es el registro o el inicio.
    // (La faena queda como borrador y se puede retomar desde el inicio.)
    BackHandler(onBack = onInicio)

    // Mensajes del ViewModel (por ejemplo, si falta completar algo al registrar)
    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            snackbar.showSnackbar(it)
            vm.consumirMensaje()
        }
    }

    Scaffold(
        topBar = { AquaTopBar("Resultado del pre-chequeo") },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        PantallaFormulario(padding, acciones = {
            cl.aquacheck.ui.components.CierreFaena(resultado, registro != null && !registro.cerrado && registro.syncEstado in listOf("LOCAL", "ERROR"), onEnviar = { confirmar = true })
        }) {
            PasosFaena(5)

            AquaCard(borde = resultado.color().copy(alpha = 0.5f), fondo = resultado.color().copy(alpha = 0.06f), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconoCirculo(
                        when (resultado) {
                            Resultado.CUMPLE -> Icons.Default.CheckCircle
                            Resultado.OBSERVADO -> Icons.Default.Warning
                            Resultado.REQUIERE_REVISION -> Icons.Default.ErrorOutline
                        },
                        resultado.color(),
                        tamano = 48.dp
                    )
                    Text("Resultado preliminar · no autoriza", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(resultado.etiqueta, style = MaterialTheme.typography.headlineSmall, color = resultado.color())
                    Text(resultado.indicacion, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Text(
                        "Calculado a partir del checklist y la salud de los buzos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CifraCard("Cumplen", cumplidos, Verde, Icons.Default.CheckCircle, Modifier.weight(1f))
                CifraCard("Observados", observados, Ambar, Icons.Default.Warning, Modifier.weight(1f))
                CifraCard("No cumplen", noCumplen, Rojo, Icons.Default.ErrorOutline, Modifier.weight(1f))
            }

            AquaCard(espacio = 8.dp) {
                Text("Salud de los buzos", style = MaterialTheme.typography.titleMedium)
                state.participantes.forEach { p ->
                    val nivel = Reglas.nivelDe(p)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.nombre, style = MaterialTheme.typography.titleSmall)
                            Text(p.funcion.etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        nivel?.let { Insignia(it.etiqueta, it.color()) }
                    }
                    Reglas.motivosDe(p).forEach { motivo ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            IconoCirculo(
                                if (motivo.nivel == NivelSalud.CRITICO) Icons.Default.ErrorOutline else Icons.Default.Warning,
                                motivo.nivel.color(), tamano = 28.dp
                            )
                            Text(motivo.texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(top = 3.dp))
                        }
                    }
                }
            }

            AquaCard(espacio = 10.dp) {
                Text("Condiciones detectadas", style = MaterialTheme.typography.titleMedium)
                if (alertas.isEmpty()) {
                    Text("El checklist no registra observaciones.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    alertas.forEach { alerta ->
                        val critica = alerta.startsWith("No cumple") || alerta.contains("crítico")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            IconoCirculo(if (critica) Icons.Default.ErrorOutline else Icons.Default.Warning, if (critica) Rojo else Ambar, tamano = 28.dp)
                            Text(alerta, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(top = 3.dp))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                androidx.compose.material3.Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                Text(
                    "Este resultado es un apoyo a la decisión del supervisor y no reemplaza su criterio ni los procedimientos de la empresa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

        }
    }

    if (confirmar) DialogoConfirmar(
        titulo = "Registrar pre-chequeo",
        texto = "Se enviarán los datos al servidor para validar o registrar el incumplimiento. Sin conexión quedarán pendientes.",
        onConfirmar = { confirmar = false; vm.confirmar(onConfirmado) },
        onCancelar = { confirmar = false }
    )
}
