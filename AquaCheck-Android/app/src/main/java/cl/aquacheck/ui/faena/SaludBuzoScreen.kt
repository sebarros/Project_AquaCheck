package cl.aquacheck.ui.faena

// ARCHIVO: Evaluación de salud de un buzo: signos vitales y condiciones previas, con validación por campo.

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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.DatosSalud
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ORDEN_CAMPOS = listOf("temperatura", "sistolica", "diastolica", "saturacion", "pulso", "glicemia")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SaludBuzoScreen(id: Long, participanteId: Long, onVolver: () -> Unit, onGuardado: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val participante = state.participantes.firstOrNull { it.id == participanteId }

    // Estado local de cada campo: lo que se escribe se ve al instante.
    var temperatura by rememberSaveable { mutableStateOf("") }
    var sistolica by rememberSaveable { mutableStateOf("") }
    var diastolica by rememberSaveable { mutableStateOf("") }
    var saturacion by rememberSaveable { mutableStateOf("") }
    var pulso by rememberSaveable { mutableStateOf("") }
    var glicemia by rememberSaveable { mutableStateOf("") }
    var sintomas by rememberSaveable { mutableStateOf(false) }
    var malDescanso by rememberSaveable { mutableStateOf(false) }
    var medicamentos by rememberSaveable { mutableStateOf(false) }
    var halito by rememberSaveable { mutableStateOf(false) }
    var cargado by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }

    // Datos sensibles: una vez registrados, los valores se muestran pero ya no se pueden modificar.
    val bloqueado = participante?.saludRegistrada == true

    // Si la salud ya estaba registrada, se precargan los valores una sola vez.
    LaunchedEffect(participante) {
        val p = participante
        if (p != null && !cargado) {
            cargado = true
            if (p.saludRegistrada) {
                temperatura = p.temperatura?.toString().orEmpty()
                sistolica = p.sistolica?.toString().orEmpty()
                diastolica = p.diastolica?.toString().orEmpty()
                saturacion = p.saturacion?.toString().orEmpty()
                pulso = p.pulso?.toString().orEmpty()
                glicemia = p.glicemia?.toString().orEmpty()
                sintomas = p.sintomas
                malDescanso = p.malDescanso
                medicamentos = p.medicamentos
                halito = p.halito
            }
        }
    }

    val vistas = remember {
        ORDEN_CAMPOS.associateWith { BringIntoViewRequester() }
    }
    val focos = remember { ORDEN_CAMPOS.associateWith { FocusRequester() } }

    fun datos() = DatosSalud(temperatura, sistolica, diastolica, saturacion, pulso, glicemia, sintomas,
        malDescanso, medicamentos, halito)

    // Validación centralizada en Reglas; aquí solo se muestra.
    val errores = if (intento && !bloqueado) Reglas.validarSalud(sistolica, diastolica, saturacion, pulso,
        temperatura, glicemia) else emptyMap()

    fun guardar() {
        if (bloqueado) {
            onGuardado()
            return
        }
        intento = true
        val fallos = Reglas.validarSalud(sistolica, diastolica, saturacion, pulso, temperatura, glicemia)
        val primero = ORDEN_CAMPOS.firstOrNull { it in fallos }
        if (primero != null) {
            scope.launch {
                runCatching { vistas.getValue(primero).bringIntoView() }
                delay(120)
                runCatching { focos.getValue(primero).requestFocus() }
            }
            return
        }
        // Todo válido: se pide confirmación porque después los datos no se podrán modificar.
        confirmar = true
    }

    @Composable
    fun campo(
        clave: String, valor: String, etiqueta: String, sufijo: String, icono: androidx.compose.ui.graphics.vector.ImageVector,
        modifier: Modifier, teclado: KeyboardType = KeyboardType.Number, ayuda: String? = null,
        imeAction: ImeAction = ImeAction.Next, alCambiar: (String) -> Unit
    ) {
        CampoTexto(
            valor, alCambiar, etiqueta,
            modifier.bringIntoViewRequester(vistas.getValue(clave)).focusRequester(focos.getValue(clave)),
            errores[clave], teclado, icono = icono, sufijo = sufijo, ayuda = ayuda, imeAction = imeAction,
            habilitado = !bloqueado
        )
    }

    Scaffold(topBar = { AquaTopBar("Salud del buzo", onVolver) }) {
        padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario(if (bloqueado) "Volver a la lista" else "Guardar evaluación", onClick = { guardar() })
            }) {
            AquaCard(espacio = 8.dp) {
                DatoFila("Buzo evaluado", participante?.nombre ?: "…", Icons.Outlined.Person)
                DatoFila("Función", "${participante?.funcion?.etiqueta ?: "…"} · ${participante?.categoria?.etiqueta ?: ""}")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DatoFila("Evaluado por", state.registro?.supervisor ?: "…", Icons.Outlined.Badge)
                Text(
                    "Evaluación preventiva previa a la inmersión. No constituye un diagnóstico médico.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (bloqueado) {
                AquaCard(fondo = MaterialTheme.colorScheme.primaryContainer, borde = MaterialTheme.colorScheme.primaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconoCirculo(Icons.Default.Lock, tamano = 36.dp)
                        Text(
                            "Los datos de salud ya fueron registrados y no pueden modificarse.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AquaCard(espacio = 6.dp) {
                Text("Signos vitales", style = MaterialTheme.typography.titleMedium)
                campo("temperatura", temperatura, "Temperatura", "°C", Icons.Outlined.Thermostat, Modifier.fillMaxWidth(),
                    KeyboardType.Decimal) {
                    temperatura = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    campo("sistolica", sistolica, "Sistólica", "mmHg", Icons.Default.Speed, Modifier.weight(1f)) { sistolica = it.filter(Char::isDigit).take(3) }
                    campo("diastolica", diastolica, "Diastólica", "mmHg", Icons.Default.Speed, Modifier.weight(1f)) { diastolica = it.filter(Char::isDigit).take(3) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    campo("saturacion", saturacion, "Saturación", "%", Icons.Default.Air, Modifier.weight(1f)) { saturacion = it.filter(Char::isDigit).take(3) }
                    campo("pulso", pulso, "Pulso", "lpm", Icons.Default.Favorite, Modifier.weight(1f)) { pulso = it.filter(Char::isDigit).take(3) }
                }
                campo("glicemia", glicemia, "Glicemia (opcional)", "mg/dL", Icons.Outlined.Bloodtype,
                    Modifier.fillMaxWidth(), imeAction = ImeAction.Done) {
                    glicemia = it.filter(Char::isDigit).take(3)
                }
            }

            AquaCard(espacio = 8.dp) {
                Text("Condiciones previas", style = MaterialTheme.typography.titleMedium)
                FilaSwitch("Síntomas (resfrío, congestión, mareo, dolor de oído)", sintomas, !bloqueado) { sintomas = it }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaSwitch("Mal descanso", malDescanso, !bloqueado) { malDescanso = it }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaSwitch("Alcohol o medicamentos recientes (informado por el buzo)", medicamentos, !bloqueado) { medicamentos = it }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaSwitch("Hálito alcohólico o consumo de sustancias (observado)", halito, !bloqueado) { halito = it }
            }


        }
    }

    if (confirmar) DialogoConfirmar(
        titulo = "Registrar salud del buzo",
        texto = "Los datos de salud son sensibles: una vez guardados no podrán modificarse. Revisa que sean correctos antes de continuar.",
        onConfirmar = {
        confirmar = false
        vm.guardarSalud(participanteId, datos(), onGuardado)
        },
        onCancelar = { confirmar = false }
    )
}

@Composable
private fun FilaSwitch(texto: String, valor: Boolean, habilitado: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onCambio, enabled = habilitado)
    }
}
