package cl.aquacheck.ui.faena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.ui.components.MensajeError
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.util.AstBase
import cl.aquacheck.util.Catalogos
import cl.aquacheck.util.PlantillasAst
import cl.aquacheck.viewmodel.PreChequeoViewModel

private data class PasoForm(
    val descripcion: String = "",
    val control: String = "",
    val riesgo: String = ""
)

@Composable
fun AstScreen(id: Long, onVolver: () -> Unit, onContinuar: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val registro = state.registro

    var tipo by rememberSaveable { mutableStateOf("") }
    var entiende by rememberSaveable { mutableStateOf(false) }
    var permisos by rememberSaveable { mutableStateOf(false) }
    var cargado by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }
    var tipoPendiente by rememberSaveable { mutableStateOf("") }
    var pasoAbierto by rememberSaveable { mutableStateOf(0) }
    var pasos by remember { mutableStateOf(listOf<PasoForm>()) }
    val equipoConfirmado = registro?.asistente?.isNotBlank() == true

    LaunchedEffect(registro, state.pasos) {
        if (registro != null && registro.id == id && !cargado) {
            cargado = true
            if (registro.astCompletado && state.pasos.isNotEmpty()) {
                tipo = registro.tipoFaena
                entiende = registro.astEntiende
                permisos = registro.astPermisos
                pasos = state.pasos.map { PasoForm(it.descripcion, it.medidaControl, it.riesgo) }
            } else {
                val base = if (tipo.isBlank()) AstBase.pasosIniciales else PlantillasAst.descripciones(tipo)
                pasos = base.map { PasoForm(descripcion = it) }
            }
        }
    }

    val errores = if (intento) state.errores else emptyMap()

    fun pasosPara(tipoFaena: String) = PlantillasAst.descripciones(tipoFaena).map { PasoForm(descripcion = it) }

    fun aplicarTipo(nuevo: String) {
        tipo = nuevo
        pasos = pasosPara(nuevo)
        pasoAbierto = 0
        entiende = false
        permisos = false
        intento = false
    }

    fun seleccionarTipo(nuevo: String) {
        if (nuevo == tipo || !cargado) return
        val iniciales = AstBase.pasosIniciales.map { PasoForm(descripcion = it) }
        if (tipo.isNotBlank() || pasos != iniciales || entiende || permisos) tipoPendiente = nuevo else aplicarTipo(nuevo)
    }

    fun actualizarPaso(indice: Int, bloque: (PasoForm) -> PasoForm) {
        pasos = pasos.mapIndexed { i, paso -> if (i == indice) bloque(paso) else paso }
        entiende = false
        permisos = false
    }

    fun guardar() {
        intento = true
        if (registro?.checklistConfirmado == true) {
            onContinuar()
            return
        }
        val primerIncompleto = pasos.indexOfFirst { it.control.trim().length < 5 || it.riesgo.trim().length < 5 }
        if (primerIncompleto >= 0) pasoAbierto = primerIncompleto
        val confirmacion = when {
            !entiende || !equipoConfirmado -> emptyList()
            else -> listOf(if (registro?.referenciaPlan == cl.aquacheck.util.PlanInmersion.REFERENCIA) "EQUIPO_CONFIRMADO_V5" else "EQUIPO_CONFIRMADO_V4")
        }
        vm.guardarAst(
            tipo,
            pasos.map { it.descripcion to it.control },
            entiende,
            permisos,
            confirmacion,
            pasos.map { it.riesgo },
            onContinuar
        )
    }

    Scaffold(topBar = { AquaTopBar("Análisis seguro del trabajo", onVolver) }) { padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario("Guardar AST y continuar", onClick = ::guardar, icono = Icons.AutoMirrored.Filled.ArrowForward)
        }) {
            PasosFaena(2)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Planificación de la tarea", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Selecciona los riesgos y controles de cada etapa para registrar el AST de forma más rápida y ordenada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AquaCard(espacio = 8.dp) {
                Text("Tipo de faena", style = MaterialTheme.typography.titleMedium)
                Selector(
                    "Seleccionar tarea",
                    Catalogos.tiposFaena,
                    tipo,
                    { seleccionarTipo(it) },
                    errores["tipo"],
                    Icons.Outlined.Description
                )
            }

            pasos.forEachIndexed { i, paso ->
                val controles = PlantillasAst.controles(tipo, i)
                val riesgos = PlantillasAst.riesgos(tipo, i)
                val seleccionados = paso.control.split("; ").filter { it.isNotBlank() }
                AquaCard(espacio = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Paso ${i + 1}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(paso.descripcion, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (paso.riesgo.isNotBlank() && paso.control.isNotBlank()) "Completo" else "Pendiente",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (paso.riesgo.isNotBlank() && paso.control.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { pasoAbierto = if (pasoAbierto == i) -1 else i }) {
                            Text(if (pasoAbierto == i) "Ocultar" else "Revisar")
                        }
                    }
                    if (pasoAbierto == i) {
                        Selector(
                            "Riesgo principal",
                            riesgos,
                            paso.riesgo,
                            { actualizarPaso(i) { actual -> actual.copy(riesgo = it) } },
                            errores["paso_${i}_riesgo"]
                        )
                        Text("Controles aplicables", style = MaterialTheme.typography.labelLarge)
                        controles.forEach { control ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = control in seleccionados,
                                    onCheckedChange = { marcado ->
                                        actualizarPaso(i) { actual ->
                                            val lista = actual.control.split("; ").filter { it.isNotBlank() && it != control }.toMutableList()
                                            if (marcado) lista += control
                                            actual.copy(control = lista.joinToString("; "))
                                        }
                                    }
                                )
                                Text(control, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                        errores["paso_${i}_ctrl"]?.let { MensajeError(it) }
                    }
                }
            }

            AquaCard(espacio = 8.dp) {
                Text("Confirmaciones", style = MaterialTheme.typography.titleMedium)
                FilaConfirmacion("El equipo comprende la tarea, sus riesgos y los controles definidos", entiende) { entiende = it }
                errores["entiende"]?.let { MensajeError(it) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaConfirmacion("Permisos, equipos, zona segura y respuesta de emergencia verificados", permisos) { permisos = it }
                errores["permisos"]?.let { MensajeError(it) }
            }

            if (intento && errores.isNotEmpty()) MensajeError("Revisa los pasos y confirmaciones antes de continuar.")
        }
    }

    if (tipoPendiente.isNotBlank()) {
        DialogoConfirmar(
            titulo = "Cambiar tipo de faena",
            texto = "Se actualizarán los pasos del AST para la nueva tarea.",
            textoConfirmar = "Cambiar tarea",
            onConfirmar = {
                aplicarTipo(tipoPendiente)
                tipoPendiente = ""
            },
            onCancelar = { tipoPendiente = "" }
        )
    }
}

@Composable
private fun FilaConfirmacion(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onCambio)
    }
}
