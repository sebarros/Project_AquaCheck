package cl.aquacheck.ui.faena

// ARCHIVO: Post-chequeo: condición final de cada buzo y datos del dispositivo de seguimiento de la inmersión.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.toMutableStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun PostChequeoScreen(id: Long, onVolver: () -> Unit, onGuardado: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    var observacion by rememberSaveable { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }
    // Campos de todos los buzos con clave "{idBuzo}:{campo}"; sobreviven a la rotación de pantalla
    val campos = rememberSaveable(
        saver = mapSaver(
            save = {
        mapa: SnapshotStateMap<String, String> -> mapa.toMap()
            },
            restore = {
        guardado: Map<String, Any?> -> guardado.map { it.key to (it.value as String) }.toMutableStateMap()
            }
        )
    ) { mutableStateMapOf<String, String>() }

    val errores = if (intento) state.errores else emptyMap()

    val context = LocalContext.current

    fun guardar() {
        intento = true
        vm.guardarPost(campos, observacion) {
            archivo ->
            // Al guardar el cierre se abre el correo con el PDF adjunto y los destinatarios ya cargados
            if (archivo != null) {
                val registro = state.registro
                Exportador.enviarPorCorreo(
                    context, archivo,
                    asunto = "AquaCheck · Post-chequeo ${registro?.centro.orEmpty()} · ${registro?.fecha.orEmpty()}",
                    cuerpo = "Se adjunta el informe completo (pre-chequeo y post-chequeo) de la faena en ${registro?.centro.orEmpty()}."
                )
            }
            onGuardado()
        }
    }

    Scaffold(topBar = { AquaTopBar("Cierre de la faena", onVolver) }) {
        padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario("Guardar cierre y enviar por correo", onClick = { guardar() }, icono = Icons.Default.Check,
                cargando = state.exportando)
            }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Post-chequeo", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Registra la condición de cada buzo al salir del agua y los datos del dispositivo de seguimiento de la inmersión.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AquaCard(espacio = 8.dp) {
                DatoFila("Faena", "${state.registro?.centro ?: "…"} · ${state.registro?.profundidad ?: 0} m / ${state.registro?.tiempoPrevisto ?: 0} min previstos",
                    Icons.Outlined.Business)
            }

            state.participantes.forEach {
                p ->
                fun clave(campo: String) = "${p.id}:$campo"
                fun valor(campo: String) = campos[clave(campo)].orEmpty()
                AquaCard(espacio = 8.dp) {
                    DatoFila(p.funcion.etiqueta, p.nombre, Icons.Outlined.Person)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Selector(
                        "Condición final", Reglas.CONDICIONES_POST, valor("condicion"),
                        {
                        seleccion -> campos[clave("condicion")] = seleccion;
                        if (seleccion == "No realizó inmersión") listOf("profundidad", "tiempo", "vDesc",
                            "vAsc").forEach { campos.remove(clave(it)) }
                        }, errores[clave("condicion")]
                    )
                    CampoTexto(
                        valor("saturacion"), {
                        campos[clave("saturacion")] = it.filter(Char::isDigit).take(3)
                        }, "Saturación final (opcional)",
                        error = errores[clave("saturacion")], teclado = KeyboardType.Number, sufijo = "%"
                    )
                    if ((state.registro?.asistente?.isNotBlank() == true || p.funcion == FuncionBuzo.OPERATIVO) && valor("condicion") != "No realizó inmersión") {
                        Text("Dispositivo de seguimiento", style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CampoTexto(
                                valor("profundidad"), {
                                campos[clave("profundidad")] = it.filter(Char::isDigit).take(3)
                                }, "Profundidad máx.",
                                Modifier.weight(1f), errores[clave("profundidad")], KeyboardType.Number,
                                sufijo = "m",
                                etiquetaCompacta = true
                            )
                            CampoTexto(
                                valor("tiempo"), {
                                campos[clave("tiempo")] = it.filter(Char::isDigit).take(3)
                                }, "Tiempo de fondo",
                                Modifier.weight(1f), errores[clave("tiempo")], KeyboardType.Number, sufijo = "min",
                                etiquetaCompacta = true
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CampoTexto(
                                valor("vDesc"), {
                                campos[clave("vDesc")] = it.filter(Char::isDigit).take(3)
                                }, "Descenso",
                                Modifier.weight(1f), errores[clave("vDesc")], KeyboardType.Number, icono = Icons.Outlined.Speed,
                                sufijo = "m/min"
                            )
                            CampoTexto(
                                valor("vAsc"), {
                                campos[clave("vAsc")] = it.filter(Char::isDigit).take(3)
                                }, "Ascenso",
                                Modifier.weight(1f), errores[clave("vAsc")], KeyboardType.Number, icono = Icons.Outlined.Speed,
                                sufijo = "m/min"
                            )
                        }
                    }
                }
            }

            AquaCard(espacio = 8.dp) {
                Text("Observaciones de cierre", style = MaterialTheme.typography.titleMedium)
                CampoTexto(
                    observacion, { observacion = it.take(300) }, "Observaciones",
                    Modifier.fillMaxWidth(), errores["observacion"], lineas = 4,
                    ayuda = "${observacion.length}/300"
                )
            }


        }
    }
}
