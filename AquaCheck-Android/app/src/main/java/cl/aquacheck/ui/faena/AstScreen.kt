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
    var confirmados by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val integrantes = listOfNotNull(registro?.supervisorBuceo, registro?.asistente?.takeIf { it.isNotBlank() }) + state.participantes.map { it.nombre }
    val v2 = registro?.asistente?.isNotBlank() == true
    // Los pasos sobreviven a la rotación de pantalla (se guardan como lista plana de textos)
    val pasos = rememberSaveable(
        saver = listSaver<SnapshotStateList<PasoForm>, String>(
            save = { lista -> lista.flatMap { listOf(it.descripcion, it.control, it.riesgo) } },
            restore = { plano -> plano.chunked(3).map { PasoForm(it[0], it.getOrElse(1) { "" }, it.getOrElse(2) { "" }) }.toMutableStateList() }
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
                confirmados = ArrayList(registro.confirmacionesAst.split("\n").filter { it.isNotBlank() })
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
        pasos.addAll(PlantillasAst.descripciones(nuevo).mapIndexed { i, desc -> PasoForm(desc, "", PlantillasAst.riesgo(nuevo,i)) })
        entiende = false
        confirmados = arrayListOf()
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
        vm.guardarAst(tipo, pasos.map { it.descripcion to it.control }, entiende && (!v2 || confirmados.toSet() == integrantes.toSet()), permisos, confirmados, pasos.map { it.riesgo }, onContinuar)
    }

    Scaffold(topBar = { AquaTopBar("Análisis seguro del trabajo", onVolver) }) { padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario("Guardar AST y continuar", onClick = { guardar() }, icono = Icons.AutoMirrored.Filled.ArrowForward)
        }) {
            PasosFaena(2)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Planificación de la tarea", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Define qué se hará, en qué pasos y con qué medida de control para cada riesgo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AquaCard(espacio = 8.dp) {
                Text("Tipo de faena", style = MaterialTheme.typography.titleMedium)
                Selector("Faena crítica a realizar", Catalogos.tiposFaena, tipo, { seleccionarTipo(it) }, errores["tipo"], Icons.Outlined.Description)
                Text(
                    "Al elegir la tarea se sugieren pasos editables. Revisa cada descripción y completa sus medidas de control. Plantilla académica, no procedimiento operativo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            pasos.forEachIndexed { i, paso ->
                AquaCard(espacio = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Paso ${i + 1}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        if (pasos.size > Reglas.MIN_PASOS_AST) {
                            IconButton(onClick = { pasos.removeAt(i) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Quitar paso ${i + 1}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    CampoTexto(
                        paso.descripcion, { pasos[i] = paso.copy(descripcion = it.take(120)) }, "Descripción del paso",
                        error = errores["paso_${i}_desc"], lineas = 2
                    )
                    CampoTexto(paso.riesgo, { pasos[i] = paso.copy(riesgo=it.take(200)) }, "Peligro o riesgo identificado", error=errores["paso_${i}_riesgo"], lineas=2)
                    Text("Controles sugeridos (verificación académica)", style=MaterialTheme.typography.labelMedium)
                    listOf("Verificación documentada del paso", "Revisión de riesgos y condiciones por responsable", "Confirmación de equipo y permisos aplicables").forEach { sugerencia ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            val marcado = paso.control.split("; ").contains(sugerencia)
                            androidx.compose.material3.Checkbox(marcado, { checked ->
                                val partes=paso.control.split("; ").filter { it.isNotBlank() && it != sugerencia }
                                pasos[i]=paso.copy(control=(if(checked) partes+sugerencia else partes).joinToString("; "))
                            })
                            Text(sugerencia,style=MaterialTheme.typography.bodySmall)
                        }
                    }
                    CampoTexto(
                        paso.control, { pasos[i] = paso.copy(control = it.take(500)) }, "Medida de control y adicionales",
                        error = errores["paso_${i}_ctrl"], lineas = 2, imeAction = ImeAction.Next
                    )
                }
            }
            errores["pasos"]?.let { MensajeError(it) }
            if (pasos.size < Reglas.MAX_PASOS_AST) {
                BotonSecundario("Agregar paso", onClick = { pasos.add(PasoForm()) }, icono = Icons.Default.Add)
            }

            AquaCard(espacio = 8.dp) {
                Text("Confirmaciones", style = MaterialTheme.typography.titleMedium)
                FilaConfirmacion("El equipo de buceo entiende la tarea y sus riesgos", entiende) { entiende = it }
                if(v2) integrantes.forEach { nombre ->
                    FilaConfirmacion("$nombre confirma comprensión", nombre in confirmados) { marcado ->
                        confirmados=ArrayList(if(marcado) (confirmados+nombre).distinct() else confirmados.filter { it!=nombre })
                    }
                }
                errores["entiende"]?.let { MensajeError(it) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaConfirmacion("Permisos, capacitación, equipos, zona y respuesta ante emergencia verificados", permisos) { permisos = it }
                errores["permisos"]?.let { MensajeError(it) }
            }

            if (intento && errores.isNotEmpty()) MensajeError("Revisa los campos marcados para continuar.")

        }
    }
    if (tipoPendiente.isNotBlank()) DialogoConfirmar(
        titulo = "Cambiar tipo de faena",
        texto = "Se reemplazarán los pasos actuales por la nueva plantilla y deberás revisar las medidas de control y confirmaciones nuevamente.",
        textoConfirmar = "Cambiar tarea",
        onConfirmar = { aplicarTipo(tipoPendiente); tipoPendiente = "" },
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
