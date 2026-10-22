package cl.aquacheck.ui.screens

// ARCHIVO: Salud del buzo: parámetros preventivos (ficticios) con validación por campo.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.FlujoAqua
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.components.color
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ORDEN_CAMPOS = listOf("sistolica", "diastolica", "saturacion", "pulso")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SaludScreen(id: Long, onVolver: () -> Unit, onContinuar: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // Estado local de cada campo: lo que se escribe se ve al instante.
    var sistolica by rememberSaveable { mutableStateOf("") }
    var diastolica by rememberSaveable { mutableStateOf("") }
    var saturacion by rememberSaveable { mutableStateOf("") }
    var pulso by rememberSaveable { mutableStateOf("") }
    var sintomas by rememberSaveable { mutableStateOf(false) }
    var malDescanso by rememberSaveable { mutableStateOf(false) }
    var medicamentos by rememberSaveable { mutableStateOf(false) }
    var cargado by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }

    // Si la salud ya estaba registrada (al volver atrás), se precargan los valores una sola vez.
    LaunchedEffect(state.registro) {
        val r = state.registro
        if (r != null && !cargado) {
            cargado = true
            if (r.saludRegistrada) {
                sistolica = r.sistolica?.toString().orEmpty()
                diastolica = r.diastolica?.toString().orEmpty()
                saturacion = r.saturacion?.toString().orEmpty()
                pulso = r.pulso?.toString().orEmpty()
                sintomas = r.sintomas
                malDescanso = r.malDescanso
                medicamentos = r.medicamentos
            }
        }
    }

    val vistas = remember { ORDEN_CAMPOS.associateWith { BringIntoViewRequester() } }
    val focos = remember { ORDEN_CAMPOS.associateWith { FocusRequester() } }

    // Validación centralizada en Reglas; aquí solo se muestra.
    val errores = if (intento) Reglas.validarSalud(sistolica, diastolica, saturacion, pulso) else emptyMap()

    val nivelPrevio = if (Reglas.validarSalud(sistolica, diastolica, saturacion, pulso).isEmpty()) {
        Reglas.nivelSalud(
            sistolica.trim().toInt(), diastolica.trim().toInt(), saturacion.trim().toInt(), pulso.trim().toInt(),
            sintomas, malDescanso, medicamentos
        )
    } else null

    fun guardar() {
        intento = true
        val fallos = Reglas.validarSalud(sistolica, diastolica, saturacion, pulso)
        val primero = ORDEN_CAMPOS.firstOrNull { it in fallos }
        if (primero != null) {
            // Lleva al usuario al primer campo con error y abre el teclado ahí.
            scope.launch {
                runCatching { vistas.getValue(primero).bringIntoView() }
                delay(120)
                runCatching { focos.getValue(primero).requestFocus() }
            }
            return
        }
        vm.guardarSalud(sistolica, diastolica, saturacion, pulso, sintomas, malDescanso, medicamentos, onContinuar)
    }

    Scaffold(topBar = { AquaTopBar("Salud del buzo", onVolver) }) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlujoAqua(3, 4, "Evaluación preventiva del buzo")
            Text("Buzo: ${state.registro?.buzo ?: "..."}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Parámetros ficticios del MVP: no constituyen un diagnóstico médico.", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Signos vitales", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoTexto(
                            sistolica, { sistolica = it.filter(Char::isDigit).take(3) }, "Sistólica",
                            Modifier.weight(1f).bringIntoViewRequester(vistas.getValue("sistolica")).focusRequester(focos.getValue("sistolica")),
                            errores["sistolica"], KeyboardType.Number, icono = Icons.Default.Speed, sufijo = "mmHg", imeAction = ImeAction.Next
                        )
                        CampoTexto(
                            diastolica, { diastolica = it.filter(Char::isDigit).take(3) }, "Diastólica",
                            Modifier.weight(1f).bringIntoViewRequester(vistas.getValue("diastolica")).focusRequester(focos.getValue("diastolica")),
                            errores["diastolica"], KeyboardType.Number, icono = Icons.Default.Speed, sufijo = "mmHg", imeAction = ImeAction.Next
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoTexto(
                            saturacion, { saturacion = it.filter(Char::isDigit).take(3) }, "Saturación",
                            Modifier.weight(1f).bringIntoViewRequester(vistas.getValue("saturacion")).focusRequester(focos.getValue("saturacion")),
                            errores["saturacion"], KeyboardType.Number, icono = Icons.Default.Air, sufijo = "%", imeAction = ImeAction.Next
                        )
                        CampoTexto(
                            pulso, { pulso = it.filter(Char::isDigit).take(3) }, "Pulso",
                            Modifier.weight(1f).bringIntoViewRequester(vistas.getValue("pulso")).focusRequester(focos.getValue("pulso")),
                            errores["pulso"], KeyboardType.Number, icono = Icons.Default.Favorite, sufijo = "lpm", imeAction = ImeAction.Done
                        )
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Condiciones previas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FilaSwitch("Síntomas (mareo, dolor de oído, congestión)", sintomas) { sintomas = it }
                    FilaSwitch("Mal descanso", malDescanso) { malDescanso = it }
                    FilaSwitch("Alcohol o medicamentos recientes", medicamentos) { medicamentos = it }
                }
            }

            AnimatedVisibility(visible = nivelPrevio != null) {
                nivelPrevio?.let {
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Nivel estimado", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Insignia(it.etiqueta, it.color())
                        }
                    }
                }
            }

            Button(onClick = { guardar() }, modifier = Modifier.fillMaxWidth()) { Text("Guardar y ver resultado") }
        }
    }
}

@Composable
private fun FilaSwitch(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(texto, Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onCambio)
    }
}
