package cl.aquacheck.ui.faena

// ARCHIVO: Paso 1 del flujo: datos de la faena, equipo de buceo (operativo y emergencia) y registro automático.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Support
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.Buzo
import cl.aquacheck.model.Usuario
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.util.Catalogos
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.BuzosViewModel
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay

@Composable
fun NuevaFaenaScreen(
    usuario: Usuario,
    onVolver: () -> Unit,
    onCreado: (Long) -> Unit,
    vm: PreChequeoViewModel = viewModel(),
    buzosVm: BuzosViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val buzos by buzosVm.uiState.collectAsStateWithLifecycle()
    var centro by rememberSaveable { mutableStateOf("") }
    var empresa by rememberSaveable { mutableStateOf("") }
    var supervisorBuceo by rememberSaveable { mutableStateOf("") }
    var profundidad by rememberSaveable { mutableStateOf("") }
    var operativoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var emergenciaId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Fecha y hora automáticas (solo lectura): el reloj de la pantalla avanza solo; el registro
    // toma su sello de tiempo en el instante en que se crea (ver PreChequeoViewModel.crear).
    var ahora by remember { mutableStateOf(Reglas.marcaTiempo()) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = Reglas.marcaTiempo()
            delay(1_000)
        }
    }

    // Solo se ofrecen los buzos de la empresa elegida; la etiqueta avisa si no están habilitados.
    val deLaEmpresa = buzos.buzos.filter { it.empresa == empresa }
    fun etiqueta(b: Buzo): String {
        val estado = if (Reglas.estaHabilitado(b)) "" else " · No habilitado"
        return "${b.nombre} · ${b.categoria.etiqueta}$estado"
    }
    val operativo = deLaEmpresa.firstOrNull { it.id == operativoId }
    val emergencia = deLaEmpresa.firstOrNull { it.id == emergenciaId }

    Scaffold(topBar = { AquaTopBar("Nueva faena", onVolver) }) { padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario(
                "Crear faena y planificar el AST",
                onClick = {
                    vm.crear(centro, empresa, supervisorBuceo, profundidad, operativo, emergencia, usuario.nombre, onCreado)
                },
                icono = Icons.AutoMirrored.Filled.ArrowForward
            )
        }) {
            PasosFaena(1)
            cl.aquacheck.ui.components.EstadoConexion()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Datos de la operación", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Identifica la faena y el equipo de buceo antes de planificar la tarea.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AquaCard(espacio = 8.dp) {
                Text("Faena", style = MaterialTheme.typography.titleMedium)
                Selector("Centro de operación", Catalogos.centros, centro, { centro = it }, state.errores["centro"], Icons.Outlined.Business)
                Selector(
                    "Empresa de buceo", Catalogos.empresasBuceo, empresa,
                    { nueva ->
                        if (nueva != empresa) {
                            empresa = nueva
                            operativoId = null
                            emergenciaId = null
                        }
                    },
                    state.errores["empresa"], Icons.Outlined.Engineering
                )
                CampoTexto(
                    supervisorBuceo, { supervisorBuceo = it.take(60) }, "Supervisor de buceo",
                    error = state.errores["supervisorBuceo"], icono = Icons.Outlined.Badge, imeAction = ImeAction.Next
                )
                CampoTexto(
                    profundidad, { profundidad = it.filter(Char::isDigit).take(2) }, "Profundidad prevista",
                    error = state.errores["profundidad"], teclado = KeyboardType.Number, icono = Icons.Outlined.Straighten,
                    sufijo = "m", ayuda = "Profundidad máxima que alcanzará la faena", imeAction = ImeAction.Done
                )
            }

            cl.aquacheck.ui.components.MarineCard(centro)
            AquaCard(espacio = 8.dp) {
                Text("Equipo de buceo", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Cada faena exige un buzo operativo y otro de emergencia, equipado y listo para el rescate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (empresa.isBlank()) {
                    Text("Elige primero la empresa de buceo.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Selector(
                        "Buzo operativo", deLaEmpresa.map(::etiqueta), operativo?.let(::etiqueta).orEmpty(),
                        { elegido -> operativoId = deLaEmpresa.firstOrNull { etiqueta(it) == elegido }?.id },
                        state.errores["operativo"], Icons.Outlined.Person
                    )
                    Selector(
                        "Buzo de emergencia", deLaEmpresa.map(::etiqueta), emergencia?.let(::etiqueta).orEmpty(),
                        { elegido -> emergenciaId = deLaEmpresa.firstOrNull { etiqueta(it) == elegido }?.id },
                        state.errores["emergencia"], Icons.Outlined.Support
                    )
                }
            }

            AquaCard(espacio = 8.dp) {
                Text("Registro automático", style = MaterialTheme.typography.titleMedium)
                DatoFila("Fecha y hora", "${ahora.first} · ${ahora.second}", Icons.Outlined.AccessTime)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DatoFila("Responsable del registro", usuario.nombre, Icons.Outlined.Badge)
                Text(
                    "Estos datos se guardan automáticamente al crear la faena.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }


        }
    }
}
