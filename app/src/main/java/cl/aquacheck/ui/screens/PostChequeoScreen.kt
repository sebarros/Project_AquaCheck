package cl.aquacheck.ui.screens

// ARCHIVO: Post-chequeo: cierre de la faena con condición final, saturación y observaciones.

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ORDEN = listOf("condicion", "saturacion", "observacion")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostChequeoScreen(id: Long, onVolver: () -> Unit, onGuardado: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var condicion by rememberSaveable { mutableStateOf("") }
    var saturacion by rememberSaveable { mutableStateOf("") }
    var observacion by rememberSaveable { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }

    val vistas = remember { ORDEN.associateWith { BringIntoViewRequester() } }
    val focos = remember { ORDEN.associateWith { FocusRequester() } }

    val errores = if (intento) Reglas.validarPost(condicion, saturacion, observacion) else emptyMap()

    fun guardar() {
        intento = true
        val fallos = Reglas.validarPost(condicion, saturacion, observacion)
        val primero = ORDEN.firstOrNull { it in fallos }
        if (primero != null) {
            scope.launch {
                runCatching { vistas.getValue(primero).bringIntoView() }
                if (primero != "condicion") {
                    delay(120)
                    runCatching { focos.getValue(primero).requestFocus() }
                }
            }
            return
        }
        vm.guardarPost(condicion, saturacion, observacion, onGuardado)
    }

    Scaffold(topBar = { AquaTopBar("Cierre de la faena", onVolver) }) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Post-chequeo", style = MaterialTheme.typography.headlineSmall)
            Text("Registra el cierre de la operación y cualquier condición relevante detectada al finalizar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Faena: ${state.registro?.centro ?: "..."}", style = MaterialTheme.typography.titleMedium)
                    Text("Buzo: ${state.registro?.buzo ?: "..."}")
                    Column(Modifier.bringIntoViewRequester(vistas.getValue("condicion"))) {
                        Selector("Condición final", Reglas.CONDICIONES_POST, condicion, { condicion = it }, errores["condicion"])
                    }
                    CampoTexto(
                        saturacion, { saturacion = it.filter(Char::isDigit).take(3) }, "Saturación final (opcional)",
                        Modifier.fillMaxWidth().bringIntoViewRequester(vistas.getValue("saturacion")).focusRequester(focos.getValue("saturacion")),
                        errores["saturacion"], KeyboardType.Number, icono = Icons.Default.Air, sufijo = "%"
                    )
                    CampoTexto(
                        observacion, { observacion = it.take(300) }, "Observaciones de cierre",
                        Modifier.fillMaxWidth().bringIntoViewRequester(vistas.getValue("observacion")).focusRequester(focos.getValue("observacion")),
                        errores["observacion"], lineas = 4
                    )
                }
            }
            Button(onClick = { guardar() }, modifier = Modifier.fillMaxWidth()) {
                Text("Guardar cierre de la faena")
            }
        }
    }
}
