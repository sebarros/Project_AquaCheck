package cl.aquacheck.ui.faena

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
import cl.aquacheck.ui.components.CampoTexto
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
    var pasos by rememberSaveable(id, stateSaver = listSaver<List<PasoForm>, String>(
        save = { lista -> lista.flatMap { listOf(it.descripcion, it.control, it.riesgo) } },
        restore = { plano -> plano.chunked(3).map { PasoForm(it[0], it[1], it[2]) } }
    )) { mutableStateOf(emptyList<PasoForm>()) }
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
        val primerIncompleto = pasos.indexOfFirst { it.control.trim().length < 5 || it.riesgo.trim().length < 5 || it.riesgo == "Otro riesgo" }
        if (primerIncompleto >= 0) pasoAbierto = primerIncompleto
        if (pasos.any { it.riesgo == "Otro riesgo" }) return
        val confirmacion = when {
            !entiende || !equipoConfirmado -> emptyList()
            else -> listOf(if (registro?.referenciaPlan == cl.aquacheck.util.PlanInmersion.REFERENCIA) "EQUIPO_CONFIRMADO_V6" else "EQUIPO_CONFIRMADO_V4")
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
                    "Selecciona el riesgo de cada etapa. Se proponen medidas de control para revisar con el equipo antes de confirmar.",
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
                val riesgos = PlantillasAst.riesgos(tipo, i)
                val personalizado = paso.riesgo == "Otro riesgo" || (paso.riesgo.isNotBlank() && paso.riesgo !in riesgos)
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
                            "Riesgo principal", riesgos + "Otro riesgo",
                            if (personalizado) "Otro riesgo" else paso.riesgo,
                            { riesgo -> actualizarPaso(i) { actual ->
                                actual.copy(riesgo = riesgo, control = if (riesgo == "Otro riesgo") "" else PlantillasAst.controlesPropuestos(tipo, i, riesgo).joinToString("; "))
                            } }, errores["paso_${i}_riesgo"]
                        )
                        Text("Medidas de control propuestas", style = MaterialTheme.typography.labelLarge)
                        if (personalizado) {
                            CampoTexto(if (paso.riesgo == "Otro riesgo") "" else paso.riesgo, { texto -> actualizarPaso(i) { it.copy(riesgo = texto.ifBlank { "Otro riesgo" }) } }, "Describir riesgo")
                            CampoTexto(paso.control, { texto -> actualizarPaso(i) { it.copy(control = texto.take(500)) } }, "Medidas de control", lineas = 3)
                        } else if (paso.control.isBlank()) {
                            Text("Selecciona un riesgo para ver los controles.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            AquaCard(fondo = MaterialTheme.colorScheme.surfaceVariant) {
                                paso.control.split("; ").filter { it.isNotBlank() }.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                                Text("Verifica su aplicación real antes de confirmar el AST.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        errores["paso_${i}_ctrl"]?.let { MensajeError(it) }
                    }
                }
            }

            AquaCard(espacio = 8.dp) {
                Text("Confirmaciones", style = MaterialTheme.typography.titleMedium)
                FilaConfirmacion("Comprensión del equipo", entiende) { entiende = it }
                errores["entiende"]?.let { MensajeError(it) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaConfirmacion("Permisos, capacitación, equipos, zona segura y emergencias", permisos) { permisos = it }
                errores["permisos"]?.let { MensajeError(it) }
            }

            if (intento && pasos.any { it.riesgo == "Otro riesgo" }) MensajeError("Describe el riesgo adicional antes de continuar.")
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
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .toggleable(value = valor, role = Role.Checkbox, onValueChange = onCambio)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Checkbox(checked = valor, onCheckedChange = null)
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
