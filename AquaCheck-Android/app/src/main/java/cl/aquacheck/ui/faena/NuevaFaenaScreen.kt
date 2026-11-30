package cl.aquacheck.ui.faena

 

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
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as cl.aquacheck.AquaCheckApp
    var centrosDisponibles by remember { mutableStateOf(Catalogos.centros) }
    LaunchedEffect(usuario.usuario) {
        val copia = app.historialCompartido.cache(usuario)
        copia?.datos?.centros?.map { it.nombre }?.takeIf { it.isNotEmpty() }?.let { centrosDisponibles = it }
        try {
            app.sesionRepository.actual()?.second?.centros()?.map { it.nombre }?.let { centrosDisponibles = it }
        } catch (e:kotlinx.coroutines.CancellationException) { throw e } catch (e:Exception) { }
    }
    var centro by rememberSaveable { mutableStateOf("") }
    var empresa by rememberSaveable { mutableStateOf("") }
    val supervisorBuceo = usuario.nombre
    var profundidad by rememberSaveable { mutableStateOf("") }
    var operativoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var emergenciaId by rememberSaveable { mutableStateOf<Long?>(null) }
    var asistenteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var plazasAdicionales by rememberSaveable { mutableStateOf(1) }
    var adicionales by rememberSaveable { mutableStateOf(arrayListOf<Long>()) }
    var tiempo by rememberSaveable { mutableStateOf("") }
    var tabla by rememberSaveable { mutableStateOf("") }
    var limite by rememberSaveable { mutableStateOf("") }
    var referencia by rememberSaveable { mutableStateOf("") }
    var revisada by rememberSaveable { mutableStateOf(false) }

     
     
    var ahora by remember { mutableStateOf(Reglas.marcaTiempo()) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = Reglas.marcaTiempo()
            delay(1_000)
        }
    }

     
    val deLaEmpresa = buzos.buzos.filter { it.empresa == empresa }
    fun etiqueta(b: Buzo): String {
        val estado = if (Reglas.estaHabilitado(b)) "" else " · No habilitado"
        return "${b.nombre} · ${b.categoria.etiqueta}$estado"
    }
    val operativo = deLaEmpresa.firstOrNull { it.id == operativoId }
    val emergencia = deLaEmpresa.firstOrNull { it.id == emergenciaId }
    val asistente = deLaEmpresa.firstOrNull { it.id == asistenteId }
    val ocupados = listOfNotNull(operativoId, emergenciaId, asistenteId).toSet() + adicionales
    fun opciones(actual: Long?) = deLaEmpresa.filter {
        it.nombre.trim().lowercase() != usuario.nombre.trim().lowercase() &&
            (it.id == actual || it.id !in ocupados)
    }
    fun idElegido(texto: String) = deLaEmpresa.firstOrNull { etiqueta(it) == texto }?.id

    Scaffold(topBar = { AquaTopBar("Nueva faena", onVolver) }) {
        padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario(
                "Crear faena y planificar el AST",
                onClick = {
                vm.crear(centro, empresa, supervisorBuceo, profundidad, operativo, emergencia, usuario.nombre,
                    asistente?.nombre.orEmpty(), deLaEmpresa.filter { it.id in adicionales }, tiempo, tabla, referencia,
                    revisada, limite, onCreado)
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
                Selector("Centro de operación", centrosDisponibles, centro, { centro = it }, state.errores["centro"],
                    Icons.Outlined.Business)
                Selector(
                    "Empresa de buceo", Catalogos.empresasBuceo, empresa,
                    {
                    nueva ->
                    if (nueva != empresa) {
                        empresa = nueva
                        operativoId = null
                        emergenciaId = null
                        asistenteId = null
                        plazasAdicionales = 1
                        adicionales = arrayListOf()
                    }
                    },
                    state.errores["empresa"], Icons.Outlined.Engineering
                )
                CampoTexto(
                    profundidad, { profundidad = it.filter(Char::isDigit).take(2); revisada = false }, "Profundidad prevista",
                    error = state.errores["profundidad"], teclado = KeyboardType.Number, icono = Icons.Outlined.Straighten,
                    sufijo = "m", ayuda = "Profundidad máxima que alcanzará la faena", imeAction = ImeAction.Done
                )
            }

            AquaCard(espacio = 8.dp) {
                Text("Equipo de trabajo", style = MaterialTheme.typography.titleMedium)
                DatoFila("Supervisor responsable", supervisorBuceo, Icons.Outlined.Badge)
                Text("Asignado desde tu sesión", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
                HorizontalDivider()
                if (empresa.isBlank()) {
                    Text("Selecciona la empresa para asignar el equipo.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Selector("Asistente de superficie", opciones(asistenteId).map(::etiqueta),
                        asistente?.let(::etiqueta).orEmpty(), { asistenteId = idElegido(it) },
                        state.errores["asistente"], Icons.Outlined.Person)
                    Selector("Buzo operativo 1", opciones(operativoId).map(::etiqueta),
                        operativo?.let(::etiqueta).orEmpty(), { operativoId = idElegido(it) },
                        state.errores["operativo"], Icons.Outlined.Person)
                    Selector("Buzo de emergencia", opciones(emergenciaId).map(::etiqueta),
                        emergencia?.let(::etiqueta).orEmpty(), { emergenciaId = idElegido(it) },
                        state.errores["emergencia"], Icons.Outlined.Support)
                    repeat(plazasAdicionales) { indice ->
                        val actual = adicionales.getOrNull(indice)
                        Selector("Buzo operativo ${indice + 2}", opciones(actual).map(::etiqueta),
                            deLaEmpresa.firstOrNull { it.id == actual }?.let(::etiqueta).orEmpty(),
                            { elegido ->
                                idElegido(elegido)?.let { id ->
                                    adicionales = ArrayList(adicionales.toMutableList().apply {
                                        if (indice < size) set(indice, id) else add(id)
                                    })
                                }
                            }, if (indice == 0) state.errores["adicionales"] else null, Icons.Outlined.Person)
                    }
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.TextButton(onClick = { plazasAdicionales++ },
                            enabled = adicionales.size == plazasAdicionales && opciones(null).isNotEmpty()) {
                            Text("+ Agregar operativo")
                        }
                        if (plazasAdicionales > 1) androidx.compose.material3.TextButton(onClick = {
                            plazasAdicionales--
                            adicionales = ArrayList(adicionales.take(plazasAdicionales))
                        }) { Text("Quitar último") }
                    }
                    if (deLaEmpresa.size < 4) Text("Se requieren cuatro personas distintas del catálogo. Solicita al administrador completar las fichas de la empresa.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Text("Mínimo cinco integrantes. Supervisor y asistente permanecen en superficie.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            AquaCard(espacio = 8.dp) {
                Text("Plan de inmersión", style = MaterialTheme.typography.titleMedium)
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoTexto(tiempo, {
                        tiempo = it.filter(Char::isDigit).take(3);
                        revisada = false
                        }, "Tiempo previsto", modifier = Modifier.weight(1f), teclado = KeyboardType.Number,
                        sufijo = "min", etiquetaCompacta = true)
                    CampoTexto(limite, {
                        limite = it.filter(Char::isDigit).take(3);
                        revisada = false
                        }, "Límite de referencia", modifier = Modifier.weight(1f), teclado = KeyboardType.Number,
                        sufijo = "min", etiquetaCompacta = true)
                }
                Text("Consulta la tabla y registra su referencia. El límite no lo calcula la app.", style = MaterialTheme.typography.bodySmall)
                val tablas = mapOf("Española" to "ESPANOLA", "Americana" to "AMERICANA")
                Selector("Tabla de referencia", tablas.keys.toList(), tablas.entries.firstOrNull { it.value == tabla }?.key.orEmpty(),
                    {
                    tabla = tablas.getValue(it);
                    revisada = false
                    })
                CampoTexto(referencia, {
                    referencia = it.take(200);
                    revisada = false
                    }, "Referencia e inmersiones previas", lineas = 3)
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(revisada, { revisada = it })
                    Text("He revisado el plan y la referencia técnica")
                }
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                androidx.compose.material3.TextButton(onClick = {
                    uri.openUri("https://www.directemar.cl/directemar/site/docs/20210827/20210827121836/8330_1_160821_directemar.pdf")
                    }) { Text("Consultar tablas DIRECTEMAR") }
                state.errores["plan"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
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
