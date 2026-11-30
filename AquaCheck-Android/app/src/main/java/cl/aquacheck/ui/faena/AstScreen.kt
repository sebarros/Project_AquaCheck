package cl.aquacheck.ui.faena

// ARCHIVO: Paso 2: Análisis Seguro del Trabajo (AST): tipo de faena, pasos con medida de control y confirmaciones.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.BotonSecundario
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.MensajeError
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.util.PlantillasAst
import cl.aquacheck.util.AstBase
import cl.aquacheck.util.Catalogos
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel

/** Un paso del AST tal como se edita en pantalla. */
data class PasoForm(val descripcion: String = "", val control: String = "", val riesgo: String = "")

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
    val v2 = registro?.asistente?.isNotBlank() == true
    // Los pasos sobreviven a la rotación de pantalla (se guardan como lista plana de textos)
    val pasos = rememberSaveable(
        saver = listSaver<SnapshotStateList<PasoForm>, String>(
            save = {
        lista -> lista.flatMap { listOf(it.descripcion, it.control, it.riesgo) }
            },
            restore = {
        plano -> plano.chunked(3).map {
            PasoForm(it[0], it.getOrElse(1) { "" }, it.getOrElse(2) { "" })
        }.toMutableStateList()
            }
        )
    ) { mutableStateListOf<PasoForm>() }

    // Se carga una sola vez: lo ya guardado o, si es nuevo, los pasos sugeridos para completar
    LaunchedEffect(registro, state.pasos) {
        if (registro != null && registro.id == id && !cargado) {
            cargado = true
            if (registro.astCompletado) {
                tipo = registro.tipoFaena
                entiende = registro.astEntiende
                permisos = registro.astPermisos
                pasos.clear()
                pasos.addAll(state.pasos.map { PasoForm(it.descripcion, it.medidaControl, it.riesgo) })
            } else {
                pasos.clear()
                pasos.addAll(AstBase.pasosIniciales.map { PasoForm(it, "") })
            }
        }
    }

    val errores = if (intento) state.errores else emptyMap()

    fun aplicarTipo(nuevo: String) {
        tipo = nuevo
        pasos.clear()
        pasos.addAll(PlantillasAst.descripciones(nuevo).mapIndexed {
            i, desc -> PasoForm(desc, "", PlantillasAst.riesgo(nuevo, i))
            })
        entiende = false
        pasoAbierto = 0
        permisos = false
        intento = false
    }

    fun seleccionarTipo(nuevo: String) {
        if (nuevo == tipo || !cargado) return
        val iniciales = AstBase.pasosIniciales.map { PasoForm(it, "") }
        if (tipo.isNotBlank() || pasos.toList() != iniciales || entiende || permisos) {
            tipoPendiente = nuevo
        } else aplicarTipo(nuevo)
    }

    fun guardar() {
        intento = true
        if (registro?.checklistConfirmado == true) {
            onContinuar()
            return
        }
        val confirmacion = when {
            !entiende || !v2 -> emptyList()
            else -> listOf("EQUIPO_CONFIRMADO_V3")
        }
        val primero = pasos.indexOfFirst {
            it.descripcion.trim().length < 5 || it.control.trim().length < 5 || it.riesgo.trim().length < 5
        }
        if (primero >= 0) pasoAbierto = primero
        vm.guardarAst(tipo, pasos.map { it.descripcion to it.control }, entiende, permisos, confirmacion,
            pasos.map { it.riesgo }, onContinuar)
    }

    Scaffold(topBar = { AquaTopBar("Análisis seguro del trabajo", onVolver) }) {
        padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario("Guardar AST y continuar", onClick = { guardar() }, icono = Icons.AutoMirrored.Filled.ArrowForward)
            }) {
            PasosFaena(2)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Planificación de la tarea", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Revisa los pasos, identifica riesgos y define sus controles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AquaCard(espacio = 8.dp) {
                Text("Tipo de faena", style = MaterialTheme.typography.titleMedium)
                Selector("Faena crítica a realizar", Catalogos.tiposFaena, tipo, { seleccionarTipo(it) },
                    errores["tipo"], Icons.Outlined.Description)
                Text(
                    "Selecciona la tarea para cargar una propuesta editable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            pasos.forEachIndexed {
                i, paso ->
                AquaCard(espacio = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Paso ${i + 1}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(if (paso.descripcion.isBlank()) "Sin descripción" else paso.descripcion,
                                style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            Text(if (paso.control.trim().length >= 5 && paso.riesgo.trim().length >= 5) "Control registrado" else "Pendiente de completar",
                                style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { pasoAbierto = if (pasoAbierto == i) - 1 else i }) {
                            Text(if (pasoAbierto == i) "Cerrar" else "Editar")
                        }
                        if (pasos.size > Reglas.MIN_PASOS_AST) {
                            IconButton(onClick = {
                                pasos.removeAt(i);
                                pasoAbierto = -1;
                                entiende = false;
                                permisos = false
                                }) {
                                Icon(Icons.Default.Delete, contentDescription = "Quitar paso ${i + 1}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (pasoAbierto == i) {
                        CampoTexto(
                            paso.descripcion, {
                            pasos[i] = paso.copy(descripcion = it.take(120));
                            entiende = false;
                            permisos = false
                            }, "Descripción del paso",
                            error = errores["paso_${i}_desc"], lineas = 2
                        )
                        CampoTexto(paso.riesgo, {
                            pasos[i] = paso.copy(riesgo = it.take(200));
                            entiende = false;
                            permisos = false
                            }, "Peligro o riesgo identificado", error = errores["paso_${i}_riesgo"], lineas = 2)
                        Text("Controles sugeridos", style = MaterialTheme.typography.labelMedium)
                        PlantillasAst.controles(tipo, i).forEach {
                            sugerencia ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val marcado = paso.control.split("; ").contains(sugerencia)
                                androidx.compose.material3.Checkbox(marcado, {
                                    checked ->
                                    val partes = paso.control.split("; ").filter { it.isNotBlank() && it != sugerencia }
                                    pasos[i] = paso.copy(control = (if (checked) partes + sugerencia else partes).joinToString("; "));
                                    entiende = false;
                                    permisos = false
                                    })
                                Text(sugerencia, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        CampoTexto(
                            paso.control, {
                            pasos[i] = paso.copy(control = it.take(500));
                            entiende = false;
                            permisos = false
                            }, "Controles y observaciones adicionales",
                            error = errores["paso_${i}_ctrl"], lineas = 2, imeAction = ImeAction.Next
                        )
                    }
                }
            }
            errores["pasos"]?.let { MensajeError(it) }
            if (pasos.size < Reglas.MAX_PASOS_AST) {
                BotonSecundario("Agregar paso", onClick = {
                    pasos.add(PasoForm());
                    pasoAbierto = pasos.lastIndex;
                    entiende = false;
                    permisos = false
                    }, icono = Icons.Default.Add)
            }

            AquaCard(espacio = 8.dp) {
                Text("Confirmaciones", style = MaterialTheme.typography.titleMedium)
                FilaConfirmacion("Todo el equipo comprende la tarea, los riesgos y los controles", entiende) { entiende = it }
                errores["entiende"]?.let { MensajeError(it) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaConfirmacion("Permisos, equipos y respuesta ante emergencias verificados", permisos) { permisos = it }
                errores["permisos"]?.let { MensajeError(it) }
            }

            if (intento && errores.isNotEmpty()) MensajeError("Revisa los campos marcados para continuar.")

        }
    }
    if (tipoPendiente.isNotBlank()) DialogoConfirmar(
        titulo = "Cambiar tipo de faena",
        texto = "Se reemplazarán los pasos actuales por la nueva plantilla y deberás revisar las medidas de control y confirmaciones nuevamente.",
        textoConfirmar = "Cambiar tarea",
        onConfirmar = {
        aplicarTipo(tipoPendiente);
        tipoPendiente = ""
        },
        onCancelar = { tipoPendiente = "" }
    )
}

@Composable
private fun FilaConfirmacion(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onCambio)
    }
}
