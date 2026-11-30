package cl.aquacheck.ui.home

// ARCHIVO: Pantalla de inicio: saludo, acción principal, resumen de resultados y actividad reciente.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.Resultado
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario
import cl.aquacheck.ui.components.AquaBottomBar
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.PerfilAvatar
import cl.aquacheck.ui.components.BarraProporcion
import cl.aquacheck.ui.components.CifraCard
import cl.aquacheck.ui.components.EstadoVacio
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.ui.components.RegistroCard
import cl.aquacheck.ui.components.SeccionTitulo
import cl.aquacheck.ui.components.TabPrincipal
import cl.aquacheck.ui.components.accionCentral
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.AzulMarino
import cl.aquacheck.ui.theme.AzulOceano
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.viewmodel.HistorialViewModel
import java.time.LocalTime

private fun saludo(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Buenos días"
    in 12..19 -> "Buenas tardes"
    else -> "Buenas noches"
}

@Composable
fun InicioScreen(
    usuario: Usuario,
    onNuevo: () -> Unit,
    onHistorial: () -> Unit,
    onBuzos: () -> Unit,
    onTab: (TabPrincipal) -> Unit,
    onDetalle: (Long) -> Unit,
    onPostChequeo: (Long) -> Unit,
    onCompartidas: () -> Unit = {},
    onRemota: (String) -> Unit = {},
    onPuertos: () -> Unit = {},
    vm: HistorialViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val registros = state.localesEnHistorial
    val esSupervisor = usuario.rol == Rol.SUPERVISOR
    val compartidas = state.compartidas
    val correcciones = state.bandeja.alertas.count {
        it.estado == "PENDIENTE" && it.motivo.startsWith("Corrección solicitada:")
    }
    LaunchedEffect(usuario.usuario) {
        if (esSupervisor) while (true) {
            vm.actualizar()
            delay(45000)
        }
    }

    val cumplen = registros.count {
        it.cerrado && it.syncEstado in listOf("SINCRONIZADO", "POST_PENDIENTE") && it.resultado == Resultado.CUMPLE
    } + compartidas.count {
        it.cerrado && it.evaluacion?.aprobado == true && it.evaluacion.resultado == "CUMPLE"
    }
    val observados = registros.count { it.resultado == Resultado.OBSERVADO } + compartidas.count { it.evaluacion?.resultado == "OBSERVADO" }
    val revision = registros.count { it.resultado == Resultado.REQUIERE_REVISION } + compartidas.count { it.evaluacion?.resultado == "REQUIERE_REVISION" }
    val borradores = registros.filter { !it.cerrado && it.remotoId.isBlank() }
    val pendientesPost = registros.filter {
        it.cerrado && it.syncEstado == "SINCRONIZADO" && !it.postCompletado
    }

    Scaffold(
        topBar = {
        AquaTopBar("AquaCheck", subtitulo = "Seguridad operacional en buceo", acciones = {
            IconButton(onClick = onHistorial) {
                Icon(Icons.Default.History, contentDescription = "Historial de faenas")
            }
            })
        },
        bottomBar = {
        AquaBottomBar(
            TabPrincipal.INICIO,
            usuario.rol.accionCentral(),
            onSeleccion = onTab,
            onAccion = if (esSupervisor) onNuevo else onHistorial
        )
        }
    ) {
        padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Bienvenida: el bloque azul saluda al usuario (la acción "Nueva faena" ya está en la barra inferior)
            item {
                Row(
                    Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(AzulMarino, AzulOceano)))
                    .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PerfilAvatar(usuario, tamano = 56.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(saludo(), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                        Text(usuario.nombre, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(usuario.rol.etiqueta, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                        Text(
                            if (esSupervisor) "Inicia una faena con el botón «Nueva faena»: AST, checklist TPR-24 y salud de los buzos."
                            else "Consulta el historial de faenas, su checklist y sus evidencias.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            item {
                cl.aquacheck.ui.components.EstadoConexion();
                cl.aquacheck.ui.components.EstadoHistorial(state.actualizado, state.desdeCache, state.cargando)
            }
            item {
                AquaCard(onClick = onPuertos) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = AzulOceano)
                        Column(Modifier.weight(1f)) {
                            Text("Consultar puerto", style = MaterialTheme.typography.titleMedium)
                            Text("Situación portuaria y condiciones marítimas", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
            if (esSupervisor) item {
                AquaCard(onClick = onCompartidas, fondo = cl.aquacheck.ui.theme.AzulSuave) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.History, null, tint = AzulOceano);
                        Column(Modifier.weight(1f)) {
                            Text("Faenas y revisiones en línea", style = MaterialTheme.typography.titleMedium);
                            Text(if (correcciones > 0) "$correcciones correcciones solicitadas" else "Historial compartido · Correcciones del jefe de centro",
                                style = MaterialTheme.typography.bodySmall, color = if (correcciones > 0) Ambar else MaterialTheme.colorScheme.onSurfaceVariant)
                        };
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                    }
                }
            }
            // Pendientes del supervisor (borradores y post-chequeos)
            if (esSupervisor && (borradores.isNotEmpty() || pendientesPost.isNotEmpty())) {
                item {
                    SeccionTitulo("Requieren tu atención", "${borradores.size + pendientesPost.size} faena(s) por completar")
                }
                items(pendientesPost.take(3), key = { "post_${it.id}" }) {
                    registro ->
                    RegistroCard(registro, onClick = { onPostChequeo(registro.id) }, aviso = "Post-chequeo")
                }
                items(borradores.take(3), key = { "borrador_${it.id}" }) {
                    registro ->
                    RegistroCard(registro, onClick = { onDetalle(registro.id) })
                }
            }

            // Resumen
            item {
                SeccionTitulo("Resumen de faenas", "${registros.size + compartidas.size} registro(s) almacenado(s)")
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CifraCard("Aptas", cumplen, Verde, Icons.Default.CheckCircle, Modifier.weight(1f))
                    CifraCard("Con obs.", observados, Ambar, Icons.Default.Warning, Modifier.weight(1f))
                    CifraCard("No aptas", revision, Rojo, Icons.Default.ErrorOutline, Modifier.weight(1f))
                }
            }
            item {
                AquaCard {
                    Text("Distribución de resultados", style = MaterialTheme.typography.labelLarge)
                    BarraProporcion(listOf(cumplen to Verde, observados to Ambar, revision to Rojo))
                    Text(
                        if (cumplen + observados + revision == 0) "Aún no hay resultados registrados."
                        else "${cumplen * 100 / (cumplen + observados + revision)}% de las faenas cerradas resultó apta sin observaciones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Acceso al historial completo (búsqueda y filtros)
            item {
                AquaCard(onClick = onHistorial) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconoCirculo(Icons.Default.History, tamano = 44.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Historial de faenas", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Busca y filtra todos los registros por centro, buzo, fecha o resultado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            // Registro de buzos y su habilitación
            item {
                AquaCard(onClick = onBuzos) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconoCirculo(Icons.Default.Groups, tamano = 44.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Registro de buzos", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Fichas, matrícula y habilitación de cada buzo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            // Actividad reciente
            item {
                SeccionTitulo("Actividad reciente", "Últimos registros de la aplicación") {
                    if (registros.size + compartidas.size > 4) TextButton(onClick = onHistorial) { Text("Ver todo") }
                }
            }
            if (registros.isEmpty() && compartidas.isEmpty()) {
                item {
                    EstadoVacio(
                        Icons.Outlined.Description,
                        "Aún no hay registros",
                        if (esSupervisor) "Crea tu primera faena para comenzar el control de seguridad." else "Cuando los supervisores registren faenas, aparecerán aquí."
                    )
                }
            }
            items(compartidas.sortedByDescending { it.creada }.take(3), key = { "compartida_${it.id}" }) {
                f ->
                cl.aquacheck.ui.revision.FaenaEnLineaCard(f, state.centro(f)) { onRemota(f.id) }
            }
            items(registros.take(4), key = { "reciente_${it.id}" }) {
                registro ->
                RegistroCard(registro, onClick = { onDetalle(registro.id) })
            }
        }
    }
}
